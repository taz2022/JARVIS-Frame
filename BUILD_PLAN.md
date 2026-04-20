# BUILD PLAN — Week 1

Target date: 2026-04-27

## 1. Pick an MCU

**Recommendation: nRF52840 on the Seeed XIAO BLE Sense**

| | Pro | Con |
|---|-----|-----|
| 1 | Built-in BLE 5.0 with excellent Android compatibility; Nordic's SoftDevice stack is the gold standard for BLE peripherals | Limited to 256 KB RAM — not an issue for our use case but rules out running any on-device ML |
| 2 | Tiny form factor (21 × 17.5 mm) fits inside the mule v2 frame cavity without modification | No built-in display driver — we need an external I2C/SPI OLED and manage it ourselves |
| 3 | Arduino + PlatformIO support means fast iteration; large community and examples for BLE GATT peripherals | USB-C bootloader can be finicky on some units — keep a backup board |

Decision needed by end of Week 1. If the XIAO is selected, order two (one spare).

## 2. Order hardware

| Part | Qty | Notes |
|------|-----|-------|
| Seeed XIAO BLE Sense (nRF52840) | 2 | One dev, one spare |
| 0.42″ SSD1306 OLED (72×40, I2C) | 2 | HUD display candidate |
| 3.7V 100 mAh LiPo (with JST-PH 2.0) | 2 | Fits mule v2 battery bay |
| Tactile button (6×6 mm, through-hole) | 5 | Main + spare |
| JST-PH 2.0 breakout board | 1 | For bench testing battery |
| PLA filament (matte black, 1 kg) | 1 | For frame prints |

*(Add supplier links once parts are sourced.)*

## 3. Android app — Phase 2 first files

These three files establish the real (non-fake) implementations behind existing
repository interfaces. No UI changes needed yet.

1. **`RoomMemoryRepository.kt`**
   `core-data/src/main/java/com/jarvisframe/core/data/repository/RoomMemoryRepository.kt`
   Implements `MemoryRepository` backed by the existing Room DAOs. Wires up
   `MemoryEventDao` and `SessionDao` for real persistence.

2. **`AndroidSpeechTranscriber.kt`**
   `core-speech/src/main/java/com/jarvisframe/core/speech/AndroidSpeechTranscriber.kt`
   Implements `SpeechTranscriber` using Android's `SpeechRecognizer` API.
   Wraps callbacks into a `Flow<TranscriptionResult>`.

3. **`CaptureBus.kt`**
   `core-data/src/main/java/com/jarvisframe/core/data/capture/CaptureBus.kt`
   A `SharedFlow`-based event bus that coordinates capture start/stop across
   BLE button events, speech transcription, and memory creation. Keeps the
   orchestration out of the ViewModel layer.

## 4. Exit criterion

> The Android app saves memory events to a real Room database that survives
> app restart. Verified by: create a memory via the session screen, force-stop
> the app, relaunch, and see the memory on the timeline screen.

## Not in scope for Week 1

- Real BLE GATT client (Phase 3)
- CameraX integration (Phase 2, Week 2+)
- Firmware code (blocked on hardware arrival)
- CI/CD, linters, pre-commit hooks
