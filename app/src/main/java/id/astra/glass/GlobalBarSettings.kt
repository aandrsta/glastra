package com.dimsseung.glasstra

import android.content.Intent
import androidx.core.net.toUri
import android.provider.Settings
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp

@Composable internal fun GlobalIndicators(options: BarOptions, homePercent: Boolean, modifier: Modifier,
                                         darkTheme: Boolean = isSystemInDarkTheme()) {
    BoxWithConstraints(modifier) {
        val unit = maxWidth / 1080
        AstraStatus(unit, powerState(), options.showPercent(homePercent), maxHeight / 2,
            options.ink.darkInk(darkTheme), options)
    }
}

private fun HomeActivity.requestBarPermission() {
    val intent = Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, "package:$packageName".toUri())
    runCatching { startActivity(intent) }.recoverCatching {
        startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION))
    }.onFailure { vm.toast("Buka Akses khusus di Pengaturan lalu pilih GlassOS Astra.") }
}

private fun HomeActivity.openQuickStar() {
    val pkg = "com.samsung.android.qstuner"
    runCatching { startActivity(Intent("$pkg.action.SETTINGS").setPackage(pkg)) }.recoverCatching {
        startActivity(Intent(Intent.ACTION_MAIN).setClassName(pkg, "$pkg.QsTunerActivity"))
    }.onFailure { vm.toast("Buka QuickStar lewat Good Lock di Samsung.") }
}

@Composable private fun Note(text: String) {
    TextLine(text, 34, 450, White.copy(.84f), Modifier.padding(horizontal = 20.u, vertical = 20.u), lines = 6)
}

@Composable private fun BarPosition(label: String, system: Boolean, change: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 22.u, vertical = 12.u),
        verticalAlignment = Alignment.CenterVertically) {
        TextLine(label, 39, 520, modifier = Modifier.weight(1f))
        Row(Modifier.width(452.u).selectableGroup().background(White.copy(.11f), CircleShape).padding(6.u)) {
            for (useSystem in listOf(false, true)) {
                val active = useSystem == system
                TextLine(if (useSystem) "Sistem" else "Asli", 36, if (active) 640 else 460,
                    modifier = Modifier.weight(1f).clip(CircleShape)
                        .background(if (active) White.copy(.24f) else Color.Transparent)
                        .selectable(active, role = Role.RadioButton) { change(useSystem) }
                        .padding(vertical = 25.u), centered = true)
            }
        }
    }
}

