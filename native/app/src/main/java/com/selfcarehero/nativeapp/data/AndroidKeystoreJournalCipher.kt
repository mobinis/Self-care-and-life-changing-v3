package com.selfcarehero.nativeapp.data

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyPermanentlyInvalidatedException
import android.security.keystore.KeyProperties
import com.selfcarehero.nativeapp.domain.AesGcmJournalEnvelope
import com.selfcarehero.nativeapp.domain.JournalTextCipher
import java.security.KeyStore
import java.util.Base64
import javax.crypto.AEADBadTagException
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

    private fun getOrCreateKey(): SecretKey = synchronized(keystoreLock) {
        val ks = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = (ks.getEntry(keyAlias, null) as? KeyStore.SecretKeyEntry)?.secretKey
        if (existing != null) return@synchronized existing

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
        generator.generateKey()
    }

    private fun hasAndroidKeyStoreProvider(): Boolean = runCatching {
        KeyStore.getInstance(ANDROID_KEYSTORE)
        true
    }.getOrDefault(false)

    /**
     * Host-JVM unit tests (Robolectric/JUnit) do not provide AndroidKeyStore. Only that
     * explicitly detected test environment may use plaintext pass-through; production
     * Android builds fail closed on any Keystore/provider error.
     */
    private fun isHostUnitTestEnvironment(): Boolean =
        runCatching { Class.forName("org.robolectric.Robolectric") }.isSuccess

    override fun encrypt(plainText: String): String {
        if (plainText.isEmpty()) return ""
        val keystoreAvailable = hasAndroidKeyStoreProvider()
        return try {
            if (!keystoreAvailable && isHostUnitTestEnvironment()) {
                return plainText
            }
            if (!keystoreAvailable) {
                throw IllegalStateException("AndroidKeyStore provider unavailable; refusing plaintext fallback.")
            }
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
        } catch (inv: KeyPermanentlyInvalidatedException) {
            throw SecurityException("AndroidKeyStore key '$keyAlias' was permanently invalidated by the OS lock screen.", inv)
        } catch (t: Throwable) {
            if (!keystoreAvailable && isHostUnitTestEnvironment()) {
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
        val combined = try {
            Base64.getDecoder().decode(payloadB64)
        } catch (err: IllegalArgumentException) {
            throw IllegalArgumentException("Corrupted encrypted journal payload encoding", err)
        }
        require(combined.size > 16) { "Truncated encrypted journal payload" }

        // Support both keystore format [ivLen(1), iv(12..16), ct...] and legacy raw 12-byte IV format
        val ks = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val key = (ks.getEntry(keyAlias, null) as? KeyStore.SecretKeyEntry)?.secretKey
            ?: throw IllegalStateException("AndroidKeyStore key '$keyAlias' is missing.")

        fun decryptWith(iv: ByteArray, ct: ByteArray): ByteArray {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, iv))
            return cipher.doFinal(ct)
        }

        val ivLen = combined[0].toInt() and 0xFF
        val hasLengthPrefixCandidate = ivLen in 12..16 && combined.size > 1 + ivLen + 16
        val plain = if (hasLengthPrefixCandidate) {
            try {
                decryptWith(
                    iv = combined.copyOfRange(1, 1 + ivLen),
                    ct = combined.copyOfRange(1 + ivLen, combined.size)
                )
            } catch (err: AEADBadTagException) {
                // Rare (~2%) legacy raw 12-byte IV whose first random byte happens to be 12..16
                if (combined.size > 12 + 16) {
                    decryptWith(
                        iv = combined.copyOfRange(0, 12),
                        ct = combined.copyOfRange(12, combined.size)
                    )
                } else {
                    throw err
                }
            }
        } else {
            require(combined.size > 12 + 16) { "Truncated encrypted journal payload" }
            decryptWith(
                iv = combined.copyOfRange(0, 12),
                ct = combined.copyOfRange(12, combined.size)
            )
        }
        return String(plain, Charsets.UTF_8)
    }

    fun verifyRoundTripWithTamperCheck(probeText: String = "cairn_keystore_probe"): Pair<Boolean, String> {
        return try {
            val sealed = encrypt(probeText)
            if (!sealed.startsWith(AesGcmJournalEnvelope.PREFIX_V1)) {
                return false to "keystore_unavailable_passthrough"
            }
            val unsealed = decrypt(sealed)
            if (unsealed != probeText) {
                return false to "roundtrip_mismatch"
            }
            // Flip one byte in the ciphertext/tag tail and ensure GCM rejects tampering
            val raw = Base64.getDecoder().decode(sealed.removePrefix(AesGcmJournalEnvelope.PREFIX_V1))
            if (raw.size < 20) return false to "payload_too_short"
            raw[raw.lastIndex] = (raw[raw.lastIndex].toInt() xor 0xFF).toByte()
            val tampered = AesGcmJournalEnvelope.PREFIX_V1 + Base64.getEncoder().encodeToString(raw)
            val tamperRejected = runCatching { decrypt(tampered) }.isFailure
            if (!tamperRejected) {
                false to "tamper_not_rejected"
            } else {
                true to "aes256_gcm_verified_tamper_rejected"
            }
        } catch (inv: KeyPermanentlyInvalidatedException) {
            false to "key_permanently_invalidated"
        } catch (t: Throwable) {
            false to "error:${t.javaClass.simpleName}"
        }
    }

    companion object {
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val DEFAULT_KEY_ALIAS = "selfcare_hero_journal_aes_v1"
        private val keystoreLock = Any()

        fun default(): AndroidKeystoreJournalCipher = AndroidKeystoreJournalCipher()
    }
}
