package com.example.audio

import java.util.Locale

enum class AudioQuality(
    val code: String,
    val bitrateKbps: Int,
    val isHighQuality: Boolean
) {
    HIGH(code = "HIGH", bitrateKbps = 320, isHighQuality = true),
    MEDIUM(code = "MEDIUM", bitrateKbps = 192, isHighQuality = false),
    STANDARD(code = "STANDARD", bitrateKbps = 128, isHighQuality = false);

    fun estimateBytes(durationSeconds: Int): Long {
        val safeDuration = durationSeconds.coerceAtLeast(1)
        return (bitrateKbps.toLong() * 1000L * safeDuration) / 8L
    }

    companion object {
        fun fromCode(code: String): AudioQuality {
            return entries.firstOrNull { it.code == code } ?: HIGH
        }
    }
}

fun formatBytesArabicFriendly(bytes: Long): String {
    val kb = bytes / 1024.0
    return if (kb >= 1024.0) {
        val mb = kb / 1024.0
        String.format(Locale.US, "%.1f MB", mb)
    } else {
        String.format(Locale.US, "%d KB", kb.toInt().coerceAtLeast(1))
    }
}

fun formatTimeMmSs(totalSeconds: Int): String {
    val safe = totalSeconds.coerceAtLeast(0)
    val minutes = safe / 60
    val seconds = safe % 60
    return String.format(Locale.US, "%02d:%02d", minutes, seconds)
}

fun formatArabicMinutesSeconds(totalSeconds: Int): String {
    val safe = totalSeconds.coerceAtLeast(0)
    val minutes = safe / 60
    val seconds = safe % 60
    return "$minutes دقيقة و $seconds ثانية"
}
