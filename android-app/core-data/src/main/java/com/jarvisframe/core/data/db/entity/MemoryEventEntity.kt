package com.jarvisframe.core.data.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Central timeline record. Designed so any single MemoryEvent can carry
 * transcript + audio + snapshot + location, but none of them are required —
 * a user can create a manual text note and everything else stays null.
 *
 * IDs are String UUIDs so that the same row survives export/import and future
 * multi-device sync. Don't "optimize" to autoincrement Long.
 */
@Entity(
    tableName = "memory_event",
    foreignKeys = [
        ForeignKey(
            entity = SessionEntity::class,
            parentColumns = ["id"],
            childColumns = ["session_id"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [
        Index("timestamp_utc"),
        Index("session_id"),
        Index("deleted"),
    ],
)
data class MemoryEventEntity(
    @PrimaryKey
    @ColumnInfo(name = "id") val id: String,

    @ColumnInfo(name = "timestamp_utc")  val timestampUtc: Long,
    @ColumnInfo(name = "transcript")     val transcript: String? = null,
    @ColumnInfo(name = "summary")        val summary: String? = null,

    /** File path relative to the app's encrypted files directory. */
    @ColumnInfo(name = "raw_audio_path") val rawAudioPath: String? = null,
    @ColumnInfo(name = "snapshot_path")  val snapshotPath: String? = null,

    @ColumnInfo(name = "latitude")       val latitude: Double? = null,
    @ColumnInfo(name = "longitude")      val longitude: Double? = null,
    @ColumnInfo(name = "location_label") val locationLabel: String? = null,

    /** "phone", "glasses", or "manual". Kept as a string so the protocol
     *  can add new sources later without schema migration. */
    @ColumnInfo(name = "source_device")  val sourceDevice: String,

    @ColumnInfo(name = "session_id")     val sessionId: String? = null,

    /** 0–5, user-assignable. 1 is the default "normal" bucket. */
    @ColumnInfo(name = "importance")     val importance: Int = 1,

    /** Soft-delete flag. A WorkManager job purges flagged rows after a grace period. */
    @ColumnInfo(name = "deleted")        val deleted: Boolean = false,
)