@Composable internal fun BoxScope.GlobalBarSettings(activity: HomeActivity, top: Dp, bottom: Dp) {
    val vm = activity.vm
    val allowed = GlobalBarService.allowed
    val active = GlobalBarService.running
    val options = GlobalBarService.options
    fun save(next: BarOptions) = GlobalBarService.update(activity, next.copy(margin = next.inset))

    Column(Modifier.align(Alignment.BottomCenter).padding(top = top + 24.u, bottom = bottom + 16.u)
        .width(1016.u).glass(.12f,.56f,high=true).clickable(interactionSource=null,indication=null) {}
        .padding(horizontal = 44.u, vertical = 40.u)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically) {
            RoundAction("‹") { vm.back() }
            TextLine("Bilah lintas aplikasi", 48, 640)
            RoundAction("✓", true) { vm.close() }
        }
        Spacer(Modifier.height(32.u))
        IndicatorPreview(options)
        Spacer(Modifier.height(20.u))
        Column(Modifier.verticalScroll(rememberScrollState())) {
            Column(Modifier.clip(Curve(.09f)).background(ink.copy(.31f)).padding(horizontal = 12.u)) {
                if (allowed) {
                    Setting("Tampil di aplikasi lain", active.mark()) { GlobalBarService.enable(activity, !active) }
                } else {
                    Setting("Izinkan tampilan", "Buka izin") { activity.requestBarPermission() }
                }
                if (active) {
                    Setting("Uji bilah", "3 warna") {
                        activity.startActivity(Intent(activity, BarCheckActivity::class.java))
                    }
                } else Note(if (!allowed)
                    "Pilih GlassOS Astra di “Tampil di atas aplikasi lain”, lalu kembali ke sini untuk mengaktifkan bilah."
                    else "Mulai dengan baterai saja. Ikon asli Samsung tetap ada sampai kamu menyembunyikannya di QuickStar.")
                Setting("Bilah per aplikasi", "${vm.appColors.count} khusus") { vm.screen = Screen.AppColors }
                if (active) SmartSettings(activity)
            }
            Spacer(Modifier.height(28.u))
            Column(Modifier.clip(Curve(.08f)).background(ink.copy(.31f)).padding(horizontal = 12.u)) {
                Setting("Ikuti tampilan Beranda", options.followHome.mark()) {
                    save(options.copy(followHome = !options.followHome))
                }
                if (options.followHome) {
                    Setting("Persentase baterai", vm.percent.mark()) {
                        vm.percent = !vm.percent
                        vm.preferences()
                    }
                    Note("Jam, jaringan, dan persentase baterai sama dengan Beranda. Perubahan berlaku di keduanya.")
                } else {
                    Setting("Persentase baterai", options.percent.mark()) { save(options.copy(percent = !options.percent)) }
                    Setting("Jam", options.clock.mark()) { save(options.copy(clock = !options.clock)) }
                    Setting("Wi-Fi", options.wifi.mark()) { save(options.copy(wifi = !options.wifi)) }
                    Setting("Sinyal seluler", options.cell.mark()) { save(options.copy(cell = !options.cell)) }
                }
                DetailControls(options.detail) { save(options.copy(detail=it)) }
                IndicatorControls(options, null) { next ->
                    save(next.applyTo(options).copy(homeHeight = false))
                }
                BarPosition("Posisi Beranda", options.systemHeightOnHome) {
                    save(options.copy(systemHeightOnHome = it))
                }
                Row(Modifier.padding(18.u).fillMaxWidth().background(White.copy(.11f), CircleShape).padding(6.u)) {
                    BarInk.entries.forEach { choice ->
                        val label = when (choice) {
                            BarInk.Auto -> "Otomatis"
                            BarInk.Black -> "Hitam"
                            BarInk.White -> "Putih"
                        }
                        TextLine(label, 37, 540, modifier = Modifier.weight(1f).clip(CircleShape)
                            .background(if (options.ink == choice) White.copy(.24f) else Color.Transparent)
                        .clickable {
                            save(options.copy(ink = choice))
                        }.padding(vertical = 20.u), centered = true)
                    }
                }
                if (options.ink == BarInk.Auto) Note("Warna mengikuti tema HP. Profil Putih atau Hitam per aplikasi tetap diutamakan.")
                if (!options.followHome) Row(Modifier.padding(horizontal = 24.u, vertical = 16.u), verticalAlignment = Alignment.CenterVertically) {
                    TextLine("Jarak dari tepi", 40, 500, modifier = Modifier.weight(1f))
                    listOf(-1, 1).forEach { direction ->
                        if (direction == 1) TextLine("${options.inset}", 38, 550, modifier = Modifier.width(122.u), centered = true)
                        val next = (options.inset + direction * 12).coerceIn(48, options.maxMargin)
                        val enabled = next != options.inset
                        Box(Modifier.size(106.u).clip(CircleShape).background(White.copy(if (enabled) .19f else .06f))
                            .clickable(enabled = enabled) { save(options.copy(margin = next)) }, contentAlignment = Alignment.Center) {
                            TextLine(if (direction == 1) "+" else "−", 55, 450, White.copy(if (enabled) 1f else .35f))
                        }
                    }
                }
            }
            Spacer(Modifier.height(28.u))
            Column(Modifier.clip(Curve(.1f)).background(ink.copy(.31f)).padding(horizontal = 12.u)) {
                Setting("Buka QuickStar", "Samsung") { activity.openQuickStar() }
                Note("Pilih HIDE untuk jam. Di Visibility of Indicator Icons, matikan hanya ikon yang sudah diganti. Pulihkan sebelum mematikan GlassOS.")
                Setting("Ikon notifikasi", "One UI") {
                    // One UI exposes its system-wide notification page using this action.
                    runCatching {
                        activity.startActivity(Intent("android.settings.NOTIFICATION_SETTINGS").setPackage("com.android.settings"))
                    }
                        .onFailure { vm.toast("Buka Pengaturan → Notifikasi → Bilah status") }
                }
                Note("Untuk mengosongkan sisi kiri jam di One UI 8, buka Status bar → Notification style → None. Pilih Icons untuk memulihkan.")
            }
        }
    }
}
