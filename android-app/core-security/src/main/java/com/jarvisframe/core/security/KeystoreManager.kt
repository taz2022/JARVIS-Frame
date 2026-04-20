package com.jarvisframe.core.security

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.security.KeyStore
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey

/**
 * Minimal wrapper around the Android Keystore for symmetric keys used to encrypt
 * attachment files (audio, images) at rest. The Room DB itself is not encrypted
 * in Phase 1 — that's a Phase 4 concern (SQLCipher).
 *
 * The key never leaves the Keystore; we ask the Keystore to encrypt/decrypt
 * through a Cipher bound to the key alias. This file provides only key creation
 * and lookup — the actual encrypt/decrypt helpers live with the file writer in
 * :core-data (Phase 2, when real attachments start getting written).
 *
 * Phase 1 status: real code, but unused — no attachments are being written yet.
 * Kept here so the DI graph is complete and Phase 2 doesn't need to add a module.
 */
class KeystoreManager {

    companion object {
        private const val KEYSTORE = "AndroidKeyStore"
        private const val ALIAS_ATTACHMENT = "jarvis.attachment.v1"
    }

    /** Creates the attachment key if missing, returns it otherwise. */
    fun attachmentKey(): SecretKey {
        val ks = KeyStore.getInstance(KEYSTORE).apply { load(null) }
        val existing = ks.getKey(ALIAS_ATTACHMENT, null) as? SecretKey
        if (existing != null) return existing

        val gen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE)
        gen.init(
            KeyGenParameterSpec.Builder(
                ALIAS_ATTACHMENT,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                // User-presence / biometric auth: deliberately off for MVP.
                // Turn on in settings once the UX supports unlock-on-access.
                .setUserAuthenticationRequired(false)
                .build(),
        )
        return gen.generateKey()
    }
}
