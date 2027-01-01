package com.teago

import com.teago.data.sync.TeaGoLanSyncClient
import java.io.IOException
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TeaGoLanSyncClientTest {

    @Test
    fun `isAllowedLanBaseUrl blocks fake-ip 198_18 and public addresses while allowing LAN`() {
        assertTrue(TeaGoLanSyncClient.isAllowedLanBaseUrl("http://192.168.1.96:18765"))
        assertTrue(TeaGoLanSyncClient.isAllowedLanBaseUrl("http://10.0.0.5:18765"))
        assertTrue(TeaGoLanSyncClient.isAllowedLanBaseUrl("http://172.16.0.2:18765"))
        assertTrue(TeaGoLanSyncClient.isAllowedLanBaseUrl("http://localhost:18765"))

        assertFalse(TeaGoLanSyncClient.isAllowedLanBaseUrl("http://198.18.0.1:18765"))
        assertFalse(TeaGoLanSyncClient.isAllowedLanBaseUrl("http://198.19.1.2:18765"))
        assertFalse(TeaGoLanSyncClient.isAllowedLanBaseUrl("http://169.254.1.10:18765"))
        assertFalse(TeaGoLanSyncClient.isAllowedLanBaseUrl("https://8.8.8.8:18765"))
        assertFalse(TeaGoLanSyncClient.isAllowedLanBaseUrl("https://evil.example.com:18765"))
    }

    @Test
    fun `probeFirstAvailableUrl returns fastest winner even when another candidate fails fast or stalls`() = runBlocking {
        val urls = listOf(
            "http://172.25.0.1:18765",   // fast failure
            "http://10.0.0.99:18765",    // slow stall
            "http://192.168.1.96:18765", // healthy winner
        )
        val startMs = System.currentTimeMillis()
        val (winnerUrl, vaultName) = TeaGoLanSyncClient.probeFirstAvailableUrl(urls) { url ->
            when (url) {
                "http://172.25.0.1:18765" -> throw IOException("connection refused")
                "http://10.0.0.99:18765" -> {
                    delay(2_500L)
                    "SlowVault"
                }
                else -> {
                    delay(40L)
                    "AIObsidian"
                }
            }
        }
        val elapsedMs = System.currentTimeMillis() - startMs

        assertEquals("http://192.168.1.96:18765", winnerUrl)
        assertEquals("AIObsidian", vaultName)
        assertTrue("Expected fast return under 1000ms, was ${elapsedMs}ms", elapsedMs < 1_000L)
    }
}
