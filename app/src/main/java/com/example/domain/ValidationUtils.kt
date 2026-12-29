package com.example.domain

import java.net.URI
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.Locale

sealed interface ValidationResult<out T> {
    data class Valid<T>(val value: T) : ValidationResult<T>
    data class Invalid(val message: String) : ValidationResult<Nothing>
}

object ValidationUtils {

    private val INSTAGRAM_USERNAME_REGEX = Regex("^[a-zA-Z0-9._]{1,30}$")
    private val TASK_CODE_REGEX = Regex("^[a-zA-Z0-9_-]{3,40}$")
    private val IPV4_REGEX = Regex("^(\\d{1,3})\\.(\\d{1,3})\\.(\\d{1,3})\\.(\\d{1,3})$")

    fun normalizeUsername(raw: String): String {
        return raw.trim().removePrefix("@").lowercase(Locale.US)
    }

    fun validateInstagramUsername(raw: String): ValidationResult<String> {
        val cleaned = raw.trim().removePrefix("@")
        return when {
            cleaned.isEmpty() -> ValidationResult.Invalid("Instagram username is required.")
            cleaned.length > 30 -> ValidationResult.Invalid("Username must be 30 characters or fewer.")
            cleaned.contains("..") -> ValidationResult.Invalid("Username cannot contain consecutive dots.")
            cleaned.endsWith(".") -> ValidationResult.Invalid("Username cannot end with a dot.")
            !INSTAGRAM_USERNAME_REGEX.matches(cleaned) ->
                ValidationResult.Invalid("Use only letters, numbers, dots, and underscores.")
            else -> ValidationResult.Valid(cleaned)
        }
    }

    fun validateTaskCode(raw: String): ValidationResult<String> {
        val cleaned = raw.trim().uppercase(Locale.US)
        return when {
            cleaned.isEmpty() -> ValidationResult.Invalid("Task ID is required.")
            !TASK_CODE_REGEX.matches(cleaned) ->
                ValidationResult.Invalid("Task ID must be 3–40 characters (letters, numbers, - or _).")
            else -> ValidationResult.Valid(cleaned)
        }
    }

    fun validateExternalUrl(raw: String, fieldName: String = "Target URL"): ValidationResult<String> {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) {
            return ValidationResult.Invalid("$fieldName is required.")
        }
        return runCatching {
            val uri = URI(trimmed)
            val scheme = uri.scheme?.lowercase(Locale.US)
            val host = uri.host
            when {
                scheme != "https" && scheme != "http" ->
                    ValidationResult.Invalid("$fieldName must start with https:// or http://.")
                host.isNullOrBlank() ->
                    ValidationResult.Invalid("$fieldName must include a valid domain name.")
                else -> ValidationResult.Valid(trimmed)
            }
        }.getOrElse {
            ValidationResult.Invalid("Enter a valid URL starting with https://.")
        }
    }

    fun validateOptionalExternalUrl(raw: String, fieldName: String = "Submission URL"): ValidationResult<String> {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return ValidationResult.Valid("")
        return validateExternalUrl(trimmed, fieldName)
    }

    /**
     * Strict HTTPS-only validator for user-configured Partner API backend proxies.
     * Blocks plaintext HTTP, loopback, link-local metadata, and private RFC1918 networks.
     */
    fun validateSecureProxyUrl(raw: String): ValidationResult<String> {
        val trimmed = raw.trim().removeSuffix("/")
        if (trimmed.isEmpty()) {
            return ValidationResult.Valid("")
        }
        return runCatching {
            val uri = URI(trimmed)
            val scheme = uri.scheme?.lowercase(Locale.US)
            val host = uri.host?.lowercase(Locale.US)
            when {
                scheme != "https" ->
                    ValidationResult.Invalid("Backend proxy URL must use HTTPS.")
                host.isNullOrBlank() ->
                    ValidationResult.Invalid("Enter a valid HTTPS host.")
                !uri.userInfo.isNullOrBlank() ->
                    ValidationResult.Invalid("Do not embed credentials inside the URL.")
                isBlockedPrivateOrLocalHost(host) ->
                    ValidationResult.Invalid("Local, loopback, and private network hosts are blocked.")
                else -> ValidationResult.Valid(trimmed)
            }
        }.getOrElse {
            ValidationResult.Invalid("Invalid HTTPS backend URL.")
        }
    }

    private fun isBlockedPrivateOrLocalHost(host: String): Boolean {
        val normalized = host.removeSurrounding("[", "]")
        if (normalized == "localhost" || normalized.endsWith(".local") || normalized.endsWith(".localhost")) {
            return true
        }
        if (normalized == "::1" || normalized.startsWith("fe80:") || normalized.startsWith("fc") || normalized.startsWith("fd")) {
            return true
        }
        val match = IPV4_REGEX.matchEntire(normalized) ?: return false
        val octets = match.groupValues.drop(1).mapNotNull { it.toIntOrNull() }
        if (octets.size != 4 || octets.any { it !in 0..255 }) return true
        val (a, b) = octets[0] to octets[1]
        return a == 127 ||
            a == 10 ||
            a == 0 ||
            (a == 169 && b == 254) ||
            (a == 172 && b in 16..31) ||
            (a == 192 && b == 168)
    }

    fun normalizeUrlForDeduplication(raw: String): String {
        val trimmed = raw.trim()
        return runCatching {
            val uri = URI(trimmed)
            val scheme = (uri.scheme ?: "").lowercase(Locale.US)
            val host = (uri.host ?: "").lowercase(Locale.US).removePrefix("www.")
            val path = (uri.path ?: "").trimEnd('/')
            val query = uri.rawQuery?.takeIf { it.isNotBlank() }?.let { "?$it" } ?: ""
            "$scheme://$host$path$query"
        }.getOrDefault(trimmed.lowercase(Locale.US).trimEnd('/'))
    }

    fun extractFirstHttpUrl(sharedText: String?): String? {
        if (sharedText.isNullOrBlank()) return null
        val regex = Regex("https?://[^\\s<>\"']+", RegexOption.IGNORE_CASE)
        return regex.find(sharedText)?.value?.trimEnd('.', ',', ')', ';', ']')
    }

    fun generateTaskCode(existingCount: Int, timestampMs: Long = System.currentTimeMillis()): String {
        val suffix = ((timestampMs / 1000) % 10000).toString().padStart(4, '0')
        return "TSK-${(existingCount + 1).toString().padStart(3, '0')}-$suffix"
    }

    fun allowedNextStatuses(current: com.example.data.local.TaskStatus): List<com.example.data.local.TaskStatus> {
        return com.example.data.local.TaskStatus.entries.filter { it != current }
    }

    fun safeCsvCell(value: String): String {
        val sanitized = if (value.isNotEmpty() && value[0] in listOf('=', '+', '-', '@', '\t', '\r')) {
            "'$value"
        } else {
            value
        }
        return "\"${sanitized.replace("\"", "\"\"")}\""
    }

    fun maskUrlForDisplay(url: String): String {
        if (url.isBlank()) return "Not configured"
        return runCatching {
            val uri = URI(url)
            val host = uri.host ?: url
            "https://$host/•••"
        }.getOrDefault("https://•••")
    }

    fun encodeParam(value: String): String = URLEncoder.encode(value, StandardCharsets.UTF_8.toString())
}
