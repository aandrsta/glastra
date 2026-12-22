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

@Composable fun EntryButton(activity:Activity,e:Entry, s:Dp=174.u, width:Dp=228.u, label:Boolean=true,
                            hold:(()->Unit)?=null) {
    val vm=LocalModel.current
    Column(Modifier.width(width).press(tap={ vm.open(activity,e,it) },hold=hold ?: {vm.addApp(e)}),
        horizontalAlignment=Alignment.CenterHorizontally) {
        AppArt(e,s)
        if(label){Spacer(Modifier.height(10.u));TextLine(e.label,34,500,modifier=Modifier.fillMaxWidth(),centered=true,glow=true)}
    }
}
fun groups(vm:HomeState):Map<String,List<Entry>> {
    val featured=vm.recent.mapNotNull { vm.lookup[it] } + vm.board.flatMap { it.ids }.mapNotNull { vm.lookup[it] } + vm.entries
    return linkedMapOf("Saran" to featured.distinctBy { it.id }.take(4),
        "Baru Ditambahkan" to vm.entries.sortedByDescending { it.installed }.take(12)) +
        vm.entries.groupBy { it.group }.toSortedMap()
}
@Composable fun Library(activity: Activity,top:Dp) {
    val vm=LocalModel.current
    val groups=remember(vm.entries,vm.recent,vm.board) {groups(vm).toList()}
    LazyColumn(Modifier.fillMaxSize().padding(top=top+8.u),contentPadding=PaddingValues(bottom=240.u)) {
        item {
            Row(Modifier.padding(horizontal=64.u).fillMaxWidth().height(129.u).glass(.5f,.23f,true).clickable {
                vm.query="";vm.screen=Screen.Alphabet
            }, horizontalArrangement=Arrangement.Center,verticalAlignment=Alignment.CenterVertically) {
                SearchSymbol(47.u);Spacer(Modifier.width(30.u));TextLine("Pustaka Aplikasi",46)
            }
            Spacer(Modifier.height(71.u))
        }
        items(groups.chunked(2)) { row ->
            Row(Modifier.padding(horizontal=64.u).fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(52.u)) {
                row.forEach { (title,apps) ->
                    Column(Modifier.width(450.u).height(554.u),horizontalAlignment=Alignment.CenterHorizontally) {
                        Box(Modifier.size(450.u).glass(.25f,.11f).clickable {vm.group=title;vm.screen=Screen.Category}) {
                            apps.take(if(apps.size>4) 3 else 4).forEachIndexed { i,e ->
                                Box(Modifier.offset((35+206*(i%2)).u,(35+206*(i/2)).u)) {
                                    EntryButton(activity,e,width=174.u,label=false)
                                }
                            }
                            if(apps.size>4) apps.drop(3).take(4).forEachIndexed { i,e ->
                                Box(Modifier.offset((241+95*(i%2)).u,(241+95*(i/2)).u)) { AppArt(e,79.u) }
                            }
                        }
                        Spacer(Modifier.height(12.u))
                        TextLine(title,35,550,centered=true,glow=true)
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
    val choices=remember(vm.entries,query,type,vm.group){
        val source=if(type==Screen.Category) groups(vm)[vm.group].orEmpty() else vm.entries
        source.filter { rank(it.label,query)<3 }.sortedBy { rank(it.label,query) }
    }
    val suggestions=remember(vm.board,vm.entries,vm.recent) {
        (vm.recent+vm.board.flatMap {it.ids}+vm.entries.map{it.id}).distinct().mapNotNull{vm.lookup[it]}.take(8)
    }
    val nav= @Composable {
        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
            Box(Modifier.weight(1f)){SearchField(vm.query,{vm.query=it},if(type==Screen.Category) vm.group else "Cari aplikasi",focus)}
            Spacer(Modifier.width(22.u))
            RoundAction("×"){vm.back()}
        }
    }
    val list=rememberLazyListState()
    LaunchedEffect(query){list.scrollToItem(0)}
    Column(Modifier.fillMaxSize().imePadding().navigationBarsPadding().padding(start=49.u,end=49.u,top=top+6.u,bottom=28.u)) {
        if(!find) {
            if(type==Screen.Add || type==Screen.Category)
                TextLine(if(type==Screen.Add)"Tambah ke Beranda" else vm.group,55,650,modifier=Modifier.padding(bottom=30.u))
            nav()
        }
        LazyColumn(Modifier.fillMaxWidth().weight(1f),state=list,contentPadding=PaddingValues(vertical=28.u)) {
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
                choices.groupBy { if(query.isBlank()) it.label.firstOrNull()?.uppercaseChar()?.takeIf(Char::isLetter)?.toString() ?: "#" else "Hasil" }
                    .forEach { (heading,apps) ->
                        item { TextLine(heading,45,650,sky,Modifier.padding(26.u)) }
                        items(apps,key={it.id}) { e-> AppRow(activity,e,type==Screen.Add) }
                    }
            }
        }
        if(find) nav()
    }
}
@Composable fun AppRow(activity:Activity,e:Entry,add:Boolean) {
    val vm=LocalModel.current
    Row(Modifier.fillMaxWidth().height(134.u).press(tap={if(add)vm.addApp(e) else vm.open(activity,e,it)},
        hold={vm.addApp(e)}).padding(horizontal=35.u),verticalAlignment=Alignment.CenterVertically) {
        AppArt(e,90.u);Spacer(Modifier.width(36.u));TextLine(e.label,43,500,modifier=Modifier.weight(1f))
        if(add)TextLine(if(vm.board.any {e.id in it.ids}) "✓" else "＋",44,550,sky)
    }
}
@Composable fun Folder(activity:Activity,item:Tile, top:Dp) {
    val vm=LocalModel.current
    val apps=item.ids.mapNotNull { vm.lookup[it] }
    val pages=apps.chunked(9).ifEmpty { listOf(emptyList()) }
    val pager=rememberPagerState { pages.size }
    Column(Modifier.fillMaxSize().padding(top=top+265.u),horizontalAlignment=Alignment.CenterHorizontally) {
        TextLine(item.title,84,600,modifier=Modifier.clickable {vm.options(item)}.widthIn(max=940.u),centered=true,glow=true)
        Spacer(Modifier.height(78.u))
        Box(Modifier.size(944.u,953.u).glass(.188f,.28f,high=true)
            .clickable(interactionSource=null,indication=null) {}) {
            HorizontalPager(pager,Modifier.fillMaxSize()) { p ->
                Box(Modifier.fillMaxSize()) {
                    pages.getOrNull(p)?.forEachIndexed { i,e ->
                        Box(Modifier.offset((69+284*(i%3)).u,(78+282*(i/3)).u)) {
                            EntryButton(activity,e,width=240.u,hold={vm.extract(item,e.id)})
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
