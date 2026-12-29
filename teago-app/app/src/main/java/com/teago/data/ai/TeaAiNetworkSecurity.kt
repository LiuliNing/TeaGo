package com.teago.data.ai

import java.io.IOException
import java.util.concurrent.TimeUnit
import okhttp3.ConnectionSpec
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient

/**
 * AI 服务网络安全校验与 HTTPS 专用客户端工厂：
 * - 强制校验所有 AI 接口地址仅使用 `https://` 且不携带内嵌凭据；
 * - 禁用跨协议重定向（防止 `https://` 降级重定向到 `http://` 导致 `Authorization` 明文泄露）；
 * - 限制仅使用现代 TLS（`ConnectionSpec.MODERN_TLS`）。
 */
object TeaAiNetworkSecurity {

    /** 校验给定地址是否为合法的 `https://` 接口地址。 */
    fun isValidHttpsBaseUrl(rawUrl: String): Boolean {
        val url = rawUrl.trim().toHttpUrlOrNull() ?: return false
        return url.scheme.equals("https", ignoreCase = true) &&
            url.host.isNotBlank() &&
            url.username.isEmpty() &&
            url.password.isEmpty()
    }

    /** 强制要求地址为合法 `https://` 格式，否则抛出中文提示异常。 */
    fun requireHttpsUrl(rawUrl: String): String {
        val trimmed = rawUrl.trim()
        require(isValidHttpsBaseUrl(trimmed)) {
            "为保护 API Key 安全，AI 接口地址必须使用 https://"
        }
        return trimmed
    }

    /** 构建仅允许 HTTPS 与现代 TLS 的 OkHttpClient，供所有 AI 视觉与问答服务复用。 */
    fun buildHttpsOnlyClient(
        connectTimeoutSec: Long = 12,
        readTimeoutSec: Long = 60,
        writeTimeoutSec: Long = 30,
        callTimeoutSec: Long = 75,
    ): OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(connectTimeoutSec, TimeUnit.SECONDS)
        .readTimeout(readTimeoutSec, TimeUnit.SECONDS)
        .writeTimeout(writeTimeoutSec, TimeUnit.SECONDS)
        .callTimeout(callTimeoutSec, TimeUnit.SECONDS)
        .followSslRedirects(false)
        .connectionSpecs(listOf(ConnectionSpec.MODERN_TLS))
        .addInterceptor { chain ->
            val request = chain.request()
            if (!request.url.isHttps) {
                throw IOException("出于安全限制，AI 服务仅允许通过 https:// 访问")
            }
            chain.proceed(request)
        }
        .build()
}
