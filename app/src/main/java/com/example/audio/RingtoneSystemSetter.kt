package com.example.audio

import android.content.Context
import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import android.provider.Settings

enum class RingtoneTargetType(val ringtoneManagerType: Int) {
    RINGTONE(RingtoneManager.TYPE_RINGTONE),
    NOTIFICATION(RingtoneManager.TYPE_NOTIFICATION)
}

object RingtoneSystemSetter {
    fun canWriteSystemSettings(context: Context): Boolean {
        return Settings.System.canWrite(context)
    }

    fun createWriteSettingsIntent(context: Context): Intent {
        return Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS).apply {
            data = Uri.parse("package:${context.packageName}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun setAsDefaultTone(
        context: Context,
        uri: Uri,
        targetType: RingtoneTargetType
    ): Boolean {
        return runCatching {
            if (!Settings.System.canWrite(context)) return false
            RingtoneManager.setActualDefaultRingtoneUri(
                context,
                targetType.ringtoneManagerType,
                uri
            )
            true
        }.getOrDefault(false)
    }
}
