package com.teago.data.ai

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.security.InvalidKeyException
import java.security.KeyStore
import java.security.KeyStoreException
import java.security.UnrecoverableKeyException
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * 敏感配置加解密抽象接口。
 * 用于隔离底层密钥管理（如 Android Keystore 与单测内存密钥），禁止静默降级为明文存储。
 */
interface TeaSecretCipher {
    fun encrypt(plainText: String): String
    fun decrypt(cipherText: String): String
}

/**
 * 基于 AES-256-GCM 的轻量加密器：
 * - 密文格式为 `enc:v1:<base64(iv)>:<base64(ciphertext)>`；
 * - 加密时由底层 Cipher 自动生成 12 字节随机 IV（兼容 Keystore `setRandomizedEncryptionRequired(true)`）；
 * - 若遇密钥失效异常且提供了 `onResetKey`，仅重置并重试一次，仍失败则直接抛出异常。
 */
class AesGcmSecretCipher(
    private val keyProvider: () -> SecretKey,
    private val onResetKey: (() -> Unit)? = null,
) : TeaSecretCipher {

    override fun encrypt(plainText: String): String {
        if (plainText.isEmpty()) return ""
        return try {
            encryptOnce(plainText)
        } catch (ex: Exception) {
            if (onResetKey != null && isKeyInvalidationException(ex)) {
                onResetKey.invoke()
                encryptOnce(plainText)
            } else {
                throw ex
            }
        }
    }

    override fun decrypt(cipherText: String): String {
        if (cipherText.isEmpty()) return ""
        require(cipherText.startsWith(PREFIX)) { "密文格式前缀不合法" }
        val payload = cipherText.removePrefix(PREFIX)
        val sep = payload.indexOf(':')
        require(sep > 0 && sep < payload.length - 1) { "密文格式缺少 IV 或密文段" }
        val iv = Base64.getDecoder().decode(payload.substring(0, sep))
        val encryptedBytes = Base64.getDecoder().decode(payload.substring(sep + 1))
        require(iv.size == EXPECTED_IV_BYTES && encryptedBytes.isNotEmpty()) { "密文 IV 长度或密文内容非法" }

        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, keyProvider(), GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv))
        val plainBytes = cipher.doFinal(encryptedBytes)
        return String(plainBytes, Charsets.UTF_8)
    }

    private fun encryptOnce(plainText: String): String {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, keyProvider())
        val iv = cipher.iv
        require(iv != null && iv.size == EXPECTED_IV_BYTES) { "加密器未生成合法的 12 字节随机 IV" }
        val encryptedBytes = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))
        val encoder = Base64.getEncoder()
        return "$PREFIX${encoder.encodeToString(iv)}:${encoder.encodeToString(encryptedBytes)}"
    }

    private fun isKeyInvalidationException(ex: Exception): Boolean =
        ex is InvalidKeyException || ex is KeyStoreException || ex is UnrecoverableKeyException

    companion object {
        const val PREFIX = "enc:v1:"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val GCM_TAG_LENGTH_BITS = 128
        private const val EXPECTED_IV_BYTES = 12
    }
}

/**
 * 基于 Android Keystore 的 AES-256-GCM 密钥托管加密器。
 * 构造阶段不访问 AndroidKeyStore，所有密钥读写均延迟至实际加解密时执行以兼容单测环境。
 */
class AndroidKeystoreSecretCipher(
    private val keyAlias: String = DEFAULT_KEY_ALIAS,
) : TeaSecretCipher {

    private val delegate = AesGcmSecretCipher(
        keyProvider = ::getOrCreateSecretKey,
        onResetKey = ::deleteKey,
    )

    override fun encrypt(plainText: String): String = delegate.encrypt(plainText)

    override fun decrypt(cipherText: String): String = delegate.decrypt(cipherText)

    private fun getOrCreateSecretKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = keyStore.getKey(keyAlias, null) as? SecretKey
        if (existing != null) return existing

        val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            keyAlias,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .setRandomizedEncryptionRequired(true)
            .build()
        keyGenerator.init(spec)
        return keyGenerator.generateKey()
    }

    private fun deleteKey() {
        runCatching {
            val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
            if (keyStore.containsAlias(keyAlias)) {
                keyStore.deleteEntry(keyAlias)
            }
        }
    }

    companion object {
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val DEFAULT_KEY_ALIAS = "teago_ai_api_key_v1"
    }
}
