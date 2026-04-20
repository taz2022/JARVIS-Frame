package com.jarvisframe.core.data.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** A grouping of memory events — "morning walk", "kitchen reno", "meeting w/ Alex". */
@Entity(
    tableName = "session",
    indices = [Index("started_at_utc")],
)
data class SessionEntity(
    @PrimaryKey
    @ColumnInfo(name = "id") val id: String,

    @ColumnInfo(name = "name")           val name: String,
    @ColumnInfo(name = "started_at_utc") val startedAtUtc: Long,
    @ColumnInfo(name = "ended_at_utc")   val endedAtUtc: Long? = null,

    /** Packed ARGB int — the user picks a color per session for timeline scanning. */
    @ColumnInfo(name = "color_argb")     val colorArgb: Int,

    @ColumnInfo(name = "notes")          val notes: String? = null,
)
