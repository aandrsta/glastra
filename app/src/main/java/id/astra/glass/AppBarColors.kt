package com.dimsseung.glasstra

import android.content.SharedPreferences
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.core.content.edit

private const val PREFIX = "appInk:"
private const val OLD = "shortcut:"

/** A launcher alias and the primary activity share one choice. Prefer any explicit
 * package choice when importing older, activity-specific settings. */
internal fun savedAppColors(values: Map<String, *>): Map<String, BarInk> = buildMap {
    for (prefix in listOf(OLD, PREFIX)) {
        for (key in values.keys.filter { it.startsWith(prefix) }.sorted()) {
            val pkg = key.removePrefix(prefix).substringBefore('/')
            if (pkg.isBlank()) continue
            when (values[key]) {
                "White" -> put(pkg, BarInk.White)
                "Black" -> put(pkg, BarInk.Black)
                "Auto" -> remove(pkg)
            }
        }
    }
}

class AppBarColors(private val prefs: SharedPreferences) {
    private val choices = mutableStateMapOf<String, BarInk>()
    private val shapes = mutableStateMapOf<String, BarAdjustment>()
    val count get() = (choices.keys + shapes.keys).size
    fun geometry(pkg:String) = shapes[pkg] ?: BarAdjustment()
    fun adjust(pkg:String, shape:BarAdjustment) {
        if (geometry(pkg) == shape) return
        if (shape == BarAdjustment()) shapes.remove(pkg) else shapes[pkg] = shape
        prefs.edit {
            if(shape.detail.values.isEmpty()) remove("detail:$pkg") else putString("detail:$pkg",shape.detail.encode())
            if (shape.size == null) remove("size:$pkg") else putInt("size:$pkg", shape.size)
            if (shape.shift == null) remove("shift:$pkg") else putInt("shift:$pkg", shape.shift)
        }
    }

    init {
        val values = prefs.all
        values.keys.filter { it.startsWith("size:") || it.startsWith("shift:") || it.startsWith("detail:") }.forEach {
            val pkg = it.substringAfter(':')
            shapes[pkg] = BarAdjustment(values["size:$pkg"] as? Int, values["shift:$pkg"] as? Int,Details.load(values["detail:$pkg"] as? String))
        }
        choices.putAll(savedAppColors(values))
        val legacy = values.keys.filter { it.startsWith(OLD) }
        if (legacy.isNotEmpty()) prefs.edit {
            legacy.forEach { remove(it) }
            choices.forEach { (pkg, color) -> putString(PREFIX + pkg, color.name) }
        }
    }

    operator fun get(pkg: String) = choices[pkg] ?: BarInk.Auto

    fun set(pkg: String, color: BarInk) {
        if (get(pkg) == color) return
        if (color == BarInk.Auto) {
            choices.remove(pkg)
            prefs.edit { remove(PREFIX + pkg) }
        } else {
            choices[pkg] = color
            prefs.edit { putString(PREFIX + pkg, color.name) }
        }
    }
}

internal fun colorEntries(entries: List<Entry>, query: String): List<Entry> {
    val text = query.trim()
    return entries.filter {
        it.label.contains(text, ignoreCase = true) ||
            it.art?.contains(text, ignoreCase = true) == true ||
            it.id.substringBefore('/').contains(text, ignoreCase = true)
    }.distinctBy { it.id.substringBefore('/') }
}

@Composable internal fun AppInkPicker(pkg: String, modifier: Modifier = Modifier) {
    val colors = LocalModel.current.appColors
    val current = colors[pkg]
    Row(modifier.selectableGroup().background(Color.Black.copy(.22f), CircleShape).padding(6.u)) {
        BarInk.entries.forEach { ink ->
            val name = when (ink) {
                BarInk.Auto -> "Global"
                BarInk.White -> "Putih"
                BarInk.Black -> "Hitam"
            }
            val selected = ink == current
            val fill = when {
                !selected -> Color.Transparent
                ink == BarInk.Auto -> White.copy(.24f)
                ink == BarInk.White -> White
                else -> Color(0xff090d14)
            }
            Box(Modifier.weight(1f).height(100.u).clip(CircleShape).background(fill)
                .selectable(selected, role = Role.RadioButton) { colors.set(pkg, ink) },
                contentAlignment = Alignment.Center) {
                TextLine(name, 34, if (selected) 640 else 470,
                    if (fill == White) Color(0xff101724) else White.copy(if (selected) 1f else .82f))
            }
        }
    }
}

