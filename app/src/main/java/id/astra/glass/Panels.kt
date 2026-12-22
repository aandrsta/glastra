package com.dimsseung.glasstra

import android.appwidget.AppWidgetProviderInfo
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.*
import kotlinx.coroutines.*

@Composable fun RoundAction(text:String, blue:Boolean=false,action:()->Unit) {
    Box(Modifier.size(122.u).clip(CircleShape).background(if(blue) Color(0xff1684ff) else White.copy(.19f))
        .clickable(onClick=action),contentAlignment=Alignment.Center) { TextLine(text,if(blue) 57 else 67,500) }
}
@Composable fun Panels(activity:HomeActivity,top:Dp,bottom:Dp) {
    val vm=LocalModel.current
    val screen=vm.screen
    val item=vm.board.find { it.pos==vm.selected }
    val visible=screen!=Screen.Home && screen!=Screen.Library
    var last by remember { mutableStateOf(screen) }
    if(visible) SideEffect {last=screen}
    val mode=if(visible) screen else last
    val folder=mode==Screen.Folder
    val origin=item?.let {
        TransformOrigin((165+it.pos%4*250)/1080f,(275+(it.pos%24/4)*270)/2340f)
    } ?: TransformOrigin.Center
    val sheet=mode==Screen.Customize || mode==Screen.Options || mode==Screen.Packs || mode==Screen.Widgets || mode==Screen.GlobalBar || mode==Screen.AppColors
    val open=when {
        folder -> scaleIn(spring(.87f,360f),.21f,origin) + fadeIn(tween(112))
        sheet -> slideInVertically(spring(.93f,415f)) {it*2/3} + fadeIn(tween(115))
        else -> slideInVertically(tween(235)) { -it/12 } + fadeIn(tween(170))
    }
    val close=when {
        folder -> scaleOut(tween(215,easing=FastOutSlowInEasing),.21f,origin) + fadeOut(tween(155,45))
        sheet -> slideOutVertically(tween(230)) {it*2/3} + fadeOut(tween(170))
        else -> slideOutVertically(tween(195)) { -it/12 } + fadeOut(tween(155))
    }
    AnimatedVisibility(visible,enter=open,exit=close) {
        Box(Modifier.fillMaxSize().clickable(interactionSource=null,indication=null){vm.back()}) {
            when(mode) {
                Screen.Folder -> if(item!=null)Folder(activity,item,top)
                Screen.Find,Screen.Add,Screen.Alphabet,Screen.Category -> Browse(activity,mode,top,bottom)
                Screen.Customize -> Customize(activity,bottom)
                Screen.GlobalBar -> GlobalBarSettings(activity,top,bottom)
                Screen.AppColors -> AppColorSettings(top,bottom)
                Screen.Widgets, Screen.Packs,Screen.Options -> {
                    val title=when(mode){
                        Screen.Widgets->"Tambah widget"
                        Screen.Packs->"Paket ikon"
                        else -> if(item?.folder==true)"Atur folder" else "Atur pintasan"
                    }
                    Column(Modifier.align(Alignment.BottomCenter).imePadding().padding(top=top+36.u,bottom=bottom+26.u)
                        .width(1018.u).glass(.14f,.59f,high=true).clickable(interactionSource=null,indication=null){}
                        .padding(horizontal=50.u,vertical=45.u)) {
                        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically) {
                            TextLine(title,54,640);RoundAction("×"){vm.back()}
                        }
                        Spacer(Modifier.height(32.u))
                        when(mode) {
                            Screen.Options-> if(item!=null) Options(item)
                            Screen.Packs-> Packs()
                            else -> WidgetList(activity)
                        }
                    }
                }
                else -> Unit
            }
        }
    }
}

