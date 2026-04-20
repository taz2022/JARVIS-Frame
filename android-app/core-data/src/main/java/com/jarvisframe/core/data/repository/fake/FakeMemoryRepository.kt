package com.jarvisframe.core.data.repository.fake

import com.jarvisframe.core.data.model.MemoryEvent
import com.jarvisframe.core.data.model.SourceDevice
import com.jarvisframe.core.data.repository.MemoryRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import java.util.UUID
import java.util.concurrent.TimeUnit

/**
 * In-memory MemoryRepository for Phase 1. Seeded with plausible entries so the
 * Timeline, Search, and Dashboard screens have something to render on first run.
 *
 * Behaves like the real repository in every observable way:
 *  - Flows emit on every mutation.
 *  - softDelete hides rather than removes.
 *  - Newest-first ordering on the timeline.
 *
 * When the Room-backed implementation lands in Phase 2, delete this class (or
 * demote to tests). Do not try to keep them in sync with flags.
 */
class FakeMemoryRepository : MemoryRepository {

    private val now = System.currentTimeMillis()
    private val hourMs = TimeUnit.HOURS.toMillis(1)

    private val _events = MutableStateFlow(seed())

    override fun observeTimeline(): Flow<List<MemoryEvent>> =
        _events.map { all -> all.filter { !it.isDeletedFlag() }.sortedByDescending { it.timestampUtc } }

    override fun observeById(id: String): Flow<MemoryEvent?> =
        _events.map { list -> list.firstOrNull { it.id == id && !it.isDeletedFlag() } }

    override fun search(query: String): Flow<List<MemoryEvent>> {
        val q = query.trim().lowercase()
        return _events.map { list ->
            if (q.isEmpty()) emptyList()
            else list.filter { e ->
                !e.isDeletedFlag() && (
                    e.transcript?.lowercase()?.contains(q) == true ||
                    e.summary?.lowercase()?.contains(q) == true ||
                    e.locationLabel?.lowercase()?.contains(q) == true ||
                    e.labels.any { it.lowercase().contains(q) }
                )
            }.sortedByDescending { it.timestampUtc }
        }
    }

    override suspend fun recent(limit: Int): List<MemoryEvent> =
        _events.value
            .filter { !it.isDeletedFlag() }
            .sortedByDescending { it.timestampUtc }
            .take(limit)

    override suspend fun create(event: MemoryEvent) {
        _events.value = _events.value + event
    }

    override suspend fun update(event: MemoryEvent) {
        _events.value = _events.value.map { if (it.id == event.id) event else it }
    }

    override suspend fun softDelete(id: String) {
        _deleted.add(id)
        // Force a new list reference so the StateFlow emits.
        _events.value = _events.value.toList()
    }

    // A memory "deleted" flag isn't part of the domain model (we don't want the UI
    // reasoning about it), so we track it out-of-band.
    private val _deleted = mutableSetOf<String>()
    private fun MemoryEvent.isDeletedFlag(): Boolean = id in _deleted

    private fun seed(): List<MemoryEvent> = listOf(
        MemoryEvent(
            id = UUID.randomUUID().toString(),
            timestampUtc = now - hourMs * 2,
            transcript = "Left the laser scanner on the workbench next to the blue vise. Battery is at 40%.",
            summary = "Scanner: workbench, blue vise",
            hasAudio = true,
            latitude = 44.9778, longitude = -93.2650,
            locationLabel = "Workshop",
            source = SourceDevice.Glasses,
            importance = 2,
            labels = listOf("tools", "workshop"),
        ),
        MemoryEvent(
            id = UUID.randomUUID().toString(),
            timestampUtc = now - hourMs * 6,
            transcript = "Meeting with Priya — she suggested rebuilding the BLE layer around a single characteristic per direction. Good call.",
            summary = "BLE refactor idea from Priya",
            hasAudio = true,
            source = SourceDevice.Phone,
            importance = 3,
            labels = listOf("work", "ble"),
        ),
        MemoryEvent(
            id = UUID.randomUUID().toString(),
            timestampUtc = now - hourMs * 26,
            transcript = null,
            summary = "Snapshot of the front-frame layout with display pod callouts.",
            hasSnapshot = true,
            source = SourceDevice.Glasses,
            labels = listOf("design", "mechanical"),
        ),
        MemoryEvent(
            id = UUID.randomUUID().toString(),
            timestampUtc = now - hourMs * 32,
            transcript = "Grocery: oat milk, eggs, that chili crisp I like.",
            source = SourceDevice.Phone,
            labels = listOf("errands"),
        ),
        MemoryEvent(
            id = UUID.randomUUID().toString(),
            timestampUtc = now - hourMs * 50,
            transcript = "Print with PETG instead of PLA next time — the temple arms warped above 45°C in the car.",
            summary = "Material note: PETG for temples",
            source = SourceDevice.Manual,
            importance = 2,
            labels = listOf("3d-print", "lessons-learned"),
        ),
    )
}
