package com.dimsseung.glasstra

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.*
import kotlinx.coroutines.delay

@Composable fun DragOverlay(activity:HomeActivity,left:Dp,top:Dp) {
    val vm=activity.vm
    val armed=vm.armed
    LaunchedEffect(armed) {
        if(armed!=null && !armed.library && armed.parent==null) {
            delay(640)
            if(vm.drag==null && vm.menu==armed) {
                vm.menu=null
                vm.editing=true
            }
        }
    }
    vm.drag?.let { drag ->
        val zoom=remember { Animatable(1f) }
        LaunchedEffect(drag) { if(!vm.reduced) zoom.animateTo(1.09f,Motion.edit) }
        Box(Modifier.offset(x=left).offset { (drag.finger+drag.offset).pixels() }
            .graphicsLayer { scaleX=zoom.value;scaleY=zoom.value }.shadow(15.dp,iconCurve)) {
            if(drag.tile.widget) Box(Modifier.size(210.u,174.u).glass(),contentAlignment=Alignment.Center) {
                TextLine(drag.tile.kind,34)
            } else TileView(activity,drag.tile,174.u,false)
        }
    }
    val menu=vm.menu
    var last by remember { mutableStateOf(menu) }
    if(menu!=null) SideEffect { last=menu }
    AnimatedVisibility(menu!=null && vm.drag==null,
        enter=fadeIn(tween(110))+scaleIn(Motion.edit,if(vm.reduced) 1f else .94f),
        exit=fadeOut(tween(85))) {
        val pick=menu ?: last ?: return@AnimatedVisibility
        val t=pick.tile
        val entry=vm.lookup[t.ids.firstOrNull()]
        BoxWithConstraints(Modifier.fillMaxSize().background(ink.copy(.16f))
            .clickable(interactionSource=null,indication=null){vm.menu=null}) {
            val x=with(LocalDensity.current){pick.corner.x.toDp()}+left
            val y=with(LocalDensity.current){pick.corner.y.toDp()}
            Column(Modifier.offset(x.coerceIn(24.u,maxOf(24.u,maxWidth-720.u)),
                (if(y>maxHeight/2) y-630.u else y+205.u).coerceAtLeast(top))
                .width(692.u).glass(.15f,.62f,high=true,elevation=12.dp).padding(25.u)) {
                if(pick.library && entry!=null) {
                    Setting("Kategori",effectiveCategory(entry,vm.overrides)){vm.correct(entry)}
                    Setting("Tambah ke Beranda"){vm.menu=null;vm.addApp(entry)}
                } else if(pick.parent!=null && entry!=null) {
                    Setting("Keluarkan dari folder"){vm.menu=null;vm.extract(pick.parent,entry.id)}
                } else {
                    if(!t.folder && t.pos<DOCK) Setting("Buat folder"){vm.editHomeFolder(t)}
                    Setting("Edit Beranda"){vm.menu=null;vm.editing=true}
                    Setting(if(t.folder)"Ganti nama" else "Atur pintasan"){vm.menu=null;vm.options(t)}
                    Setting("Hapus dari Beranda"){vm.menu=null;vm.delete(t)}
                }
            }
        }
    }
}
