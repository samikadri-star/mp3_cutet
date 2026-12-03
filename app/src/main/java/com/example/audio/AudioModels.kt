package com.example.audio

import android.net.Uri

data class AudioTrackInfo(
    val uri: Uri,
    val displayName: String,
    val sourceLabel: String,
    val durationMs: Long,
    val durationSeconds: Int,
    val fileSizeBytes: Long,
    val waveformBars: List<Float>
)

data class SavedRingtoneResult(
    val fileName: String,
    val outputUri: Uri,
    val durationSeconds: Int,
    val fileSizeBytes: Long,
    val quality: AudioQuality
)