@Composable internal fun Setting(title:String,detail:String="",onClick:()->Unit) {
    val action = if (detail=="ON" || detail=="OFF") {
        Modifier.toggleable(value=detail=="ON",role=Role.Switch) { onClick() }
    } else Modifier.clickable(onClick=onClick)
    Row(Modifier.fillMaxWidth().height(132.u).then(action).padding(horizontal=28.u),
        verticalAlignment=Alignment.CenterVertically) {
        TextLine(title,41,500,modifier=Modifier.weight(1f))
        if(detail=="ON" || detail=="OFF") {
            val on=detail=="ON"
            val x=animateDpAsState(if(on) 68.u else 7.u,spring(.90f,600f),label="aktif")
            Box(Modifier.size(142.u,80.u).background(if(on) Color(0xff32cf66) else White.copy(.28f),CircleShape)) {
                val y = 7.u
                Box(Modifier.offset { IntOffset(x.value.roundToPx(),y.roundToPx()) }.size(66.u).background(White,CircleShape))
            }
        } else {
            TextLine(detail,36,500,sky,Modifier.widthIn(max=365.u))
            TextLine("  ›",52,400,White.copy(.72f))
        }
    }
    Box(Modifier.fillMaxWidth().height(1.u).background(White.copy(.18f)))
}
internal fun Boolean.mark()=if(this)"ON" else "OFF"

