package com.example.platform

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object FormatUtils {
    private val dateTimeFmt = SimpleDateFormat("MMM d, HH:mm", Locale.US)
    private val fullDateTimeFmt = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
    private val shortTimeFmt = SimpleDateFormat("HH:mm:ss", Locale.US)

    fun formatDateTime(timestampMs: Long?): String {
        if (timestampMs == null || timestampMs <= 0L) return "Never"
        return dateTimeFmt.format(Date(timestampMs))
    }

    fun formatFullDateTime(timestampMs: Long?): String {
        if (timestampMs == null || timestampMs <= 0L) return "—"
        return fullDateTimeFmt.format(Date(timestampMs))
    }

    fun formatShortTime(timestampMs: Long): String {
        return shortTimeFmt.format(Date(timestampMs))
    }

    fun formatDuration(elapsedMs: Long): String {
        val totalSeconds = (elapsedMs / 1000L).coerceAtLeast(0L)
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)
    }

    fun formatFileSize(bytes: Long): String {
        return when {
            bytes < 1024L -> "$bytes B"
            bytes < 1024L * 1024L -> String.format(Locale.US, "%.1f KB", bytes / 1024.0)
            else -> String.format(Locale.US, "%.2f MB", bytes / (1024.0 * 1024.0))
        }
    }
}
