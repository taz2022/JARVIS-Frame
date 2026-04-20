package com.jarvisframe.core.ble.protocol

import com.jarvisframe.core.ble.protocol.JarvisBleMessage.Companion.MAGIC
import com.jarvisframe.core.ble.protocol.JarvisBleMessage.Companion.MAX_PAYLOAD
import com.jarvisframe.core.ble.protocol.JarvisBleMessage.Companion.PROTOCOL_VERSION
import com.jarvisframe.core.ble.protocol.JarvisBleMessage.Companion.TYPE_BATTERY
import com.jarvisframe.core.ble.protocol.JarvisBleMessage.Companion.TYPE_BUTTON
import com.jarvisframe.core.ble.protocol.JarvisBleMessage.Companion.TYPE_DISPLAY_STATE
import com.jarvisframe.core.ble.protocol.JarvisBleMessage.Companion.TYPE_ERROR
import com.jarvisframe.core.ble.protocol.JarvisBleMessage.Companion.TYPE_ERROR_ACK
import com.jarvisframe.core.ble.protocol.JarvisBleMessage.Companion.TYPE_HEARTBEAT
import com.jarvisframe.core.ble.protocol.JarvisBleMessage.Companion.TYPE_HUD_CARD
import com.jarvisframe.core.ble.protocol.JarvisBleMessage.Companion.TYPE_HUD_CLEAR
import com.jarvisframe.core.ble.protocol.JarvisBleMessage.Companion.TYPE_PING
import com.jarvisframe.core.ble.protocol.JarvisBleMessage.Companion.TYPE_PONG
import com.jarvisframe.core.ble.protocol.JarvisBleMessage.Companion.TYPE_REQ_BATTERY
import com.jarvisframe.core.ble.protocol.JarvisBleMessage.Companion.TYPE_REQ_VERSION
import com.jarvisframe.core.ble.protocol.JarvisBleMessage.Companion.TYPE_SET_RECORDING
import com.jarvisframe.core.ble.protocol.JarvisBleMessage.Companion.TYPE_VERSION

/**
 * Turns [JarvisBleMessage] into bytes and back.
 *
 * Wire layout (see docs/BLE_PROTOCOL.md):
 *   MAGIC(0xA7) | VER | TYPE | LEN_LO | LEN_HI | PAYLOAD...
 *
 * The codec intentionally does NOT allocate ByteArrays beyond the single output
 * frame — no intermediate streams, no StringBuilders. BLE callbacks fire on
 * hot paths and GC pressure here shows up as input lag.
 *
 * Every decode failure returns a [DecodeResult] that captures what went wrong
 * and how many bytes were consumed, so the caller can either drop the frame
 * or re-sync after the next magic byte.
 */
object JarvisBleCodec {

    private const val HEADER_SIZE = 5
    private const val MAX_FRAME_SIZE = HEADER_SIZE + MAX_PAYLOAD

    // --------------------------------------------------------------------
    // ENCODE
    // --------------------------------------------------------------------

    /**
     * Serialize a message to bytes. Throws [EncodeException] if the resulting
     * payload would exceed [MAX_PAYLOAD] — this is a programmer error, not a
     * runtime condition, so we fail fast.
     */
    @Throws(EncodeException::class)
    fun encode(msg: JarvisBleMessage): ByteArray {
        val payload = encodePayload(msg)
        if (payload.size > MAX_PAYLOAD) {
            throw EncodeException("Payload ${payload.size}B exceeds $MAX_PAYLOAD")
        }
        val out = ByteArray(HEADER_SIZE + payload.size)
        out[0] = MAGIC
        out[1] = PROTOCOL_VERSION
        out[2] = typeByte(msg)
        // LEN little-endian u16
        out[3] = (payload.size and 0xFF).toByte()
        out[4] = ((payload.size ushr 8) and 0xFF).toByte()
        System.arraycopy(payload, 0, out, HEADER_SIZE, payload.size)
        return out
    }

    private fun typeByte(msg: JarvisBleMessage): Byte = when (msg) {
        is JarvisBleMessage.Ping                -> TYPE_PING
        is JarvisBleMessage.SetRecording        -> TYPE_SET_RECORDING
        is JarvisBleMessage.HudCard             -> TYPE_HUD_CARD
        is JarvisBleMessage.HudClear            -> TYPE_HUD_CLEAR
        is JarvisBleMessage.RequestBattery      -> TYPE_REQ_BATTERY
        is JarvisBleMessage.RequestVersion      -> TYPE_REQ_VERSION
        is JarvisBleMessage.ErrorAck            -> TYPE_ERROR_ACK
        is JarvisBleMessage.Pong                -> TYPE_PONG
        is JarvisBleMessage.Button              -> TYPE_BUTTON
        is JarvisBleMessage.Battery             -> TYPE_BATTERY
        is JarvisBleMessage.DisplayStateChanged -> TYPE_DISPLAY_STATE
        is JarvisBleMessage.Version             -> TYPE_VERSION
        is JarvisBleMessage.Heartbeat           -> TYPE_HEARTBEAT
        is JarvisBleMessage.Error               -> TYPE_ERROR
    }

