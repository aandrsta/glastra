package com.dimsseung.glastra

import android.media.AudioManager
import android.media.AudioPlaybackConfiguration
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.KeyEvent
import androidx.compose.runtime.*
import androidx.lifecycle.compose.LifecycleResumeEffect

// The island only needs playback, never the network, camera or display observers.
@Composable
internal fun rememberMediaControls(activity: HomeActivity): MediaControls {
    val controls = remember(activity) { MediaControls(activity) }
    LifecycleResumeEffect(controls) {
        val stop = controls.observe()
        onPauseOrDispose { stop() }
    }
    return controls
}

internal class MediaControls(private val activity: HomeActivity) {
    private val audio = activity.getSystemService(AudioManager::class.java)
    var playing by mutableStateOf(false)
        private set

    fun observe(): () -> Unit {
        var listening = true
        fun refresh() {
            if (listening) playing = runCatching { audio.isMusicActive }.getOrDefault(false)
        }
        val callback = object : AudioManager.AudioPlaybackCallback() {
            override fun onPlaybackConfigChanged(configs: List<AudioPlaybackConfiguration>) = refresh()
        }
        val registered = runCatching {
            audio.registerAudioPlaybackCallback(callback, Handler(Looper.getMainLooper()))
        }.isSuccess
        refresh()
        return {
            listening = false
            if (registered) runCatching { audio.unregisterAudioPlaybackCallback(callback) }
        }
    }

    fun media(keyCode: Int) {
        if (!allowedMediaKey(keyCode)) return
        runCatching {
            val now = SystemClock.uptimeMillis()
            audio.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, keyCode, 0))
            audio.dispatchMediaKeyEvent(KeyEvent(now, SystemClock.uptimeMillis(), KeyEvent.ACTION_UP, keyCode, 0))
        }.onFailure { activity.vm.toast("Kontrol media tidak tersedia") }
    }
}
