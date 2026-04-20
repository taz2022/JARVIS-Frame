package com.jarvisframe.core.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.jarvisframe.core.data.db.entity.MemoryEventEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface MemoryEventDao {

    /** Observable timeline — newest first, deleted rows hidden. */
    @Query("""
        SELECT * FROM memory_event
        WHERE deleted = 0
        ORDER BY timestamp_utc DESC
    """)
    fun observeAll(): Flow<List<MemoryEventEntity>>

    @Query("""
        SELECT * FROM memory_event
        WHERE deleted = 0 AND session_id = :sessionId
        ORDER BY timestamp_utc ASC
    """)
    fun observeBySession(sessionId: String): Flow<List<MemoryEventEntity>>

    @Query("SELECT * FROM memory_event WHERE id = :id LIMIT 1")
    suspend fun findById(id: String): MemoryEventEntity?

    @Query("SELECT * FROM memory_event WHERE id = :id LIMIT 1")
    fun observeById(id: String): Flow<MemoryEventEntity?>

    /**
     * LIKE-based search for Phase 1. Phase 2 swaps this for an FTS4 virtual table;
     * the repository interface hides the difference.
     */
    @Query("""
        SELECT * FROM memory_event
        WHERE deleted = 0
          AND (transcript LIKE '%' || :query || '%'
               OR summary    LIKE '%' || :query || '%'
               OR location_label LIKE '%' || :query || '%')
        ORDER BY timestamp_utc DESC
        LIMIT 100
    """)
    fun search(query: String): Flow<List<MemoryEventEntity>>

    @Query("""
        SELECT * FROM memory_event
        WHERE deleted = 0
        ORDER BY timestamp_utc DESC
        LIMIT :limit
    """)
    suspend fun recent(limit: Int): List<MemoryEventEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(event: MemoryEventEntity)

    @Update
    suspend fun update(event: MemoryEventEntity)

    @Query("UPDATE memory_event SET deleted = 1 WHERE id = :id")
    suspend fun softDelete(id: String)

    @Query("DELETE FROM memory_event WHERE deleted = 1 AND timestamp_utc < :cutoffUtc")
    suspend fun purgeDeletedBefore(cutoffUtc: Long): Int
}
