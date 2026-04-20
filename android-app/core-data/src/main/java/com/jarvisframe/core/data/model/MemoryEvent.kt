package com.jarvisframe.core.data.model

/**
 * Domain model for a memory event. Distinct from the Room entity on purpose —
 * the UI should never see encrypted-path strings or hard FK integers. Mappers
 * in the repository turn entities into this shape.
 */
data class MemoryEvent(
    val id: String,
    val timestampUtc: Long,
    val transcript: String? = null,
    val summary: String? = null,
    val hasAudio: Boolean = false,
    val hasSnapshot: Boolean = false,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val locationLabel: String? = null,
    val source: SourceDevice = SourceDevice.Manual,
    val sessionId: String? = null,
    val importance: Int = 1,
    val labels: List<String> = emptyList(),
) {
    val hasLocation: Boolean get() = latitude != null && longitude != null
}

enum class SourceDevice(val wire: String) {
    Phone("phone"),
    Glasses("glasses"),
    Manual("manual");

    companion object {
        fun fromWire(s: String): SourceDevice =
            entries.firstOrNull { it.wire == s } ?: Manual
    }
}
