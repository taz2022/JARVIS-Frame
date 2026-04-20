package com.jarvisframe.core.brain

import kotlinx.coroutines.flow.first
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Returns the current session ID if less than 12 hours since last activity,
 * otherwise generates a new one and persists it.
 */
@Singleton
class SessionPolicy @Inject constructor(
    private val config: JarvisBrainConfig,
) {
    companion object {
        private const val SESSION_TTL_MS = 12 * 60 * 60 * 1000L // 12 hours
    }

    suspend fun getOrCreateSessionId(): String {
        val lastActivity = config.lastSessionActivityMillis.first()
        val existing = config.currentSessionId.first()
        val now = System.currentTimeMillis()

        return if (existing != null && (now - lastActivity) < SESSION_TTL_MS) {
            existing
        } else {
            val newId = UUID.randomUUID().toString()
            config.setCurrentSessionId(newId)
            config.setLastSessionActivityMillis(now)
            newId
        }
    }

    suspend fun touchActivity() {
        config.setLastSessionActivityMillis(System.currentTimeMillis())
    }

    suspend fun forceNewSession(): String {
        val newId = UUID.randomUUID().toString()
        config.setCurrentSessionId(newId)
        config.setLastSessionActivityMillis(System.currentTimeMillis())
        return newId
    }
}
