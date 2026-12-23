package com.dimsseung.glastra

import android.app.Application
import android.content.Context
import android.content.Intent
import android.provider.Settings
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.core.content.edit
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect

internal val LocalGlastraAccent = staticCompositionLocalOf { sky }
private const val ACCENT_KEY = "theme.accent.v1"

internal class GlastraTheme(app: Application) {
    private val prefs = app.getSharedPreferences("layout1", Context.MODE_PRIVATE)
    var saved by mutableStateOf(AccentSelection.decode(prefs.all[ACCENT_KEY] as? String))
        private set

    fun save(selection: AccentSelection) {
        val encoded = selection.encode()
        prefs.edit { putString(ACCENT_KEY, encoded) }
        saved = AccentSelection.decode(encoded)
    }
}

@Composable private fun systemAccent(): Color {
    val context = LocalContext.current
    fun read() = runCatching { Color(context.getColor(android.R.color.system_accent1_200)) }
        .getOrDefault(sky)
    var accent by remember(context, LocalConfiguration.current) { mutableStateOf(read()) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { accent = read() }
    return accent
}

private fun AccentChoice.color(system: Color, degrees: Int) = when (this) {
    AccentChoice.Sky -> sky
    AccentChoice.SystemPalette -> system
    AccentChoice.Mint -> Color(0xff9ff4cf)
    AccentChoice.Peach -> Color(0xffffc2a1)
    AccentChoice.Lilac -> Color(0xffd7bcff)
    AccentChoice.Custom -> hue(degrees, 38)
}

@Composable internal fun GlastraTheme.accent(): Color {
    val selection = saved
    val system = if (selection.choice == AccentChoice.SystemPalette) systemAccent() else sky
    return selection.choice.color(system, selection.degrees)
}

private fun HomeActivity.launchTool(tool: GalaxyTool) {
    for (target in tool.launchTargets()) {
        val opened = runCatching {
            val sender = packageManager.getLaunchIntentSenderForPackage(target.pkg)
            startIntentSender(sender, null, 0, 0, 0)
        }.isSuccess
        if (opened) {
            if (target != tool) vm.toast("Pilih ${tool.label} di Good Lock.")
            return
        }
    }
    runCatching { startActivity(Intent(Intent.ACTION_VIEW, tool.storeUrl.toUri())) }
        .onFailure { vm.toast("Cari ${tool.label} di Galaxy Store pada perangkat Samsung.") }
}

internal fun HomeActivity.launchQuickStar() = launchTool(GalaxyTool.QuickStar)

private fun HomeActivity.openPalette() {
    runCatching { startActivity(Intent(Intent.ACTION_SET_WALLPAPER)) }.recoverCatching {
        startActivity(Intent(Settings.ACTION_SETTINGS))
        vm.toast("Pilih Wallpaper dan gaya lalu Palet warna.")
    }.onFailure { vm.toast("Buka pengaturan wallpaper di perangkat.") }
}

@Composable private fun ThemeLink(title: String, detail: String, open: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = open)
        .heightIn(min = 48.dp).padding(horizontal = 20.u, vertical = 22.u),
        verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            TextLine(title, 40, 600, lines = 2)
            TextLine(detail, 34, 460, White.copy(.82f), lines = 3)
        }
        TextLine("›", 52, 560)
    }
}

@Composable internal fun BoxScope.ThemePanel(activity: HomeActivity, top: Dp, bottom: Dp) {
    val vm = activity.vm
    val theme = vm.theme
    var encoded by rememberSaveable { mutableStateOf(theme.saved.encode()) }
    val draft = remember(encoded) { AccentSelection.decode(encoded) }
    val system = systemAccent()
    val color = draft.choice.color(system, draft.degrees)
    Column(Modifier.align(Alignment.BottomCenter).padding(top = top + 24.u, bottom = bottom + 16.u)
        .width(1016.u).glass(.12f, .64f, high = true)
        .clickable(interactionSource = null, indication = null) {}
        .padding(horizontal = 40.u, vertical = 22.u)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            TextLine("Batal", 38, 560, modifier = Modifier.clickable(role = Role.Button) { vm.back() }
                .padding(vertical = 40.u, horizontal = 12.u))
            TextLine("Tema & Good Lock", 44, 640, modifier = Modifier.weight(1f), centered = true, lines = 2)
            TextLine("Simpan", 38, 660, color, Modifier.clickable(role = Role.Button) {
                theme.save(draft)
                vm.close()
            }.padding(vertical = 40.u, horizontal = 12.u))
        }
        Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(18.u)) {
            Row(Modifier.fillMaxWidth().background(ink.copy(.6f), Curve(.24f)).padding(30.u),
                verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    TextLine("Pratinjau aksen", 36, 500)
                    TextLine(draft.choice.label, 46, 660, color, lines = 2)
                }
                TextLine("Wi-Fi", 39, 640, ink, Modifier.background(color, CircleShape)
                    .padding(horizontal = 54.u, vertical = 26.u))
            }
            Column(Modifier.selectableGroup()) {
                for (pair in AccentChoice.entries.chunked(2)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(14.u)) {
                        for (choice in pair) {
                            val active = draft.choice == choice
                            val swatch = choice.color(system, draft.degrees)
                            Row(Modifier.weight(1f).clip(CircleShape)
                                .background(if (active) color.copy(.18f) else Color.Transparent)
                                .selectable(active, role = Role.RadioButton) {
                                    encoded = draft.copy(choice = choice).encode()
                                }.heightIn(min = 48.dp).padding(18.u),
                                verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.size(72.u).background(swatch, CircleShape),
                                    contentAlignment = Alignment.Center) {
                                    if (active) TextLine("✓", 40, 680, ink)
                                }
                                Spacer(Modifier.width(16.u))
                                TextLine(choice.label, 37, 550, lines = 2)
                            }
                        }
                    }
                }
            }
            if (draft.choice == AccentChoice.Custom) {
                StepSlider("Rona warna", draft.degrees, 0..359, "°") {
                    encoded = draft.copy(degrees = it).encode()
                }
            }
            TextLine("Aksen hanya berlaku di Glastra. Pilih Palet sistem untuk mengikuti warna Android atau One UI.",
                35, 480, White.copy(.86f), Modifier.padding(18.u), lines = 5)
            Spacer(Modifier.fillMaxWidth().height(1.dp).background(White.copy(.16f)))
            ThemeLink("Wallpaper dan gaya", "Di One UI, pilih Palet warna.") { activity.openPalette() }
            TextLine("Samsung Galaxy", 44, 640, color, Modifier.padding(start = 18.u))
            TextLine("Jika modul tidak bisa dibuka langsung, Glastra membuka Good Lock atau halaman Galaxy Store.",
                35, 480, White.copy(.86f), Modifier.padding(horizontal = 18.u), lines = 5)
            ThemeLink("Good Lock", "Kelola modul Samsung") { activity.launchTool(GalaxyTool.GoodLock) }
            ThemeLink("Theme Park", "Buat tema dan ikon One UI") { activity.launchTool(GalaxyTool.ThemePark) }
            ThemeLink("QuickStar", "Atur panel cepat dan bilah status") { activity.launchQuickStar() }
        }
    }
}
