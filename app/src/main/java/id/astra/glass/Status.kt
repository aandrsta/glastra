package com.dimsseung.glasstra

import android.content.*
import android.graphics.RectF
import android.net.*
import android.net.wifi.WifiInfo
import android.os.BatteryManager
import android.provider.Settings
import android.telephony.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.platform.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import androidx.lifecycle.compose.LifecycleStartEffect
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import kotlin.math.*

data class Power(val pct: Int? = null, val charging: Boolean = false, val save: Boolean = false)
data class Radio(val bars: Int? = null, val wifi: Int? = null, val mobile: Boolean = false, val airplane: Boolean = false)

fun batteryPercent(level: Int, scale: Int): Int? =
    if (scale <= 0 || level !in 0..scale) null else (level * 100f / scale).roundToInt()

fun Intent.power(c: Context) = Power(
    batteryPercent(getIntExtra(BatteryManager.EXTRA_LEVEL, -1), getIntExtra(BatteryManager.EXTRA_SCALE, -1)),
    getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0 && getIntExtra(BatteryManager.EXTRA_STATUS, -1) == BatteryManager.BATTERY_STATUS_CHARGING,
    c.getSystemService(android.os.PowerManager::class.java).isPowerSaveMode
)

@Composable fun powerState(): Power {
    val c = LocalContext.current
    var value by remember { mutableStateOf(Power()) }
    LifecycleStartEffect(c) {
        val r = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context, intent: Intent) {
                if (intent.action == Intent.ACTION_BATTERY_CHANGED) value = intent.power(ctx)
                else value = value.copy(save = c.getSystemService(android.os.PowerManager::class.java).isPowerSaveMode)
            }
        }
        c.registerReceiver(r, IntentFilter(Intent.ACTION_BATTERY_CHANGED).apply {
            addAction(android.os.PowerManager.ACTION_POWER_SAVE_MODE_CHANGED)
        }, Context.RECEIVER_NOT_EXPORTED)?.let { value = it.power(c) }
        onStopOrDispose { c.unregisterReceiver(r) }
    }
    return value
}

@Composable fun minuteState(): Long {
    val c = LocalContext.current
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LifecycleStartEffect(c) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) { now = System.currentTimeMillis() }
        }
        now = System.currentTimeMillis()
        c.registerReceiver(receiver, IntentFilter(Intent.ACTION_TIME_TICK).apply {
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
            addAction(Intent.ACTION_DATE_CHANGED)
        }, Context.RECEIVER_NOT_EXPORTED)
        onStopOrDispose { c.unregisterReceiver(receiver) }
    }
    return now
}

@Composable private fun radioState(): Radio {
    val c = LocalContext.current
    var radio by remember { mutableStateOf(Radio()) }
    LifecycleStartEffect(c) {
        val cm = c.getSystemService(ConnectivityManager::class.java)
        val tm = c.getSystemService(TelephonyManager::class.java)
        var active = true
        fun update(signal: SignalStrength? = null) {
            if (!active) return
            val caps = runCatching { cm.getNetworkCapabilities(cm.activeNetwork) }.getOrNull()
            val plane = Settings.Global.getInt(c.contentResolver, Settings.Global.AIRPLANE_MODE_ON, 0) == 1
            val wifi = caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
            val rssi = (caps?.transportInfo as? WifiInfo)?.rssi
            val level = if (!wifi) null else when {
                rssi == null || rssi <= -127 -> 0
                rssi >= -60 -> 3
                rssi >= -75 -> 2
                else -> 1
            }
            val bars = runCatching {
                if (!plane && tm.simState == TelephonyManager.SIM_STATE_READY)
                    (signal ?: tm.signalStrength)?.level?.coerceIn(0,4) else null
            }.getOrNull()
            radio = Radio(bars, level, caps?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true, plane)
        }
        val cellular = object : TelephonyCallback(), TelephonyCallback.SignalStrengthsListener {
            override fun onSignalStrengthsChanged(signalStrength: SignalStrength) = update(signalStrength)
        }
        val net = object : ConnectivityManager.NetworkCallback() {
            override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) = update()
            override fun onLost(network: Network) = update()
        }
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) = update()
        }
        c.registerReceiver(receiver, IntentFilter(Intent.ACTION_AIRPLANE_MODE_CHANGED).apply {
            addAction(Intent.ACTION_TIME_TICK)
        }, Context.RECEIVER_NOT_EXPORTED)
        runCatching { tm.registerTelephonyCallback(c.mainExecutor, cellular) }
        runCatching { cm.registerDefaultNetworkCallback(net, android.os.Handler(c.mainLooper)) }
        update()
        onStopOrDispose {
            active = false
            runCatching { tm.unregisterTelephonyCallback(cellular) }
            runCatching { cm.unregisterNetworkCallback(net) }
            c.unregisterReceiver(receiver)
        }
    }
    return radio
}

// Only repeat a recorded display list. No bitmap capture, no animation loop and
// no dependence on the pixels of the application behind this window.
private fun Modifier.iconOutline(unit: Dp, darkInk: Boolean) = drawWithCache {
    val foreground = obtainGraphicsLayer()
    val paint = Paint().apply {
        colorFilter = ColorFilter.tint(if (darkInk) Color.White else Color(0xff0a0d14))
        alpha = .9f
    }
    val bounds = Rect(Offset.Zero, size)
    val radius = (unit.toPx() * 2f).coerceAtLeast(1f)
    val diagonal = radius * .7071f
    val offsets = listOf(
        Offset(-radius,0f), Offset(radius,0f), Offset(0f,-radius), Offset(0f,radius),
        Offset(-diagonal,diagonal), Offset(diagonal,diagonal),
        Offset(-diagonal,-diagonal), Offset(diagonal,-diagonal)
    )
    onDrawWithContent {
        foreground.record { this@onDrawWithContent.drawContent() }
        val canvas = drawContext.canvas
        canvas.saveLayer(bounds, paint)
        offsets.forEach { offset ->
            translate(offset.x, offset.y) { drawLayer(foreground) }
        }
        canvas.restore()
        drawLayer(foreground)
    }
}

