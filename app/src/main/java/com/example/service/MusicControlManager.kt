package com.example.service

import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.net.Uri
import android.os.SystemClock
import android.provider.OpenableColumns
import android.view.KeyEvent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class MusicState(
    val isLocalPlaying: Boolean = false,
    val isSystemMusicActive: Boolean = false,
    val currentTrackTitle: String = "System Media Control",
    val localTrackUri: Uri? = null,
    val volumePercent: Int = 60,
    val statusNote: String = "Ready"
)

class MusicControlManager(private val context: Context) {

    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private var mediaPlayer: MediaPlayer? = null

    private val _state = MutableStateFlow(MusicState())
    val state: StateFlow<MusicState> = _state.asStateFlow()

    init {
        refreshState()
    }

    fun refreshState() {
        _state.value = readCurrentState(_state.value)
    }

    private fun readCurrentState(base: MusicState = _state.value): MusicState {
        val current = runCatching { audioManager.getStreamVolume(AudioManager.STREAM_MUSIC) }.getOrDefault(6)
        val max = runCatching { audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC) }.getOrDefault(10).coerceAtLeast(1)
        val pct = (current * 100) / max
        val localPlaying = try {
            mediaPlayer?.isPlaying == true
        } catch (_: Exception) {
            false
        }
        val sysActive = runCatching { audioManager.isMusicActive }.getOrDefault(false)
        return base.copy(
            isLocalPlaying = localPlaying,
            isSystemMusicActive = sysActive,
            volumePercent = pct
        )
    }

    fun loadLocalAudioTrack(uri: Uri) {
        try {
            releaseLocalPlayer()
            val title = queryDisplayName(uri) ?: "Local Audio Track"
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                setDataSource(context, uri)
                setOnCompletionListener {
                    _state.value = _state.value.copy(
                        isLocalPlaying = false,
                        statusNote = "Track completed"
                    )
                }
                prepare()
                start()
            }
            mediaPlayer = mp
            _state.value = readCurrentState().copy(
                isLocalPlaying = true,
                currentTrackTitle = title,
                localTrackUri = uri,
                statusNote = "Playing local audio"
            )
        } catch (e: Exception) {
            _state.value = _state.value.copy(
                isLocalPlaying = false,
                statusNote = "Audio error: ${e.localizedMessage ?: "Unable to play"}"
            )
        }
    }

    fun togglePlayPause(): String {
        val mp = mediaPlayer
        if (mp != null) {
            return try {
                if (mp.isPlaying) {
                    mp.pause()
                    _state.value = readCurrentState().copy(
                        isLocalPlaying = false,
                        statusNote = "Paused"
                    )
                    "Paused ${_state.value.currentTrackTitle}"
                } else {
                    mp.start()
                    _state.value = readCurrentState().copy(
                        isLocalPlaying = true,
                        statusNote = "Playing"
                    )
                    "Resumed ${_state.value.currentTrackTitle}"
                }
            } catch (_: Exception) {
                dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
                "Toggled system media playback"
            }
        }
        dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
        _state.value = readCurrentState().copy(statusNote = "Play / Pause dispatched")
        return "Dispatched Play/Pause to active music player"
    }

    fun nextTrack(): String {
        dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_NEXT)
        _state.value = readCurrentState().copy(statusNote = "Next track signal sent")
        return "Skipped to next track"
    }

    fun previousTrack(): String {
        dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_PREVIOUS)
        _state.value = readCurrentState().copy(statusNote = "Previous track signal sent")
        return "Returned to previous track"
    }

    fun adjustVolume(deltaPercent: Int) {
        val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val current = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
        val step = if (deltaPercent > 0) 1 else -1
        val next = (current + step).coerceIn(0, max)
        audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, next, 0)
        _state.value = readCurrentState().copy(statusNote = "Volume ${(next * 100) / max}%")
    }

    fun setVolumePercent(percent: Int) {
        val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val target = ((percent.coerceIn(0, 100) / 100f) * max).toInt().coerceIn(0, max)
        audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0)
        _state.value = readCurrentState().copy(statusNote = "Volume $percent%")
    }

    fun openDeviceMusicApp(): Boolean {
        return try {
            val intent = Intent.makeMainSelectorActivity(
                Intent.ACTION_MAIN,
                Intent.CATEGORY_APP_MUSIC
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun dispatchMediaKey(keyCode: Int) {
        val now = SystemClock.uptimeMillis()
        audioManager.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, keyCode, 0))
        audioManager.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_UP, keyCode, 0))
    }

    private fun queryDisplayName(uri: Uri): String? {
        return try {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) cursor.getString(0) else null
                }
        } catch (_: Exception) {
            null
        }
    }

    fun releaseLocalPlayer() {
        try {
            mediaPlayer?.stop()
        } catch (_: Exception) {
        }
        try {
            mediaPlayer?.release()
        } catch (_: Exception) {
        }
        mediaPlayer = null
    }
}
