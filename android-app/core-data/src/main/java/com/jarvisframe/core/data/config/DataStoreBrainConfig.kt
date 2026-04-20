package com.jarvisframe.core.data.config

import android.content.Context
import android.util.Base64
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.jarvisframe.core.brain.JarvisBrainConfig
import com.jarvisframe.core.brain.model.WorkflowMode
import com.jarvisframe.core.security.KeystoreManager
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.inject.Inject
import javax.inject.Singleton

private val Context.brainDataStore: DataStore<Preferences> by preferencesDataStore(name = "brain_config")

@Singleton
class DataStoreBrainConfig @Inject constructor(
    @ApplicationContext private val context: Context,
    private val keystoreManager: KeystoreManager,
) : JarvisBrainConfig {

    private companion object {
        val KEY_BASE_URL = stringPreferencesKey("base_url")
        val KEY_API_KEY_ENCRYPTED = stringPreferencesKey("api_key_enc")
        val KEY_SESSION_ID = stringPreferencesKey("session_id")
        val KEY_WORKFLOW_MODE = stringPreferencesKey("workflow_mode")
        val KEY_LAST_ACTIVITY = longPreferencesKey("last_session_activity")

        const val DEFAULT_BASE_URL = "https://jarvis-production-b2c3.up.railway.app"
        const val GCM_TAG_LENGTH = 128
        const val GCM_IV_LENGTH = 12
    }

    private val store get() = context.brainDataStore

    override val baseUrl: Flow<String> =
        store.data.map { it[KEY_BASE_URL] ?: DEFAULT_BASE_URL }

    override val apiKey: Flow<String> =
        store.data.map { prefs ->
            val encrypted = prefs[KEY_API_KEY_ENCRYPTED] ?: return@map ""
            decrypt(encrypted)
        }

    override val currentSessionId: Flow<String?> =
        store.data.map { it[KEY_SESSION_ID] }

    override val currentWorkflowMode: Flow<WorkflowMode> =
        store.data.map { prefs ->
            val raw = prefs[KEY_WORKFLOW_MODE] ?: return@map WorkflowMode.Auto
            WorkflowMode.entries.firstOrNull { it.name.equals(raw, ignoreCase = true) }
                ?: WorkflowMode.Auto
        }

    override val lastSessionActivityMillis: Flow<Long> =
        store.data.map { it[KEY_LAST_ACTIVITY] ?: 0L }

    override suspend fun setBaseUrl(url: String) {
        store.edit { it[KEY_BASE_URL] = url }
    }

    override suspend fun setApiKey(key: String) {
        store.edit { it[KEY_API_KEY_ENCRYPTED] = encrypt(key) }
    }

    override suspend fun setCurrentSessionId(id: String?) {
        store.edit {
            if (id != null) it[KEY_SESSION_ID] = id
            else it.remove(KEY_SESSION_ID)
        }
    }

    override suspend fun setCurrentWorkflowMode(mode: WorkflowMode) {
        store.edit { it[KEY_WORKFLOW_MODE] = mode.name.lowercase() }
    }

    override suspend fun setLastSessionActivityMillis(millis: Long) {
        store.edit { it[KEY_LAST_ACTIVITY] = millis }
    }

    private fun encrypt(plaintext: String): String {
        val key = keystoreManager.attachmentKey()
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        val iv = ByteArray(GCM_IV_LENGTH).also { SecureRandom().nextBytes(it) }
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(GCM_TAG_LENGTH, iv))
        val ciphertext = cipher.doFinal(plaintext.toByteArray(Charsets.UTF_8))
        // Store as iv:ciphertext, both base64
        return Base64.encodeToString(iv, Base64.NO_WRAP) +
            ":" + Base64.encodeToString(ciphertext, Base64.NO_WRAP)
    }

    private fun decrypt(stored: String): String {
        val parts = stored.split(":", limit = 2)
        if (parts.size != 2) return ""
        val iv = Base64.decode(parts[0], Base64.NO_WRAP)
        val ciphertext = Base64.decode(parts[1], Base64.NO_WRAP)
        val key = keystoreManager.attachmentKey()
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_LENGTH, iv))
        return String(cipher.doFinal(ciphertext), Charsets.UTF_8)
    }
}
