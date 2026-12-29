package com.teago.data.ai

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.teago.data.sync.TeaGoLanSyncClient
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class TeaAiSecurityTest {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().clear().commit()
    }

    @Test
    fun `aesGcmSecretCipher encrypts with random iv and detects tampering`() {
        val key = generateAes256Key()
        val cipher = AesGcmSecretCipher(keyProvider = { key })

        assertEquals("", cipher.encrypt(""))
        assertEquals("", cipher.decrypt(""))

        val plain = "sk-teago-test-secret-0123456789"
        val enc1 = cipher.encrypt(plain)
        val enc2 = cipher.encrypt(plain)

        assertTrue(enc1.startsWith(AesGcmSecretCipher.PREFIX))
        assertTrue(enc2.startsWith(AesGcmSecretCipher.PREFIX))
        assertNotEquals(enc1, enc2)
        assertEquals(plain, cipher.decrypt(enc1))
        assertEquals(plain, cipher.decrypt(enc2))

        val lastChar = enc1.last()
        val flipped = if (lastChar == 'A') 'B' else 'A'
        val tampered = enc1.dropLast(1) + flipped
        assertThrows(Exception::class.java) {
            cipher.decrypt(tampered)
        }
    }

    @Test
    fun `teaAiSettingsStore encrypts api key and migrates legacy plaintext key`() {
        val key = generateAes256Key()
        val cipher = AesGcmSecretCipher(keyProvider = { key })
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

        // 1. 保存时必须加密写入 vision_api_key_enc，不得保留明文 vision_api_key
        val store = TeaAiSettingsStore(context, cipher)
        store.save("https://api.deepseek.com", "sk-secret-123", "deepseek-flash")

        val storedEnc = prefs.getString("vision_api_key_enc", null)
        assertTrue(storedEnc != null && storedEnc.startsWith(AesGcmSecretCipher.PREFIX))
        assertFalse(storedEnc!!.contains("sk-secret-123"))
        assertNull(prefs.getString("vision_api_key", null))
        assertEquals("sk-secret-123", TeaAiSettingsStore(context, cipher).settings.value.visionApiKey)

        // 2. 拒绝非 https:// 的 Base URL
        assertThrows(IllegalArgumentException::class.java) {
            store.save("http://api.deepseek.com", "sk-secret-123", "deepseek-flash")
        }

        // 3. 验证老版本明文 vision_api_key 自动迁移为密文并清除明文
        prefs.edit().clear()
            .putString("vision_base_url", "https://api.deepseek.com")
            .putString("vision_api_key", "sk-legacy-999")
            .putString("vision_model", "deepseek-flash")
            .commit()

        val migratedStore = TeaAiSettingsStore(context, cipher)
        assertEquals("sk-legacy-999", migratedStore.settings.value.visionApiKey)
        assertNull(prefs.getString("vision_api_key", null))
        val migratedEnc = prefs.getString("vision_api_key_enc", null)
        assertTrue(migratedEnc != null && migratedEnc.startsWith(AesGcmSecretCipher.PREFIX))
        assertEquals("sk-legacy-999", cipher.decrypt(migratedEnc!!))

        // 4. 密文损坏时安全清空密文且不崩溃
        prefs.edit().clear()
            .putString("vision_api_key_enc", "enc:v1:bad:data")
            .commit()
        val corruptedStore = TeaAiSettingsStore(context, cipher)
        assertEquals("", corruptedStore.settings.value.visionApiKey)
        assertNull(prefs.getString("vision_api_key_enc", null))
    }

    @Test
    fun `teaAiNetworkSecurity only allows valid https urls`() {
        assertTrue(TeaAiNetworkSecurity.isValidHttpsBaseUrl("https://api.deepseek.com"))
        assertTrue(TeaAiNetworkSecurity.isValidHttpsBaseUrl("https://dashscope.aliyuncs.com/compatible-mode/v1"))

        assertFalse(TeaAiNetworkSecurity.isValidHttpsBaseUrl("http://api.deepseek.com"))
        assertFalse(TeaAiNetworkSecurity.isValidHttpsBaseUrl("ftp://api.deepseek.com"))
        assertFalse(TeaAiNetworkSecurity.isValidHttpsBaseUrl("https://user:pass@api.deepseek.com"))
        assertFalse(TeaAiNetworkSecurity.isValidHttpsBaseUrl(""))
        assertFalse(TeaAiNetworkSecurity.isValidHttpsBaseUrl("not-a-url"))
    }

    @Test
    fun `lanSyncClient only allows private and loopback addresses`() {
        assertTrue(TeaGoLanSyncClient.isAllowedLanBaseUrl("http://192.168.1.10:18765"))
        assertTrue(TeaGoLanSyncClient.isAllowedLanBaseUrl("http://10.0.0.5:18765"))
        assertTrue(TeaGoLanSyncClient.isAllowedLanBaseUrl("http://172.16.0.2:18765"))
        assertTrue(TeaGoLanSyncClient.isAllowedLanBaseUrl("http://172.31.255.1:18765"))
        assertTrue(TeaGoLanSyncClient.isAllowedLanBaseUrl("http://127.0.0.1:18765"))
        assertTrue(TeaGoLanSyncClient.isAllowedLanBaseUrl("http://localhost:18765"))
        assertTrue(TeaGoLanSyncClient.isAllowedLanBaseUrl("http://100.64.1.2:18765"))

        assertFalse(TeaGoLanSyncClient.isAllowedLanBaseUrl("http://172.32.0.1:18765"))
        assertFalse(TeaGoLanSyncClient.isAllowedLanBaseUrl("http://8.8.8.8:18765"))
        assertFalse(TeaGoLanSyncClient.isAllowedLanBaseUrl("http://evil.com:18765"))
        assertFalse(TeaGoLanSyncClient.isAllowedLanBaseUrl("https://api.deepseek.com"))
    }

    private fun generateAes256Key(): SecretKey =
        KeyGenerator.getInstance("AES").apply { init(256) }.generateKey()

    companion object {
        private const val PREFS_NAME = "teago_ai_settings"
    }
}
