package com.dimsseung.glastra

import android.app.PendingIntent
import android.app.StatusBarManager
import android.content.ComponentName
import android.content.Intent
import android.graphics.drawable.Icon
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import android.widget.Toast

internal fun HomeActivity.requestControlTile() {
    val app = applicationContext
    val fallback = "Tambahkan Pusat Kontrol dari editor panel cepat Android."
    runCatching {
        getSystemService(StatusBarManager::class.java).requestAddTileService(
            ComponentName(this, ControlTileService::class.java),
            getString(R.string.control_center), Icon.createWithResource(this, R.drawable.ic_controls),
            mainExecutor
        ) { result ->
            val text = when (result) {
                StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ADDED -> "Pusat Kontrol ditambahkan"
                StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ALREADY_ADDED -> "Pusat Kontrol sudah ada di panel cepat"
                StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_NOT_ADDED -> return@requestAddTileService
                else -> fallback
            }
            Toast.makeText(app, text, Toast.LENGTH_SHORT).show()
        }
    }.onFailure { vm.toast(fallback) }
}

class ControlTileService : TileService() {
    companion object {
        const val OPEN = "com.dimsseung.glastra.CONTROLS"
    }

    override fun onStartListening() {
        super.onStartListening()
        qsTile?.apply {
            state = Tile.STATE_INACTIVE
            updateTile()
        }
    }

    override fun onClick() {
        super.onClick()
        if (isLocked) unlockAndRun { openControls() } else openControls()
    }

    private fun openControls() {
        val intent = Intent(this, HomeActivity::class.java)
            .setAction(OPEN).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (Build.VERSION.SDK_INT >= 34) {
            startActivityAndCollapse(PendingIntent.getActivity(this, 0, intent, PendingIntent.FLAG_IMMUTABLE))
        } else {
            openOnAndroid13(intent)
        }
    }

    // The PendingIntent overload does not exist on API 33. Never call this on API 34+.
    @android.annotation.SuppressLint("StartActivityAndCollapseDeprecated")
    @Suppress("DEPRECATION")
    private fun openOnAndroid13(intent: Intent) {
        startActivityAndCollapse(intent)
    }
}
