package com.dimsseung.glasstra

import androidx.compose.foundation.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import android.graphics.BitmapFactory
import java.io.File
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.*
import kotlinx.coroutines.*
import kotlin.math.roundToInt

val sections=listOf("Wallpaper","Ikon dan nama","Grid Beranda","Dock")

@Composable fun BoxScope.Personalize(activity:HomeActivity,bottom:Dp) {
    val vm=activity.vm
    val section=vm.section
    var full by remember { mutableStateOf(false) }
    var draft by remember(vm.grid) { mutableStateOf(vm.grid) }
    val original=remember { vm.look to vm.wall }
    val look=vm.look
    val photos by produceState(emptyList<String>(),vm.wall) {
        value=withContext(Dispatchers.IO) {
            vm.app.filesDir.list().orEmpty().filter { it.startsWith("foto-") }.sortedDescending()
        }
    }
    fun update(next:Look) { vm.look=next;vm.preferences() }
    if(section==0) Box(Modifier.fillMaxSize().pointerInput(Unit) {
        detectTransformGestures { _,pan,zoom,_ ->
            val current=vm.look
            update(current.set(Knob.Zoom,(current[Knob.Zoom]*zoom).roundToInt())
                .set(Knob.PanX,current[Knob.PanX]+(200*pan.x/size.width).roundToInt())
                .set(Knob.PanY,current[Knob.PanY]+(200*pan.y/size.height).roundToInt()))
        }
    }.clickable(interactionSource=null,indication=null){full=!full})
    else Box(Modifier.fillMaxSize().clickable(interactionSource=null,indication=null){full=!full})
    if(full) {
        Box(Modifier.align(Alignment.TopEnd).padding(top=180.u,end=36.u)) {RoundAction("‹"){full=false}}
        return
    }
    Column(Modifier.align(Alignment.BottomCenter).padding(bottom=bottom+12.u).width(1016.u)
        .heightIn(max=1020.u).glass(.13f,.62f,high=true,elevation=10.dp)
        .clickable(interactionSource=null,indication=null){}.padding(38.u)) {
        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.SpaceBetween) {
            RoundAction("‹") {vm.back()}
            TextLine(sections[section],48,640)
            TextLine("Lihat",39,600,sky,Modifier.clickable {full=true}.padding(14.u))
            RoundAction("✓",true) { if(vm.grid!=draft) vm.changeGrid(draft); vm.close() }
        }
        Spacer(Modifier.height(20.u))
        Column(Modifier.verticalScroll(rememberScrollState())) {
            when(section) {
                0 -> {
                    TextLine("Cubit atau geser wallpaper. Ketuk area atas untuk melihat seluruh Beranda.",34,480,sky,lines=3)
                    val choices=listOf("auto" to "Ikon","system" to "Sistem","light" to "Siang","dark" to "Malam",
                        "solid" to "Polos","gradient" to "Gradasi")+photos.mapIndexed { i,name->name to "Foto ${i+1}" }
                    Spacer(Modifier.height(18.u))
                    LazyRow(Modifier.height(260.u),horizontalArrangement=Arrangement.spacedBy(20.u)) {
                        itemsIndexed(choices,key={_,item -> item.first}) { _,(name,title) ->
                            val selected=vm.wall==name
                            val shape=Curve(.24f)
                            val app=vm.app
                            val thumb by produceState<android.graphics.Bitmap?>(null,name) {
                                value=withContext(Dispatchers.IO) {
                                    val opts=BitmapFactory.Options().apply { inSampleSize=8 }
                                    when {
                                        name.startsWith("foto-")-> BitmapFactory.decodeFile(File(app.filesDir,name).path,opts)
                                        name=="dark" -> BitmapFactory.decodeResource(app.resources,R.drawable.selat_malam,opts)
                                        name=="light" -> BitmapFactory.decodeResource(app.resources,R.drawable.selat_siang,opts)
                                        else -> null
                                    }
                                }
                            }
                            Column(Modifier.width(163.u).clickable {vm.wall=name;vm.preferences()},
                                horizontalAlignment=Alignment.CenterHorizontally) {
                                Box(Modifier.size(157.u,189.u).clip(shape)
                                    .background(White.copy(.12f))
                                    .then(if(selected) Modifier.border(5.u,White,shape) else Modifier)
                                    .padding(7.u).clip(shape),contentAlignment=Alignment.Center) {
                                    val image=thumb
                                    when {
                                        image!=null -> Image(image.asImageBitmap(),title,Modifier.fillMaxSize(),contentScale=ContentScale.Crop)
                                        name=="solid" -> Box(Modifier.fillMaxSize().background(hue(look[Knob.Hue])))
                                        name=="gradient" -> Box(Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Brush.linearGradient(
                                            listOf(hue(look[Knob.Hue]),hue(look[Knob.EndHue])))))
                                        name=="system" -> TextLine("◐",78)
                                        name=="auto" -> TextLine("A",70,620)
                                    }
                                }
                                Spacer(Modifier.height(9.u))
                                TextLine(title,32,600,if(selected) sky else White)
                            }
                        }
                    }
                    Setting("Impor foto"){activity.photo()}
                    Setting("Pulihkan pratinjau awal"){vm.wall=original.second;update(original.first)}
                    repeat(3) { i ->
                        val key="wallSlot$i"
                        var preset by remember { mutableStateOf(vm.prefs.getString(key,null)) }
                        Row(Modifier.fillMaxWidth().height(114.u),verticalAlignment=Alignment.CenterVertically) {
                            TextLine("Profil ${i+1}",38,modifier=Modifier.weight(1f))
                            if(preset!=null) Tool("Pakai") {
                                val raw=preset ?: return@Tool
                                vm.wall=raw.substringBefore('|')
                                update(look.replaceWall(Look.parse(raw.substringAfter('|'))))
                            }
                            Tool(if(preset==null)"Simpan" else "Timpa") {
                                preset=vm.wall+"|"+look.wall().encode()
                                vm.prefs.edit().putString(key,preset).apply()
                            }
                        }
                    }
                }
                1 -> {
                    Setting("Ikon besar",vm.large.mark()){ vm.large=!vm.large;vm.preferences() }
                    Setting("Nama ikon",vm.labels.mark()){vm.labels=!vm.labels;vm.preferences()}
                    Setting("Bayangan nama",vm.shadow.mark()){vm.shadow=!vm.shadow;vm.preferences()}
                    Setting("Warna nama",listOf("Otomatis","Putih","Hitam","Kustom")[vm.labelMode]){
                        vm.labelMode=(vm.labelMode+1)%4;vm.preferences()
                    }
                    if(vm.labelMode==0) TextLine("Satu warna untuk semua nama di Beranda, mengikuti wallpaper.",
                        33,450,White.copy(.8f),Modifier.padding(22.u),lines=2)
                }
                2 -> {
                    StepSlider("Kolom",draft.columns,4..6,""){draft=draft.copy(columns=it)}
                    StepSlider("Baris",draft.rows,4..8,""){draft=draft.copy(rows=it)}
                }
                3 -> StepSlider("Slot dock",draft.slots,2..6,""){draft=draft.copy(slots=it)}
            }
            if(draft!=vm.grid) Setting("Terapkan susunan","Pertahankan isi"){vm.changeGrid(draft)}
            val range=when(section) {
                0 -> Knob.Zoom..Knob.Parallax
                1 -> Knob.Icon..Knob.LabelHue
                2 -> Knob.Horizontal..Knob.Indicator
                else -> Knob.DockHeight..Knob.DockY
            }
            Knob.entries.filter { it in range }.forEach { k ->
                Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        StepSlider(k.title,look[k],k.range,k.suffix){update(vm.look.set(k,it))}
                    }
                    TextLine("↺",52,500,sky,Modifier.clickable {update(vm.look.set(k,k.initial))}.padding(22.u))
                }
            }
        }
    }
}
