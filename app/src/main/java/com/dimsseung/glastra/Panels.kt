package com.dimsseung.glastra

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
@Composable fun Panels(activity:HomeActivity,top:Dp,bottom:Dp,power:Power) {
    val vm=LocalModel.current
    val screen=vm.screen
    val item=vm.board.find { it.pos==vm.selected }
    val visible=screen!=Screen.Home && screen!=Screen.Library
    var last by remember { mutableStateOf(screen) }
    if(visible) SideEffect {last=screen}
    val mode=if(visible) screen else last
    val folder=mode==Screen.Folder
    val origin=vm.folderOrigin
    val sheet=mode==Screen.Personalize || mode==Screen.CategoryEdit || mode==Screen.Customize || mode==Screen.Options || mode==Screen.Packs || mode==Screen.Widgets || mode==Screen.GlobalBar || mode==Screen.AppColors
    val open=when {
        LocalReduced.current -> fadeIn(tween(95))
        mode==Screen.Category -> scaleIn(Motion.folder,.78f)+fadeIn(tween(135))
        folder -> scaleIn(Motion.folder,.21f,origin) + fadeIn(tween(112))
        sheet -> slideInVertically(spring(.93f,415f)) {it*2/3} + fadeIn(tween(115))
        else -> slideInVertically(tween(235)) { -it/12 } + fadeIn(tween(170))
    }
    val close=when {
        LocalReduced.current -> fadeOut(tween(85))
        mode==Screen.Category -> scaleOut(tween(175),.82f)+fadeOut()
        folder -> scaleOut(tween(215,easing=FastOutSlowInEasing),.21f,origin) + fadeOut(tween(155,45))
        sheet -> slideOutVertically(tween(230)) {it*2/3} + fadeOut(tween(170))
        else -> slideOutVertically(tween(195)) { -it/12 } + fadeOut(tween(155))
    }
    AnimatedVisibility(visible,enter=open,exit=close) {
        Box(Modifier.fillMaxSize().clickable(interactionSource=null,indication=null){vm.back()}) {
            when(mode) {
                Screen.Folder -> if(item!=null)Folder(activity,item,top)
                Screen.Shelves -> ShelfManager(top,bottom)
                Screen.ShelfEdit,Screen.HomeFolderEdit -> FolderEditor(mode==Screen.ShelfEdit,item,top,bottom)
                Screen.Find,Screen.Add,Screen.Alphabet,Screen.Category -> Browse(activity,mode,top,bottom)
                Screen.Personalize -> Personalize(activity,bottom)
                Screen.Customize -> Customize(activity,bottom)
                Screen.Controls -> ControlCenter(activity,top,bottom)
                Screen.Theme -> ThemePanel(activity,top,bottom)
                Screen.Charging -> ChargingPanel(top,bottom,power.pct)
                Screen.GlobalBar -> GlobalBarSettings(activity,top,bottom)
                Screen.AppColors -> AppColorSettings(top,bottom)
                Screen.CategoryEdit,Screen.Widgets, Screen.Packs,Screen.Options -> {
                    val title=when(mode){
                        Screen.CategoryEdit -> "Kategori aplikasi"
                        Screen.Widgets->"Tambah widget"
                        Screen.Packs->"Paket ikon"
                        else -> if(item?.folder==true)"Atur folder" else if(item?.widget==true)"Atur widget" else "Atur pintasan"
                    }
                    Column(Modifier.align(Alignment.BottomCenter).imePadding().padding(top=top+36.u,bottom=bottom+26.u)
                        .width(1018.u).glass(.14f,.59f,high=true).clickable(interactionSource=null,indication=null){}
                        .padding(horizontal=50.u,vertical=45.u)) {
                        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically) {
                            TextLine(title,54,640);RoundAction("×"){vm.back()}
                        }
                        Spacer(Modifier.height(32.u))
                        when(mode) {
                            Screen.CategoryEdit -> vm.correction?.let { e ->
                                TextLine(e.label,40,600,sky)
                                LazyColumn {
                                    item { Setting("Otomatis",e.group){vm.classifyAs(e,null)} }
                                    items(categories) { group ->
                                        Setting(group,if(vm.overrides[e.pkg]==group)"✓" else ""){vm.classifyAs(e,group)}
                                    }
                                }
                            }
                            Screen.Options-> if(item!=null) Options(activity,item)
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
    val example=remember {Entry("com.dimsseung.glastra/.Cuaca","Cuaca","", "Cuaca",0L)}
    Box(Modifier.size(176.u).then(if(vm.style==style) Modifier.border(5.u,White,iconCurve) else Modifier),
        contentAlignment=Alignment.Center){AppArt(example,149.u,style)}
}
@Composable private fun BoxScope.Customize(activity:HomeActivity,bottom:Dp) {
    val vm=LocalModel.current
    val options=listOf("Terang","Gelap","Bening","Berwarna","Otomatis")
    Column(Modifier.align(Alignment.BottomCenter).padding(bottom=bottom+12.u).width(1016.u)
        .heightIn(max=1580.u).glass(.124f,.49f,high=true,elevation=10.dp)
        .clickable(interactionSource=null,indication=null){}.padding(horizontal=53.u,vertical=46.u)) {
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically) {
            RoundAction("＋"){vm.screen=Screen.Widgets}
            TextLine("Sesuaikan",51,640)
            RoundAction("✓",true) {vm.close()}
        }
        Spacer(Modifier.height(42.u))
        Column(Modifier.verticalScroll(rememberScrollState())) {
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) {
                    Style.entries.forEachIndexed { i,s ->
                        Column(Modifier.width(179.u).clickable {vm.style=s;vm.preferences()},
                            horizontalAlignment=Alignment.CenterHorizontally) {
                            StyleExample(s)
                            Spacer(Modifier.height(14.u))
                            TextLine(options[i],31,if(vm.style==s) 650 else 480,modifier=Modifier.background(
                                White.copy(if(vm.style==s).17f else 0f),CircleShape).padding(horizontal=14.u,vertical=10.u))
                        }
                    }
                }
                Spacer(Modifier.height(38.u))
                Column(Modifier.clip(Curve(.09f)).background(ink.copy(.31f)).padding(horizontal=15.u)) {
                    sections.forEachIndexed { index,label ->
                        Setting(label){vm.section=index;vm.editing=false;vm.screen=Screen.Personalize}
                    }
                    Setting("Paket ikon",if(vm.pack.isEmpty())"Glastra" else "Kustom"){vm.screen=Screen.Packs}
                    Setting("Tema & Good Lock","Atur"){vm.screen=Screen.Theme}
                    Setting("Pusat Kontrol","Buka"){vm.openControls()}
                    TextLine("Usap ke bawah dari kanan atas Beranda, mulai di bawah bilah status.",
                        33,450,White.copy(.85f),Modifier.padding(horizontal=28.u,vertical=16.u),lines=3)
                    IslandSettings(vm.islandTimer)
                    Setting("Animasi pengisian",vm.chargingStyle.title){vm.screen=Screen.Charging}
                    Setting("Bilah ala iPhone",vm.customBar.mark()){vm.customBar=!vm.customBar;vm.preferences()}
                    if(vm.customBar) {
                        DetailControls(vm.homeDetail){vm.homeDetail=it;vm.preferences()}
                        StepSlider("Posisi vertikal Beranda",vm.homeShift,-36..36," px"){vm.homeShift=it;vm.preferences()}
                    }
                    Setting("Bilah lintas aplikasi",if(GlobalBarService.running)"Aktif" else "Atur"){vm.screen=Screen.GlobalBar}
                    if(vm.customBar) Setting("Persentase baterai",vm.percent.mark()){vm.percent=!vm.percent;vm.preferences()}
                    Setting("Kurangi gerakan",vm.reduced.mark()){vm.reduced=!vm.reduced;vm.preferences()}
                    Setting("Mode performa",vm.lite.mark()){vm.lite=!vm.lite;vm.preferences()}
                    if(LocalLightweight.current && !vm.lite) TextLine("Efek kaca diringankan selama hemat daya HP aktif.",32,450,sky,
                        modifier=Modifier.padding(horizontal=28.u,vertical=16.u),lines=2)
                    Setting("Jadikan Beranda utama"){activity.defaultHome()}
                    Setting("Mulai ulang Glastra","↻"){activity.restartGlastra()}
                    TextLine("Memuat ulang Beranda dan ikon. Susunan dan pengaturan tetap tersimpan.",
                        33,450,White.copy(.8f),Modifier.padding(horizontal=28.u,vertical=20.u),lines=3)
                }

        }
    }
}
@Composable private fun Packs() {
    val vm=LocalModel.current
    val packs by produceState(emptyList<Pair<String,String>>()) {value=withContext(Dispatchers.IO){ vm.app.iconPacks() }}
    LazyColumn {
        items(listOf("" to "Glastra")+packs) { (key,title) ->
            Setting(title,if(key==vm.pack)"✓" else "") {vm.pack=key;vm.preferences();vm.back()}
        }
        item { TextLine("Paket dengan appfilter.xml yang kompatibel akan muncul di sini.",35,450,White.copy(.75f),Modifier.padding(24.u),lines=3) }
    }
}
@Composable private fun Options(activity:HomeActivity,item:Tile) {
    val vm=LocalModel.current
    Column(Modifier.verticalScroll(rememberScrollState())) {
        if(item.folder) {
            var name by remember(item.pos){mutableStateOf(item.title)}
            SearchField(name,{name=it.take(24)},"Nama folder",false)
            Setting("Simpan nama") {vm.save(vm.board-item+item.copy(title=name.trim().ifEmpty{"Folder"}));vm.back()}
            Setting("Atur isi folder"){vm.editHomeFolder(item)}
            Setting("Buka folder"){vm.editing=false;vm.screen=Screen.Folder}
        }
        if(item.kind==PHOTO) {
            var width by remember(item) {mutableIntStateOf(item.w)}
            var height by remember(item) {mutableIntStateOf(item.h)}
            PhotoSizes(width,height) { w,h -> width=w;height=h }
            Setting("Terapkan ukuran","$width × $height"){vm.resize(item,width,height)}
            Setting(if(vm.importingPhoto)"Memuat foto…" else "Ganti foto") {
                if(!vm.importingPhoto) activity.chooseWidgetPhoto(item.photo)
            }
        } else if(item.widget) {
            SizeOptions(spans.indexOf(item.w to item.h)) {i-> val (w,h)=spans[i];vm.resize(item,w,h) }
        }
        if(!item.widget && !item.folder) vm.lookup[item.ids.firstOrNull()]?.let { e ->
            if(item.pos<DOCK) Setting("Buat folder"){vm.editHomeFolder(item)}
            Setting("Ikon dari foto"){activity.photo(e.pkg)}
            if(e.pkg in vm.icons) Setting("Pulihkan ikon asli"){vm.customIcon(e.pkg,null)}
            Setting("Kategori",effectiveCategory(e,vm.overrides)){vm.correct(e)}
        }
        if (GlobalBarService.running && !item.folder && !item.widget && item.ids.size == 1) {
            val pkg = item.ids.single().substringBefore('/')
            TextLine("Warna bilah saat dibuka", 41, 570, modifier = Modifier.padding(18.u))
            AppInkPicker(pkg, Modifier.fillMaxWidth())
            TextLine("Pilih Putih untuk latar gelap. Warna berlaku sampai kamu kembali ke Beranda.",
                34, 440, White.copy(.8f), Modifier.padding(22.u), lines = 3)
        }
        if(item.pos>=DOCK) Setting("Pindah ke Beranda") {val rest=vm.board-item
            vm.save(rest+vacancy(item,rest,vm.page,vm.grid))
            vm.back()}
        Setting("Hapus dari Beranda"){vm.delete(item);vm.back()}
        if(!item.widget) TextLine("Aplikasi tetap tersedia di Pustaka.",34,430,White.copy(.8f),Modifier.padding(25.u),lines=2)
    }
}
@Composable fun SizeOptions(index:Int,select:(Int)->Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical=22.u),horizontalArrangement=Arrangement.SpaceEvenly) {
        spans.map { (w,h) -> "$w × $h" }.forEachIndexed { i,title ->
            Box(Modifier.size(280.u,110.u).clip(CircleShape).background(White.copy(if(i==index).24f else .05f))
                .clickable {select(i)},contentAlignment=Alignment.Center){TextLine(title,39)}
        }
    }
}

@Composable private fun PhotoSizes(width:Int,height:Int,change:(Int,Int)->Unit) {
    val vm=LocalModel.current
    var custom by remember { mutableStateOf(width!=height || width !in listOf(2,4)) }
    Row(Modifier.fillMaxWidth().padding(vertical=20.u),horizontalArrangement=Arrangement.SpaceEvenly) {
        listOf(2,4,0).forEach { size ->
            val active=if(custom) size==0 else width==size
            Box(Modifier.size(280.u,110.u).clip(CircleShape).background(if(active)White.copy(.24f) else White.copy(.07f))
                .clickable {custom=size==0;if(!custom) change(size,size)},contentAlignment=Alignment.Center) {
                TextLine(if(size==0)"Kustom" else "$size × $size",39,550)
            }
        }
    }
    if(custom) {
        StepSlider("Lebar",width,1..vm.grid.columns," kolom") {change(it,height)}
        StepSlider("Tinggi",height,1..vm.grid.rows," baris") {change(width,it)}
    }
}

@Composable private fun WidgetList(activity:HomeActivity) {
    val vm=LocalModel.current
    val providers by produceState<List<Pair<String,AppWidgetProviderInfo>>?>(null,vm.generation) {
        value=withContext(Dispatchers.IO) {
            runCatching {
                activity.widgets.getInstalledProvidersForPackage(DAERI_PACKAGE,android.os.Process.myUserHandle())
                    .filter { it.provider.packageName==DAERI_PACKAGE }
                    .map { it.loadLabel(activity.packageManager).toString() to it }.sortedBy {it.first}
            }.getOrDefault(emptyList())
        }
    }
    val w=vm.photoWidth.coerceIn(1,vm.grid.columns)
    val h=vm.photoHeight.coerceIn(1,vm.grid.rows)
    LazyColumn {
        item { InteractiveWidgetPicker() }
        item {
            TextLine(PHOTO,47,650,modifier=Modifier.padding(vertical=14.u))
            PhotoSizes(w,h){width,height -> vm.photoWidth=width;vm.photoHeight=height}
            Setting(if(vm.importingPhoto)"Memuat foto…" else "Pilih foto","$w × $h"){
                if(!vm.importingPhoto)activity.chooseWidgetPhoto()
            }
            TextLine("Daeri",47,650,modifier=Modifier.padding(top=46.u,bottom=12.u))
            if(!providers.isNullOrEmpty()) SizeOptions(vm.requestedSize) {vm.requestedSize=it}
            else TextLine(if(providers==null)"Memuat widget…" else "Widget Daeri belum tersedia di perangkat ini.",
                36,450,White.copy(.8f),Modifier.padding(vertical=24.u),lines=3)
        }
        items(providers.orEmpty()) { (title,info)->Setting(title){activity.pickProvider(info)} }
    }
}
