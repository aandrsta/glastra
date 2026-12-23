package com.dimsseung.glastra

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.*
import kotlinx.coroutines.delay
import kotlin.math.*

internal enum class ChargingStyle(val title: String) {
    Off("Mati"), Compact("Ringkas"), Orbit("Orbit");

    companion object {
        fun load(id: String?) = entries.firstOrNull { it.name == id } ?: Off
    }
}

// Never treat a sticky battery snapshot on app start or return to Home as a new charge.
internal class ChargeTransition {
    private var wasCharging: Boolean? = null
    fun started(power: Power): Boolean {
        val previous = wasCharging
        wasCharging = power.charging.takeIf { power.pct != null }
        return previous == false && wasCharging == true
    }
}

@Composable
internal fun BoxScope.HomeActivities(activity: HomeActivity, power: Power, top: Dp, bottom: Dp, deckTop: Dp) {
    val vm = activity.vm
    val style = vm.chargingStyle
    var visible by remember(style) { mutableStateOf(false) }
    if (style != ChargingStyle.Off) {
        val transition = remember(style) { ChargeTransition() }
        LaunchedEffect(power.charging, power.pct != null) {
            visible = transition.started(power)
            if (visible) {
                delay(2700)
                visible = false
            }
        }
    }
    if (visible) {
        BackHandler { visible = false }
        ChargeCard(style, power.pct, Modifier.align(Alignment.Center)
            .clickable(interactionSource = null, indication = null, onClickLabel = "Tutup animasi") {
                visible = false
            }, dismiss = true)
    } else if (vm.islandTimer.enabled) {
        LiveIsland(activity, power, top, bottom, deckTop, vm.islandTimer)
    }
}

