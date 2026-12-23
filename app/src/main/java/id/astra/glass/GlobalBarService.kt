package com.dimsseung.glasstra

import android.app.*
import android.content.*
import android.content.res.Configuration
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.input.InputManager
import android.os.IBinder
import android.os.PowerManager
import android.provider.Settings
import android.view.Display
import android.view.Gravity
import android.view.WindowInsets as SystemInsets
import android.view.WindowManager
import android.view.WindowManager.LayoutParams
import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.core.content.edit
import androidx.lifecycle.*
import androidx.savedstate.*
import java.io.FileDescriptor
import java.io.PrintWriter

class GlobalBarService : Service(), LifecycleOwner, SavedStateRegistryOwner {
    companion object {
        const val OPEN = "com.dimsseung.glasstra.GLOBAL_BAR"
        private const val STOP = "com.dimsseung.glasstra.STOP_BAR"
        private const val CHANNEL = "global_bar"
        private const val ID = 301
        private fun prefs(c: Context) = c.getSharedPreferences(CHANNEL, Context.MODE_PRIVATE)
        private var instance: GlobalBarService? = null
        internal var checkTheme by mutableStateOf<Boolean?>(null)
        private var launchInk by mutableStateOf(BarInk.Auto)

        private var adjustment by mutableStateOf(BarAdjustment())
        fun launched(ink: BarInk, geometry: BarAdjustment) {
            if (running) {
                launchInk = ink
                adjustment = geometry
            }
        }

        var homeVisible = false
            set(value) {
                field = value
                if (value) launchInk = BarInk.Auto
                if (value) adjustment = BarAdjustment()
                instance?.refresh()
            }
        var running by mutableStateOf(false)
            private set
        var allowed by mutableStateOf(false)
            private set
        var options by mutableStateOf(BarOptions())
            private set

        fun update(c: Context, o: BarOptions) {
            options = o
            prefs(c).edit {
                putString("detail",o.detail.encode())
                putBoolean("clock", o.clock)
                putBoolean("wifi", o.wifi)
                putBoolean("cell", o.cell)
                putBoolean("percent", o.percent)
                putBoolean("followHome", o.followHome)
                putBoolean("homeHeight", o.homeHeight)
                putBoolean("systemHeightOnHome", o.systemHeightOnHome)
                putInt("indicatorSize", o.indicatorSize.percent)
                if (o.shift == null) remove("shift") else putInt("shift", o.shift)
                putString("ink", o.ink.name)
                putInt("margin", o.inset)
            }
        }

        private fun load(c: Context) {
            allowed = Settings.canDrawOverlays(c)
            val p = prefs(c)
            options = BarOptions(
                detail = Details.load(p.getString("detail",null)),
                clock = p.getBoolean("clock", false), wifi = p.getBoolean("wifi", false),
                cell = p.getBoolean("cell", false), percent = p.getBoolean("percent", true),
                followHome = p.getBoolean("followHome", false),
                homeHeight = p.getBoolean("homeHeight", false),
                shift = p.getInt("shift", 0).takeIf { p.contains("shift") },
                systemHeightOnHome = p.getBoolean("systemHeightOnHome", false),
                indicatorSize = IndicatorSize.fromPercent(p.getInt("indicatorSize", IndicatorSize.Compact.percent)),
                ink = BarInk.entries.firstOrNull { it.name == p.getString("ink", null) } ?: BarInk.Auto,
                margin = p.getInt("margin", 240)
            )
        }

        fun resumeIfEnabled(c: Context) {
            load(c)
            if (prefs(c).getBoolean("enabled", false) && (!running || !allowed)) enable(c, allowed)
        }

        fun enable(c: Context, on: Boolean) {
            allowed = Settings.canDrawOverlays(c)
            val start = on && allowed
            prefs(c).edit { putBoolean("enabled", start) }
            val service = Intent(c, GlobalBarService::class.java)
            if (!start) {
                c.stopService(service)
                return
            }
            runCatching { c.startForegroundService(service) }.onFailure { failed(c) }
        }

        private fun failed(c: Context) {
            prefs(c).edit { putBoolean("enabled", false) }
            Toast.makeText(c, "Bilah gagal dimulai. Periksa izin tampil di atas aplikasi lain.", Toast.LENGTH_LONG).show()
        }
    }

