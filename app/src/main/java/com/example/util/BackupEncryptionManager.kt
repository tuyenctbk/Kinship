package com.example.util

import android.util.Base64
import org.json.JSONObject
import java.security.SecureRandom
import javax.crypto.AEADBadTagException
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Local-only AES-256-GCM encryption for Kinship JSON household backups.
 * Uses PBKDF2WithHmacSHA256 to derive a 256-bit key from a user-supplied Household PIN/Passphrase
 * so backup files can be safely stored in Drive, email, or messaging apps with zero cloud trust.
 */
object BackupEncryptionManager {
    private const val PBKDF2_ITERATIONS = 100_000
    private const val KEY_LENGTH_BITS = 256
    private const val SALT_BYTES = 16
    private const val IV_BYTES = 12
    private const val GCM_TAG_BITS = 128

    fun isEncryptedBackup(rawText: String): Boolean {
        return runCatching {
            val obj = JSONObject(rawText)
            obj.optString("app") == "Kinship" && obj.optBoolean("encrypted", false)
        }.getOrDefault(false)
    }

    fun encryptJson(plainJson: String, pin: String): String {
        require(pin.length >= 4) { "Household PIN must be at least 4 characters." }

        val random = SecureRandom()
        val salt = ByteArray(SALT_BYTES).also { random.nextBytes(it) }
        val iv = ByteArray(IV_BYTES).also { random.nextBytes(it) }

        val secretKey = deriveKey(pin, salt)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, secretKey, GCMParameterSpec(GCM_TAG_BITS, iv))
        val cipherBytes = cipher.doFinal(plainJson.toByteArray(Charsets.UTF_8))

        val envelope = JSONObject().apply {
            put("app", "Kinship")
            put("encrypted", true)
            put("cipher", "AES-256-GCM")
            put("kdf", "PBKDF2WithHmacSHA256")
            put("iterations", PBKDF2_ITERATIONS)
            put("salt", Base64.encodeToString(salt, Base64.NO_WRAP))
            put("iv", Base64.encodeToString(iv, Base64.NO_WRAP))
            put("payload", Base64.encodeToString(cipherBytes, Base64.NO_WRAP))
        }
        return envelope.toString(2)
    }

    fun decryptJson(encryptedEnvelopeJson: String, pin: String): String {
        require(pin.isNotBlank()) { "Please enter your Household PIN." }

        val envelope = JSONObject(encryptedEnvelopeJson)
        require(envelope.optString("app") == "Kinship" && envelope.optBoolean("encrypted", false)) {
            "File is not a valid encrypted Kinship backup."
        }

        val iterations = envelope.optInt("iterations", PBKDF2_ITERATIONS)
        require(iterations in 10_000..1_000_000) {
            "Backup file contains an invalid key derivation iteration count."
        }
        val salt = Base64.decode(envelope.getString("salt"), Base64.NO_WRAP)
        val iv = Base64.decode(envelope.getString("iv"), Base64.NO_WRAP)
        val cipherBytes = Base64.decode(envelope.getString("payload"), Base64.NO_WRAP)

        val secretKey = deriveKey(pin, salt, iterations)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(GCM_TAG_BITS, iv))

        return try {
            val plainBytes = cipher.doFinal(cipherBytes)
            String(plainBytes, Charsets.UTF_8)
        } catch (_: AEADBadTagException) {
            throw IllegalArgumentException("Incorrect Household PIN. Unable to decrypt backup.")
        }
    }

    private fun deriveKey(pin: String, salt: ByteArray, iterations: Int = PBKDF2_ITERATIONS): SecretKeySpec {
        val spec = PBEKeySpec(pin.toCharArray(), salt, iterations, KEY_LENGTH_BITS)
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val keyBytes = factory.generateSecret(spec).encoded
        spec.clearPassword()
        return SecretKeySpec(keyBytes, "AES")
    }
}
