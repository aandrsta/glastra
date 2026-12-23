package com.dimsseung.glasstra

import android.app.Activity
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.pager.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.focus.*
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.platform.*
import androidx.compose.ui.unit.*
import androidx.compose.ui.graphics.Color
import java.util.Locale
import kotlinx.coroutines.launch
import androidx.compose.animation.*
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.core.*

@Composable fun EntryButton(activity:Activity,e:Entry, s:Dp=174.u, width:Dp=228.u, label:Boolean=true,
                            hold:(()->Unit)?=null) {
    val vm=LocalModel.current
    Column(Modifier.width(width).then(if(hold==null) Modifier.pickable(e){vm.open(activity,e,it)}
        else Modifier.press(tap={vm.open(activity,e,it)},hold=hold)),
        horizontalAlignment=Alignment.CenterHorizontally) {
        AppArt(e,s)
        if(label){Spacer(Modifier.height(10.u));TextLine(e.label,34,500,modifier=Modifier.fillMaxWidth(),centered=true,glow=true)}
    }
}
fun suggestions(vm:HomeState): List<Entry> {
    val frequent=vm.counts.entries.sortedByDescending { it.value }.mapNotNull { vm.lookup[it.key] }.take(3)
    val featured=frequent + vm.recent.mapNotNull { vm.lookup[it] } + vm.board.flatMap { it.ids }.mapNotNull { vm.lookup[it] } + vm.entries
    return featured.distinctBy { it.id }.take(7)
}