@Composable private fun StyleExample(style:Style) {
    val vm=LocalModel.current
    val example=remember {Entry("com.dimsseung.glasstra/.Cuaca","Cuaca","", "Cuaca",0L)}
    Box(Modifier.size(176.u).then(if(vm.style==style) Modifier.border(5.u,White,iconCurve) else Modifier),
        contentAlignment=Alignment.Center){AppArt(example,149.u,style)}
}
@Composable private fun BoxScope.Customize(activity:HomeActivity,bottom:Dp) {
    val vm=LocalModel.current
    var more by remember {mutableStateOf(false)}
    val options=listOf("Terang","Gelap","Bening","Berwarna")
    Column(Modifier.align(Alignment.BottomCenter).padding(bottom=bottom+12.u).width(1016.u)
        .heightIn(max=1580.u).glass(.124f,.49f,high=true,elevation=10.dp)
        .clickable(interactionSource=null,indication=null){}.padding(horizontal=53.u,vertical=46.u)) {
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically) {
            RoundAction(if(more)"‹" else "＋"){ if(more) more=false else vm.screen=Screen.Widgets }
            TextLine(if(more)"Wallpaper" else "Sesuaikan",51,640)
            RoundAction("✓",true) {vm.close()}
        }
        Spacer(Modifier.height(42.u))
        Column(Modifier.verticalScroll(rememberScrollState())) {
            if(!more) {
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) {
                    Style.entries.forEachIndexed { i,s ->
                        Column(Modifier.width(220.u).clickable {vm.style=s;vm.preferences()},
                            horizontalAlignment=Alignment.CenterHorizontally) {
                            StyleExample(s)
                            Spacer(Modifier.height(14.u))
                            TextLine(options[i],34,if(vm.style==s) 650 else 480,modifier=Modifier.background(
                                White.copy(if(vm.style==s).17f else 0f),CircleShape).padding(horizontal=14.u,vertical=10.u))
                        }
                    }
                }
                Spacer(Modifier.height(38.u))
                Column(Modifier.clip(Curve(.09f)).background(ink.copy(.31f)).padding(horizontal=15.u)) {
                    Setting("Wallpaper",when(vm.wall){"auto"->"Otomatis";"light"->"Selat";"dark"->"Selat malam";else->"Foto"}){more=true}
                    Setting("Paket ikon",if(vm.pack.isEmpty())"GlassOS" else "Kustom"){vm.screen=Screen.Packs}
                    Setting("Bilah ala iPhone",vm.customBar.mark()){vm.customBar=!vm.customBar;vm.preferences()}
                    Setting("Bilah lintas aplikasi",if(GlobalBarService.running)"Aktif" else "Atur"){vm.screen=Screen.GlobalBar}
                    if(vm.customBar) Setting("Persentase baterai",vm.percent.mark()){vm.percent=!vm.percent;vm.preferences()}
                    Setting("Mode hemat",vm.lite.mark()){vm.lite=!vm.lite;vm.preferences()}
                    if(LocalLightweight.current && !vm.lite) TextLine("Efek kaca diringankan selama hemat daya HP aktif.",32,450,sky,
                        modifier=Modifier.padding(horizontal=28.u,vertical=16.u),lines=2)
                    Setting("Jadikan Beranda utama"){activity.defaultHome()}
                }
            } else {
                listOf("auto" to "Ikuti mode ikon","light" to "Selat siang","dark" to "Selat malam").forEach { (name,label) ->
                    Setting(label,if(vm.wall==name)"✓" else ""){vm.wall=name;vm.preferences();more=false}
                }
                Setting("Pilih foto dari galeri"){activity.photo();more=false}
            }
        }
    }
}
@Composable private fun Packs() {
    val vm=LocalModel.current
    val packs by produceState(emptyList<Pair<String,String>>()) {value=withContext(Dispatchers.IO){ vm.app.iconPacks() }}
    LazyColumn {
        items(listOf("" to "GlassOS")+packs) { (key,title) ->
            Setting(title,if(key==vm.pack)"✓" else "") {vm.pack=key;vm.preferences();vm.back()}
        }
        item { TextLine("Paket dengan appfilter.xml yang kompatibel akan muncul di sini.",35,450,White.copy(.75f),Modifier.padding(24.u),lines=3) }
    }
}
@Composable private fun Options(item:Tile) {
    val vm=LocalModel.current
    Column(Modifier.verticalScroll(rememberScrollState())) {
        if(item.folder) {
            var name by remember(item.pos){mutableStateOf(item.title)}
            SearchField(name,{name=it.take(20)},"Nama folder",false)
            Setting("Simpan nama") {vm.save(vm.board-item+item.copy(title=name.trim().ifEmpty{"Folder"}));vm.back()}
            Setting("Buka folder"){vm.editing=false;vm.screen=Screen.Folder}
        }
        if(item.widget) {
            SizeOptions(spans.indexOf(item.w to item.h)) {i-> val (w,h)=spans[i];vm.resize(item,w,h) }
        }
        if (GlobalBarService.running && !item.folder && !item.widget && item.ids.size == 1) {
            val pkg = item.ids.single().substringBefore('/')
            TextLine("Warna bilah saat dibuka", 41, 570, modifier = Modifier.padding(18.u))
            AppInkPicker(pkg, Modifier.fillMaxWidth())
            TextLine("Pilih Putih untuk latar gelap. Warna berlaku sampai kamu kembali ke Beranda.",
                34, 440, White.copy(.8f), Modifier.padding(22.u), lines = 3)
        }
        if(item.pos>=DOCK) Setting("Pindah ke Beranda") {vm.delete(item);vm.addTile(item)}
        Setting("Hapus dari Beranda"){vm.delete(item);vm.back()}
        TextLine("Aplikasi tetap tersedia di Pustaka.",34,430,White.copy(.8f),Modifier.padding(25.u),lines=2)
    }
}
@Composable fun SizeOptions(index:Int,select:(Int)->Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical=22.u),horizontalArrangement=Arrangement.SpaceEvenly) {
        listOf("Kecil","Sedang","Besar").forEachIndexed { i,title ->
            Box(Modifier.size(280.u,110.u).clip(CircleShape).background(White.copy(if(i==index).24f else .05f))
                .clickable {select(i)},contentAlignment=Alignment.Center){TextLine(title,39)}
        }
    }
}

@Composable private fun WidgetList(activity:HomeActivity) {
    val vm=LocalModel.current
    val providers by produceState(emptyList<Pair<String,AppWidgetProviderInfo>>()) {
        value=withContext(Dispatchers.IO) {runCatching {activity.widgets.installedProviders.map {
            it.loadLabel(activity.packageManager).toString() to it
        }.sortedBy {it.first}}.getOrDefault(emptyList())}
    }
    SizeOptions(vm.requestedSize) {vm.requestedSize=it}
    LazyColumn {
        items(listOf("Jam","Kalender","Baterai")) { kind->Setting(kind,"GlassOS"){vm.addWidget(kind)} }
        item {TextLine("Widget Android",47,650,modifier=Modifier.padding(top=40.u,bottom=16.u))}
        item {TextLine("Pilih widget cuaca atau musik dari aplikasi penyedia di perangkat.",36,450,White.copy(.8f),Modifier.padding(bottom=18.u),lines=3)}
        items(providers) { (title,info)->Setting(title){activity.pickProvider(info)} }
        if(providers.isEmpty()) item {TextLine("Belum ada penyedia widget.",36,480,sky)}
    }
}
