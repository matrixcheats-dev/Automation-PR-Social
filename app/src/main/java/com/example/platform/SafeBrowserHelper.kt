package com.example.platform

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.browser.customtabs.CustomTabColorSchemeParams
import androidx.browser.customtabs.CustomTabsIntent
import androidx.core.content.ContextCompat
import com.example.domain.ValidationResult
import com.example.domain.ValidationUtils

sealed interface BrowserLaunchResult {
    data object Launched : BrowserLaunchResult
    data class Failed(val message: String) : BrowserLaunchResult
}

object SafeBrowserHelper {

    /**
     * Launches a validated http/https URL using Android Custom Tabs (preferred) with a safe
     * standard ACTION_VIEW browser fallback. Never extracts cookies, passwords, or session state.
     */
    fun openUrl(context: Context, rawUrl: String, toolbarColorArgb: Int): BrowserLaunchResult {
        val validUrl = when (val res = ValidationUtils.validateExternalUrl(rawUrl, "URL")) {
            is ValidationResult.Valid -> res.value
            is ValidationResult.Invalid -> return BrowserLaunchResult.Failed(res.message)
        }
        val uri = Uri.parse(validUrl)
        return runCatching {
            val colors = CustomTabColorSchemeParams.Builder()
                .setToolbarColor(toolbarColorArgb)
                .build()
            val customTabsIntent = CustomTabsIntent.Builder()
                .setDefaultColorSchemeParams(colors)
                .setShowTitle(true)
                .setShareState(CustomTabsIntent.SHARE_STATE_ON)
                .build()
            customTabsIntent.launchUrl(context, uri)
            BrowserLaunchResult.Launched
        }.recoverCatching {
            val fallback = Intent(Intent.ACTION_VIEW, uri).apply {
                addCategory(Intent.CATEGORY_BROWSABLE)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            ContextCompat.startActivity(context, fallback, null)
            BrowserLaunchResult.Launched
        }.getOrElse {
            BrowserLaunchResult.Failed("No compatible browser app found to open this link.")
        }
    }

    fun copyToClipboard(context: Context, label: String, text: String): Boolean {
        return runCatching {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                ?: return false
            clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
            true
        }.getOrDefault(false)
    }
}
