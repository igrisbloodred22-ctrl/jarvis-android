package com.jarvis.family.security

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.io.File
import java.security.KeyStore
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Local encrypted key-value storage backed by Android Keystore (AES-256-GCM).
 * Used for the administrator PIN hash, the optional AI provider key, and
 * informational voice enrollment feature vectors. No plaintext secrets on disk.
 */
class SecureStore(context: Context) {
    private val dir = File(context.applicationContext.filesDir, "jarvis_secure").apply { mkdirs() }
    private val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }

    @Synchronized
    private fun masterKey(): SecretKey {
        val alias = "jarvis_master_key_v1"
        (keyStore.getKey(alias, null) as? SecretKey)?.let { return it }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generator.init(
            KeyGenParameterSpec.Builder(alias, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .setRandomizedEncryptionRequired(true)
                .build()
        )
        return generator.generateKey()
    }

    @Synchronized
    fun putString(entry: String, value: String) {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, masterKey())
        val iv = cipher.iv
        val payload = cipher.doFinal(value.toByteArray(Charsets.UTF_8))
        val bytes = ByteArray(iv.size + payload.size)
        System.arraycopy(iv, 0, bytes, 0, iv.size)
        System.arraycopy(payload, 0, bytes, iv.size, payload.size)
        File(dir, "$entry.enc").writeBytes(bytes)
    }

    @Synchronized
    fun getString(entry: String): String? {
        val file = File(dir, "$entry.enc")
        if (!file.exists()) return null
        return try {
            val bytes = file.readBytes()
            val iv = bytes.copyOfRange(0, 12)
            val payload = bytes.copyOfRange(12, bytes.size)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, masterKey(), GCMParameterSpec(128, iv))
            String(cipher.doFinal(payload), Charsets.UTF_8)
        } catch (_: Exception) {
            null
        }
    }

    @Synchronized
    fun remove(entry: String) {
        File(dir, "$entry.enc").delete()
    }

    @Synchronized
    fun clear() {
        dir.listFiles()?.forEach { it.delete() }
    }

    fun encodeBytes(bytes: ByteArray): String = Base64.getEncoder().encodeToString(bytes)
    fun decodeBytes(encoded: String): ByteArray = Base64.getDecoder().decode(encoded)
}
