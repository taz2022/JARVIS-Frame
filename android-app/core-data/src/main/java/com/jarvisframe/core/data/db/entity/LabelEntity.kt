package com.jarvisframe.core.data.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "label",
    indices = [Index(value = ["name_lower"], unique = true)],
)
data class LabelEntity(
    @PrimaryKey
    @ColumnInfo(name = "id") val id: String,

    @ColumnInfo(name = "name")       val name: String,
    /** Lowercased for case-insensitive uniqueness; Room doesn't support COLLATE NOCASE
     *  on unique constraints portably, so we store a derived column and index that. */
    @ColumnInfo(name = "name_lower") val nameLower: String,
    @ColumnInfo(name = "color_argb") val colorArgb: Int,
)

/** Many-to-many between MemoryEvent and Label. */
@Entity(
    tableName = "memory_event_label",
    primaryKeys = ["memory_event_id", "label_id"],
    foreignKeys = [
        ForeignKey(
            entity = MemoryEventEntity::class,
            parentColumns = ["id"],
            childColumns = ["memory_event_id"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = LabelEntity::class,
            parentColumns = ["id"],
            childColumns = ["label_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("label_id")],
)
data class MemoryEventLabelCrossRef(
    @ColumnInfo(name = "memory_event_id") val memoryEventId: String,
    @ColumnInfo(name = "label_id")        val labelId: String,
)
