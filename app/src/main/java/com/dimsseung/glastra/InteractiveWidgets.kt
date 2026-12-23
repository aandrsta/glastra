package com.dimsseung.glastra

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.*

internal const val TIMER_WIDGET = "Timer"
internal const val POWER_WIDGET = "Daya"
internal const val CONTROLS_WIDGET = "Pusat Kontrol"

internal val Tile.interactive get() = host < 0 &&
    (kind == TIMER_WIDGET || kind == POWER_WIDGET || kind == CONTROLS_WIDGET)

@Composable internal fun InteractiveWidgetPicker() {
    val vm = LocalModel.current
    var choice by rememberSaveable { mutableIntStateOf(0) }
    TextLine("Glastra", 47, 650, modifier = Modifier.padding(top = 14.u))
    SizeOptions(choice) { choice = it }
    val (w, h) = spans[choice]
    fun add(kind: String) = vm.addTile(Tile(0, kind = kind, w = w, h = h))
    Setting(TIMER_WIDGET, "Hitung mundur") { add(TIMER_WIDGET) }
    Setting(POWER_WIDGET, "Baterai") { add(POWER_WIDGET) }
    Setting(CONTROLS_WIDGET, "Akses cepat") { add(CONTROLS_WIDGET) }
    Spacer(Modifier.height(32.u))
}

