package com.jarvisframe.core.data.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Persistent telemetry for a paired peripheral. Primary key is the BLE MAC
 * address (or a vendor-stable ID in the future). Single row per device.
 */
@Entity(tableName = "device_state")
data class DeviceStateEntity(
    @PrimaryKey
    @ColumnInfo(name = "device_address") val deviceAddress: String,

    @ColumnInfo(name = "display_name")     val displayName: String,
    @ColumnInfo(name = "firmware_version") val firmwareVersion: String? = null,
    @ColumnInfo(name = "battery_percent")  val batteryPercent: Int? = null,
    @ColumnInfo(name = "battery_charging") val batteryCharging: Boolean = false,
    @ColumnInfo(name = "display_on")       val displayOn: Boolean = false,
    @ColumnInfo(name = "last_seen_utc")    val lastSeenUtc: Long,
    @ColumnInfo(name = "bonded")           val bonded: Boolean,
)
