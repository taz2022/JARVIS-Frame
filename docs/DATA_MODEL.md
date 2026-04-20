# JARVIS Frame — Data Model

## Entities

### MemoryEvent
The central timeline record. Everything the user captures — a voice note, a snapshot,
a labeled thought — lives as a MemoryEvent.

| Field           | Type       | Notes                                                     |
|-----------------|------------|-----------------------------------------------------------|
| id             | String UUID | primary key                                               |
| timestampUtc   | Long       | ms since epoch                                            |
| transcript     | String?    | STT output if the event had audio                         |
| summary        | String?    | short AI/heuristic summary, lazily filled                 |
| rawAudioPath   | String?    | encrypted file path relative to app files dir             |
| snapshotPath   | String?    | encrypted image path relative to app files dir            |
| latitude       | Double?    | WGS84                                                     |
| longitude      | Double?    | WGS84                                                     |
| locationLabel  | String?    | reverse-geocoded if/when available                         |
| sourceDevice   | String     | `phone`, `glasses`, `manual`                              |
| sessionId      | String?    | FK → Session.id, nullable                                 |
| importance     | Int        | 0–5, user-assignable, defaults to 1                       |
| deleted        | Boolean    | soft delete, cleaned up by WorkManager job                |

### Snapshot
A captured image associated with a MemoryEvent.
- `id`, `memoryEventId` (FK), `filePath` (encrypted), `widthPx`, `heightPx`,
  `capturedAtUtc`, `source` (`phone_camera`, `glasses_camera`).

### Session
A grouping of events — "morning walk", "debugging session", "client meeting".
- `id`, `name`, `startedAtUtc`, `endedAtUtc?`, `color` (Int ARGB), `notes?`.

### DeviceState
The most recently observed state of a paired peripheral. Single row per device.
- `deviceAddress` (PK), `displayName`, `firmwareVersion?`, `batteryPercent?`,
  `batteryCharging`, `displayOn`, `lastSeenUtc`, `bonded`.

### Label
User-defined tag. Many-to-many with MemoryEvent via `MemoryEventLabelCrossRef`.
- `id`, `name` (unique, case-insensitive), `colorArgb`.

### Attachment
Generic attachment record so we aren't locked into just audio/image later.
- `id`, `memoryEventId` (FK), `kind` (`audio|image|file`), `filePath`, `mimeType`,
  `sizeBytes`, `encrypted` (Bool).

### LocationStamp
Optional richer location record when we have more than lat/lng.
- `id`, `memoryEventId` (FK), `latitude`, `longitude`, `accuracyMeters?`,
  `label?`, `capturedAtUtc`.

## Relationships

```
Session ──── 1:N ──── MemoryEvent ──── 1:N ──── Attachment
                           │
                           ├── 1:1 ── Snapshot (convenience view)
                           ├── 1:N ── LocationStamp
                           └── M:N ── Label  (via MemoryEventLabelCrossRef)

DeviceState stands alone — it's device telemetry, not part of the memory graph.
```

## Why UUID strings for IDs

Autoincrement Long IDs are cheaper but they collide the instant you add sync or
export/import. Starting with UUIDs means the same MemoryEvent ID survives a backup,
a device migration, or a future multi-device feature without a rewrite.

## Soft delete

We flag `deleted=true` rather than removing rows immediately. A WorkManager job
(Phase 2) purges soft-deleted rows and their attachments after N days, giving the
user an undo window and letting FTS indexes drain cleanly.

## FTS (Phase 2)

`MemoryEvent.transcript` and `.summary` will back a virtual FTS4 table for fast
"what did I say about X" searches. Schema is designed so that's an additive migration.
