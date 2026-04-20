package com.jarvisframe.core.brain.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
enum class WorkflowMode {
    @SerialName("auto") Auto,
    @SerialName("dev") Dev,
    @SerialName("museum") Museum,
    @SerialName("gig") Gig,
    @SerialName("admin") Admin;

    fun next(): WorkflowMode {
        val values = entries
        return values[(ordinal + 1) % values.size]
    }
}

@Serializable
data class ChatRequest(
    val message: String,
    @SerialName("session_id") val sessionId: String? = null,
    @SerialName("project_id") val projectId: String? = null,
    @SerialName("workflow_mode") val workflowMode: String? = null,
)

@Serializable
data class ChatResponse(
    val message: String,
    @SerialName("spoken_text") val spokenText: String? = null,
    @SerialName("session_id") val sessionId: String,
    @SerialName("workflow_mode") val workflowMode: String,
    @SerialName("tool_calls") val toolCalls: List<ToolCall> = emptyList(),
)

@Serializable
data class ToolCall(
    @SerialName("tool_name") val toolName: String,
    val status: String,
    @SerialName("duration_ms") val durationMs: Int? = null,
)

@Serializable
data class ProfileMemory(
    val id: String,
    val category: String,
    val key: String,
    val value: String,
)

@Serializable
data class MemoriesResponse(
    val memories: List<ProfileMemory>,
)

@Serializable
data class SpeakRequest(
    val text: String,
)
