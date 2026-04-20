package com.jarvisframe.core.data.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Richer location record. MemoryEvent also holds a quick lat/lng; LocationStamp
 * exists for cases where we have accuracy data or a reverse-geocoded label, or
 * where a single event picked up multiple readings.
 */
@Entity(
    tableName = "location_stamp",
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
data class LocationStampEntity(
    @PrimaryKey
    @ColumnInfo(name = "id") val id: String,

    @ColumnInfo(name = "memory_event_id") val memoryEventId: String,
    @ColumnInfo(name = "latitude")        val latitude: Double,
    @ColumnInfo(name = "longitude")       val longitude: Double,
    @ColumnInfo(name = "accuracy_meters") val accuracyMeters: Float? = null,
    @ColumnInfo(name = "label")           val label: String? = null,
    @ColumnInfo(name = "captured_at_utc") val capturedAtUtc: Long,
)
