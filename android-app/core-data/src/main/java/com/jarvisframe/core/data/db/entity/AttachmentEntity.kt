package com.jarvisframe.core.data.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Generic attachment slot. Not every attachment is an image or audio file —
 * leaving a general "file" kind here means future additions (sensor logs,
 * PDFs, exported notes) don't need a new table.
 */
@Entity(
    tableName = "attachment",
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
data class AttachmentEntity(
    @PrimaryKey
    @ColumnInfo(name = "id") val id: String,

    @ColumnInfo(name = "memory_event_id") val memoryEventId: String,
    /** "audio" | "image" | "file" */
    @ColumnInfo(name = "kind")            val kind: String,
    @ColumnInfo(name = "file_path")       val filePath: String,
    @ColumnInfo(name = "mime_type")       val mimeType: String,
    @ColumnInfo(name = "size_bytes")      val sizeBytes: Long,
    @ColumnInfo(name = "encrypted")       val encrypted: Boolean,
)
