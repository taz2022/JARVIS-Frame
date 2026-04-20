package com.jarvisframe.core.ble.protocol

import java.util.UUID

/**
 * GATT UUIDs for the Jarvis Frame peripheral.
 *
 * These are placeholder UUIDs in the 6A7F... range. Swap with ones allocated to
 * your hardware before shipping — a UUID collision with another vendor's service
 * on the same phone is rare but obnoxious to debug.
 *
 * Firmware side must define the exact same values. Keep this file and the
 * corresponding firmware header in sync.
 */
object JarvisBleUuids {
    /** Primary service the phone scans for. */
    val SERVICE: UUID = UUID.fromString("6A7F0001-4A4B-4D52-8E3F-1D5B9A3C0001")

    /** Phone → Glasses (Write / Write Without Response). */
    val CHAR_RX: UUID = UUID.fromString("6A7F0002-4A4B-4D52-8E3F-1D5B9A3C0002")

    /** Glasses → Phone (Notify). */
    val CHAR_TX: UUID = UUID.fromString("6A7F0003-4A4B-4D52-8E3F-1D5B9A3C0003")

    /** Standard CCCD descriptor — needed to enable notifications on CHAR_TX. */
    val CCCD: UUID = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb")
}