@Composable fun Library(activity: Activity,top:Dp) {
    val vm=LocalModel.current
    val shelves=vm.shelves
    val groups=remember(shelves,vm.entries,vm.recent,vm.board,vm.overrides,vm.counts) {
        val featured=suggestions(vm)
        shelves.map { it.members(autoMembers(it.source,vm.entries,vm.overrides,featured),vm.lookup) }
    }
    LazyColumn(Modifier.fillMaxSize().navigationBarsPadding().padding(top=top+8.u),contentPadding=PaddingValues(bottom=240.u)) {
        item {
            Row(Modifier.padding(horizontal=64.u).fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
                Row(Modifier.weight(1f).height(129.u).glass(.5f,.23f,true).clickable {
                    vm.query="";vm.screen=Screen.Alphabet
                }, horizontalArrangement=Arrangement.Center,verticalAlignment=Alignment.CenterVertically) {
                    SearchSymbol(44.u);Spacer(Modifier.width(24.u));TextLine("Pustaka Aplikasi",44)
                }
                Spacer(Modifier.width(24.u))
                Box(Modifier.size(196.u,129.u).glass(.5f,.29f,true).clickable { vm.screen=Screen.Shelves },
                    contentAlignment=Alignment.Center) { TextLine("Atur",41,600) }
            }
            Spacer(Modifier.height(71.u))
        }
        if(groups.isEmpty()) item {
            Box(Modifier.padding(horizontal=64.u).fillMaxWidth().height(150.u).glass().clickable { vm.editShelf(-1) },
                contentAlignment=Alignment.Center) { TextLine("＋ Tambah folder") }
        }
        items(groups.indices.chunked(2)) { row ->
            Row(Modifier.padding(horizontal=64.u).fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(52.u)) {
                row.forEach { index ->
                    val title=shelves[index].title
                    val apps=groups[index]
                    fun open() {
                        if(apps.isEmpty()) vm.editShelf(index)
                        else {vm.shelfIndex=index;vm.group=title;vm.query="";vm.screen=Screen.Category}
                    }
                    Column(Modifier.width(450.u).height(554.u),horizontalAlignment=Alignment.CenterHorizontally) {
                        Box(Modifier.size(450.u).glass(.25f,.11f).combinedClickable(onClick=::open,onLongClick={vm.editShelf(index)})) {
                            if(apps.isEmpty()) TextLine("＋",88,400,modifier=Modifier.align(Alignment.Center))
                            apps.take(3).forEachIndexed { i,e ->
                                Box(Modifier.offset((35+206*(i%2)).u,(35+206*(i/2)).u)) {
                                    EntryButton(activity,e,width=174.u,label=false)
                                }
                            }
                            apps.drop(3).take(4).forEachIndexed { i,e ->
                                Box(Modifier.offset((241+95*(i%2)).u,(241+95*(i/2)).u)) { AppArt(e,79.u) }
                            }
                        }
                        Spacer(Modifier.height(10.u))
                        HomeLabel(title,Modifier.fillMaxWidth().combinedClickable(onClick=::open,onLongClick={vm.editShelf(index)}))
                    }
                }
            }
        }
    }
}
@Composable fun SearchField(text:String,onText:(String)->Unit,hint:String,focus:Boolean=true) {
    val requester=remember { FocusRequester() }
    val density=LocalDensity.current;val size=44.u
    Row(Modifier.fillMaxWidth().height(134.u).glass(.5f,.40f,true).padding(horizontal=40.u),
        verticalAlignment=Alignment.CenterVertically) {
        SearchSymbol(47.u); Spacer(Modifier.width(31.u))
        BasicTextField(text,{onText(it.take(64))},Modifier.weight(1f).focusRequester(requester),singleLine=true,
            textStyle=TextStyle(color=White,fontFamily=inter,fontSize=with(density){size.toSp()}),
            cursorBrush=SolidColor(sky),decorationBox={ inner ->
                if(text.isEmpty()) TextLine(hint,44,400,White.copy(.78f))
                inner()
            })
        if(text.isNotEmpty()) Box(Modifier.size(82.u).clickable { onText("") },contentAlignment=Alignment.Center){TextLine("×",54)}
    }
    LaunchedEffect(focus){ if(focus) requester.requestFocus() }
}
@Composable fun Browse(activity:Activity,type:Screen,top:Dp,bottom:Dp) {
    val vm=LocalModel.current
    val find=type==Screen.Find
    val focus=type==Screen.Alphabet || find
    val query=vm.query.trim()
    val choices=remember(vm.entries,query,type,vm.shelfIndex,vm.shelves,vm.overrides,vm.counts,vm.recent,vm.board){
        val source=if(type==Screen.Category) vm.shelves.getOrNull(vm.shelfIndex)?.let {
            it.members(autoMembers(it.source,vm.entries,vm.overrides,suggestions(vm)),vm.lookup)
        }.orEmpty() else vm.entries
        source.filter { rank(it.label,query)<3 || query.isNotBlank() &&
            (it.art?.contains(query,true)==true || it.pkg.contains(query,true)) }.sortedBy { rank(it.label,query) }
    }
    val suggestions=remember(vm.board,vm.entries,vm.recent,vm.counts) {
        (vm.counts.keys.sortedByDescending {vm.counts[it]}.take(4)+vm.recent+vm.board.flatMap {it.ids}+vm.entries.map{it.id}).distinct().mapNotNull{vm.lookup[it]}.take(8)
    }
    val nav= @Composable {
        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
            Box(Modifier.weight(1f)){SearchField(vm.query,{vm.query=it},if(type==Screen.Category) vm.group else "Cari aplikasi",focus)}
            Spacer(Modifier.width(22.u))
            RoundAction("×"){vm.back()}
        }
    }
    val list=rememberLazyListState()
    val sections=remember(choices,query) {
        choices.groupBy { if(query.isBlank()) it.label.firstOrNull()?.uppercaseChar()?.takeIf(Char::isLetter)?.toString() ?: "#" else "Hasil" }
    }
    val scope=rememberCoroutineScope()
    val keyboard=LocalSoftwareKeyboardController.current
    LaunchedEffect(query){list.scrollToItem(0)}
    Column(Modifier.fillMaxSize().imePadding().navigationBarsPadding().padding(start=49.u,end=49.u,top=top+6.u,bottom=28.u)) {
        if(!find) {
            if(type==Screen.Add || type==Screen.Category)
                TextLine(if(type==Screen.Add)"Tambah ke Beranda" else vm.group,55,650,modifier=Modifier.padding(bottom=30.u))
            nav()
        }
        Row(Modifier.fillMaxWidth().weight(1f)) {
        LazyColumn(Modifier.weight(1f).fillMaxHeight(),state=list,contentPadding=PaddingValues(vertical=28.u)) {
            if(find && query.isEmpty()) {
                item {
                    TextLine("Saran aplikasi",50,650,modifier=Modifier.padding(start=29.u,bottom=30.u))
                    Column(Modifier.fillMaxWidth().glass(.2f,.33f).padding(vertical=46.u,horizontal=25.u),verticalArrangement=Arrangement.spacedBy(40.u)) {
                        suggestions.chunked(4).forEach { chunk ->
                            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceAround) {
                                chunk.forEach { EntryButton(activity,it) }
                            }
                        }
                    }
                    if(vm.recent.isNotEmpty()) {
                        Row(Modifier.fillMaxWidth().padding(horizontal=28.u,vertical=36.u),horizontalArrangement=Arrangement.SpaceBetween,
                            verticalAlignment=Alignment.CenterVertically) {
                            TextLine("Terakhir dibuka",48,620)
                            TextLine("Hapus",39,500,sky,Modifier.clickable {vm.rememberRecent(emptyList())})
                        }
                        Column(Modifier.fillMaxWidth().glass(.19f,.4f)) {
                            vm.recent.mapNotNull {vm.lookup[it]}.take(4).forEach { e ->
                                AppRow(activity,e,false)
                            }
                        }
                    }
                }
            } else {
                if(choices.isEmpty()) item {TextLine("Aplikasi tidak ditemukan",42,500,modifier=Modifier.padding(32.u))}
                sections
                    .forEach { (heading,apps) ->
                        item { TextLine(heading,45,650,sky,Modifier.padding(26.u)) }
                        items(apps,key={it.id}) { e->
                            Box(if(vm.reduced) Modifier else Modifier.animateItem()) { AppRow(activity,e,type==Screen.Add) }
                        }
                    }
            }
        }
        if(type==Screen.Alphabet && query.isEmpty()) {
            Column(Modifier.width(84.u).verticalScroll(rememberScrollState())) {
                var start=0
                sections.forEach { (title,group) ->
                    val jump=start
                    TextLine(title,34,650,sky,Modifier.fillMaxWidth().clickable {
                        keyboard?.hide()
                        scope.launch { list.scrollToItem(jump) }
                    }.padding(vertical=6.u),centered=true)
                    start+=group.size+1
                }
            }
        }
        }
        if(find) nav()
    }
}
@Composable fun AppRow(activity:Activity,e:Entry,add:Boolean) {
    val vm=LocalModel.current
    Row(Modifier.fillMaxWidth().height(134.u).press(tap={if(add)vm.addApp(e) else vm.open(activity,e,it)},
        hold={if(add) vm.addApp(e) else vm.correct(e)}).padding(horizontal=35.u),verticalAlignment=Alignment.CenterVertically) {
        AppArt(e,90.u);Spacer(Modifier.width(36.u));TextLine(e.label,43,500,modifier=Modifier.weight(1f))
        if(!add)TextLine("•••",32,600,sky,Modifier.clickable { vm.correct(e) }.padding(30.u))
        if(add)TextLine(if(vm.board.any {e.id in it.ids}) "✓" else "＋",44,550,sky)
    }
}
@Composable fun Folder(activity:Activity,item:Tile, top:Dp) {
    val vm=LocalModel.current
    val moving=vm.drag
    val shown=if(moving?.inside!=null) moving.preview(vm).find { it.pos==item.pos } ?: item else item
    val apps=shown.ids.mapNotNull { vm.lookup[it] }
    val pages=apps.chunked(9).ifEmpty { listOf(emptyList()) }
    val pager=rememberPagerState { pages.size }
    LaunchedEffect(pager.currentPage){vm.folderPage=pager.currentPage}
    LaunchedEffect(vm.folderPage) {
        if(moving!=null) pager.animateScrollToPage(vm.folderPage.coerceIn(pages.indices))
    }
    Column(Modifier.fillMaxSize().padding(top=top+265.u),horizontalAlignment=Alignment.CenterHorizontally) {
        Crossfade(item.title,label="Nama folder") { name ->
            TextLine(name,84,600,modifier=Modifier.clickable {vm.options(item)}.widthIn(max=940.u),centered=true,glow=true)
        }
        Spacer(Modifier.height(78.u))
        Box(Modifier.size(944.u,953.u).glass(.188f,.28f,high=true)
            .clickable(interactionSource=null,indication=null) {}) {
            HorizontalPager(pager,Modifier.fillMaxSize()) { p ->
                Box(Modifier.fillMaxSize()) {
                    pages.getOrNull(p)?.forEachIndexed { i,e ->
                        val scale=remember(e.id) { Animatable(if(vm.reduced) 1f else .82f) }
                        LaunchedEffect(scale) { scale.animateTo(1f,Motion.recover) }
                        Box(Modifier.graphicsLayer { scaleX=scale.value;scaleY=scaleX }.offset((69+284*(i%3)).u,(78+282*(i/3)).u)
                            .then(if(moving?.tile?.ids?.contains(e.id)==true) Modifier.background(White.copy(.17f),iconCurve) else Modifier)) {
                            Column(Modifier.width(240.u).pickable(e,item){vm.open(activity,e,it)},horizontalAlignment=Alignment.CenterHorizontally) {
                                AppArt(e,174.u)
                                TextLine(e.label,34,centered=true,glow=true)
                            }
                        }
                    }
                }
            }
            if(pages.size>1)Row(Modifier.align(Alignment.BottomCenter).padding(bottom=30.u)) {
                repeat(pages.size) { Box(Modifier.padding(7.u).size(14.u).background(White.copy(if(pager.currentPage==it)1f else .4f),CircleShape)) }
            }
        }
    }
}
