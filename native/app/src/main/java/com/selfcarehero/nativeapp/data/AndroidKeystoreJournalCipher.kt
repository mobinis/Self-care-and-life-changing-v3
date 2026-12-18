package com.selfcarehero.nativeapp.data

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import com.selfcarehero.nativeapp.domain.AesGcmJournalEnvelope
import com.selfcarehero.nativeapp.domain.JournalTextCipher
import java.security.KeyStore
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Hardware/FBE-backed Android Keystore AES-256-GCM envelope for private journal entries and vault JSON
 * stored inside local Room tables (Playbook Step 3.3).
 *
 * When a record was written before Step 3.3 (no `enc_v1:` prefix), `decrypt()` transparently returns it
 * and the next write transparently upgrades it to AES-256-GCM.
 */
class AndroidKeystoreJournalCipher(
    private val keyAlias: String = DEFAULT_KEY_ALIAS
) : JournalTextCipher {

    @Synchronized
    private fun getOrCreateKey(): SecretKey {
        val ks = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = (ks.getEntry(keyAlias, null) as? KeyStore.SecretKeyEntry)?.secretKey
        if (existing != null) return existing

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            keyAlias,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .setRandomizedEncryptionRequired(true)
            .build()
        generator.init(spec)
        return generator.generateKey()
    }

    private fun hasAndroidKeyStoreProvider(): Boolean = runCatching {
        KeyStore.getInstance(ANDROID_KEYSTORE)
        true
    }.getOrDefault(false)

    override fun encrypt(plainText: String): String {
        if (plainText.isEmpty()) return ""
        val keystoreAvailable = hasAndroidKeyStoreProvider()
        return try {
            val key = getOrCreateKey()
            // AndroidKeyStore requires generating IV inside Cipher when randomizedEncryptionRequired = true
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, key)
            val iv = cipher.iv
            val encrypted = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))
            val combined = ByteArray(1 + iv.size + encrypted.size)
            combined[0] = iv.size.toByte()
            System.arraycopy(iv, 0, combined, 1, iv.size)
            System.arraycopy(encrypted, 0, combined, 1 + iv.size, encrypted.size)
            AesGcmJournalEnvelope.PREFIX_V1 + Base64.getEncoder().encodeToString(combined)
        } catch (t: Throwable) {
            if (!keystoreAvailable) {
                // Host JVM test environments lack AndroidKeyStore; allow unit-test pass-through
                plainText
            } else {
                // Never silently persist unencrypted secrets/journals when hardware Keystore exists on Android
                throw SecurityException("AndroidKeyStore AES-GCM encryption failed: ${t.message ?: "keystore unavailable"}", t)
            }
        }
    }

    override fun decrypt(storedText: String): String {
        if (!storedText.startsWith(AesGcmJournalEnvelope.PREFIX_V1)) {
            return storedText
        }
        val payloadB64 = storedText.removePrefix(AesGcmJournalEnvelope.PREFIX_V1)
        val combined = Base64.getDecoder().decode(payloadB64)
        require(combined.size > 16) { "Truncated encrypted journal payload" }

        // Support both keystore format [ivLen(1), iv(12), ct...] and standard 12-byte IV format
        val ivLen = combined[0].toInt() and 0xFF
        val (iv, ciphertext) = if (ivLen in 12..16 && combined.size > 1 + ivLen + 16) {
            combined.copyOfRange(1, 1 + ivLen) to combined.copyOfRange(1 + ivLen, combined.size)
        } else {
            combined.copyOfRange(0, 12) to combined.copyOfRange(12, combined.size)
        }

        val ks = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val key = (ks.getEntry(keyAlias, null) as? KeyStore.SecretKeyEntry)?.secretKey
            ?: throw IllegalStateException("AndroidKeyStore key '$keyAlias' is missing.")

        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, iv))
        val plain = cipher.doFinal(ciphertext)
        return String(plain, Charsets.UTF_8)
    }

    companion object {
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val DEFAULT_KEY_ALIAS = "selfcare_hero_journal_aes_v1"

        fun default(): AndroidKeystoreJournalCipher = AndroidKeystoreJournalCipher()
    }
}