@Composable internal fun BoxScope.AppColorSettings(top: Dp, bottom: Dp) {
    val vm = LocalModel.current
    var query by rememberSaveable { mutableStateOf("") }
    var custom by rememberSaveable { mutableStateOf(false) }
    val results = remember(vm.entries, query) { colorEntries(vm.entries, query) }
    var expanded by rememberSaveable { mutableStateOf("") }
    val apps = if (custom) results.filter {
        vm.appColors[it.pkg] != BarInk.Auto || vm.appColors.geometry(it.pkg) != BarAdjustment()
    } else results
    val list = rememberLazyListState()
    LaunchedEffect(query, custom) { list.scrollToItem(0) }
    Column(Modifier.align(Alignment.BottomCenter).imePadding().padding(top = top + 20.u, bottom = bottom + 14.u)
        .width(1016.u).heightIn(max = 1880.u).glass(.12f,.59f,high = true)
        .clickable(interactionSource = null, indication = null) {}
        .padding(horizontal = 38.u, vertical = 38.u)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically) {
            RoundAction("‹") { vm.back() }
            TextLine("Bilah per aplikasi", 48, 640)
            RoundAction("✓", true) { vm.close() }
        }
        Spacer(Modifier.height(28.u))
        SearchField(query, { query = it }, "Cari aplikasi", false)
        Spacer(Modifier.height(22.u))
        Row(Modifier.fillMaxWidth().selectableGroup().background(White.copy(.1f), CircleShape).padding(6.u)) {
            for (only in listOf(false, true)) {
                val label = if (only) "Khusus  ${vm.appColors.count}" else "Semua"
                TextLine(label, 37, 550, modifier = Modifier.weight(1f).clip(CircleShape)
                    .background(if (custom == only) White.copy(.23f) else Color.Transparent)
                    .selectable(custom == only, role = Role.Tab) { custom = only }
                    .padding(vertical = 24.u), centered = true)
            }
        }
        TextLine("Ketuk nama aplikasi untuk mengatur ukuran dan posisi. Pilih Putih untuk latar gelap.",
            33, 450, White.copy(.83f), Modifier.padding(horizontal = 15.u, vertical = 20.u), lines = 3)
        LazyColumn(Modifier.weight(1f).fillMaxWidth().clip(Curve(.06f)).background(ink.copy(.28f))
            .padding(horizontal = 14.u), state = list) {
            if (apps.isEmpty()) item {
                TextLine(when {
                    !vm.ready -> "Memuat aplikasi…"
                    query.isNotBlank() -> "Aplikasi tidak ditemukan"
                    else -> "Pilih warna di tab Semua untuk menambah aplikasi di sini."
                }, 39, 480, White.copy(.8f), Modifier.fillMaxWidth().padding(45.u), centered = true, lines = 3)
            }
            items(apps, key = { it.pkg }) { entry ->
                Row(Modifier.fillMaxWidth().height(164.u), verticalAlignment = Alignment.CenterVertically) {
                    Row(Modifier.weight(1f).fillMaxHeight().clickable {
                        expanded = if (expanded == entry.pkg) "" else entry.pkg
                    }, verticalAlignment = Alignment.CenterVertically) {
                        AppArt(entry, 88.u)
                        TextLine(entry.label, 36, 540, modifier = Modifier.weight(1f).padding(horizontal = 12.u), lines = 2)
                        TextLine(if(expanded == entry.pkg) "−" else "+",42,520,sky,Modifier.padding(end=12.u))
                    }
                    AppInkPicker(entry.pkg, Modifier.width(488.u))
                }
                if (expanded == entry.pkg) {
                    val shape = vm.appColors.geometry(entry.pkg)
                    val base = GlobalBarService.options
                    val options = shape.applyTo(base).copy(ink=base.ink.forLaunch(vm.appColors[entry.pkg]))
                    IndicatorPreview(options)
                    Spacer(Modifier.height(20.u))
                    DetailControls(options.detail,shape.detail) {vm.appColors.adjust(entry.pkg,shape.copy(detail=it))}
                    IndicatorControls(options, shape) { vm.appColors.adjust(entry.pkg, it) }
                }
                Box(Modifier.fillMaxWidth().height(1.u).background(White.copy(.16f)))
            }
        }
        TextLine("Berlaku saat dibuka lewat GlassOS hingga kembali ke Beranda.", 32, 440, White.copy(.78f),
            Modifier.padding(start = 16.u, end = 16.u, top = 23.u), lines = 2)
    }
}
