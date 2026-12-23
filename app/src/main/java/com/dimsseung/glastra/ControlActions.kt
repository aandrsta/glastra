package com.dimsseung.glastra

import android.app.AlertDialog
import android.content.*
import android.database.ContentObserver
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.*
import android.net.wifi.WifiManager
import android.os.*
import android.provider.MediaStore
import android.provider.Settings
import android.view.KeyEvent
import androidx.compose.runtime.*
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

internal enum class Control {
    Wifi, Bluetooth, Airplane, Network, Saver, Torch, Calculator, Camera, Settings
}

internal enum class BrightnessAccess { Display, Adaptive, Request, Manual }

internal fun brightnessAccess(mode: Int, raw: Int, canWrite: Boolean): BrightnessAccess = when {
    mode == Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC -> BrightnessAccess.Adaptive
    mode != Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL || raw !in 0..255 -> BrightnessAccess.Display
    !canWrite -> BrightnessAccess.Request
    else -> BrightnessAccess.Manual
}

internal fun controlLevel(fraction: Float, min: Int, max: Int): Int? {
    if (!fraction.isFinite() || max <= min) return null
    return min + (fraction.coerceIn(0f, 1f) * (max - min)).roundToInt()
}

internal fun allowedMediaKey(key: Int) = when (key) {
    KeyEvent.KEYCODE_MEDIA_PREVIOUS, KeyEvent.KEYCODE_MEDIA_NEXT,
    KeyEvent.KEYCODE_MEDIA_PLAY, KeyEvent.KEYCODE_MEDIA_PAUSE,
    KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE -> true
    else -> false
}

@Composable
internal fun rememberControlActions(activity: HomeActivity): ControlActions {
    val actions = remember(activity) { ControlActions(activity) }
    LifecycleResumeEffect(actions) {
        val stop = actions.observe()
        onPauseOrDispose { stop() }
    }
    return actions
}

internal class ControlActions(private val activity: HomeActivity) {
    private val resolver = activity.contentResolver
    private val audio = activity.getSystemService(AudioManager::class.java)
    private val camera = activity.getSystemService(CameraManager::class.java)
    private val network = activity.getSystemService(ConnectivityManager::class.java)
    private val wifi = activity.applicationContext.getSystemService(WifiManager::class.java)
    private val power = activity.getSystemService(PowerManager::class.java)
    private val main = Handler(Looper.getMainLooper())
    private val packageUri = Uri.fromParts("package", activity.packageName, null)
    private var dialog: AlertDialog? = null
    private var wifiOn by mutableStateOf<Boolean?>(null)
    private var airplane by mutableStateOf<Boolean?>(null)
    private var saver by mutableStateOf<Boolean?>(null)
    private var internet by mutableStateOf<String?>(null)
    private var torch by mutableStateOf<Boolean?>(null)
    private var flashId: String? = null
    private var access by mutableStateOf(BrightnessAccess.Display)
    private var brightnessLevel by mutableFloatStateOf(0f)
    private var volumeLevel by mutableFloatStateOf(0f)
    val brightness get() = brightnessLevel
    val volume get() = volumeLevel
    val brightnessWritable get() = access == BrightnessAccess.Manual
    val brightnessHint get() = when (access) {
        BrightnessAccess.Adaptive -> "Atur kecerahan adaptif"
        BrightnessAccess.Display -> "Setelan layar"
        BrightnessAccess.Request -> "Izinkan perubahan setelan"
        BrightnessAccess.Manual -> ""
    }

    fun label(control: Control) = when (control) {
        Control.Wifi -> "Wi-Fi"
        Control.Bluetooth -> "Bluetooth"
        Control.Airplane -> "Pesawat"
        Control.Network -> "Internet"
        Control.Saver -> "Hemat daya"
        Control.Torch -> "Senter"
        Control.Calculator -> "Kalkulator"
        Control.Camera -> "Kamera"
        Control.Settings -> "Setelan"
    }

    private fun state(control: Control): Boolean? = when (control) {
        Control.Wifi -> wifiOn
        Control.Airplane -> airplane
        Control.Saver -> saver
        Control.Torch -> torch
        Control.Network -> internet != null
        else -> null
    }

    fun active(control: Control) = state(control) == true

