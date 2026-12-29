package com.example.data.remote

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.example.domain.ValidationResult
import com.example.domain.ValidationUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.IOException
import java.net.SocketTimeoutException
import java.util.concurrent.TimeUnit

sealed interface DiagnosticResponse {
    data class NotConfigured(val message: String) : DiagnosticResponse
    data class Offline(val message: String) : DiagnosticResponse
    data class Connected(val balanceDisplay: String, val message: String) : DiagnosticResponse
    data class Error(val message: String) : DiagnosticResponse
}

/**
 * Read-only diagnostic client for the documented PR.SOCIAL Partner API v2 balance action.
 *
 * Security boundaries:
 * - Never stores, accepts, or transmits any Partner API key on the Android client.
 * - Never calls https://api.pr.social/v2 directly from the APK with credentials.
 * - Only contacts a user-provided HTTPS backend proxy that keeps the server credential in
 *   a secure secret manager.
 * - Never implements order placement (action=add) or undocumented microtask endpoints.
 */
class PartnerApiDiagnosticClient(
    private val context: Context? = null,
    private val httpClient: OkHttpClient = defaultClient(),
    private val connectivityChecker: (() -> Boolean)? = null
) {
    suspend fun testBalanceConnection(proxyUrl: String): DiagnosticResponse = withContext(Dispatchers.IO) {
        val trimmed = proxyUrl.trim()
        if (trimmed.isEmpty()) {
            return@withContext DiagnosticResponse.NotConfigured(
                "No secure backend proxy URL configured. Partner API keys must stay on your server."
            )
        }

        val validUrl = when (val result = ValidationUtils.validateSecureProxyUrl(trimmed)) {
            is ValidationResult.Valid -> result.value
            is ValidationResult.Invalid -> return@withContext DiagnosticResponse.Error(result.message)
        }

        if (!isNetworkAvailable()) {
            return@withContext DiagnosticResponse.Offline(
                "Device appears offline. Check network connectivity and try again."
            )
        }

        val payload = JSONObject().apply {
            put("action", "balance")
        }.toString()

        val request = Request.Builder()
            .url(validUrl)
            .header("Accept", "application/json")
            .header("User-Agent", "PRSocialTaskAssistant/1.0")
            .post(payload.toRequestBody(JSON_MEDIA_TYPE))
            .build()

        try {
            httpClient.newCall(request).execute().use { response ->
                val rawBody = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val friendly = when (response.code) {
                        401, 403 -> "Backend proxy rejected authorization (HTTP ${response.code}). Verify server-side secret configuration."
                        404 -> "Backend proxy endpoint not found (HTTP 404). Verify the HTTPS path."
                        429 -> "Rate limit reached (HTTP 429). Wait briefly before retrying."
                        in 500..599 -> "Backend proxy returned server error (HTTP ${response.code})."
                        else -> "Connection diagnostic failed (HTTP ${response.code})."
                    }
                    return@withContext DiagnosticResponse.Error(friendly)
                }

                if (rawBody.isBlank()) {
                    return@withContext DiagnosticResponse.Error(
                        "Backend proxy returned an empty response body."
                    )
                }

                val json = runCatching { JSONObject(rawBody) }.getOrNull()
                    ?: return@withContext DiagnosticResponse.Error(
                        "Backend proxy response was not valid JSON."
                    )

                if (json.has("error")) {
                    val safeError = json.optString("error").take(120).ifBlank { "Backend reported an error." }
                    return@withContext DiagnosticResponse.Error("Proxy error: $safeError")
                }

                val balance = json.optString("balance")
                if (balance.isBlank()) {
                    return@withContext DiagnosticResponse.Error(
                        "JSON response missing expected 'balance' field from PR.SOCIAL v2 balance action."
                    )
                }
                val currency = json.optString("currency", "USD").ifBlank { "USD" }
                val display = "$balance $currency"
                DiagnosticResponse.Connected(
                    balanceDisplay = display,
                    message = "Read-only balance check succeeded via secure HTTPS backend proxy."
                )
            }
        } catch (_: SocketTimeoutException) {
            DiagnosticResponse.Error("Connection timed out waiting for the HTTPS backend proxy.")
        } catch (_: IOException) {
            DiagnosticResponse.Offline("Unable to reach the configured backend proxy. Check DNS or connectivity.")
        } catch (ex: Exception) {
            DiagnosticResponse.Error("Unexpected diagnostic error: ${ex.javaClass.simpleName}.")
        }
    }

    private fun isNetworkAvailable(): Boolean {
        connectivityChecker?.let { return it() }
        val ctx = context ?: return true
        val cm = ctx.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return true
        val active = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(active) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    companion object {
        const val OFFICIAL_PARTNER_ENDPOINT = "https://api.pr.social/v2"
        const val OFFICIAL_PORTAL_URL = "https://pr.social"
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()

        fun defaultClient(): OkHttpClient {
            // Deliberately omits HTTP logging interceptors so sensitive response bodies or headers
            // are never written to Logcat.
            return OkHttpClient.Builder()
                .connectTimeout(10, TimeUnit.SECONDS)
                .readTimeout(12, TimeUnit.SECONDS)
                .writeTimeout(10, TimeUnit.SECONDS)
                .followRedirects(false)
                .build()
        }
    }
}
