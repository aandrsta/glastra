package com.dimsseung.glasstra

import androidx.compose.foundation.gestures.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.*
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.unit.IntOffset
import kotlin.math.roundToInt

data class Pickup(val tile:Tile, val corner:Offset, val parent:Tile?=null, val library:Boolean=false)
data class Drop(val item:Tile, val start:Offset, val end:Offset)

class DragSession(val pickup:Pickup, val original:List<Tile>, down:Offset) {
    val tile = pickup.tile
    val offset = pickup.corner - down
    var finger by mutableStateOf(down)
    var target by mutableIntStateOf(-1)
    var center by mutableStateOf(false)
    var merge by mutableStateOf(false)
    var inside by mutableStateOf<Tile?>(pickup.parent)
    var index by mutableIntStateOf(-1)
    val base = pickup.parent?.let { parent ->
        original-parent+listOfNotNull(parent.withMembers(parent.ids-tile.ids.toSet()))+tile
    } ?: if(pickup.library) original+tile else original

    fun preview(vm:HomeState):List<Tile> {
        val folder = inside
        if(folder!=null) {
            if(index<0) return original
            val member=tile.ids.single()
            val newFolder=if(member in folder.ids) folder else folder.copy(ids=folder.ids+member)
            return base.filterNot { it.pos==tile.pos || it.pos==folder.pos }+
                reorderFolder(newFolder,member,index)
        }
        val destination=base.find { it.pos==target }
        val group=vm.lookup[tile.ids.firstOrNull()]?.let { effectiveCategory(it,vm.overrides) }
        val other=vm.lookup[destination?.ids?.firstOrNull()]?.let { effectiveCategory(it,vm.overrides) }
        val name=group?.takeIf { it!="Lainnya" && it==other } ?: "Folder"
        val result=rearrange(base,tile.pos,target,merge,vm.grid,name)
        return if(result===base) original else result
    }
}

fun Offset.pixels()=IntOffset(x.roundToInt(),y.roundToInt())

// The parent keeps the pointer stream when a source page or folder leaves composition.
@Composable fun Modifier.trackDrag(vm:HomeState):Modifier {
    return pointerInput(vm) {
        awaitEachGesture {
            val down=awaitFirstDown(false,PointerEventPass.Initial)
            val origin=down.position-Offset(vm.deckLeft,0f)
            val immediate=vm.editing && vm.screen==Screen.Home && vm.menu==null
            val initial=if(immediate) vm.pickAt?.invoke(origin) else null
            var completed=false
            try {
                while(true) {
                    val event=awaitPointerEvent(PointerEventPass.Initial)
                    val p=event.changes.singleOrNull()?.takeIf { it.id==down.id } ?: break
                    if(!p.pressed) {
                        if(p.changedToUp()) {
                            vm.drag?.let {
                                p.consume()
                                it.finger=p.position-Offset(vm.deckLeft,0f)
                                if(it.inside==null) vm.moveDrag?.invoke(it)
                                vm.finishDrag?.invoke(it)
                            }
                            completed=true
                        }
                        break
                    }
                    val point=p.position-Offset(vm.deckLeft,0f)
                    val armed=vm.armed ?: initial
                    if(armed!=null && vm.drag==null && (point-origin).getDistance()>viewConfiguration.touchSlop) {
                        if(armed.library && vm.board.any { armed.tile.ids.first() in it.ids }) {
                            vm.armed=null
                            vm.toast("Aplikasi sudah ada di Beranda")
                            break
                        }
                        vm.menu=null
                        vm.drag=DragSession(armed,vm.board,origin)
                        vm.editing=true
                        if(armed.parent==null) {
                            if(armed.library) vm.page=vm.pages-1
                            vm.screen=Screen.Home
                        }
                    }
                    vm.drag?.let {
                        p.consume()
                        it.finger=point
                        vm.moveDrag?.invoke(it)
                    }
                }
            } finally {
                if(!completed && vm.drag!=null) vm.menu=null
                vm.armed=null
                vm.drag=null
            }
        }
    }
}

@Composable fun Modifier.pickable(e:Entry, parent:Tile?=null, tap:(android.graphics.Rect?)->Unit):Modifier {
    val vm=LocalModel.current
    val anchor=remember { mutableStateOf<androidx.compose.ui.layout.LayoutCoordinates?>(null) }
    return onPlaced { anchor.value=it }.press(tap,hold={
        val bounds=anchor.value?.takeIf { it.isAttached }?.boundsInRoot() ?: return@press
        val icon=Offset(bounds.left+(bounds.width-174f*vm.deckUnit).coerceAtLeast(0f)/2,bounds.top)
        val pickup=Pickup(Tile(-2,listOf(e.id)),icon-Offset(vm.deckLeft,0f),parent,parent==null)
        vm.armed=pickup
        vm.menu=pickup
    })
}
