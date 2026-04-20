package com.jarvisframe.core.brain

import com.jarvisframe.core.brain.model.ChatResponse
import com.jarvisframe.core.brain.model.ProfileMemory
import com.jarvisframe.core.brain.model.WorkflowMode

interface JarvisBrain {

    suspend fun chat(
        message: String,
        sessionId: String?,
        projectId: String? = null,
        mode: WorkflowMode = WorkflowMode.Auto,
    ): ChatResponse

    suspend fun speak(text: String): ByteArray

    suspend fun listProfileMemories(): List<ProfileMemory>

    suspend fun deleteProfileMemory(id: String)
}