    private val registry = LifecycleRegistry(this)
    override val lifecycle: Lifecycle get() = registry
    private val saved = SavedStateRegistryController.create(this)
    override val savedStateRegistry: SavedStateRegistry get() = saved.savedStateRegistry
    private val context by lazy {
        val display = getSystemService(DisplayManager::class.java).getDisplay(Display.DEFAULT_DISPLAY)
        createDisplayContext(display).createWindowContext(LayoutParams.TYPE_APPLICATION_OVERLAY, null)
    }
    private val windows by lazy { context.getSystemService(WindowManager::class.java) }
    private var view: ComposeView? = null
    private var drawing = false
    private var night by mutableStateOf(false)
    private var detected by mutableStateOf<AppBarProfile?>(null)
    private val geometry get() = detected?.geometry ?: adjustment
    private val effectiveInk get() = options.ink.forLaunch(detected?.ink ?: launchInk)
    private val backgroundDark get() = checkTheme ?: night
    private val useDarkInk get() = effectiveInk.darkInk(backgroundDark)
    private val screen = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action == Intent.ACTION_SCREEN_OFF) detach() else refresh()
        }
    }

    override fun onCreate() {
        super.onCreate()
        night = resources.configuration.isNightModeActive
        saved.performAttach()
        saved.performRestore(null)
        registry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
        registerReceiver(screen, IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_USER_PRESENT)
        }, RECEIVER_NOT_EXPORTED)
        instance = this
    }

    private fun notification(): Notification {
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(NotificationChannel(CHANNEL, "Bilah lintas aplikasi",
            NotificationManager.IMPORTANCE_LOW))
        val open = PendingIntent.getActivity(this, 0,
            Intent(this, HomeActivity::class.java).setAction(OPEN), PendingIntent.FLAG_IMMUTABLE)
        val stop = PendingIntent.getService(this, 1,
            Intent(this, GlobalBarService::class.java).setAction(STOP), PendingIntent.FLAG_IMMUTABLE)
        return Notification.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_status).setOngoing(true)
            .setContentTitle("Bilah GlassOS aktif").setContentText("Ketuk untuk mengatur indikator")
            .setContentIntent(open)
            .addAction(Notification.Action.Builder(null, "Matikan", stop).build()).build()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        load(this)
        if (intent?.action == STOP || !allowed || !prefs(this).getBoolean("enabled", false)) {
            enable(this, false)
            return START_NOT_STICKY
        }
        try {
            startForeground(ID, notification())
        } catch (e: RuntimeException) {
            failed(this)
            stopSelf()
            return START_NOT_STICKY
        }
        running = true
        refresh()
        return START_STICKY
    }

    private fun params(): LayoutParams {
        val metrics = windows.currentWindowMetrics
        val top = metrics.windowInsets
            .getInsetsIgnoringVisibility(SystemInsets.Type.statusBars()).top
        val cutout = metrics.windowInsets.getInsetsIgnoringVisibility(SystemInsets.Type.displayCutout()).top
        val height = if (top > 0) top else (resources.displayMetrics.density * 24).toInt()
        val frame = geometry.applyTo(options).frame(metrics.bounds.width(), metrics.bounds.height(), height, cutout)
        return LayoutParams(LayoutParams.MATCH_PARENT, frame.height, LayoutParams.TYPE_APPLICATION_OVERLAY,
            LayoutParams.FLAG_NOT_TOUCHABLE or LayoutParams.FLAG_NOT_FOCUSABLE or
                LayoutParams.FLAG_LAYOUT_IN_SCREEN, PixelFormat.TRANSLUCENT).apply {
            title = "GlassOS Global"
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            y = frame.y
            setFitInsetsTypes(0)
            layoutInDisplayCutoutMode = LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
            // Leave touches available to the window behind us on Android 12+.
            alpha = minOf(.8f, getSystemService(InputManager::class.java).maximumObscuringOpacityForTouch)
        }
    }

    @OptIn(ExperimentalLayoutApi::class)
    private fun refresh() {
        if (!running) return
        if (!showOverlay(homeVisible, getSystemService(PowerManager::class.java).isInteractive,
                getSystemService(KeyguardManager::class.java).isKeyguardLocked,
                resources.configuration.orientation == Configuration.ORIENTATION_PORTRAIT)) {
            detach()
            return
        }
        if (!Settings.canDrawOverlays(this)) {
            enable(this, false)
            return
        }
        try {
            val params = params()
            view?.let { windows.updateViewLayout(it, params); return }
            val percent = getSharedPreferences("layout1", MODE_PRIVATE).getBoolean("percent", false)
            val bar = ComposeView(context).apply {
                setViewTreeLifecycleOwner(this@GlobalBarService)
                setViewTreeSavedStateRegistryOwner(this@GlobalBarService)
                setContent {
                    val visible = WindowInsets.areStatusBarsVisible
                    SideEffect { drawing = visible }
                    if (visible) {
                        LaunchedEffect(Unit) {
                            watchProfiles(this@GlobalBarService, prefs(this@GlobalBarService)) { profile ->
                                if (detected != profile) {
                                    val old = geometry
                                    detected = profile
                                    if (old != geometry && view != null) refresh()
                                }
                            }
                        }
                        CompositionLocalProvider(LocalMoment provides if (options.showClock) minuteState() else 0L) {
                            GlobalIndicators(geometry.applyTo(options).copy(ink = effectiveInk), percent, Modifier.fillMaxSize(), backgroundDark)
                        }
                    }
                }
            }
            windows.addView(bar, params)
            view = bar
            registry.handleLifecycleEvent(Lifecycle.Event.ON_START)
        } catch (e: RuntimeException) {
            failed(this)
            stopSelf()
        }
    }

    private fun detach() {
        detected = null
        val bar = view ?: return
        view = null
        registry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
        bar.disposeComposition()
        windows.removeViewImmediate(bar)
        drawing = false
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        night = newConfig.isNightModeActive
        refresh()
    }

    override fun onDestroy() {
        running = false
        launchInk = BarInk.Auto
        adjustment = BarAdjustment()
        instance = null
        unregisterReceiver(screen)
        detach()
        registry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        stopForeground(STOP_FOREGROUND_REMOVE)
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun dump(fd: FileDescriptor, writer: PrintWriter, args: Array<out String>?) {
        writer.println("GlassOS running=$running home=$homeVisible attached=${view != null} " +
            "indicators=$drawing height=${view?.height ?: 0} linked=${options.followHome} " +
            "clockInset=${options.clockInset} batteryInset=${options.batteryInset} color=${options.ink} " +
            "systemHome=${options.systemHeightOnHome} size=${geometry.applyTo(options).indicatorSize.percent} " +
            "y=${(view?.layoutParams as? LayoutParams)?.y ?: 0} " +
            "ink=${if (useDarkInk) "black" else "white"} percent=${options.showPercent(
                getSharedPreferences("layout1", MODE_PRIVATE).getBoolean("percent", false))}")
    }
}
