package com.dimsseung.glasstra

import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageEventsQuery
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.os.Build
import android.os.Process
import android.provider.Settings
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.core.content.edit
import androidx.core.net.toUri
import androidx.lifecycle.compose.LifecycleResumeEffect
import kotlinx.coroutines.*

private const val SMART = "smartProfiles"

internal data class AppBarProfile(val ink: BarInk, val geometry: BarAdjustment)

internal fun profileFor(values: Map<String, *>, pkg: String): AppBarProfile {
    val ink = BarInk.entries.firstOrNull { it.name == values["appInk:$pkg"] } ?: BarInk.Auto
    return AppBarProfile(ink, BarAdjustment(values["size:$pkg"] as? Int, values["shift:$pkg"] as? Int,Details.load(values["detail:$pkg"] as? String)))
}

private fun hasAccess(context: Context): Boolean = runCatching {
    context.getSystemService(AppOpsManager::class.java).checkOpNoThrow(
        AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName
    ) == AppOpsManager.MODE_ALLOWED
}.getOrDefault(false)

@Composable internal fun SmartSettings(activity: HomeActivity) {
    val prefs = remember(activity) { activity.getSharedPreferences("global_bar", Context.MODE_PRIVATE) }
    var enabled by remember { mutableStateOf(prefs.getBoolean(SMART, false)) }
    var allowed by remember { mutableStateOf(false) }
    LifecycleResumeEffect(Unit, lifecycleOwner = activity) {
        allowed = hasAccess(activity)
        onPauseOrDispose {}
    }
    Setting("Smart Adaptive", enabled.mark()) {
        enabled = !enabled
        prefs.edit { putBoolean(SMART, enabled) }
    }
    if (enabled) {
        if (!allowed) Setting("Akses penggunaan", "Buka izin") {
            runCatching {
                activity.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS,
                    "package:${activity.packageName}".toUri()))
            }.recoverCatching { activity.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)) }
                .onFailure { activity.vm.toast("Buka Akses penggunaan di Pengaturan Android") }
        }
        TextLine(if (allowed)
            "Profil diperiksa saat bilah muncul kembali. Perpindahan lewat Recents saat bilah tetap terlihat dapat terlewat."
            else "Izin opsional ini memberi akses ke riwayat penggunaan. Glasstra hanya memeriksa perpindahan aplikasi terbaru tanpa menyimpan riwayat atau membaca layar.",
            34,450,White.copy(.84f),Modifier.padding(20.u),lines=6)
    }
}

// Runs only while the portrait overlay is attached and the status bar is visible.
internal suspend fun watchProfiles(context: Context, prefs: SharedPreferences, apply: (AppBarProfile?) -> Unit) {
    if (!prefs.getBoolean(SMART, false)) return
    val profiles = prefs.all.filterKeys {
        it.startsWith("appInk:") || it.startsWith("size:") || it.startsWith("shift:") || it.startsWith("detail:")
    }
    if (profiles.isEmpty()) return
    val manager = context.getSystemService(UsageStatsManager::class.java)
    var since = System.currentTimeMillis() - 10_000
    // A bounded verification after the overlay becomes visible. No idle polling.
    for (settle in listOf(0L,450L,1050L)) {
        delay(settle)
        val now = System.currentTimeMillis()
        val start = since.coerceIn(now - 10_000, now - 1)
        val result = withContext(Dispatchers.IO) {
            runCatching {
                check(hasAccess(context))
                val resumed = UsageEvents.Event.ACTIVITY_RESUMED
                val events = if (Build.VERSION.SDK_INT >= 35) {
                    manager.queryEvents(UsageEventsQuery.Builder(start, now).setEventTypes(resumed).build())
                } else manager.queryEvents(start, now)
                val event = UsageEvents.Event()
                var latest: String? = null
                while (events != null && events.hasNextEvent()) {
                    events.getNextEvent(event)
                    if (event.eventType == resumed) latest = event.packageName
                }
                latest?.let { profileFor(profiles, it) }
            }
        }
        if (result.isFailure) {
            apply(null)
            return
        }
        result.getOrNull()?.let { apply(it) }
        since = now - 500

    }
}
