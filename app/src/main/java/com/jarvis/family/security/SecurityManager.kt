package com.jarvis.family.security

import android.content.Context
import androidx.biometric.BiometricManager
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/** Handles administrator PIN verification, encrypted secrets, and device authentication capability. */
class SecurityManager(private val context: Context, private val store: SecureStore) {
    private val pinEntry = "admin_pin_hash"
    private val aiKeyEntry = "friday_ai_key"
    private val iterations = 120_000

    fun hasAdminPin(): Boolean = store.getString(pinEntry) != null

    fun setAdminPin(pin: String): Boolean {
        if (pin.length < 6 || !pin.all { it.isDigit() }) return false
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val hash = pbkdf2(pin, salt)
        store.putString(pinEntry, "${store.encodeBytes(salt)}:${store.encodeBytes(hash)}")
        return true
    }

    fun verifyAdminPin(pin: String): Boolean {
        val stored = store.getString(pinEntry) ?: return false
        val parts = stored.split(":")
        if (parts.size != 2) return false
        return try {
            val salt = store.decodeBytes(parts[0])
            val expected = store.decodeBytes(parts[1])
            MessageDigest.isEqual(expected, pbkdf2(pin, salt))
        } catch (_: Exception) {
            false
        }
    }

    fun changeAdminPin(current: String, newPin: String): Boolean {
        if (!verifyAdminPin(current)) return false
        return setAdminPin(newPin)
    }

    fun storeAiKey(key: String) {
        if (key.isBlank()) store.remove(aiKeyEntry) else store.putString(aiKeyEntry, key)
    }

    fun getAiKey(): String? = store.getString(aiKeyEntry)

    fun storeVoiceVector(profileId: Long, vector: FloatArray) {
        store.putString("voice_vector_$profileId", vector.joinToString(",") { it.toString() })
    }

    fun getVoiceVector(profileId: Long): FloatArray? {
        val raw = store.getString("voice_vector_$profileId") ?: return null
        return runCatching { raw.split(",").mapNotNull { it.toFloatOrNull() }.toFloatArray() }.getOrNull()
    }

    fun clearVoiceVector(profileId: Long) = store.remove("voice_vector_$profileId")

    fun clearAllVoiceVectors(profileIds: List<Long>) = profileIds.forEach { clearVoiceVector(it) }

    fun clearSensitiveData() = store.clear()

    fun biometricAvailability(): Int = BiometricManager.from(context).canAuthenticate(
        BiometricManager.Authenticators.BIOMETRIC_STRONG or BiometricManager.Authenticators.DEVICE_CREDENTIAL
    )

    fun canUseDeviceAuth(): Boolean = biometricAvailability() == BiometricManager.BIOMETRIC_SUCCESS

    private fun pbkdf2(pin: String, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(pin.toCharArray(), salt, iterations, 256)
        return try {
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }
}
