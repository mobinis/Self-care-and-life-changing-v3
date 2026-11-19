package com.selfcarehero.nativeapp.domain

import java.nio.charset.StandardCharsets
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Field/record-level AEAD envelope contract for local-at-rest protection of private journal
 * and sanctuary vault data (Playbook Step 3.3).
 */
interface JournalTextCipher {
    fun encrypt(plainText: String): String
    fun decrypt(storedText: String): String
}

/**
 * Pure JVM AES-GCM envelope (`enc_v1:<base64(iv[12] || ciphertext+tag[16])>`).
 * Used directly in unit tests and as the shared envelope format behind AndroidKeystoreJournalCipher.
 */
class AesGcmJournalEnvelope(
    private val keyProvider: () -> SecretKey
) : JournalTextCipher {

    override fun encrypt(plainText: String): String {
        if (plainText.isEmpty()) return ""
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        val iv = ByteArray(IV_BYTES).also { SecureRandom().nextBytes(it) }
        cipher.init(Cipher.ENCRYPT_MODE, keyProvider(), GCMParameterSpec(TAG_BITS, iv))
        val encrypted = cipher.doFinal(plainText.toByteArray(StandardCharsets.UTF_8))
        val combined = ByteArray(iv.size + encrypted.size)
        System.arraycopy(iv, 0, combined, 0, iv.size)
        System.arraycopy(encrypted, 0, combined, iv.size, encrypted.size)
        return PREFIX_V1 + Base64.getEncoder().encodeToString(combined)
    }

    override fun decrypt(storedText: String): String {
        if (!storedText.startsWith(PREFIX_V1)) {
            return storedText
        }
        val payloadB64 = storedText.removePrefix(PREFIX_V1)
        val combined = try {
            Base64.getDecoder().decode(payloadB64)
        } catch (err: Exception) {
            throw IllegalArgumentException("Corrupted encrypted local record framing.", err)
        }
        if (combined.size <= IV_BYTES + 16) {
            throw IllegalArgumentException("Truncated encrypted local record.")
        }
        val iv = combined.copyOfRange(0, IV_BYTES)
        val ciphertext = combined.copyOfRange(IV_BYTES, combined.size)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, keyProvider(), GCMParameterSpec(TAG_BITS, iv))
        val plaintextBytes = try {
            cipher.doFinal(ciphertext)
        } catch (err: Exception) {
            throw IllegalArgumentException("Failed to authenticate encrypted local record.", err)
        }
        return String(plaintextBytes, StandardCharsets.UTF_8)
    }

    companion object {
        const val PREFIX_V1 = "enc_v1:"
        private const val IV_BYTES = 12
        private const val TAG_BITS = 128

        fun isEncrypted(text: String): Boolean = text.startsWith(PREFIX_V1)
    }
}
