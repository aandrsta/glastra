package com.dimsseung.glastra

import android.view.KeyEvent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.*
import kotlin.math.abs
import kotlin.math.roundToInt

private val soft=White.copy(.78f)
private val mint=Color(0xff88f4cd)

@Composable internal fun BoxScope.ControlCenter(activity:HomeActivity,top:Dp,bottom:Dp) {
    val vm=LocalModel.current
    val actions=rememberControlActions(activity)
    var draft by remember { mutableStateOf<ControlLayout?>(null) }
    var picking by remember { mutableStateOf(false) }
    val layout=draft ?: vm.controlLayout
    fun cancel() { picking=false; draft=null }
    BackHandler(draft!=null) { if(picking) picking=false else cancel() }
    CompositionLocalProvider(LocalUnit provides LocalUnit.current.coerceIn(.34.dp,.39.dp)) {
        Column(Modifier.fillMaxSize().background(ink.copy(.39f))
            .clickable(interactionSource=null,indication=null) {}
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
            .imePadding().padding(top=top+12.dp,bottom=bottom)
            .padding(horizontal=17.dp),horizontalAlignment=Alignment.CenterHorizontally) {
            Column(Modifier.widthIn(max=480.dp).fillMaxWidth()) {
                Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,
                    horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                    val title=when {
                        picking -> "Pilih aplikasi"
                        draft!=null -> "Atur kontrol"
                        else -> "Pusat Kontrol"
                    }
                    TextLine(title,if(draft==null) 70 else 58,650,modifier=Modifier.weight(1f))
                    when {
                        picking -> Pill("Selesai",true) { picking=false }
                        draft!=null -> {
                            Pill("Batal") { cancel() }
                            Pill("Simpan",true) { vm.saveControls(layout);cancel() }
                        }
                        else -> {
                            IconButton(ControlIcon.Edit,"Atur kontrol") { draft=layout }
                            IconButton(ControlIcon.Close,"Tutup") { vm.close() }
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
                when {
                    picking -> AppPicker(layout) { draft=it }
                    draft!=null -> EditControls(layout,actions,{ draft=it },{ picking=true },activity::requestControlTile)
                    else -> Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom=20.dp),
                        verticalArrangement=Arrangement.spacedBy(12.dp)) {
                        ControlGrid(layout,actions)
                        val hint=if(actions.brightnessWritable) null else actions.brightnessHint
                        Level("Kecerahan",ControlIcon.Sun,actions.brightness,hint,actions::openBrightness,
                            change=actions::setBrightness)
                        Level("Volume media",if(actions.volume==0f) ControlIcon.Muted else ControlIcon.Volume,
                            actions.volume,live=true,change=actions::setVolume)
                        Playback(rememberMediaControls(activity), actions)
                        Shortcuts(layout,{ draft=layout;picking=true }) {
                            vm.close()
                            vm.open(activity,it,null)
                        }
                    }
                }
            }
        }
    }
}

@Composable private fun IconButton(icon:ControlIcon,name:String,tint:Color=White,
                                   fill:Color=White.copy(.16f),action:()->Unit) {
    Box(Modifier.size(48.dp).clip(CircleShape).background(fill)
        .clickable(role=Role.Button,onClick=action).semantics { contentDescription=name },
        contentAlignment=Alignment.Center) { ControlGlyph(icon,tint) }
}

@Composable private fun Pill(text:String,accent:Boolean=false,action:()->Unit) {
    Box(Modifier.height(48.dp).clip(CircleShape).background(if(accent) LocalGlastraAccent.current else White.copy(.16f))
        .clickable(role=Role.Button,onClick=action).padding(horizontal=13.dp),
        contentAlignment=Alignment.Center) { TextLine(text,36,620,if(accent) ink else White) }
}

