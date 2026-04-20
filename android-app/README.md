# JARVIS Frame

Android-first "brain" for a pair of BLE-connected smart glasses. Local-first,
privacy-respecting, and structured so the wearable layer can evolve without
rewiring the app.

This drop is **Phase 1**: architecture, module skeleton, Room schema, BLE
protocol + mock simulator, fake repositories, and navigable Compose UI.
The app runs end-to-end with no hardware — a mock peripheral emits
heartbeats, responds to pings, and lets you fake glasses button presses
from the Device screen.

## Quick start

1. Install Android Studio (Ladybug 2024.2.1 or newer — required for AGP 8.5).
2. `File → Open` this directory.
3. Let Gradle sync. The first sync downloads Room, Hilt, CameraX, and the
   Compose BOM — budget ~5 minutes on a decent connection.
4. Run on an emulator or device with API 26+.
5. The app boots into the Jarvis dashboard, auto-connects to the mock
   peripheral, and within ~1 second you'll see a fake battery reading and
   a fake firmware version.
6. Tap **Timeline** to see seed data, **Capture** to add a manual text
   memory, or the status card to reach **Device**, where you can fake a
   glasses button press.

## What's real vs stubbed

| Module              | Status                                                            |
|---------------------|-------------------------------------------------------------------|
| `:app`              | Real — single-activity host, Hilt, Compose nav                    |
| `:core-ui`          | Real — dark theme, components                                     |
| `:core-data`        | **Schema real**, repository **fake** (swap to Room in Phase 2)    |
| `:core-ble`         | **Protocol + codec real**, client is **MockBleClient** for Phase 1|
| `:core-security`    | Keystore helper real but unused until attachments land (Phase 2)  |
| `:core-camera`      | Interface only — CameraX impl in Phase 2                          |
| `:core-speech`      | Interface only — SpeechRecognizer impl in Phase 2                 |
| `:feature-*`        | Screens + ViewModels wired to fakes; full interaction works       |

## Layout

```
jarvis-frame/
├── docs/                       # architecture, BLE protocol, data model
├── app/                        # Activity + navigation
├── core-ui/                    # theme, reusable components
├── core-data/                  # Room entities, DAOs, repositories
├── core-ble/                   # protocol messages, codec, mock client
├── core-camera/                # SnapshotCapture interface (Phase 2)
├── core-speech/                # SpeechTranscriber interface (Phase 2)
├── core-security/              # Android Keystore wrapper
├── feature-jarvis/             # dashboard
├── feature-timeline/           # timeline + search
├── feature-memory/             # capture + detail
├── feature-session/            # session view (placeholder)
└── feature-settings/           # settings + device status
```

## Design docs

- `docs/ARCHITECTURE.md` — module rules, threading model, privacy stance
- `docs/BLE_PROTOCOL.md` — on-the-wire frame format, message tables, lifecycle
- `docs/DATA_MODEL.md` — entity diagrams, rationale for UUID IDs and soft-delete

## Tests

`:core-ble` ships with round-trip tests for every message type in the protocol.
Run them from Android Studio or via `./gradlew :core-ble:test`. The goal is
that once firmware is written, these tests protect the on-the-wire contract —
any breaking change to `JarvisBleCodec` will fail the tests before it can
reach the hardware.

## Phase roadmap

- **Phase 2** — CameraX, SpeechRecognizer, real memory creation flow, Room
  swap-in, FTS search.
- **Phase 3** — real GATT-backed `BleClient`, pairing screen, HUD transport,
  dashboard polish.
- **Phase 4** — instrumentation tests, on-device summarization seam, object
  memory ("where did I leave X").

## A note on the mule

See `docs/ARCHITECTURE.md` for how the hardware side plugs in. The included
OpenSCAD mule in the repo root (`jarvis_glasses_mule_v1.scad`) is a
volumetric study only — not a printable frame. For real prototype geometry,
move to Fusion 360 or Onshape; use Gravity Sketch on a Quest 3 for form
exploration.
