package com.jarvisframe.core.ble.protocol

/**
 * Every frame on the wire maps to exactly one [JarvisBleMessage] subtype.
 *
 * Constants below mirror the BLE_PROTOCOL.md spec byte-for-byte. If you change a
 * type byte here, change it in the firmware header too — there is no runtime
 * negotiation beyond [PROTOCOL_VERSION].
 */
sealed interface JarvisBleMessage {

    companion object {
        const val MAGIC: Byte = 0xA7.toByte()
        const val PROTOCOL_VERSION: Byte = 0x01

        /** Max payload size that fits inside the default ATT MTU without fragmentation.
         *  Peripherals MAY negotiate a larger MTU later; until then, stay at 244. */
        const val MAX_PAYLOAD = 244

        // --- Phone → Glasses (Outbound) type bytes ---
        const val TYPE_PING           : Byte = 0x10
        const val TYPE_SET_RECORDING  : Byte = 0x11
        const val TYPE_HUD_CARD       : Byte = 0x12
        const val TYPE_HUD_CLEAR      : Byte = 0x13
        const val TYPE_REQ_BATTERY    : Byte = 0x14
        const val TYPE_REQ_VERSION    : Byte = 0x15
        const val TYPE_ERROR_ACK      : Byte = 0x1F

        // --- Glasses → Phone (Inbound) type bytes ---
        const val TYPE_PONG           : Byte = 0x80.toByte()
        const val TYPE_BUTTON         : Byte = 0x81.toByte()
        const val TYPE_BATTERY        : Byte = 0x82.toByte()
        const val TYPE_DISPLAY_STATE  : Byte = 0x83.toByte()
        const val TYPE_VERSION        : Byte = 0x84.toByte()
        const val TYPE_HEARTBEAT      : Byte = 0x85.toByte()
        const val TYPE_ERROR          : Byte = 0xFF.toByte()
    }

    // ---------- Phone → Glasses ----------

    /** Liveness probe. Peripheral MUST respond with [Pong]. */
    data object Ping : JarvisBleMessage

    /** Tell the glasses to show/hide the recording indicator. */
    data class SetRecording(val state: RecordingState) : JarvisBleMessage

    /** Push a short HUD card. Text is clamped to fit the MTU after framing. */
    data class HudCard(
        val style: HudStyle,
        val durationMs: Int,
        val text: String,
    ) : JarvisBleMessage

    /** Immediately clear any HUD card currently shown. */
    data object HudClear : JarvisBleMessage

    /** Ask for current battery state. Peripheral also reports unsolicited via [Heartbeat]. */
    data object RequestBattery : JarvisBleMessage

    /** Ask for firmware version / build id. */
    data object RequestVersion : JarvisBleMessage

    /** Ack an error with a specific code. Used by spec but rarely sent in practice. */
    data class ErrorAck(val code: Byte) : JarvisBleMessage

    // ---------- Glasses → Phone ----------

    /** Response to [Ping]. uptimeMs is the peripheral's monotonic uptime at the time of reply. */
    data class Pong(val uptimeMs: Long) : JarvisBleMessage

    /** Button event from the glasses (push-to-talk, etc.). */
    data class Button(val buttonId: Int, val event: ButtonEvent) : JarvisBleMessage

    /** Solicited battery reading in response to [RequestBattery]. */
    data class Battery(val percent: Int, val charging: Boolean) : JarvisBleMessage

    /** HUD display state change notification. */
    data class DisplayStateChanged(val state: DisplayState) : JarvisBleMessage

    /** Firmware version: 3-byte semver + optional build id. */
    data class Version(
        val major: Int,
        val minor: Int,
        val patch: Int,
        val buildId: String,
    ) : JarvisBleMessage

    /** Unsolicited ~10 s heartbeat with latest battery snapshot. */
    data class Heartbeat(val percent: Int, val charging: Boolean) : JarvisBleMessage

    /** Error from the peripheral. Always surfaces to the UI in some form — never swallow silently. */
    data class Error(val code: ErrorCode, val message: String?) : JarvisBleMessage
}

/** Styles the glasses can render for a HUD card. Firmware decides icon/color. */
enum class HudStyle(val wire: Byte) {
    Info     (0x00),
    Success  (0x01),
    Warning  (0x02),
    Error    (0x03),
    Recording(0x04),
    Jarvis   (0x05);

    companion object {
        fun fromWire(b: Byte): HudStyle =
            entries.firstOrNull { it.wire == b } ?: Info
    }
}

enum class RecordingState(val wire: Byte) {
    Off        (0x00),
    On         (0x01),
    Processing (0x02);

    companion object {
        fun fromWire(b: Byte): RecordingState =
            entries.firstOrNull { it.wire == b } ?: Off
    }
}

enum class ButtonEvent(val wire: Byte) {
    Down   (0x00),
    Up     (0x01),
    Long   (0x02),
    Double (0x03);

    companion object {
        fun fromWire(b: Byte): ButtonEvent =
            entries.firstOrNull { it.wire == b } ?: Up
    }
}

enum class DisplayState(val wire: Byte) {
    Off   (0x00),
    On    (0x01),
    Fault (0x02);

    companion object {
        fun fromWire(b: Byte): DisplayState =
            entries.firstOrNull { it.wire == b } ?: Off
    }
}

enum class ErrorCode(val wire: Byte) {
    UnsupportedVersion(0x01),
    MalformedFrame    (0x02),
    UnknownType       (0x03),
    PayloadTooLong    (0x04),
    DisplayUnavailable(0x05),
    InternalFirmware  (0x06);

    companion object {
        fun fromWire(b: Byte): ErrorCode =
            entries.firstOrNull { it.wire == b } ?: InternalFirmware
    }
}