@Composable fun AstraStatus(layoutUnit: Dp, power: Power, showPercent: Boolean, top: Dp, darkInk: Boolean,
                            options: BarOptions? = null) {
    // Keep the outer edges anchored. Only the glyphs inside the overlay shrink.
    val unit = if (options == null) layoutUnit else layoutUnit * (options.indicatorSize.percent / 100f)
    val radio = when {
        options == null -> radioState()
        options.followHome || options.cell || options.wifi -> options.filter(radioState())
        else -> Radio()
    }
    val ink = if (darkInk) Color(0xff10141d) else Color.White
    val density = LocalDensity.current
    val format = if (android.text.format.DateFormat.is24HourFormat(LocalContext.current)) "HH:mm" else "h:mm"
    val time = remember(LocalMoment.current,format) {
        LocalTime.now().format(DateTimeFormatter.ofPattern(format, java.util.Locale.US))
    }
    val description = buildList {
        power.pct?.let { add("Baterai $it persen") }
        if (power.charging) add("Mengisi daya")
        if (radio.airplane) add("Mode pesawat")
        radio.bars?.let { add("Sinyal $it dari 4") }
        radio.wifi?.let { add(if (it == 0) "Wi-Fi" else "Wi-Fi $it dari 3") }
        if (radio.mobile) add("Data seluler")
    }.joinToString()
    val outline = if (options?.ink == BarInk.Auto) Modifier.iconOutline(unit, darkInk) else Modifier
    Box(Modifier.fillMaxWidth().height(top * 2).then(outline)) {
        if (options?.showClock != false) BasicText(time, Modifier.align(Alignment.CenterStart)
            .padding(start = layoutUnit * (options?.clockInset ?: BarOptions.HOME_CLOCK)),
            style = TextStyle(color = ink, fontFamily = inter, fontSize = with(density) { (unit * 47).toSp() },
                fontWeight = FontWeight(680), letterSpacing = (-0.55).sp))
        Canvas(Modifier.align(Alignment.CenterEnd).padding(end = layoutUnit * (options?.batteryInset ?: BarOptions.HOME_BATTERY))
            .size(unit * 252, unit * 48).semantics { contentDescription = description }) {
            scale(unit.toPx(), unit.toPx(), Offset.Zero) {
                val x = 174f
                val tint = when {
                    power.charging -> Color(0xff35dc69)
                    power.save -> Color(0xffffd12e)
                    (power.pct ?: 100) <= 20 -> Color(0xffff453a)
                    else -> ink
                }
                drawRoundRect(ink.copy(alpha=.50f), Offset(x,7f), Size(67f,34f), CornerRadius(10f), Stroke(3f))
                drawPath(Path().apply {
                    moveTo(x+72,17f); cubicTo(x+80,19f,x+80,29f,x+72,31f); close()
                }, ink.copy(alpha=.58f))
                power.pct?.let { percent ->
                    if (percent > 0) drawRoundRect(tint, Offset(x+4,11f),
                        Size(if (showPercent) 59f else max(3f,percent*.59f),26f),
                        CornerRadius(6.5f))
                    if (showPercent || power.charging) {
                        val color = if ((tint == ink && darkInk) || (power.charging && !showPercent)) Color.White else Color(0xff0b1b32)
                        if (power.charging && !showPercent) {
                            drawPath(Path().apply { moveTo(211f,12f); lineTo(198f,26f); lineTo(206f,26f)
                                lineTo(203f,36f); lineTo(217f,21f); lineTo(209f,21f); close() },color)
                        } else drawContext.canvas.nativeCanvas.drawText(percent.toString(),207.5f,32.7f,
                            android.graphics.Paint(1).apply {
                                textSize=25f; textAlign=android.graphics.Paint.Align.CENTER
                                typeface=android.graphics.Typeface.DEFAULT_BOLD
                                this.color=if(percent==0) ink.toArgb() else color.toArgb()
                            })
                    }
                }
                var right = 154f
                radio.wifi?.let { level ->
                    for (i in 1..3) {
                        val radius = 12f + (i-1)*13f
                        val p = Path()
                        val center = Offset(129f,43f)
                        p.arcTo(Rect(center,radius),-133.75f,87.5f,true)
                        if (i > 1) p.arcTo(Rect(center,radius-8f),-46.25f,-87.5f,false)
                        else p.lineTo(center.x,center.y)
                        p.close()
                        drawPath(p,ink.copy(alpha=if(level>=i) 1f else if(level==0) .65f else .28f))
                    }
                    right = 87f
                }
                if (radio.airplane) {
                    val p = Path().apply {
                        moveTo(right,24f); lineTo(right-17,20f); lineTo(right-30,4f); lineTo(right-36,4f)
                        lineTo(right-29,20f); lineTo(right-46,21f); lineTo(right-53,14f); lineTo(right-53,34f)
                        lineTo(right-46,27f); lineTo(right-29,28f); lineTo(right-36,44f); lineTo(right-30,44f)
                        lineTo(right-17,28f); close()
                    }
                    drawPath(p,ink)
                } else radio.bars?.let { level ->
                    repeat(4) { i ->
                        val h=11f+8*i
                        drawRoundRect(ink.copy(alpha=if(i<level) 1f else .28f),
                            Offset(right-56+i*15,41f-h),Size(11f,h),CornerRadius(3f))
                    }
                }
            }
        }
    }
}