    fun detail(control: Control): String = when (control) {
        Control.Network -> internet ?: "Atur"
        Control.Calculator, Control.Camera, Control.Settings -> "Buka"
        else -> when (state(control)) {
            true -> "Aktif"
            false -> "Mati"
            null -> if (control != Control.Torch) "Atur" else "Tak tersedia"
        }
    }

    private fun open(vararg options: Intent?) {
        for (intent in options) {
            if (intent != null && runCatching { activity.startActivity(intent) }.isSuccess) return
        }
        activity.vm.toast("Tidak dapat membuka aplikasi ini")
    }

    private fun launch(pkg: String) = runCatching {
        activity.packageManager.getLaunchIntentForPackage(pkg)
    }.getOrNull()

    fun run(control: Control) {
        when (control) {
            Control.Wifi -> open(Intent(Settings.Panel.ACTION_WIFI), Intent(Settings.ACTION_WIFI_SETTINGS), Intent(Settings.ACTION_SETTINGS))
            Control.Network -> open(Intent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY), Intent(Settings.ACTION_WIRELESS_SETTINGS), Intent(Settings.ACTION_SETTINGS))
            Control.Airplane -> open(Intent(Settings.ACTION_AIRPLANE_MODE_SETTINGS), Intent(Settings.ACTION_WIRELESS_SETTINGS), Intent(Settings.ACTION_SETTINGS))
            Control.Bluetooth -> open(Intent(Settings.ACTION_BLUETOOTH_SETTINGS), Intent(Settings.ACTION_SETTINGS))
            Control.Saver -> open(Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS), Intent(Settings.ACTION_SETTINGS))
            Control.Settings -> open(Intent(Settings.ACTION_SETTINGS))
            Control.Calculator -> open(launch("com.sec.android.app.popupcalculator"),
                Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_CALCULATOR),
                launch("com.google.android.calculator"), launch("com.android.calculator2"))
            Control.Camera -> open(launch("com.sec.android.app.camera"),
                Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA), launch("com.google.android.GoogleCamera"))
            Control.Torch -> toggleTorch()
        }
    }

    private fun explain(title: String, message: String, action: () -> Unit) {
        dialog?.dismiss()
        dialog = AlertDialog.Builder(activity).setTitle(title).setMessage(message)
            .setNegativeButton("Batal", null)
            .setNeutralButton("Tampilan") { _, _ -> open(Intent(Settings.ACTION_DISPLAY_SETTINGS)) }
            .setPositiveButton("Buka setelan") { _, _ -> action() }.show()
    }

    private fun refreshDisplay() {
        val mode = Settings.System.getInt(resolver, Settings.System.SCREEN_BRIGHTNESS_MODE, -1)
        val raw = Settings.System.getInt(resolver, Settings.System.SCREEN_BRIGHTNESS, -1)
        brightnessLevel = (raw / 255f).coerceIn(0f, 1f)
        access = brightnessAccess(mode, raw, Settings.System.canWrite(activity))
    }

    fun openBrightness() {
        refreshDisplay()
        val display = Intent(Settings.ACTION_DISPLAY_SETTINGS)
        if (access == BrightnessAccess.Request) {
            explain("Kecerahan layar", "Izinkan Glastra mengubah setelan sistem untuk mengatur kecerahan manual saat penggeser dilepas.") {
                open(Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, packageUri), display, Intent(Settings.ACTION_SETTINGS))
            }
        } else open(display, Intent(Settings.ACTION_SETTINGS))
    }

    fun setBrightness(fraction: Float) {
        val level = controlLevel(fraction, 0, 255) ?: return
        refreshDisplay()
        if (!brightnessWritable || !runCatching {
            Settings.System.putInt(resolver, Settings.System.SCREEN_BRIGHTNESS, level.coerceAtLeast(1))
        }.getOrDefault(false)) activity.vm.toast("Atur kecerahan melalui setelan layar")
        refreshDisplay()
    }

    private fun refreshAudio() {
        val stream = AudioManager.STREAM_MUSIC
        val min = audio.getStreamMinVolume(stream)
        val range = audio.getStreamMaxVolume(stream) - min
        volumeLevel = ((audio.getStreamVolume(stream) - min) / range.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
    }

    fun setVolume(fraction: Float) {
        val stream = AudioManager.STREAM_MUSIC
        runCatching {
            val level = controlLevel(fraction, audio.getStreamMinVolume(stream), audio.getStreamMaxVolume(stream))
            if (audio.isVolumeFixed || level == null) open(Intent(Settings.Panel.ACTION_VOLUME), Intent(Settings.ACTION_SOUND_SETTINGS))
            else audio.setStreamVolume(stream, level, 0)
        }.onFailure { open(Intent(Settings.Panel.ACTION_VOLUME), Intent(Settings.ACTION_SOUND_SETTINGS)) }
        refreshAudio()
    }

    fun openPlayer() = open(Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_MUSIC),
        launch("com.sec.android.app.music"), launch("com.google.android.apps.youtube.music"))

    fun openSoundPanel() = open(Intent(Settings.Panel.ACTION_VOLUME), Intent(Settings.ACTION_SOUND_SETTINGS))

    private fun toggleTorch() {
        val id = flashId
        val on = torch
        if (id == null || on == null) {
            activity.vm.toast("Senter tidak tersedia. Coba panel cepat Android.")
            return
        }
        runCatching { camera.setTorchMode(id, !on) }
            .onFailure { activity.vm.toast("Senter tidak tersedia. Coba panel cepat Android.") }
    }

    private fun refreshRadios() {
        wifiOn = runCatching { wifi.isWifiEnabled }.getOrNull()
        saver = runCatching { power.isPowerSaveMode }.getOrNull()
        airplane = Settings.Global.getInt(resolver, Settings.Global.AIRPLANE_MODE_ON, -1)
            .takeIf { it in 0..1 }?.let { it == 1 }
    }

    private fun updateInternet(caps: NetworkCapabilities?) {
        internet = when {
            caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) != true -> null
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Seluler"
            else -> "Terhubung"
        }
    }

    fun observe(): () -> Unit {
        var visible = true
        val radios = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                if (visible) refreshRadios()
            }
        }
        val connections = object : ConnectivityManager.NetworkCallback() {
            override fun onCapabilitiesChanged(n: Network, caps: NetworkCapabilities) {
                if (visible) updateInternet(caps)
            }
            override fun onLost(n: Network) {
                if (visible) updateInternet(null)
            }
        }
        val settings = object : ContentObserver(main) {
            override fun onChange(selfChange: Boolean) {
                if (visible) {
                    refreshDisplay()
                    refreshAudio()
                }
            }
        }
        val flash = object : CameraManager.TorchCallback() {
            override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
                if (visible && flashId == cameraId) torch = enabled
            }
            override fun onTorchModeUnavailable(cameraId: String) {
                if (visible && flashId == cameraId) torch = null
            }
        }
        runCatching {
            activity.registerReceiver(radios, IntentFilter(Intent.ACTION_AIRPLANE_MODE_CHANGED).apply {
                addAction(WifiManager.WIFI_STATE_CHANGED_ACTION)
                addAction(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED)
            }, Context.RECEIVER_NOT_EXPORTED)
        }
        runCatching { network.registerDefaultNetworkCallback(connections, main) }
        runCatching { resolver.registerContentObserver(Settings.System.CONTENT_URI, true, settings) }
        refreshRadios()
        updateInternet(runCatching { network.getNetworkCapabilities(network.activeNetwork) }.getOrNull())
        refreshAudio()
        refreshDisplay()
        torch = null
        val discovery = activity.lifecycleScope.launch {
            flashId = withContext(Dispatchers.IO) {
                runCatching {
                    camera.cameraIdList.firstOrNull { id ->
                        val info = camera.getCameraCharacteristics(id)
                        info[CameraCharacteristics.FLASH_INFO_AVAILABLE] == true &&
                            info[CameraCharacteristics.LENS_FACING] == CameraCharacteristics.LENS_FACING_BACK
                    }
                }.getOrNull()
            }
            if (visible && flashId != null) runCatching { camera.registerTorchCallback(flash, main) }
        }
        return {
            visible = false
            discovery.cancel()
            dialog?.dismiss()
            dialog = null
            runCatching { activity.unregisterReceiver(radios) }
            runCatching { network.unregisterNetworkCallback(connections) }
            runCatching { resolver.unregisterContentObserver(settings) }
            if (flashId != null) runCatching { camera.unregisterTorchCallback(flash) }
            flashId = null
        }
    }
}
