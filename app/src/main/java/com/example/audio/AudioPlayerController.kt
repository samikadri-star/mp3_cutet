package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class PlaybackState(
    val isPlaying: Boolean = false,
    val activeTag: String? = null,
    val currentPositionMs: Long = 0L
)

class AudioPlayerController(
    private val context: Context,
    private val scope: CoroutineScope
) {
    private var mediaPlayer: MediaPlayer? = null
    private var progressJob: Job? = null

    private val _state = MutableStateFlow(PlaybackState())
    val state: StateFlow<PlaybackState> = _state.asStateFlow()

    fun playRange(uri: Uri, startMs: Long, endMs: Long, tag: String = "editor") {
        stop()
        try {
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .build()
                )
                setDataSource(context, uri)
                prepare()
                val safeStart = startMs.toInt().coerceIn(0, (duration - 200).coerceAtLeast(0))
                seekTo(safeStart)
                start()
            }
            mediaPlayer = mp
            _state.value = PlaybackState(
                isPlaying = true,
                activeTag = tag,
                currentPositionMs = startMs
            )

            progressJob = scope.launch(Dispatchers.Main) {
                while (mediaPlayer === mp && mp.isPlaying) {
                    val pos = mp.currentPosition.toLong()
                    _state.value = PlaybackState(
                        isPlaying = true,
                        activeTag = tag,
                        currentPositionMs = pos
                    )
                    if (endMs > startMs && pos >= endMs) {
                        stop(resetPositionMs = startMs)
                        break
                    }
                    delay(50L)
                }
            }

            mp.setOnCompletionListener {
                stop(resetPositionMs = startMs)
            }
        } catch (_: Exception) {
            stop(resetPositionMs = startMs)
        }
    }

    fun playFull(uri: Uri, tag: String) {
        if (_state.value.isPlaying && _state.value.activeTag == tag) {
            stop()
            return
        }
        stop()
        try {
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .build()
                )
                setDataSource(context, uri)
                prepare()
                start()
            }
            mediaPlayer = mp
            _state.value = PlaybackState(isPlaying = true, activeTag = tag, currentPositionMs = 0L)

            progressJob = scope.launch(Dispatchers.Main) {
                while (mediaPlayer === mp && mp.isPlaying) {
                    _state.value = PlaybackState(
                        isPlaying = true,
                        activeTag = tag,
                        currentPositionMs = mp.currentPosition.toLong()
                    )
                    delay(80L)
                }
            }
            mp.setOnCompletionListener {
                stop(resetPositionMs = 0L)
            }
        } catch (_: Exception) {
            stop(resetPositionMs = 0L)
        }
    }

    fun seekTo(positionMs: Long) {
        runCatching {
            mediaPlayer?.seekTo(positionMs.toInt().coerceAtLeast(0))
            _state.value = _state.value.copy(currentPositionMs = positionMs.coerceAtLeast(0L))
        }
    }

    fun stop(resetPositionMs: Long? = null) {
        progressJob?.cancel()
        progressJob = null
        mediaPlayer?.let { mp ->
            runCatching {
                if (mp.isPlaying) mp.stop()
                mp.release()
            }
        }
        mediaPlayer = null
        _state.value = PlaybackState(
            isPlaying = false,
            activeTag = null,
            currentPositionMs = resetPositionMs ?: _state.value.currentPositionMs
        )
    }

    fun release() {
        stop(0L)
    }
}