@Composable private fun ControlGrid(layout:ControlLayout,actions:ControlActions) {
    val compact=layout.columns==4
    Column(verticalArrangement=Arrangement.spacedBy(10.dp)) {
        layout.order.chunked(layout.columns).forEach { row ->
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(9.dp)) {
                row.forEach { control ->
                    val active=actions.active(control)
                    val accent=when(control) {
                        Control.Airplane,Control.Torch -> Color(0xffffd58a)
                        Control.Saver,Control.Network -> mint
                        else -> LocalGlastraAccent.current
                    }
                    val color=if(active) ink else White
                    val label=actions.label(control)
                    val detail=actions.detail(control)
                    Column(Modifier.weight(1f).heightIn(min=if(compact) 88.dp else 98.dp)
                        .glass(.32f,.43f,high=true)
                        .background(if(active) accent.copy(.92f) else Color.Transparent)
                        .clickable(role=Role.Button) { actions.run(control) }.padding(vertical=10.dp),
                        horizontalAlignment=Alignment.CenterHorizontally,
                        verticalArrangement=Arrangement.Center) {
                        ControlGlyph(control.icon,color,if(compact) 24.dp else 28.dp)
                        Spacer(Modifier.height(6.dp))
                        TextLine(label,if(compact) 31 else 36,640,color,centered=true)
                        TextLine(detail,30,500,color.copy(.8f),centered=true)
                    }
                }
                repeat(layout.columns-row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable private fun Level(name:String,icon:ControlIcon,value:Float,hint:String?=null,
                              open:()->Unit={},live:Boolean=false,change:(Float)->Unit) {
    var pending by remember(hint) { mutableStateOf<Float?>(null) }
    val fraction=(pending ?: value).coerceIn(0f,1f)
    val update by rememberUpdatedState(change)
    val touch=if(hint!=null) Modifier.clickable(role=Role.Button,onClick=open)
    else Modifier.semantics(mergeDescendants=true) {
        progressBarRangeInfo=ProgressBarRangeInfo(fraction,0f..1f)
        setProgress { update(it.coerceIn(0f,1f));true }
    }.pointerInput(live) {
        val inset=18.dp.toPx()
        awaitEachGesture {
            val down=awaitFirstDown()
            down.consume()
            var dragging=false
            try {
                while(true) {
                    val event=awaitPointerEvent()
                    val point=event.changes.firstOrNull { it.id==down.id } ?: break
                    if(point.isConsumed || event.changes.size>1) break
                    val delta=point.position-down.position
                    if(!dragging && delta.getDistance()>viewConfiguration.touchSlop) {
                        if(abs(delta.y)>abs(delta.x)) break
                        dragging=true
                    }
                    if(dragging || !point.pressed) {
                        point.consume()
                        val next=((point.position.x-inset)/(size.width-2*inset)).coerceIn(0f,1f)
                        pending=next
                        if(live || !point.pressed) update(next)
                    }
                    if(!point.pressed) break
                }
            } finally { pending=null }
        }
    }
    Column(Modifier.fillMaxWidth().heightIn(min=48.dp).glass(.43f,.46f,high=true).then(touch)
        .padding(horizontal=18.dp,vertical=12.dp),verticalArrangement=Arrangement.spacedBy(9.dp)) {
        Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(9.dp)) {
            ControlGlyph(icon,White,20.dp)
            TextLine(name,36,600,modifier=Modifier.weight(1f))
            TextLine(hint ?: "${(fraction*100).roundToInt()}%",if(hint==null) 36 else 31,600,LocalGlastraAccent.current)
        }
        if(hint==null) Box(Modifier.fillMaxWidth().height(13.dp).clip(CircleShape).background(ink.copy(.48f))) {
            Box(Modifier.fillMaxHeight().fillMaxWidth(fraction).background(
                Brush.horizontalGradient(listOf(LocalGlastraAccent.current,White)),CircleShape))
        }
    }
}

@Composable private fun Playback(media: MediaControls, actions: ControlActions) {
    val playing=media.playing
    var expanded by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth().glass(if(expanded) .22f else .4f,.42f,high=true)
        .padding(horizontal=14.dp,vertical=12.dp)) {
        Row(Modifier.fillMaxWidth(),
            verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(4.dp)) {
            Row(Modifier.weight(1f).heightIn(min=48.dp).clip(Curve(.28f))
                .clickable(role=Role.Button,onClickLabel=if(expanded) "Ciutkan media" else "Opsi media") {
                    expanded=!expanded
                },verticalAlignment=Alignment.CenterVertically) {
                ControlGlyph(ControlIcon.Wave,LocalGlastraAccent.current)
                Column(Modifier.weight(1f).padding(start=7.dp)) {
                    Row(verticalAlignment=Alignment.CenterVertically) {
                        TextLine("Media",40,640)
                        Spacer(Modifier.width(5.dp))
                        ControlGlyph(if(expanded) ControlIcon.Up else ControlIcon.Down,soft,14.dp)
                    }
                    TextLine(if(playing) "Diputar" else "Tidak diputar",31,500,soft)
                }
            }
            IconButton(ControlIcon.Previous,"Sebelumnya",fill=Color.Transparent) {
                media.media(KeyEvent.KEYCODE_MEDIA_PREVIOUS)
            }
            IconButton(if(playing) ControlIcon.Pause else ControlIcon.Play,if(playing) "Jeda" else "Putar",ink,White) {
                media.media(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
            }
            IconButton(ControlIcon.Next,"Berikutnya",fill=Color.Transparent) {
                media.media(KeyEvent.KEYCODE_MEDIA_NEXT)
            }
        }
        if(expanded) {
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                for ((title, action) in listOf("Buka pemutar" to actions::openPlayer, "Panel suara" to actions::openSoundPanel)) {
                    Box(Modifier.weight(1f).heightIn(min=48.dp).clip(CircleShape)
                        .background(White.copy(.14f)).clickable(role=Role.Button,onClick=action),
                        contentAlignment=Alignment.Center) { TextLine(title,34,570,centered=true) }
                }
            }
        }
    }
}

@Composable private fun Shortcuts(layout:ControlLayout,add:()->Unit,launch:(Entry)->Unit) {
    val vm=LocalModel.current
    val apps=layout.apps.mapNotNull { vm.lookup[it] }
    Row(Modifier.fillMaxWidth().glass(.38f,.42f,high=true)
        .then(if(apps.isEmpty()) Modifier.clickable(role=Role.Button,onClick=add) else Modifier)
        .padding(horizontal=12.dp,vertical=12.dp),
        horizontalArrangement=Arrangement.SpaceEvenly,verticalAlignment=Alignment.CenterVertically) {
        if(apps.isEmpty()) {
            TextLine("Tambah pintasan aplikasi",38,580,modifier=Modifier.weight(1f).padding(start=6.dp))
            Box(Modifier.size(48.dp).background(White.copy(.15f),CircleShape),contentAlignment=Alignment.Center) {
                ControlGlyph(ControlIcon.Plus)
            }
        } else {
            apps.forEach { entry ->
                Column(Modifier.weight(1f).clip(Curve(.26f)).clickable(role=Role.Button) { launch(entry) },
                    horizontalAlignment=Alignment.CenterHorizontally) {
                    AppArt(entry,43.dp)
                    Spacer(Modifier.height(5.dp))
                    TextLine(entry.label,31,540,centered=true)
                }
            }
            if(apps.size<ControlLayout.MAX_APPS) {
                Box(Modifier.weight(1f),contentAlignment=Alignment.Center) {
                    IconButton(ControlIcon.Plus,"Tambah pintasan aplikasi",action=add)
                }
            }
        }
    }
}

@Composable private fun EditControls(layout:ControlLayout,actions:ControlActions,
                                     change:(ControlLayout)->Unit,pick:()->Unit,addTile:()->Unit) {
    val vm=LocalModel.current
    val hidden=Control.entries-layout.order.toSet()
    Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom=20.dp),
        verticalArrangement=Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)) {
            TextLine("Tata letak",40,620,modifier=Modifier.weight(1f))
            for(n in 3..4) Pill("$n kolom",layout.columns==n) { change(layout.copy(columns=n)) }
        }
        Column(Modifier.fillMaxWidth().glass(.20f,.48f,high=true).padding(12.dp)) {
            Row(verticalAlignment=Alignment.CenterVertically) {
                TextLine("Pintasan aplikasi",39,600,modifier=Modifier.weight(1f))
                Pill("Pilih (${layout.apps.size}/${ControlLayout.MAX_APPS})",action=pick)
            }
            layout.apps.forEach { id ->
                val entry=vm.lookup[id]
                val label=entry?.label ?: "Tidak tersedia"
                Row(verticalAlignment=Alignment.CenterVertically) {
                    if(entry!=null) AppArt(entry,32.dp)
                    TextLine(label,37,modifier=Modifier.weight(1f).padding(start=10.dp))
                    IconButton(ControlIcon.Minus,"Hapus $label",fill=Color.Transparent) { change(layout.toggleApp(id)) }
                }
            }
        }
        Row(Modifier.fillMaxWidth().glass(.45f,.46f,high=true)
            .clickable(role=Role.Button,onClick=addTile).padding(horizontal=16.dp,vertical=15.dp),
            verticalAlignment=Alignment.CenterVertically) {
            TextLine("Tambahkan ke panel cepat",37,600,modifier=Modifier.weight(1f))
            ControlGlyph(ControlIcon.Plus,LocalGlastraAccent.current)
        }
        TextLine("Urutan kontrol",40,620)
        if(layout.order.isEmpty()) TextLine("Semua kontrol disembunyikan",36,color=soft)
        (layout.order+hidden).forEachIndexed { index,control ->
            val visible=index<layout.order.size
            if(index==layout.order.size) TextLine("Tersembunyi",40,620)
            val label=actions.label(control)
            Row(Modifier.fillMaxWidth().glass(.4f,.49f,high=true).padding(start=14.dp,end=4.dp,top=3.dp,bottom=3.dp),
                verticalAlignment=Alignment.CenterVertically) {
                ControlGlyph(control.icon,if(visible) LocalGlastraAccent.current else soft)
                TextLine(label,37,580,modifier=Modifier.weight(1f).padding(start=10.dp))
                if(visible) {
                    if(index>0) IconButton(ControlIcon.Up,"Naikkan $label",fill=Color.Transparent) {
                        change(layout.move(control,-1))
                    }
                    if(index<layout.order.lastIndex) IconButton(ControlIcon.Down,"Turunkan $label",fill=Color.Transparent) {
                        change(layout.move(control,1))
                    } else Spacer(Modifier.width(48.dp))
                }
                IconButton(if(visible) ControlIcon.Minus else ControlIcon.Plus,
                    if(visible) "Sembunyikan $label" else "Tampilkan $label",
                    if(visible) Color(0xffffb8b0) else mint,Color.Transparent) { change(layout.toggle(control)) }
            }
        }
        Box(Modifier.align(Alignment.CenterHorizontally)) {
            Pill("Kembalikan ke bawaan") { change(ControlLayout()) }
        }
    }
}

