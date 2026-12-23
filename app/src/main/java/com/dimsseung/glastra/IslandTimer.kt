package com.dimsseung.glastra

import android.app.Application
import android.os.SystemClock
import android.provider.Settings
import androidx.compose.runtime.*
import androidx.core.content.edit
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay

internal fun islandTime(seconds:Int):String =
    (seconds/60).toString().padStart(2,'0') + ":" + (seconds%60).toString().padStart(2,'0')

// A paused countdown retains subsecond precision. A deadline only belongs to its own boot.
internal data class IslandCountdown(
    val duration:Int=0,
    val deadline:Long=0,
    val paused:Long=0
) {
    fun left(now:Long) = if(deadline==0L) paused else (deadline-now).coerceAtLeast(0)
    fun seconds(now:Long) = ((left(now)+999)/1000).toInt()
    fun pause(now:Long) = if(deadline>now) copy(deadline=0,paused=deadline-now) else this
    fun resume(now:Long) = if(paused>0) copy(deadline=now+paused,paused=0) else this

    fun restored(now:Long,sameBoot:Boolean):IslandCountdown {
        if(duration !in 1..3599) return IslandCountdown()
        val limit=duration*1000L
        if(deadline==0L && paused in 1L..limit) return this
        if(sameBoot && deadline>0 && deadline<=now+limit && paused==0L) return this
        return IslandCountdown()
    }
}

internal class IslandTimer(app:Application) {
    private val prefs=app.getSharedPreferences("live_island",0)
    private val boot=try {
        Settings.Global.getInt(app.contentResolver,Settings.Global.BOOT_COUNT,-1)
    } catch (_: SecurityException) {
        // A restricted device can still run a timer, but cannot validate a saved deadline.
        -1
    }
    var enabled by mutableStateOf(prefs.getBoolean("enabled",false))
        private set
    internal var countdown by mutableStateOf(IslandCountdown(
        prefs.getInt("duration",0),prefs.getLong("deadline",0),prefs.getLong("paused",0)
    ).restored(SystemClock.elapsedRealtime(),boot >= 0 && prefs.getInt("boot",-1)==boot))
        private set
    val durationSeconds get()=countdown.duration
    val running get()=countdown.deadline>SystemClock.elapsedRealtime()
    val finished get()=durationSeconds>0 && remainingSeconds()==0
    fun remainingSeconds()=countdown.seconds(SystemClock.elapsedRealtime())

    fun toggleEnabled() {
        enabled=!enabled
        prefs.edit { putBoolean("enabled",enabled) }
    }
    private fun save(value:IslandCountdown) {
        if(value==countdown) return
        countdown=value
        prefs.edit {
            putInt("duration",value.duration)
            putLong("deadline",value.deadline)
            putLong("paused",value.paused)
            putInt("boot",boot)
        }
    }
    fun start(seconds:Int) {
        if(seconds in 1..3599) save(IslandCountdown(seconds,SystemClock.elapsedRealtime()+seconds*1000L))
    }
    fun pause()=save(countdown.pause(SystemClock.elapsedRealtime()))
    fun resume()=save(countdown.resume(SystemClock.elapsedRealtime()))
    fun reset()=save(IslandCountdown())
}

@Composable internal fun rememberTimerSeconds(timer:IslandTimer):Int {
    val state=timer.countdown
    val owner=LocalLifecycleOwner.current
    var seconds by remember(state) { mutableIntStateOf(timer.remainingSeconds()) }
    if(state.deadline>0L) LaunchedEffect(state,owner) {
        owner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while(true) {
                val now=SystemClock.elapsedRealtime()
                seconds=state.seconds(now)
                if(seconds==0) break
                delay((state.left(now)-1)%1000+1)
            }
        }
    }
    return seconds
}
