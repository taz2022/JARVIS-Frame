# JARVIS Frame — Architecture

## One-paragraph pitch
JARVIS Frame is an Android-first "brain" for a pair of BLE-connected smart glasses.
The phone does the heavy lifting (STT, storage, search, camera pipeline) and sends
concise HUD cards back to the glasses over BLE. Everything is local-first: the MVP
has zero cloud dependency. The codebase is structured so that when cloud or on-device
LLM summarization comes online later, it slots into a repository behind a clean
interface rather than bleeding through the UI.

## Architectural style
- **MVI-lite MVVM** — Screens observe a single `State` flow from a ViewModel and dispatch
  `Intent`s. We don't ceremonially build a full MVI framework; we just keep state
  immutable and actions explicit.
- **Unidirectional data flow** — `Screen -> ViewModel -> Repository -> DataSource`. UI
  never touches Room or BLE directly.
- **Repository-owned contracts** — Every core module exposes an interface (`MemoryRepository`,
  `BleClient`, `SpeechRecognizer`) with both a real and a fake implementation. Feature
  modules depend on the interface, never the impl.
- **Hilt DI** — One `@HiltAndroidApp` in `:app`, per-module Hilt modules bind interfaces.
  Swapping real for fake (tests, previews, no-hardware mode) means changing one binding.

## Threading model
- Coroutines everywhere. ViewModels own `viewModelScope`.
- Room exposes `Flow<T>` for observable queries, `suspend` for writes.
- BLE runs on a dedicated dispatcher (`Dispatchers.IO` with a single-thread executor
  to serialize GATT operations — BLE on Android misbehaves with concurrent ops).
- Audio capture runs on an IO dispatcher, STT callbacks are marshalled to the main
  thread by Android, we rewrap them into a `Flow`.

## Local-first & privacy
- Room DB lives in app-private storage. Sensitive fields (raw audio paths, transcripts)
  are written into an encrypted subdirectory keyed by an Android Keystore key. The DB
  itself can be wrapped in SQLCipher in a later phase — for MVP we encrypt attachments
  at rest and rely on app sandboxing for DB contents.
- **No default background recording.** Mic/camera only open when the user explicitly
  initiates capture (tap on glasses button, say the wake phrase in foreground, or tap
  in-app). A persistent visible indicator is shown during any capture.
- Permissions are requested just-in-time with clear denial paths — a permanent denial
  surfaces a Settings deep-link, not a nag loop.

## How the pieces talk

```
┌─────────────────────────────┐
│   Glasses (BLE peripheral)  │  ── button press ──▶ ┐
│   button • mic? • HUD       │  ◀── HUD card ────── │
└─────────────────────────────┘                       │
                                                      ▼
                            ┌────────────────────────────────┐
                            │  :core-ble (BleClient)         │
                            │  real impl OR mock simulator   │
                            └───────────┬────────────────────┘
                                        │ JarvisBleMessage flow
                                        ▼
        ┌───────────────────────────────────────────────────────┐
        │  :feature-jarvis  (dashboard, wake-word, orchestration)│
        └─────┬───────────────┬──────────────┬──────────────────┘
              ▼               ▼              ▼
      :core-speech    :core-camera    :core-data (Room + repos)
              │               │              │
              └──── MemoryEvent write ───────┘
```

## Why modules
Gradle modules in Android aren't bureaucracy — they enforce dependency direction and
dramatically speed up incremental builds. The rule is: **features depend on core, core
modules never depend on features, and features never depend on each other.** If
feature-timeline needs something from feature-memory, that thing belongs in :core-data.

## What's in each phase
- **Phase 1 (this drop):** Gradle skeleton, Room schema, BLE message types + mock
  simulator, fake repositories, navigation skeleton, theme. You can run the app and
  click through screens — they read from fake data.
- **Phase 2:** CameraX, SpeechRecognizer, real memory creation flow, timeline FTS search.
- **Phase 3:** Real BLE GATT client, pairing screen, HUD transport, dashboard polish.
- **Phase 4:** Instrumentation tests, roadmap for on-device summaries, object memory
  ("where did I leave X").

## Brain layer

The "brain" is a remote HTTP service (currently deployed on Railway) that handles
conversation, tool use, and TTS. The Android app is a thin client — it does not run
any local LLM or local TTS engine.

### Why remote
The brain service already exists and powers a web frontend. Duplicating its
capabilities on-device would mean shipping a multi-GB model and losing access to
server-side tools (web search, memory lookup, project context). The phone is better
used as a capture/display node, not a compute node.

### Module: `:core-brain`
- `JarvisBrain` interface with `chat()`, `speak()`, `listProfileMemories()`,
  `deleteProfileMemory()` — all `suspend`, all main-safe (dispatched to IO).
- `RailwayJarvisBrain` implements it with Ktor + kotlinx.serialization.
- Errors are sealed in `BrainError`: `NetworkUnavailable`, `Unauthorized`,
  `RateLimited`, `ServerError`, `DecodeError`. Raw exceptions never escape.
- `BrainAudioPlayer` takes the MP3 bytes from `/voice/speak` and plays them
  via `MediaPlayer`. Lives in `:core-brain` so feature modules don't touch audio.

### Session-reuse policy
`SessionPolicy` returns the current session ID if the last brain interaction was
less than 12 hours ago. After 12 hours of inactivity it generates a fresh UUID and
persists it. This keeps conversations coherent across app restarts without creating
infinitely long sessions that confuse the brain's context window.

### Workflow mode
Every `/chat` request includes a `workflow_mode` field (`auto`, `dev`, `museum`,
`gig`, `admin`). The mode is first-class in the request because it changes the
brain's system prompt and available tools. The default is `auto`; the user can
cycle through modes from the dashboard pill or set a persistent default in settings.

### `spoken_text` vs `message`
The brain returns two text fields. `message` is the full markdown response for
display. `spoken_text` is a shorter, markdown-stripped version intended for TTS —
it omits code blocks, tables, and bullet formatting that sound awkward when read
aloud. The app uses `spoken_text` when present, falling back to `message`.

### Configuration
`JarvisBrainConfig` (interface in `:core-brain`, DataStore implementation in
`:core-data`) stores the base URL, API key (encrypted via Android Keystore /
AES-GCM), session ID, workflow mode, and last-activity timestamp. All values are
runtime-configurable from the settings screen — nothing is hardcoded.

## Deliberately deferred
- On-device LLM — we design the repository seam (`SummaryProvider`) now, wire a real
  one in Phase 4+.
- SQLCipher — attachments are encrypted; DB encryption is a Phase 4 concern.
- Multi-device sync — out of MVP scope. Local-first is a feature, not a limitation.
- Android Auto / Wear companion — out of scope.