@Composable private fun AppPicker(layout:ControlLayout,change:(ControlLayout)->Unit) {
    val vm=LocalModel.current
    var query by remember { mutableStateOf("") }
    val matches=remember(query,vm.entries) { vm.entries.filter { it.label.contains(query.trim(),true) } }
    Row(Modifier.fillMaxWidth().glass(.5f,.48f,capsule=true,high=true).padding(horizontal=16.dp),
        verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)) {
        SearchSymbol(18.dp)
        BasicTextField(query,{ query=it },Modifier.weight(1f).padding(vertical=14.dp)
            .semantics { contentDescription="Cari aplikasi" },singleLine=true,cursorBrush=SolidColor(LocalGlastraAccent.current),
            textStyle=TextStyle(color=White,fontFamily=inter,fontSize=16.sp),
            decorationBox={ field ->
                Box {
                    if(query.isEmpty()) TextLine("Cari aplikasi",40,color=soft)
                    field()
                }
            })
        TextLine("${layout.apps.size}/${ControlLayout.MAX_APPS}",36,600,LocalGlastraAccent.current)
    }
    Spacer(Modifier.height(12.dp))
    LazyColumn(contentPadding=PaddingValues(bottom=18.dp)) {
        if(matches.isEmpty()) item { TextLine("Aplikasi tidak ditemukan",38,color=soft) }
        items(matches,key={it.id}) { entry ->
            val checked=entry.id in layout.apps
            val enabled=checked || layout.apps.size<ControlLayout.MAX_APPS
            Row(Modifier.fillMaxWidth().clip(Curve(.32f)).background(if(checked) LocalGlastraAccent.current.copy(.18f) else Color.Transparent)
                .semantics { selected=checked }
                .clickable(enabled=enabled,role=Role.Button) { change(layout.toggleApp(entry.id)) }
                .padding(horizontal=12.dp,vertical=9.dp),verticalAlignment=Alignment.CenterVertically) {
                AppArt(entry,40.dp)
                TextLine(entry.label,40,550,if(enabled) White else soft,Modifier.weight(1f).padding(horizontal=12.dp))
                if(checked) ControlGlyph(ControlIcon.Check,mint)
                else if(enabled) ControlGlyph(ControlIcon.Plus,soft)
            }
        }
    }
}