@Composable
private fun ChargeCard(style: ChargingStyle, pct: Int?, modifier: Modifier = Modifier, dismiss: Boolean = false) {
    val compact = style == ChargingStyle.Compact
    val reduced = LocalReduced.current
    val accent = LocalGlastraAccent.current
    val finish = Color(0xff7ff4be)
    val progress = remember { Animatable(if (reduced) 1f else 0f) }
    val opacity = remember { Animatable(if (reduced) 1f else 0f) }
    LaunchedEffect(reduced) {
        if (reduced) {
            opacity.snapTo(1f)
            progress.snapTo(1f)
        } else {
            opacity.animateTo(1f, tween(180))
            progress.animateTo(1f, tween(1120, easing = FastOutSlowInEasing))
            if (dismiss) {
                delay(1140)
                opacity.animateTo(0f, tween(230))
            }
        }
    }
    val shape = if (compact) CircleShape else Curve(.23f)
    val text = pct?.let { "$it%" } ?: "—"
    val surface = modifier.graphicsLayer {
        alpha = opacity.value
        scaleX = .9f + alpha * .1f
        scaleY = scaleX
    }.clip(shape).background(Brush.radialGradient(listOf(Color(0xff193d46), Color(0xf5091423))))
        .border(1.dp, accent.copy(.38f), shape)
    if (compact) {
        Row(surface.padding(horizontal = 24.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ChargeDial(43.dp, pct, accent, finish, progress)
            Column {
                TextLine("Mengisi daya", 36, 540, White.copy(.86f))
                TextLine(text, 54, 670)
            }
        }
    } else {
        Column(surface.padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally) {
            ChargeDial(152.dp, pct, accent, finish, progress)
            TextLine(text, 91, 670)
            TextLine("Mengisi daya", 38, 560, finish)
        }
    }
}

@Composable
private fun ChargeDial(extent: Dp, pct: Int?, accent: Color, finish: Color, progress: Animatable<Float, AnimationVector1D>) {
    val bolt = remember { androidx.compose.ui.graphics.vector.PathParser()
        .parsePathString("M13.6 1L4 14H10.6L9.8 23L20 9.6H13.1Z").toPath() }
    Canvas(Modifier.size(extent)) {
        val d = size.minDimension
        val phase = progress.value
        val radius = d * .4f
        val stroke = Stroke(d * .048f, cap = StrokeCap.Round)
        drawCircle(White.copy(.11f), radius, style = stroke)
        val sweep = (pct ?: 0).coerceIn(0, 100) * 3.6f * phase
        if (sweep > 0) {
            drawArc(Brush.sweepGradient(listOf(finish, accent, finish)), -90f, sweep, false,
                Offset(d*.1f, d*.1f), Size(radius * 2, radius * 2), style = stroke)
            val angle = (sweep - 90f) * PI / 180
            val end = center + Offset(cos(angle).toFloat(), sin(angle).toFloat()) * radius
            drawCircle(White, d * .017f, end)
        }
        val halo = d * (.25f + sin(phase * PI).toFloat() * .08f)
        drawCircle(Brush.radialGradient(listOf(finish.copy(.31f), Color.Transparent), center, halo), halo)
        val factor = d / 54f
        drawContext.canvas.save()
        drawContext.canvas.translate(center.x - factor*12, center.y - factor*12)
        drawContext.canvas.scale(factor, factor)
        drawPath(bolt, finish)
        drawContext.canvas.restore()
    }
}

@Composable
internal fun BoxScope.ChargingPanel(top: Dp, bottom: Dp, battery: Int?) {
    val vm = LocalModel.current
    var draft by rememberSaveable { mutableStateOf(vm.chargingStyle) }
    var replay by remember { mutableIntStateOf(0) }
    val accent = LocalGlastraAccent.current
    Column(Modifier.align(Alignment.BottomCenter).padding(top = top + 16.u, bottom = bottom + 16.u)
        .width(1016.u).glass(.12f,.61f,high=true)
        .clickable(interactionSource=null,indication=null) {}.padding(horizontal=38.u,vertical=24.u)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            TextLine("Batal",38,550,modifier=Modifier.clickable { vm.back() }.padding(vertical=42.u))
            TextLine("Animasi pengisian",44,650,modifier=Modifier.weight(1f),centered=true,lines=2)
            TextLine("Simpan",38,650,accent,Modifier.clickable {
                vm.saveChargingStyle(draft)
                vm.close()
            }.padding(vertical=42.u))
        }
        Column(Modifier.verticalScroll(rememberScrollState()).padding(vertical=12.dp),
            horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(16.dp)) {
            Box(Modifier.fillMaxWidth().height(282.dp).background(ink.copy(.38f),Curve(.16f)),
                contentAlignment=Alignment.Center) {
                if (draft == ChargingStyle.Off) {
                    TextLine("Animasi dinonaktifkan",41,550,White.copy(.8f))
                } else key(draft,replay) { ChargeCard(draft,battery) }
            }
            Row(Modifier.fillMaxWidth().selectableGroup().background(ink.copy(.36f),CircleShape).padding(4.dp)) {
                ChargingStyle.entries.forEach { option ->
                    val active = draft == option
                    Box(Modifier.weight(1f).height(48.dp).clip(CircleShape)
                        .background(if (active) accent else Color.Transparent)
                        .selectable(active, role=Role.RadioButton) { draft=option },
                        contentAlignment=Alignment.Center) {
                        TextLine(option.title,38,600,if(active) ink else White)
                    }
                }
            }
            val canReplay = draft != ChargingStyle.Off
            TextLine("Ulangi pratinjau",39,600,if (canReplay) accent else White.copy(.45f),
                Modifier.clip(CircleShape).clickable(enabled=canReplay,role=Role.Button) { replay++ }
                    .padding(horizontal=18.dp, vertical=15.dp))
            TextLine("Animasi muncul sekali saat pengisian dimulai di Beranda dalam posisi tegak. Ketuk untuk menutup. Pratinjau memakai persentase baterai saat ini.",
                36,460,White.copy(.85f),Modifier.fillMaxWidth(),lines=6)
        }
    }
}
