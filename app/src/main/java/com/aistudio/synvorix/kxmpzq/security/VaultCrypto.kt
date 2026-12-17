package com.aistudio.synvorix.kxmpzq.security

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.security.KeyStore
import java.security.MessageDigest
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

data class EncryptedSecretPayload(
    val maskedPreview: String,
    val ciphertextBase64: String,
    val ivBase64: String
)

object VaultCrypto {
    private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
    private const val KEY_ALIAS = "synvorix_vault_aes256_key"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val GCM_TAG_BITS = 128

    private fun getOrCreateKey(): SecretKey {
        return try {
            val keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
            val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
            if (existing != null) return existing

            val keyGen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER)
            val spec = KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
            keyGen.init(spec)
            keyGen.generateKey()
        } catch (_: Throwable) {
            val digest = MessageDigest.getInstance("SHA-256")
                .digest("synvorix_local_aes256_fallback_key_v1".toByteArray(Charsets.UTF_8))
            SecretKeySpec(digest, "AES")
        }
    }

    fun maskKey(rawSecret: String): String {
        val trimmed = rawSecret.trim()
        return when {
            trimmed.length <= 4 -> "••••"
            trimmed.length <= 8 -> "••••${trimmed.takeLast(3)}"
            else -> "${trimmed.take(6)}••••${trimmed.takeLast(4)}"
        }
    }

    @OptIn(ExperimentalEncodingApi::class)
    fun encrypt(rawSecret: String): EncryptedSecretPayload {
        val trimmed = rawSecret.trim()
        require(trimmed.length >= 4) { "API key must be at least 4 characters." }

        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val encryptedBytes = cipher.doFinal(trimmed.toByteArray(Charsets.UTF_8))
        val ivBytes = cipher.iv

        return EncryptedSecretPayload(
            maskedPreview = maskKey(trimmed),
            ciphertextBase64 = Base64.encode(encryptedBytes),
            ivBase64 = Base64.encode(ivBytes)
        )
    }

    @OptIn(ExperimentalEncodingApi::class)
    fun decrypt(ciphertextBase64: String, ivBase64: String): Result<String> {
        return try {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            val ivBytes = Base64.decode(ivBase64)
            val cipherBytes = Base64.decode(ciphertextBase64)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(GCM_TAG_BITS, ivBytes))
            val plain = String(cipher.doFinal(cipherBytes), Charsets.UTF_8)
            Result.success(plain)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
