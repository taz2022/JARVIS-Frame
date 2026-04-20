package com.jarvisframe.core.data.repository

import com.jarvisframe.core.data.model.MemoryEvent
import kotlinx.coroutines.flow.Flow

/**
 * The only way feature modules should read or write memory events.
 *
 * Phase 1 is backed by [FakeMemoryRepository] with in-memory seed data so the
 * whole UI is navigable with no Room setup. Phase 2 swaps in a RoomMemoryRepository
 * that talks to [com.jarvisframe.core.data.db.JarvisDatabase] — the interface does
 * not change, so feature code is unaffected by the swap.
 */
interface MemoryRepository {

    fun observeTimeline(): Flow<List<MemoryEvent>>

    fun observeById(id: String): Flow<MemoryEvent?>

    fun search(query: String): Flow<List<MemoryEvent>>

    suspend fun recent(limit: Int = 20): List<MemoryEvent>

    suspend fun create(event: MemoryEvent)

    suspend fun update(event: MemoryEvent)

    suspend fun softDelete(id: String)
}