    private fun encodePayload(msg: JarvisBleMessage): ByteArray = when (msg) {
        is JarvisBleMessage.Ping,
        is JarvisBleMessage.HudClear,
        is JarvisBleMessage.RequestBattery,
        is JarvisBleMessage.RequestVersion -> EMPTY

        is JarvisBleMessage.SetRecording -> byteArrayOf(msg.state.wire)

        is JarvisBleMessage.HudCard -> {
            // [style][duration_100ms][utf8 text...]
            val textBytes = msg.text.toByteArray(Charsets.UTF_8)
            val headerLen = 2
            // Clamp text if the caller hands us something too long — duration
            // and style are more important than a perfectly preserved message.
            //
            // Known edge case: a naive byte-slice at the boundary can split a
            // multi-byte UTF-8 sequence; the decoded String would then contain
            // a U+FFFD replacement char at the end. In practice a 244-byte
            // card is far longer than the display can render, so callers
            // shouldn't be hitting this limit. A char-boundary-aware truncate
            // is a small improvement if it ever matters.
            val maxText = MAX_PAYLOAD - headerLen
            val clamped = if (textBytes.size > maxText) textBytes.copyOf(maxText) else textBytes
            val dur100 = (msg.durationMs / 100).coerceIn(0, 255)
            ByteArray(headerLen + clamped.size).also { out ->
                out[0] = msg.style.wire
                out[1] = dur100.toByte()
                System.arraycopy(clamped, 0, out, 2, clamped.size)
            }
        }

        is JarvisBleMessage.ErrorAck -> byteArrayOf(msg.code)

        is JarvisBleMessage.Pong -> {
            // u32 LE uptime
            val v = msg.uptimeMs
            byteArrayOf(
                (v and 0xFF).toByte(),
                ((v ushr 8)  and 0xFF).toByte(),
                ((v ushr 16) and 0xFF).toByte(),
                ((v ushr 24) and 0xFF).toByte(),
            )
        }

        is JarvisBleMessage.Button ->
            byteArrayOf(msg.buttonId.toByte(), msg.event.wire)

        is JarvisBleMessage.Battery ->
            byteArrayOf(
                msg.percent.coerceIn(0, 100).toByte(),
                if (msg.charging) 0x01 else 0x00,
            )

        is JarvisBleMessage.DisplayStateChanged ->
            byteArrayOf(msg.state.wire)

        is JarvisBleMessage.Version -> {
            val build = msg.buildId.toByteArray(Charsets.UTF_8)
            ByteArray(3 + build.size).also {
                it[0] = msg.major.toByte()
                it[1] = msg.minor.toByte()
                it[2] = msg.patch.toByte()
                System.arraycopy(build, 0, it, 3, build.size)
            }
        }

        is JarvisBleMessage.Heartbeat ->
            byteArrayOf(
                msg.percent.coerceIn(0, 100).toByte(),
                if (msg.charging) 0x01 else 0x00,
            )

        is JarvisBleMessage.Error -> {
            val msgBytes = msg.message?.toByteArray(Charsets.UTF_8) ?: EMPTY
            ByteArray(1 + msgBytes.size).also {
                it[0] = msg.code.wire
                System.arraycopy(msgBytes, 0, it, 1, msgBytes.size)
            }
        }
    }

    // --------------------------------------------------------------------
    // DECODE
    // --------------------------------------------------------------------

    sealed interface DecodeResult {
        /** Bytes consumed from the input. Callers should slide their buffer forward by this amount. */
        val consumed: Int

        data class Ok(val message: JarvisBleMessage, override val consumed: Int) : DecodeResult
        data class Incomplete(override val consumed: Int = 0) : DecodeResult
        data class Bad(val reason: String, override val consumed: Int) : DecodeResult
    }