@Composable internal fun InteractiveWidget(
    activity: HomeActivity, item: Tile, width: Dp, height: Dp, power: Power
) {
    val vm = LocalModel.current
    val visible = vm.screen == Screen.Home && vm.page == item.pos / vm.grid.capacity
    val enabled = visible && !vm.editing && vm.drag == null
    val accent = LocalGlastraAccent.current
    val size = minOf(width, height)
    val wide = width > 200.dp
    val tall = height >= 195.dp
    // The edit overlay owns taps and drags. Hide underlying actions from accessibility too.
    val semantics = if (enabled) Modifier else Modifier.clearAndSetSemantics { }
    Box(Modifier.fillMaxSize().clip(Curve(.19f)).background(Color.Black.copy(.23f)).then(semantics),
        contentAlignment = Alignment.Center) {
        when (item.kind) {
            TIMER_WIDGET -> TimerWidget(vm.islandTimer, width, height, enabled, accent)
            POWER_WIDGET -> {
                val status = when {
                    power.charging -> "Mengisi daya"
                    power.save -> "Hemat daya"
                    else -> "Baterai"
                }
                val value = power.pct?.let { "$it%" } ?: "—"
                val tint = when {
                    power.charging -> Color(0xff57ea99)
                    (power.pct ?: 100) < 20 -> Color(0xffff837b)
                    else -> accent
                }
                Column(Modifier.fillMaxSize().clickable(enabled, "Buka setelan hemat daya", Role.Button) {
                    runCatching { activity.startActivity(Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS)) }
                        .recoverCatching { activity.startActivity(Intent(Settings.ACTION_SETTINGS)) }
                        .onFailure { vm.toast("Setelan baterai tidak tersedia") }
                }, Arrangement.Center, Alignment.CenterHorizontally) {
                    Box(Modifier.size(size * .60f), contentAlignment = Alignment.Center) {
                        Canvas(Modifier.fillMaxSize()) {
                            val stroke = this.size.width * .07f
                            val d = this.size.width - stroke
                            drawCircle(White.copy(.18f), d / 2, style = Stroke(stroke))
                            power.pct?.let {
                                drawArc(tint, -90f, it * 3.6f, false, Offset(stroke / 2, stroke / 2),
                                    Size(d, d), style = Stroke(stroke, cap = StrokeCap.Round))
                            }
                        }
                        TextLine(value, (size / LocalUnit.current * .15f).toInt().coerceIn(32, 116), 660)
                    }
                    Spacer(Modifier.height(size * .05f))
                    TextLine(status, if (size < 115.dp) 30 else 40, 590)
                    if (tall || (wide && height >= 132.dp)) {
                        TextLine("Atur hemat daya ›", 33, 550, White.copy(.82f))
                    }
                }
            }
            CONTROLS_WIDGET -> {
                val icons = vm.controlLayout.order.take(if (wide) 5 else 3)
                val iconSize = minOf(width / (icons.size + 1), size * .30f, 54.dp)
                Column(Modifier.fillMaxSize().clickable(enabled, "Buka Pusat Kontrol", Role.Button) {
                    vm.openControls()
                }, Arrangement.Center, Alignment.CenterHorizontally) {
                    if (icons.isEmpty()) ControlGlyph(ControlIcon.Settings, accent, iconSize)
                    else Row(horizontalArrangement = Arrangement.spacedBy(iconSize * .15f)) {
                        for (control in icons) {
                            Box(Modifier.size(iconSize).background(White.copy(.14f), CircleShape),
                                contentAlignment = Alignment.Center) {
                                ControlGlyph(control.icon, accent, iconSize * .55f)
                            }
                        }
                    }
                    Spacer(Modifier.height(size * .09f))
                    TextLine(CONTROLS_WIDGET, if (size < 120.dp && !wide) 29 else if (wide) 52 else 38, 610)
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable private fun TimerWidget(timer: IslandTimer, width: Dp, height: Dp, enabled: Boolean, accent: Color) {
    val seconds = if (enabled) rememberTimerSeconds(timer) else timer.remainingSeconds()
    val idle = timer.durationSeconds <= 0
    val duration = if (idle) 300 else timer.durationSeconds
    val time = islandTime(if (idle) duration else seconds)
    val action = when {
        idle -> "Mulai timer 5 menit"
        timer.finished -> "Ulangi timer"
        timer.running -> "Jeda timer"
        else -> "Lanjutkan timer"
    }
    fun toggle() {
        when {
            idle || timer.finished -> timer.start(duration)
            timer.running -> timer.pause()
            else -> timer.resume()
        }
    }
    val tint = if (accent.luminance() > .40f) ink else White
    val compact = width < 100.dp || height < 94.dp
    val spacious = width >= 190.dp && height >= 128.dp
    val tall = height >= 195.dp
    val touch = if (!compact) Modifier else Modifier.combinedClickable(
        enabled = enabled, role = Role.Button, onClickLabel = action, onClick = ::toggle,
        onLongClickLabel = "Atur ulang timer", onLongClick = if (idle) null else ({ timer.reset() })
    )
    Column(Modifier.fillMaxSize().then(touch), Arrangement.Center, Alignment.CenterHorizontally) {
        if (height >= 145.dp || (compact && height >= 80.dp)) {
            TextLine(if (timer.finished) "Selesai" else "Timer", 36, 600, White.copy(.86f))
        }
        val textSize = when {
            compact -> 46
            spacious && tall -> 136
            spacious -> 91
            else -> 61
        }
        TextLine(time, textSize, 650)
        if (height >= 116.dp) {
            Box(Modifier.padding(vertical = if (tall) 14.dp else 5.dp).fillMaxWidth(.69f)
                .height(4.dp).clip(CircleShape).background(White.copy(.18f))) {
                val fraction = if (idle) 1f else (seconds.toFloat() / duration).coerceIn(0f, 1f)
                Box(Modifier.fillMaxHeight().fillMaxWidth(fraction).background(accent, CircleShape))
            }
        }
        if (compact) {
            ControlGlyph(if (timer.running) ControlIcon.Pause else ControlIcon.Play, accent, 18.dp)
        } else Row(verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (spacious) 12.dp else 2.dp)) {
            Box(Modifier.height(48.dp).width(if (spacious) 100.dp else 48.dp)
                .clip(CircleShape).background(accent)
                .clickable(enabled, role = Role.Button, onClick = ::toggle).semantics { contentDescription = action },
                contentAlignment = Alignment.Center) {
                ControlGlyph(if (timer.running) ControlIcon.Pause else ControlIcon.Play, tint)
            }
            if (!idle) {
                Box(Modifier.size(48.dp).clip(CircleShape).background(White.copy(.16f))
                    .clickable(enabled, role = Role.Button) { timer.reset() }
                    .semantics { contentDescription = "Atur ulang timer" }, contentAlignment = Alignment.Center) {
                    ControlGlyph(ControlIcon.Close)
                }
            }
        }
    }
}
