package com.jarvisframe.core.ble.protocol

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Round-trip tests — encode every message, decode it back, confirm equality.
 * These catch the kind of byte-order / size-field bugs that otherwise only
 * surface once you're on real hardware and the firmware is silently dropping
 * malformed frames.
 */
class JarvisBleCodecTest {

    @Test fun ping_roundTrip() = roundTrip(JarvisBleMessage.Ping)

    @Test fun pong_roundTrip_preservesUptime() {
        val msg = JarvisBleMessage.Pong(uptimeMs = 0x11223344L)
        val bytes = JarvisBleCodec.encode(msg)
        val decoded = (JarvisBleCodec.decode(bytes) as JarvisBleCodec.DecodeResult.Ok).message
        assertEquals(msg, decoded)
    }

    @Test fun hudCard_roundTrip_preservesStyleDurationAndText() {
        val msg = JarvisBleMessage.HudCard(HudStyle.Jarvis, 2500, "Captured · workshop")
        val decoded = (JarvisBleCodec.decode(JarvisBleCodec.encode(msg))
            as JarvisBleCodec.DecodeResult.Ok).message as JarvisBleMessage.HudCard
        assertEquals(HudStyle.Jarvis, decoded.style)
        assertEquals("Captured · workshop", decoded.text)
        // Duration is quantized to 100ms on the wire; 2500 → 25 → 2500 round-trips clean.
        assertEquals(2500, decoded.durationMs)
    }

    @Test fun battery_clampsToRange() {
        val msg = JarvisBleMessage.Battery(percent = 200, charging = true)
        val decoded = (JarvisBleCodec.decode(JarvisBleCodec.encode(msg))
            as JarvisBleCodec.DecodeResult.Ok).message as JarvisBleMessage.Battery
        assertEquals(100, decoded.percent)
        assertTrue(decoded.charging)
    }

    @Test fun button_roundTrip() {
        val msg = JarvisBleMessage.Button(buttonId = 0, event = ButtonEvent.Long)
        val decoded = (JarvisBleCodec.decode(JarvisBleCodec.encode(msg))
            as JarvisBleCodec.DecodeResult.Ok).message
        assertEquals(msg, decoded)
    }

    @Test fun version_roundTrip_withBuildId() {
        val msg = JarvisBleMessage.Version(0, 1, 3, "rc.7-mule")
        val decoded = (JarvisBleCodec.decode(JarvisBleCodec.encode(msg))
            as JarvisBleCodec.DecodeResult.Ok).message
        assertEquals(msg, decoded)
    }

    @Test fun error_roundTrip() {
        val msg = JarvisBleMessage.Error(ErrorCode.DisplayUnavailable, "waveguide disconnected")
        val decoded = (JarvisBleCodec.decode(JarvisBleCodec.encode(msg))
            as JarvisBleCodec.DecodeResult.Ok).message
        assertEquals(msg, decoded)
    }

    @Test fun frameHeader_magicAndVersionArePresent() {
        val bytes = JarvisBleCodec.encode(JarvisBleMessage.Ping)
        assertEquals(JarvisBleMessage.MAGIC, bytes[0])
        assertEquals(JarvisBleMessage.PROTOCOL_VERSION, bytes[1])
    }

    @Test fun decode_onBadMagic_returnsBadAndAdvancesOneByte() {
        val junk = byteArrayOf(0x00, 0x00, 0x00, 0x00, 0x00)
        val result = JarvisBleCodec.decode(junk)
        assertTrue(result is JarvisBleCodec.DecodeResult.Bad)
        assertEquals(1, (result as JarvisBleCodec.DecodeResult.Bad).consumed)
    }

    @Test fun decode_onTruncated_returnsIncomplete() {
        val full = JarvisBleCodec.encode(JarvisBleMessage.HudCard(HudStyle.Info, 1000, "hello world"))
        val truncated = full.copyOf(full.size - 3)
        val result = JarvisBleCodec.decode(truncated)
        assertTrue(result is JarvisBleCodec.DecodeResult.Incomplete)
    }

    @Test fun decode_onUnknownType_returnsBad() {
        // Forge a well-framed message with an unknown type byte.
        val bytes = byteArrayOf(
            JarvisBleMessage.MAGIC,
            JarvisBleMessage.PROTOCOL_VERSION,
            0x77.toByte(),   // unknown
            0x00, 0x00,       // zero-length payload
        )
        val result = JarvisBleCodec.decode(bytes)
        assertTrue(result is JarvisBleCodec.DecodeResult.Bad)
    }

    @Test fun encode_rejectsOversizedPayload() {
        // HudCard internally clamps text to fit, so the encode-rejects test needs a
        // non-clamping message type. Use Version with a giant buildId — it doesn't clamp.
        val oversized = "x".repeat(JarvisBleMessage.MAX_PAYLOAD + 50)
        val msg = JarvisBleMessage.Version(0, 1, 0, oversized)
        try {
            JarvisBleCodec.encode(msg)
            throw AssertionError("expected EncodeException")
        } catch (e: EncodeException) {
            assertNotNull(e.message)
        }
    }

    private fun roundTrip(msg: JarvisBleMessage) {
        val bytes = JarvisBleCodec.encode(msg)
        val result = JarvisBleCodec.decode(bytes)
        assertTrue(result is JarvisBleCodec.DecodeResult.Ok)
        assertEquals(msg, (result as JarvisBleCodec.DecodeResult.Ok).message)
        // Idempotent re-encode check: encoded bytes should be stable.
        assertArrayEquals(bytes, JarvisBleCodec.encode(result.message))
    }
}