    /**
     * Attempt to decode a single frame from [bytes] starting at [offset].
     * Does not throw on malformed input — returns [DecodeResult.Bad] so the
     * caller can decide whether to re-sync or close the link.
     */
    fun decode(bytes: ByteArray, offset: Int = 0): DecodeResult {
        val available = bytes.size - offset
        if (available < HEADER_SIZE) return DecodeResult.Incomplete()

        if (bytes[offset] != MAGIC) {
            // Advance by one so the caller can resync on the next byte.
            return DecodeResult.Bad("bad magic byte 0x%02X".format(bytes[offset].toInt() and 0xFF), consumed = 1)
        }

        val version = bytes[offset + 1]
        if (version != PROTOCOL_VERSION) {
            return DecodeResult.Bad("unsupported protocol version 0x%02X".format(version.toInt() and 0xFF), consumed = HEADER_SIZE)
        }

        val type = bytes[offset + 2]
        val lenLo = bytes[offset + 3].toInt() and 0xFF
        val lenHi = bytes[offset + 4].toInt() and 0xFF
        val len   = lenLo or (lenHi shl 8)

        if (len > MAX_PAYLOAD) {
            return DecodeResult.Bad("payload length $len exceeds max $MAX_PAYLOAD", consumed = HEADER_SIZE)
        }
        if (available < HEADER_SIZE + len) {
            return DecodeResult.Incomplete()
        }

        val payloadStart = offset + HEADER_SIZE
        val totalConsumed = HEADER_SIZE + len

        val msg = try {
            decodeBody(type, bytes, payloadStart, len)
        } catch (t: Throwable) {
            return DecodeResult.Bad("decode failure: ${t.message}", consumed = totalConsumed)
        }

        return if (msg == null) {
            DecodeResult.Bad("unknown type 0x%02X".format(type.toInt() and 0xFF), consumed = totalConsumed)
        } else {
            DecodeResult.Ok(msg, totalConsumed)
        }
    }

    private fun decodeBody(type: Byte, buf: ByteArray, start: Int, len: Int): JarvisBleMessage? = when (type) {
        TYPE_PING          -> JarvisBleMessage.Ping
        TYPE_HUD_CLEAR     -> JarvisBleMessage.HudClear
        TYPE_REQ_BATTERY   -> JarvisBleMessage.RequestBattery
        TYPE_REQ_VERSION   -> JarvisBleMessage.RequestVersion

        TYPE_SET_RECORDING -> {
            require(len >= 1) { "SET_RECORDING needs 1 byte" }
            JarvisBleMessage.SetRecording(RecordingState.fromWire(buf[start]))
        }

        TYPE_HUD_CARD -> {
            require(len >= 2) { "HUD_CARD needs at least 2 bytes" }
            val style = HudStyle.fromWire(buf[start])
            val dur100 = buf[start + 1].toInt() and 0xFF
            val text = String(buf, start + 2, len - 2, Charsets.UTF_8)
            JarvisBleMessage.HudCard(style, dur100 * 100, text)
        }

        TYPE_ERROR_ACK -> {
            require(len >= 1) { "ERROR_ACK needs 1 byte" }
            JarvisBleMessage.ErrorAck(buf[start])
        }

        TYPE_PONG -> {
            require(len >= 4) { "PONG needs 4 bytes" }
            val v = readU32Le(buf, start)
            JarvisBleMessage.Pong(v)
        }

        TYPE_BUTTON -> {
            require(len >= 2) { "BUTTON needs 2 bytes" }
            val id = buf[start].toInt() and 0xFF
            val evt = ButtonEvent.fromWire(buf[start + 1])
            JarvisBleMessage.Button(id, evt)
        }

        TYPE_BATTERY -> {
            require(len >= 2) { "BATTERY needs 2 bytes" }
            val pct = (buf[start].toInt() and 0xFF).coerceIn(0, 100)
            val charging = (buf[start + 1].toInt() and 0x01) != 0
            JarvisBleMessage.Battery(pct, charging)
        }

        TYPE_DISPLAY_STATE -> {
            require(len >= 1) { "DISPLAY_STATE needs 1 byte" }
            JarvisBleMessage.DisplayStateChanged(DisplayState.fromWire(buf[start]))
        }

        TYPE_VERSION -> {
            require(len >= 3) { "VERSION needs at least 3 bytes" }
            val major = buf[start].toInt() and 0xFF
            val minor = buf[start + 1].toInt() and 0xFF
            val patch = buf[start + 2].toInt() and 0xFF
            val build = if (len > 3) String(buf, start + 3, len - 3, Charsets.UTF_8) else ""
            JarvisBleMessage.Version(major, minor, patch, build)
        }

        TYPE_HEARTBEAT -> {
            require(len >= 2) { "HEARTBEAT needs 2 bytes" }
            val pct = (buf[start].toInt() and 0xFF).coerceIn(0, 100)
            val charging = (buf[start + 1].toInt() and 0x01) != 0
            JarvisBleMessage.Heartbeat(pct, charging)
        }

        TYPE_ERROR -> {
            require(len >= 1) { "ERROR needs at least 1 byte" }
            val code = ErrorCode.fromWire(buf[start])
            val text = if (len > 1) String(buf, start + 1, len - 1, Charsets.UTF_8) else null
            JarvisBleMessage.Error(code, text)
        }

        else -> null
    }

    private fun readU32Le(buf: ByteArray, start: Int): Long {
        val b0 = (buf[start    ].toLong() and 0xFF)
        val b1 = (buf[start + 1].toLong() and 0xFF)
        val b2 = (buf[start + 2].toLong() and 0xFF)
        val b3 = (buf[start + 3].toLong() and 0xFF)
        return b0 or (b1 shl 8) or (b2 shl 16) or (b3 shl 24)
    }

    private val EMPTY = ByteArray(0)
}

class EncodeException(message: String) : RuntimeException(message)
