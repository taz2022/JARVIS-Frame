package com.jarvisframe.core.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.jarvisframe.core.data.db.entity.AttachmentEntity
import com.jarvisframe.core.data.db.entity.DeviceStateEntity
import com.jarvisframe.core.data.db.entity.LabelEntity
import com.jarvisframe.core.data.db.entity.LocationStampEntity
import com.jarvisframe.core.data.db.entity.MemoryEventLabelCrossRef
import com.jarvisframe.core.data.db.entity.SnapshotEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SnapshotDao {
    @Query("SELECT * FROM snapshot WHERE memory_event_id = :id")
    suspend fun forEvent(id: String): List<SnapshotEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(snapshot: SnapshotEntity)

    @Query("DELETE FROM snapshot WHERE memory_event_id = :id")
    suspend fun deleteForEvent(id: String)
}

@Dao
interface AttachmentDao {
    @Query("SELECT * FROM attachment WHERE memory_event_id = :id")
    suspend fun forEvent(id: String): List<AttachmentEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(attachment: AttachmentEntity)

    @Query("DELETE FROM attachment WHERE memory_event_id = :id")
    suspend fun deleteForEvent(id: String)
}

@Dao
interface LocationStampDao {
    @Query("SELECT * FROM location_stamp WHERE memory_event_id = :id ORDER BY captured_at_utc ASC")
    suspend fun forEvent(id: String): List<LocationStampEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(stamp: LocationStampEntity)
}

@Dao
interface LabelDao {
    @Query("SELECT * FROM label ORDER BY name_lower ASC")
    fun observeAll(): Flow<List<LabelEntity>>

    @Query("SELECT * FROM label WHERE name_lower = :nameLower LIMIT 1")
    suspend fun findByNameLower(nameLower: String): LabelEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(label: LabelEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun link(crossRef: MemoryEventLabelCrossRef)

    @Query("""
        SELECT l.* FROM label l
        INNER JOIN memory_event_label mel ON mel.label_id = l.id
        WHERE mel.memory_event_id = :eventId
    """)
    suspend fun forEvent(eventId: String): List<LabelEntity>
}

@Dao
interface DeviceStateDao {
    @Query("SELECT * FROM device_state ORDER BY last_seen_utc DESC")
    fun observeAll(): Flow<List<DeviceStateEntity>>

    @Query("SELECT * FROM device_state WHERE device_address = :addr LIMIT 1")
    suspend fun find(addr: String): DeviceStateEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(state: DeviceStateEntity)
}
