package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "recent_audio")
data class RecentAudioEntity(
    @PrimaryKey
    val uriString: String,
    val displayName: String,
    val sourceLabel: String,
    val durationSeconds: Int,
    val fileSizeBytes: Long,
    val lastOpenedAt: Long
)

@Entity(tableName = "saved_ringtones")
data class SavedRingtoneEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val fileName: String,
    val uriString: String,
    val durationSeconds: Int,
    val fileSizeBytes: Long,
    val bitrateKbps: Int,
    val qualityCode: String,
    val createdAt: Long
)
