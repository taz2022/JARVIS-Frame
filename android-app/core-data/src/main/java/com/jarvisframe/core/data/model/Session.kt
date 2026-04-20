package com.jarvisframe.core.data.model

data class Session(
    val id: String,
    val name: String,
    val startedAtUtc: Long,
    val endedAtUtc: Long? = null,
    val colorArgb: Int,
    val notes: String? = null,
) {
    val isActive: Boolean get() = endedAtUtc == null
}
