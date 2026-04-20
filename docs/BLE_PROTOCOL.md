# JARVIS Frame — BLE Protocol v0.1

A small, explicit, versioned framing protocol between the Android app (GATT central)
and the glasses module (GATT peripheral). Designed so firmware on the glasses side can
be written in ~300 lines of C and still interop cleanly.

## GATT services & characteristics

Single custom service. One "to-glasses" characteristic (Write / Write Without Response)
and one "from-glasses" characteristic (Notify). Keeping it to two characteristics
simplifies the peripheral firmware.

| Role              | UUID                                   | Properties                       |
|-------------------|----------------------------------------|----------------------------------|
| Service           | `6A7F0001-4A4B-4D52-8E3F-1D5B9A3C0001` | primary                          |
| RX (phone → glasses) | `6A7F0002-4A4B-4D52-8E3F-1D5B9A3C0002` | Write, Write Without Response    |
| TX (glasses → phone) | `6A7F0003-4A4B-4D52-8E3F-1D5B9A3C0003` | Notify                           |

UUIDs are placeholder (`6A7F...`) — swap with ones allocated for your hardware.

## Frame format

Every message is a single BLE write (or notification) with this layout:

```
┌───────┬───────┬────────┬─────────┬──────────────┐
│ 0xA7  │ VER   │ TYPE   │ LEN     │ PAYLOAD      │
│ 1 B   │ 1 B   │ 1 B    │ 2 B LE  │ LEN bytes    │
└───────┴───────┴────────┴─────────┴──────────────┘
```

- `0xA7` — magic byte, drops obviously-wrong data early.
- `VER`  — protocol version. `0x01` today. Peripherals MUST reject unknown versions
  with an `ERROR` frame rather than silently drop.
- `TYPE` — message type (see table below).
- `LEN`  — little-endian payload length. Max 244 bytes to stay under the default MTU
  after ATT overhead; we negotiate up but never assume >244.
- `PAYLOAD` — type-specific. Text payloads are UTF-8. Multi-field payloads are packed
  little-endian with no padding.

No CRC — BLE's link layer already provides one. Don't re-litigate it.

## Message types

### Phone → Glasses

| Hex  | Name               | Payload                                                                 |
|------|--------------------|-------------------------------------------------------------------------|
| 0x10 | `PING`             | empty                                                                   |
| 0x11 | `SET_RECORDING`    | 1 B: `0=off, 1=on, 2=processing`                                        |
| 0x12 | `HUD_CARD`         | 1 B style, 1 B duration_100ms, UTF-8 text (rest)                        |
| 0x13 | `HUD_CLEAR`        | empty                                                                   |
| 0x14 | `REQ_BATTERY`      | empty                                                                   |
| 0x15 | `REQ_VERSION`      | empty                                                                   |
| 0x1F | `ERROR_ACK`        | 1 B error code echoed back                                              |

### Glasses → Phone

| Hex  | Name               | Payload                                                                 |
|------|--------------------|-------------------------------------------------------------------------|
| 0x80 | `PONG`             | 4 B uptime_ms (LE u32)                                                  |
| 0x81 | `BUTTON`           | 1 B button_id, 1 B event (`0=down, 1=up, 2=long, 3=double`)             |
| 0x82 | `BATTERY`          | 1 B percent (0–100), 1 B flags (`bit0=charging`)                        |
| 0x83 | `DISPLAY_STATE`    | 1 B (`0=off, 1=on, 2=fault`)                                            |
| 0x84 | `VERSION`          | 3 B semver (major, minor, patch), rest = UTF-8 build id                 |
| 0x85 | `HEARTBEAT`        | 1 B percent, 1 B flags (as BATTERY) — sent every 10 s                   |
| 0xFF | `ERROR`            | 1 B error code, rest = optional UTF-8 message                           |

## HUD card styles (byte in `HUD_CARD`)

| Hex  | Name        | Intended use                            |
|------|-------------|------------------------------------------|
| 0x00 | `INFO`      | neutral notification                     |
| 0x01 | `SUCCESS`   | "captured", "saved"                      |
| 0x02 | `WARNING`   | "battery low", "mic denied"              |
| 0x03 | `ERROR`     | "BLE link flaky", "capture failed"       |
| 0x04 | `RECORDING` | active capture indicator                 |
| 0x05 | `JARVIS`    | assistant response                       |

Firmware is free to interpret style as color, icon, or animation. The phone side only
commits to the semantic label.

## Connection lifecycle

1. Central scans for the service UUID. Bonds the first time; reuses the bond thereafter.
2. On connect, phone enables notifications on TX, sends `REQ_VERSION` and `REQ_BATTERY`.
3. Phone sends `PING` every 15 s if no other traffic. Peripheral heartbeats every 10 s.
4. If three PINGs go unanswered, phone treats the link as dead and starts a reconnect
   backoff: 1 s, 2 s, 5 s, 10 s, 30 s, 30 s, 30 s...
5. Any `ERROR` with code `0x01` (bad version) tears down the link and surfaces a user
   message — we do not silently paper over protocol mismatch.

## Error codes

| Hex  | Meaning                   |
|------|---------------------------|
| 0x01 | Unsupported protocol ver  |
| 0x02 | Malformed frame           |
| 0x03 | Unknown type              |
| 0x04 | Payload too long          |
| 0x05 | Display unavailable       |
| 0x06 | Internal firmware error   |

## Mock simulator

`MockBleClient` implements the same `BleClient` interface as the real GATT client.
It fakes a peripheral that:
- responds to `PING` with `PONG` after a small delay
- returns fake battery on `REQ_BATTERY`
- emits a fake `BUTTON` press when `simulatePress()` is called from the dev menu
- emits periodic `HEARTBEAT` frames

This lets the whole app be developed and demoed with zero hardware.
