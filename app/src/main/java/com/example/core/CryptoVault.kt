package com.example.core

import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

data class EncryptedPayload(
    val cipherText: String,
    val iv: String,
    val cipherTag: String,
)

data class PasswordHashRecord(
    val hash: String,
    val salt: String,
)

object CryptoVault {
    private const val PBKDF2_ALGO = "PBKDF2WithHmacSHA256"
    private const val ITERATIONS = 10_000
    private const val KEY_LENGTH_BITS = 256
    private const val GCM_TAG_BITS = 128
    private const val IV_BYTES = 12
    private val random = SecureRandom()

    fun generateSaltBase64(bytes: Int = 16): String {
        val buf = ByteArray(bytes)
        random.nextBytes(buf)
        return Base64.encodeToString(buf, Base64.NO_WRAP)
    }

    fun generateInviteCode(prefix: String = "BOSTON"): String {
        val cleanPrefix = prefix.trim().uppercase().replace(Regex("[^A-Z0-9]"), "").ifBlank { "BOSTON" }
        val num = 1000 + random.nextInt(9000)
        return "${cleanPrefix}_$num"
    }

    fun generateRoomSeed(): String = generateSaltBase64(24)

    fun hashPassword(password: String, saltBase64: String = generateSaltBase64()): PasswordHashRecord {
        val salt = Base64.decode(saltBase64, Base64.NO_WRAP)
        val spec = PBEKeySpec(password.toCharArray(), salt, ITERATIONS, KEY_LENGTH_BITS)
        val factory = SecretKeyFactory.getInstance(PBKDF2_ALGO)
        val hashBytes = factory.generateSecret(spec).encoded
        return PasswordHashRecord(
            hash = Base64.encodeToString(hashBytes, Base64.NO_WRAP),
            salt = saltBase64,
        )
    }

    fun verifyPassword(password: String, expectedHashBase64: String, saltBase64: String): Boolean {
        if (expectedHashBase64.isBlank() || saltBase64.isBlank()) return false
        return try {
            val computed = hashPassword(password, saltBase64).hash
            constantTimeEquals(computed, expectedHashBase64)
        } catch (_: Exception) {
            false
        }
    }

    private fun constantTimeEquals(a: String, b: String): Boolean {
        val ab = a.toByteArray(Charsets.UTF_8)
        val bb = b.toByteArray(Charsets.UTF_8)
        return MessageDigest.isEqual(ab, bb)
    }

    fun deriveAesKey(passphrase: String, saltSeed: String): SecretKeySpec {
        val digest = MessageDigest.getInstance("SHA-256")
        val combined = "$passphrase::$saltSeed".toByteArray(Charsets.UTF_8)
        val keyBytes = digest.digest(combined)
        return SecretKeySpec(keyBytes, "AES")
    }

    fun encryptText(plainText: String, roomSecret: String, roomId: String): EncryptedPayload {
        val bytes = plainText.toByteArray(Charsets.UTF_8)
        return encryptBytes(bytes, roomSecret, roomId)
    }

    fun encryptBytes(plainBytes: ByteArray, roomSecret: String, roomId: String): EncryptedPayload {
        val key = deriveAesKey(roomSecret, roomId)
        val iv = ByteArray(IV_BYTES)
        random.nextBytes(iv)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
        val encrypted = cipher.doFinal(plainBytes)
        val cipherB64 = Base64.encodeToString(encrypted, Base64.NO_WRAP)
        val ivB64 = Base64.encodeToString(iv, Base64.NO_WRAP)
        val tagPreview = "AES256-${ivB64.take(6).uppercase()}"
        return EncryptedPayload(cipherText = cipherB64, iv = ivB64, cipherTag = tagPreview)
    }

    fun decryptText(cipherB64: String, ivB64: String, roomSecret: String, roomId: String): String? {
        val bytes = decryptBytes(cipherB64, ivB64, roomSecret, roomId) ?: return null
        return String(bytes, Charsets.UTF_8)
    }

    fun decryptBytes(cipherB64: String, ivB64: String, roomSecret: String, roomId: String): ByteArray? {
        return try {
            val key = deriveAesKey(roomSecret, roomId)
            val iv = Base64.decode(ivB64, Base64.NO_WRAP)
            val cipherBytes = Base64.decode(cipherB64, Base64.NO_WRAP)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
            cipher.doFinal(cipherBytes)
        } catch (_: Exception) {
            null
        }
    }

    fun fingerprintHex(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return digest.take(6).joinToString(":") { "%02X".format(it) }
    }
}
