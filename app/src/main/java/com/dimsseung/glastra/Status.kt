package com.dimsseung.glastra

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
data class Radio(val bars: Int? = null, val wifi: Int? = null, val mobile: Boolean = false, val airplane: Boolean = false, val type:Int=0, val override:Int=0, val unavailable:Boolean=false)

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
        val phone = c.getSystemService(TelephonyManager::class.java)
        var active=true
        var cellular:TelephonyCallback?=null
        var tm:TelephonyManager?=null
        var caps=runCatching { cm.getNetworkCapabilities(cm.activeNetwork) }.getOrNull()
        var network=cm.activeNetwork
        var plane=Settings.Global.getInt(c.contentResolver,Settings.Global.AIRPLANE_MODE_ON,0)==1
        var bars:Int?=null
        var type=0
        var override=0
        var noService=false
        fun update() {
            if(!active) return
            val wifi=caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)==true
            val mobile=!plane && !wifi && caps?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)==true &&
                caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)==true
            val rssi=(caps?.transportInfo as? WifiInfo)?.rssi
            val level=when {
                !wifi -> null
                rssi==null || rssi<=-127 -> 0
                rssi>=-60 -> 3
                rssi>=-75 -> 2
                else -> 1
            }
            radio=Radio(bars.takeUnless { plane || noService },level,mobile,plane,type,override,noService && !plane)
        }
        fun detach() {
            cellular?.let { runCatching { tm?.unregisterTelephonyCallback(it) } }
            cellular=null
        }
        fun subscribe() {
            detach()
            bars=null
            type=0
            override=0
            noService=false
            runCatching {
                val sub=SubscriptionManager.getDefaultDataSubscriptionId()
                val manager=if(SubscriptionManager.isValidSubscriptionId(sub)) phone.createForSubscriptionId(sub) else phone
                tm=manager
                val ready=manager.simState==TelephonyManager.SIM_STATE_READY
                if(ready) {
                    type=try { manager.dataNetworkType } catch (_:SecurityException) { 0 }
                    bars=runCatching { manager.signalStrength?.level }.getOrNull()
                }
                val listener=object:TelephonyCallback(),TelephonyCallback.SignalStrengthsListener,
                    TelephonyCallback.DisplayInfoListener,TelephonyCallback.ServiceStateListener {
                    override fun onSignalStrengthsChanged(signal:SignalStrength) {
                        if(this!==cellular) return
                        bars=signal.level.coerceIn(0,4)
                        update()
                    }
                    override fun onDisplayInfoChanged(info:TelephonyDisplayInfo) {
                        if(this!==cellular) return
                        type=info.networkType
                        override=info.overrideNetworkType
                        update()
                    }
                    override fun onServiceStateChanged(state:ServiceState) {
                        if(this!==cellular) return
                        noService=state.state!=ServiceState.STATE_IN_SERVICE
                        update()
                    }
                }
                cellular=listener
                manager.registerTelephonyCallback(c.mainExecutor,listener)
            }
            update()
        }
        val net=object:ConnectivityManager.NetworkCallback() {
            override fun onCapabilitiesChanged(n:Network, capabilities:NetworkCapabilities) {
                val switched=network!=n
                network=n
                caps=capabilities
                if(switched && capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)) subscribe() else update()
            }
            override fun onLost(n:Network) {
                if(n==network) { caps=null;update() }
            }
        }
        val receiver=object:BroadcastReceiver() {
            override fun onReceive(context:Context,intent:Intent) {
                plane=Settings.Global.getInt(c.contentResolver,Settings.Global.AIRPLANE_MODE_ON,0)==1
                subscribe()
            }
        }
        c.registerReceiver(receiver,IntentFilter(Intent.ACTION_AIRPLANE_MODE_CHANGED).apply {
            addAction(SubscriptionManager.ACTION_DEFAULT_SUBSCRIPTION_CHANGED)
        },Context.RECEIVER_EXPORTED)
        subscribe()
        runCatching { cm.registerDefaultNetworkCallback(net,android.os.Handler(c.mainLooper)) }
        onStopOrDispose {
            active=false
            detach()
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

@OptIn(ExperimentalTextApi::class)
@Composable fun GlastraStatus(layoutUnit: Dp, power: Power, showPercent: Boolean, top: Dp, darkInk: Boolean,
                            options: BarOptions? = null, outlineHome:Boolean=false) {
    // Keep the outer edges anchored. Only the glyphs inside the overlay shrink.
    val unit = if (options == null) layoutUnit else layoutUnit * (options.indicatorSize.percent / 100f)
    val radio = when {
        options == null -> radioState()
        options.followHome || options.cell || options.wifi -> options.filter(radioState())
        else -> Radio()
    }
    val target = if (darkInk) Color(0xff10141d) else Color.White
    val ink = if (options == null) target else androidx.compose.animation.animateColorAsState(
        target, androidx.compose.animation.core.tween(130), label = "Warna bilah").value
    val density = LocalDensity.current
    val detail=if(options==null) LocalModel.current.homeDetail else options.detail
    val format=when(detail[Part.Format]) {
        1 -> "h:mm"
        2 -> "HH:mm"
        else -> if(android.text.format.DateFormat.is24HourFormat(LocalContext.current)) "HH:mm" else "h:mm"
    }
    val percentVisible=when(detail[Part.Percent]) { 1->true; 2->false; else->showPercent }
    val battery=detail[Part.HideBattery]==0
    val signal=detail[Part.HideSignal]==0 && (radio.bars!=null || radio.airplane || radio.unavailable)
    val wireless=detail[Part.HideWifi]==0 && radio.wifi!=null
    val label=radio.label(detail[Part.LTE]==1)?.takeIf {detail[Part.HideData]==0}
    val gap=detail[Part.Gap].toFloat()
    val stroke=detail.scale(Part.Stroke)
    val bs=detail.scale(Part.Battery)
    val ws=detail.scale(Part.Wifi)
    val ss=detail.scale(Part.Signal)
    val resources=LocalResources.current
    val typeface=remember(resources){resources.getFont(R.font.inter)}
    val textPaint=remember(typeface,detail[Part.Data]) {
        android.graphics.Paint(1).apply {
            this.typeface=android.graphics.Typeface.create(typeface,650,false)
            textSize=36f*detail.scale(Part.Data)
            textAlign=android.graphics.Paint.Align.RIGHT
        }
    }
    val textWidth=label?.let { textPaint.measureText(it) } ?: 0f
    val groupWidth=4f+(if(battery) 78f*bs+gap else 0f)+(if(wireless) 54f*ws+gap else 0f)+
        (if(signal) 56f*ss else 0f)+(if(label!=null) textWidth+gap else 0f)
    val left=((options?.clockInset ?: BarOptions.HOME_CLOCK)+detail[Part.Left]+detail[Part.Offset]).coerceIn(20,270)
    val rightInset=((options?.batteryInset ?: BarOptions.HOME_BATTERY)+detail[Part.Right]-detail[Part.Offset]).coerceIn(20,300)
    val fit=minOf(unit,layoutUnit*(440-rightInset)/groupWidth)
    val weight=detail[Part.Weight]
    val clockFont=remember(weight) {
        androidx.compose.ui.text.font.FontFamily(androidx.compose.ui.text.font.Font(R.font.inter,
            weight=FontWeight(weight),variationSettings=androidx.compose.ui.text.font.FontVariation.Settings(
                androidx.compose.ui.text.font.FontVariation.weight(weight))))
    }
    val clockUnit=minOf(unit*detail.scale(Part.Clock),layoutUnit*(455-left)/155)
    val time = remember(LocalMoment.current,format) {
        LocalTime.now().format(DateTimeFormatter.ofPattern(format, java.util.Locale.US))
    }
    val description = buildList {
        power.pct?.let { add("Baterai $it persen") }
        if (power.charging) add("Mengisi daya")
        if (radio.airplane) add("Mode pesawat")
        radio.bars?.let { add("Sinyal $it dari 4") }
        radio.wifi?.let { add(if (it == 0) "Wi-Fi" else "Wi-Fi $it dari 3") }
        label?.let {add(it)}
        if(radio.unavailable) add("Tidak ada layanan")
    }.joinToString()
    val outline = if (outlineHome || options?.ink == BarInk.Auto) Modifier.iconOutline(unit, darkInk) else Modifier
    Box(Modifier.fillMaxWidth().height(top * 2).then(outline)) {
        if(options?.showClock!=false && detail[Part.HideClock]==0) BasicText(time,
            Modifier.align(Alignment.CenterStart).padding(start=layoutUnit*left),
            style=TextStyle(color=ink,fontFamily=clockFont,fontSize=with(density){(clockUnit*47).toSp()},
                fontWeight=FontWeight(detail[Part.Weight]),letterSpacing=(-.55).sp))
        Canvas(Modifier.align(Alignment.CenterEnd).padding(end=layoutUnit*rightInset)
            .size(fit*groupWidth,fit*(48f*detail.maxScale)).semantics {contentDescription=description}) {
            translate(0f,center.y-24f*fit.toPx()) {
            scale(fit.toPx(),fit.toPx(),Offset.Zero) {
                var cursor=groupWidth
                if(battery) {
                    translate(cursor-252f,0f) {
                    scale(bs,bs,Offset(252f,24f)) {
                val x = 174f
                val tint = when {
                    power.charging -> Color(0xff35dc69)
                    power.save -> Color(0xffffd12e)
                    (power.pct ?: 100) <= 20 -> Color(0xffff453a)
                    else -> ink
                }
                drawRoundRect(ink.copy(alpha=.50f), Offset(x,7f), Size(67f,34f), CornerRadius(10f), Stroke(3f*stroke))
                drawPath(Path().apply {
                    moveTo(x+72,17f); cubicTo(x+80,19f,x+80,29f,x+72,31f); close()
                }, ink.copy(alpha=.58f))
                power.pct?.let { percent ->
                    if (percent > 0) drawRoundRect(tint, Offset(x+4,11f),
                        Size(if (percentVisible) 59f else max(3f,percent*.59f),26f),
                        CornerRadius(6.5f))
                    if (percentVisible || power.charging) {
                        val color = if ((tint == ink && darkInk) || (power.charging && !percentVisible)) Color.White else Color(0xff0b1b32)
                        if (power.charging && !percentVisible) {
                            drawPath(Path().apply { moveTo(211f,12f); lineTo(198f,26f); lineTo(206f,26f)
                                lineTo(203f,36f); lineTo(217f,21f); lineTo(209f,21f); close() },color)
                        } else drawContext.canvas.nativeCanvas.drawText(percent.toString(),207.5f,32.7f,
                            android.graphics.Paint(1).apply {
                                textSize=25f; textAlign=android.graphics.Paint.Align.CENTER
                                this.typeface=android.graphics.Typeface.DEFAULT_BOLD
                                this.color=if(percent==0) ink.toArgb() else color.toArgb()
                            })
                    }
                }
                    }
                    }
                    cursor-=78*bs+gap
                }
                if(wireless) radio.wifi?.let { level ->
                    translate(cursor-156f,0f) {
                    scale(ws,ws,Offset(156f,24f)) {
                    for (i in 1..3) {
                        val radius = 12f + (i-1)*13f
                        val p = Path()
                        val center = Offset(129f,43f)
                        p.arcTo(Rect(center,radius),-133.75f,87.5f,true)
                        if (i > 1) p.arcTo(Rect(center,radius-8f*stroke),-46.25f,-87.5f,false)
                        else p.lineTo(center.x,center.y)
                        p.close()
                        drawPath(p,ink.copy(alpha=if(level>=i) 1f else if(level==0) .65f else .28f))
                    }
                    }
                    }
                    cursor-=54*ws+gap
                }
                if(label!=null) {
                    textPaint.color=ink.toArgb()
                    drawContext.canvas.nativeCanvas.drawText(label,cursor,
                        24f-(textPaint.ascent()+textPaint.descent())/2,textPaint)
                    cursor-=textWidth+gap
                }
                if(signal) scale(ss,ss,Offset(cursor,24f)) {
                val right=cursor
                if(radio.unavailable) {
                    drawLine(ink,Offset(right-44,9f),Offset(right-14,39f),6f,StrokeCap.Round)
                    drawLine(ink,Offset(right-14,9f),Offset(right-44,39f),6f,StrokeCap.Round)
                } else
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
                            Offset(right-56+i*15,41f-h),Size(min(14f,11f*stroke),h),CornerRadius(3f))
                    }
                }
                }
            }
            }
        }
    }
}
