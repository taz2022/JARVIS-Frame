package com.jarvisframe.core.brain

import com.jarvisframe.core.brain.model.WorkflowMode
import kotlinx.coroutines.flow.Flow

/**
 * Runtime configuration for the Jarvis Brain connection.
 * Backed by DataStore in the real implementation; feature modules
 * read/write through this interface.
 */
interface JarvisBrainConfig {
    val baseUrl: Flow<String>
    val apiKey: Flow<String>
    val currentSessionId: Flow<String?>
    val currentWorkflowMode: Flow<WorkflowMode>
    val lastSessionActivityMillis: Flow<Long>

    suspend fun setBaseUrl(url: String)
    suspend fun setApiKey(key: String)
    suspend fun setCurrentSessionId(id: String?)
    suspend fun setCurrentWorkflowMode(mode: WorkflowMode)
    suspend fun setLastSessionActivityMillis(millis: Long)
}
