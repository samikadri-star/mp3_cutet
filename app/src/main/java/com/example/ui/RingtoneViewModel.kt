package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.AudioPlayerController
import com.example.audio.AudioProcessor
import com.example.audio.AudioQuality
import com.example.audio.AudioTrackInfo
import com.example.audio.PlaybackState
import com.example.audio.RingtoneSystemSetter
import com.example.audio.RingtoneTargetType
import com.example.data.local.AppDatabase
import com.example.data.local.RecentAudioEntity
import com.example.data.local.SavedRingtoneEntity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class RingtoneEditorUiState(
    val isLoadingTrack: Boolean = false,
    val activeTrack: AudioTrackInfo? = null,
    val startSeconds: Int = 0,
    val endSeconds: Int = 30,
    val selectedQuality: AudioQuality = AudioQuality.HIGH,
    val isSaving: Boolean = false,
    val latestSavedId: Long? = null,
    val showExitDialog: Boolean = false,
    val showWriteSettingsDialog: Boolean = false,
    val pendingAssignment: Pair<Uri, RingtoneTargetType>? = null,
    val snackbarMessage: String? = null
)

class RingtoneViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val dao = AppDatabase.getInstance(appContext).ringtoneDao()
    private val audioProcessor = AudioProcessor(appContext)
    private val playerController = AudioPlayerController(appContext, viewModelScope)

    val recentAudioFiles: StateFlow<List<RecentAudioEntity>> =
        dao.observeRecentAudio().stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = emptyList()
        )

    val savedRingtones: StateFlow<List<SavedRingtoneEntity>> =
        dao.observeSavedRingtones().stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = emptyList()
        )

    val playbackState: StateFlow<PlaybackState> = playerController.state

    private val _uiState = MutableStateFlow(RingtoneEditorUiState())
    val uiState: StateFlow<RingtoneEditorUiState> = _uiState.asStateFlow()

    fun openAudioUri(
        uri: Uri,
        overrideName: String? = null,
        onLoaded: () -> Unit
    ) {
        playerController.stop(0L)
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingTrack = true) }
            runCatching {
                val track = audioProcessor.loadAudioTrackInfo(uri, overrideName)
                dao.upsertRecentAudio(
                    RecentAudioEntity(
                        uriString = uri.toString(),
                        displayName = track.displayName,
                        sourceLabel = track.sourceLabel,
                        durationSeconds = track.durationSeconds,
                        fileSizeBytes = track.fileSizeBytes,
                        lastOpenedAt = System.currentTimeMillis()
                    )
                )
                val initialEnd = minOf(30, track.durationSeconds).coerceAtLeast(1)
                val initialStart = if (track.durationSeconds > 45) 15 else 0
                val clampedEnd = if (initialStart > 0) {
                    minOf(initialStart + 30, track.durationSeconds)
                } else {
                    initialEnd
                }
                _uiState.update {
                    it.copy(
                        isLoadingTrack = false,
                        activeTrack = track,
                        startSeconds = initialStart,
                        endSeconds = clampedEnd.coerceAtLeast(initialStart + 1).coerceAtMost(track.durationSeconds),
                        selectedQuality = AudioQuality.HIGH
                    )
                }
                playerController.stop(initialStart * 1000L)
                onLoaded()
            }.onFailure {
                _uiState.update {
                    it.copy(
                        isLoadingTrack = false,
                        snackbarMessage = "تعذر فتح الملف الصوتي المختار، يرجى اختيار ملف MP3 أو صوتي صالح"
                    )
                }
            }
        }
    }

    fun createAndOpenDemoTone(onLoaded: () -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingTrack = true) }
            runCatching {
                val (uri, displayName) = audioProcessor.createDemoToneUri()
                openAudioUri(uri, overrideName = displayName, onLoaded = onLoaded)
            }.onFailure {
                _uiState.update {
                    it.copy(
                        isLoadingTrack = false,
                        snackbarMessage = "تعذر إنشاء النغمة التجريبية"
                    )
                }
            }
        }
    }

    fun updateTrimRange(newStartSec: Int, newEndSec: Int) {
        val total = _uiState.value.activeTrack?.durationSeconds ?: return
        val clampedStart = newStartSec.coerceIn(0, (total - 1).coerceAtLeast(0))
        val clampedEnd = newEndSec.coerceIn((clampedStart + 1).coerceAtMost(total), total)
        if (clampedEnd <= clampedStart) return
        _uiState.update {
            it.copy(startSeconds = clampedStart, endSeconds = clampedEnd)
        }
        val state = playbackState.value
        if (state.isPlaying && state.activeTag == "editor") {
            val posSec = (state.currentPositionMs / 1000L).toInt()
            if (posSec < clampedStart || posSec >= clampedEnd) {
                playerController.seekTo(clampedStart * 1000L)
            }
        }
    }

    fun adjustStartBy(deltaSeconds: Int) {
        val cur = _uiState.value
        updateTrimRange(cur.startSeconds + deltaSeconds, cur.endSeconds)
    }

    fun adjustEndBy(deltaSeconds: Int) {
        val cur = _uiState.value
        updateTrimRange(cur.startSeconds, cur.endSeconds + deltaSeconds)
    }

    fun toggleEditorPlayback() {
        val track = _uiState.value.activeTrack ?: return
        val curPlay = playbackState.value
        if (curPlay.isPlaying && curPlay.activeTag == "editor") {
            playerController.stop(_uiState.value.startSeconds * 1000L)
        } else {
            playerController.playRange(
                uri = track.uri,
                startMs = _uiState.value.startSeconds * 1000L,
                endMs = _uiState.value.endSeconds * 1000L,
                tag = "editor"
            )
        }
    }

    fun seekEditorToSecond(second: Int) {
        val track = _uiState.value.activeTrack ?: return
        val clamped = second.coerceIn(0, track.durationSeconds)
        playerController.seekTo(clamped * 1000L)
    }

    fun stopPlayback() {
        playerController.stop()
    }

    fun selectQuality(quality: AudioQuality) {
        _uiState.update { it.copy(selectedQuality = quality) }
    }

    fun saveTrimmedAudio(onSaved: () -> Unit) {
        val state = _uiState.value
        val track = state.activeTrack ?: return
        if (state.isSaving) return

        playerController.stop()
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }
            runCatching {
                val result = audioProcessor.trimAndSaveAudio(
                    sourceUri = track.uri,
                    sourceDisplayName = track.displayName,
                    startSeconds = state.startSeconds,
                    endSeconds = state.endSeconds,
                    quality = state.selectedQuality
                )
                val insertedId = dao.insertSavedRingtone(
                    SavedRingtoneEntity(
                        fileName = result.fileName,
                        uriString = result.outputUri.toString(),
                        durationSeconds = result.durationSeconds,
                        fileSizeBytes = result.fileSizeBytes,
                        bitrateKbps = result.quality.bitrateKbps,
                        qualityCode = result.quality.code,
                        createdAt = System.currentTimeMillis()
                    )
                )
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        latestSavedId = insertedId,
                        snackbarMessage = "تم حفظ النغمة بنجاح (${result.fileName})"
                    )
                }
                onSaved()
            }.onFailure {
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        snackbarMessage = "حدث خطأ أثناء قص وحفظ الملف الصوتي"
                    )
                }
            }
        }
    }

    fun toggleSavedRingtonePlayback(item: SavedRingtoneEntity) {
        playerController.playFull(Uri.parse(item.uriString), tag = "saved_${item.id}")
    }

    fun deleteSavedRingtone(item: SavedRingtoneEntity) {
        if (playbackState.value.activeTag == "saved_${item.id}") {
            playerController.stop()
        }
        viewModelScope.launch {
            dao.deleteSavedRingtone(item.id)
            _uiState.update { it.copy(snackbarMessage = "تم حذف النغمة من السجل") }
        }
    }

    fun assignAsSystemTone(item: SavedRingtoneEntity, targetType: RingtoneTargetType) {
        val uri = Uri.parse(item.uriString)
        if (!RingtoneSystemSetter.canWriteSystemSettings(appContext)) {
            _uiState.update {
                it.copy(
                    showWriteSettingsDialog = true,
                    pendingAssignment = uri to targetType
                )
            }
            return
        }
        performSystemToneAssignment(uri, targetType)
    }

    fun retryPendingSystemAssignment() {
        val pending = _uiState.value.pendingAssignment ?: return
        _uiState.update { it.copy(showWriteSettingsDialog = false) }
        if (RingtoneSystemSetter.canWriteSystemSettings(appContext)) {
            performSystemToneAssignment(pending.first, pending.second)
            _uiState.update { it.copy(pendingAssignment = null) }
        } else {
            _uiState.update {
                it.copy(
                    pendingAssignment = null,
                    snackbarMessage = "لم يتم تفعيل إذن تعديل إعدادات النظام"
                )
            }
        }
    }

    fun dismissWriteSettingsDialog() {
        _uiState.update { it.copy(showWriteSettingsDialog = false, pendingAssignment = null) }
    }

    private fun performSystemToneAssignment(uri: Uri, targetType: RingtoneTargetType) {
        val ok = RingtoneSystemSetter.setAsDefaultTone(appContext, uri, targetType)
        val msg = if (ok) {
            if (targetType == RingtoneTargetType.RINGTONE) {
                "تم تعيين النغمة كنغمة رنين بنجاح"
            } else {
                "تم تعيين النغمة كإشعار بنجاح"
            }
        } else {
            "تعذر تعيين النغمة، تأكد من صلاحية الملف وإذن الإعدادات"
        }
        _uiState.update { it.copy(snackbarMessage = msg) }
    }

    fun requestExitDialog() {
        _uiState.update { it.copy(showExitDialog = true) }
    }

    fun dismissExitDialog() {
        _uiState.update { it.copy(showExitDialog = false) }
    }

    fun clearSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    override fun onCleared() {
        super.onCleared()
        playerController.release()
    }
}
