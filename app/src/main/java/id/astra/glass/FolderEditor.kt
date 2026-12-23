package com.dimsseung.glasstra

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp

@Composable private fun FolderPage(title:String,top:Dp,bottom:Dp,save:(()->Unit)?=null,
    content:@Composable ColumnScope.()->Unit) {
    val vm=LocalModel.current
    Column(Modifier.fillMaxSize().imePadding().padding(top=top+30.u,bottom=bottom+26.u)
        .clickable(interactionSource=null,indication=null){}.padding(horizontal=50.u)) {
        Row(Modifier.fillMaxWidth().padding(bottom=32.u),verticalAlignment=Alignment.CenterVertically) {
            RoundAction("×"){vm.back()}
            TextLine(title,52,640,modifier=Modifier.weight(1f),centered=true)
            if(save==null) RoundAction("＋",true){vm.editShelf(-1)} else RoundAction("✓",true,save)
        }
        content()
    }
}

@Composable fun ShelfManager(top:Dp,bottom:Dp) {
    val vm=LocalModel.current
    val shelves=vm.shelves
    FolderPage("Folder Pustaka",top,bottom) {
        TextLine("Ketuk folder untuk mengubah nama dan isi. Gunakan panah untuk mengatur urutan.",
            37,450,White.copy(.86f),Modifier.padding(bottom=36.u),lines=3)
        LazyColumn(verticalArrangement=Arrangement.spacedBy(20.u)) {
            itemsIndexed(shelves) { i,s ->
                Row(Modifier.fillMaxWidth().glass(.32f,.32f).padding(16.u),verticalAlignment=Alignment.CenterVertically) {
                    Column(Modifier.weight(1f).clickable {vm.editShelf(i)}.padding(24.u)) {
                        TextLine(s.title,45,620)
                        TextLine(s.source,34,450,sky)
                    }
                    listOf(-1 to "↑",1 to "↓").forEach { (step,arrow) ->
                        val enabled=i+step in shelves.indices
                        Box(Modifier.size(122.u).clickable(enabled=enabled) {
                            vm.saveShelves(shelves.toMutableList().apply { add(i+step,removeAt(i)) })
                        },contentAlignment=Alignment.Center) { TextLine(arrow,54,500,White.copy(if(enabled)1f else .26f)) }
                    }
                }
            }
            item {Setting("Tambah folder","＋"){vm.editShelf(-1)}}
        }
    }
}

@Composable fun FolderEditor(library:Boolean,item:Tile?,top:Dp,bottom:Dp) {
    val vm=LocalModel.current
    val index=vm.shelfIndex
    val original=if(library) vm.shelves.getOrNull(index) else null
    val anchor=if(library) null else item
    var draft by remember { mutableStateOf(original ?: Shelf(anchor?.title.orEmpty(),include=anchor?.ids.orEmpty().toSet())) }
    var query by remember { mutableStateOf("") }
    var sources by remember { mutableStateOf(false) }
    var confirm by remember { mutableStateOf(false) }
    val auto=remember(draft.source,vm.entries,vm.overrides,vm.counts,vm.board) {
        autoMembers(draft.source,vm.entries,vm.overrides,suggestions(vm)).mapTo(linkedSetOf()) { it.id }
    }
    val selected=remember(auto,draft) { draft.include + (auto-draft.exclude) }
    val available=remember(vm.entries,vm.board,anchor,library,query) {
        val blocked=if(library) emptySet() else vm.board.filter { it!=anchor && (it.folder || it.pos>=DOCK) }
            .flatMap { it.ids }.toSet()
        vm.entries.filter { it.id !in blocked && it.label.contains(query.trim(),true) }
    }
    val editing=original!=null || anchor?.folder==true
    fun save() {
        val name=draft.title.trim().ifEmpty { "Folder" }
        if(library) {
            val next=vm.shelves.toMutableList()
            if(index in next.indices) next[index]=draft.copy(title=name) else next.add(draft.copy(title=name))
            vm.saveShelves(next)
            vm.screen=Screen.Home
        } else {
            if(selected.size<2) return vm.toast("Pilih minimal dua aplikasi")
            val board=runCatching {assembleFolder(vm.board,vm.grid,vm.page,anchor,name,selected)}
                .getOrElse {return vm.toast("Susunan berubah. Silakan pilih ulang.")}
            vm.save(board)
            vm.page=board.first { it.folder && it.ids.toSet()==selected }.pos/vm.grid.capacity
            vm.close()
        }
    }
    FolderPage(if(editing)"Atur folder" else "Buat folder",top,bottom,::save) {
        val size=46.u
        val font=with(LocalDensity.current){size.toSp()}
        BasicTextField(draft.title,{ draft=draft.copy(title=it.take(24)) },
            Modifier.fillMaxWidth().glass(.5f,.32f,true).padding(horizontal=40.u,vertical=33.u),
            textStyle=TextStyle(color=White,fontFamily=inter,fontSize=font),singleLine=true,cursorBrush=SolidColor(sky),
            decorationBox={ field ->
                if(draft.title.isEmpty()) TextLine("Nama folder",46,450,White.copy(.7f))
                field()
            })
        if(library) Setting("Isi otomatis",draft.source){sources=!sources}
        if(sources) {
            LazyColumn(Modifier.weight(1f)) {
                items(folderSources) { source ->
                    Setting(source,if(source==draft.source)"✓" else "") {
                        draft=draft.copy(source=source)
                        sources=false
                    }
                }
            }
        } else {
            TextLine(if(library)"${selected.size} aplikasi dipilih" else
                "${selected.size} dipilih · Minimal dua. Pintasan Beranda akan dipindah ke folder.",
                35,480,White.copy(.87f),Modifier.padding(vertical=24.u),lines=3)
            SearchField(query,{query=it},"Cari aplikasi",false)
            val list=rememberLazyListState()
            LaunchedEffect(query){list.scrollToItem(0)}
            LazyColumn(Modifier.weight(1f),state=list) {
                if(available.isEmpty()) item { TextLine("Tidak ada aplikasi yang cocok",38,modifier=Modifier.padding(30.u)) }
                items(available,key={it.id}) { app ->
                    val checked=app.id in selected
                    Row(Modifier.fillMaxWidth().height(134.u).clickable {
                        draft=draft.toggle(app.id,auto)
                    }.padding(horizontal=22.u),verticalAlignment=Alignment.CenterVertically) {
                        AppArt(app,86.u)
                        TextLine(app.label,42,500,modifier=Modifier.weight(1f).padding(horizontal=28.u))
                        Box(Modifier.size(66.u).background(if(checked)sky else White.copy(.16f),CircleShape),
                            contentAlignment=Alignment.Center) { if(checked) TextLine("✓",43,650,ink) }
                    }
                }
            }
            if(original!=null) {
                Setting(if(confirm)"Ketuk lagi untuk hapus folder" else "Hapus folder") {
                    if(confirm) {
                        vm.saveShelves(vm.shelves.filterIndexed { i,_ -> i!=index })
                        vm.screen=Screen.Shelves
                    } else confirm=true
                }
            }
        }
    }
}
