package com.jarvisframe.core.data.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Image associated with a MemoryEvent. We keep Snapshots as first-class records
 * (rather than just a path on MemoryEvent) so dimensions, source device, and
 * later EXIF/object-detection data have a home.
 */
@Entity(
    tableName = "snapshot",
    foreignKeys = [
        ForeignKey(
            entity = MemoryEventEntity::class,
            parentColumns = ["id"],
            childColumns = ["memory_event_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("memory_event_id")],
)
data class SnapshotEntity(
    @PrimaryKey
    @ColumnInfo(name = "id") val id: String,

    @ColumnInfo(name = "memory_event_id") val memoryEventId: String,
    @ColumnInfo(name = "file_path")       val filePath: String,
    @ColumnInfo(name = "width_px")        val widthPx: Int,
    @ColumnInfo(name = "height_px")       val heightPx: Int,
    @ColumnInfo(name = "captured_at_utc") val capturedAtUtc: Long,
    @ColumnInfo(name = "source")          val source: String, // "phone_camera" | "glasses_camera"
)
