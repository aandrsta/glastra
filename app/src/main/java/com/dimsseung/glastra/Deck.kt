package com.dimsseung.glastra

import android.app.Activity
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.input.pointer.*
import androidx.compose.ui.platform.*
import androidx.compose.ui.unit.*
import kotlinx.coroutines.delay
import kotlin.math.*

@Composable fun Deck(activity: HomeActivity, top:Dp, step:Dp, dock:Dp, power:Power, shift:MutableFloatState,
                     statusBottom: Int) {
    val vm=LocalModel.current
    val count=vm.pages
    val edit=vm.editing
    val lightRendering=LocalReduced.current || power.save
    val pager=rememberPagerState(initialPage=vm.page) { count+1 }
    val ds=LocalDensity.current
    val u=LocalUnit.current
    val px=with(ds){u.toPx()}
    val grid=vm.grid
    val capacity=grid.capacity
    val look=vm.look
    val stride=1000f/grid.columns*look[Knob.Horizontal]/100f
    val dockStride=(look[Knob.DockWidth]-54f)/grid.slots
    val dockHeight=u*look[Knob.DockHeight]
    val homeSize=minOf((look[Knob.Icon]+if(vm.large) 22 else 0).u,u*(stride-18f),
        step-(if(!vm.labels || vm.large) 12 else maxOf(58,look[Knob.Label]+24)).u).coerceAtLeast(64.u)
    val dockSize=minOf(look[Knob.DockIcon].u,u*(dockStride-20f),dockHeight-24.u)
    val drag=vm.drag
    val target=drag?.target ?: -1
    val merge=drag?.merge==true
    val haptic=LocalHapticFeedback.current
    var drop by remember { mutableStateOf<Drop?>(null) }
    val displayed=remember(vm.board,drag,target,merge,drag?.index,drag?.inside) {
        if(drag!=null && drag.inside==null) drag.preview(vm) else vm.board
    }
    var dots by remember { mutableStateOf(false) }
    val lib=pager.currentPage==count && !edit
    var adjacent by remember { mutableIntStateOf(0) }
    LaunchedEffect(vm.ready) {
        if(vm.ready) {delay(480);adjacent=1}
    }
    fun delta(pos:Int)=if(pos>=DOCK) dockSize else homeSize
    fun coord(pos:Int):Offset {
        val center=if(pos>=DOCK) 540+(pos-DOCK-(grid.slots-1)/2f)*dockStride
            else 540+(pos%capacity%grid.columns-(grid.columns-1)/2f)*stride
        val y=if(pos>=DOCK) dock+(dockHeight-dockSize)/2 else top+step*(pos%capacity/grid.columns)
        return Offset(center*px-with(ds){delta(pos).toPx()}/2,with(ds){y.toPx()})
    }
    fun hit(p:Offset):Int {
        val x=p.x/px
        val y=with(ds){p.y.toDp()}
        if(x !in 0f..1080f) return -1
        if(y>=dock && y<=dock+dockHeight) return DOCK+((x-540)/dockStride+grid.slots/2f).toInt().coerceIn(0,grid.slots-1)
        if(y<top-18*u || y>=top+step*grid.rows-18*u) return -1
        return pager.currentPage*capacity+((y-top+18*u)/step).toInt().coerceIn(0,grid.rows-1)*grid.columns+
            ((x-540)/stride+grid.columns/2f).toInt().coerceIn(0,grid.columns-1)
    }
    fun origin(p:Int):TransformOrigin {
        val xy=coord(p)+Offset(with(ds){delta(p).toPx()}/2,with(ds){delta(p).toPx()}/2)
        return TransformOrigin(xy.x/(1080*px),xy.y/activity.window.decorView.height.coerceAtLeast(1))
    }
    fun move(d:DragSession) {
        val p=d.finger
        if(d.inside!=null) {
            val x=p.x/px-68
            val y=(p.y-with(ds){top.toPx()})/px-445
            if(x in -48f..992f && y in -48f..1001f) {
                d.index=vm.folderPage*9+((y-24)/282).toInt().coerceIn(0,2)*3+((x-44)/284).toInt().coerceIn(0,2)
                return
            }
            vm.screen=Screen.Home
            d.inside=null
            d.index=-1
        }
        val to=hit(p)
        val radius=with(ds){homeSize.toPx()}/2f
        val center=to in 0 until DOCK && !d.tile.widget && !d.tile.folder && to!=d.tile.pos &&
            (coord(to)+Offset(radius,radius)-p).getDistance() <= radius &&
            d.base.any { it.pos==to && !it.widget }
        d.merge=center
        d.target=to
        d.center=center
    }
    SideEffect {
        vm.deckUnit=px
        vm.pickAt={ point -> vm.board.find { hit(point) in it.cells(grid) }?.let { Pickup(it,coord(it.pos)) } }
        vm.moveDrag=::move
        vm.finishDrag={ d ->
            val result=d.preview(vm)
            if(vm.board==d.original && validBoard(result,grid) && result!=vm.board) {
                if(d.inside==null && d.target>=0 && !vm.reduced && !d.merge)
                    drop=Drop(d.tile,d.finger+d.offset,coord(d.target))
                vm.save(result)
            }
            vm.page=pager.currentPage.coerceAtMost(vm.pages-1)
        }
    }
    DisposableEffect(vm) {
        onDispose { vm.pickAt=null; vm.moveDrag=null; vm.finishDrag=null }
    }
    LaunchedEffect(drop) { if(drop!=null) { delay(340); drop=null } }
    LaunchedEffect(vm.page,count,edit,drag==null) {
        if(vm.page!=pager.currentPage && !pager.isScrollInProgress && (drag==null || drag.pickup.library)) pager.animateScrollToPage(vm.page.coerceIn(0,count),animationSpec=Motion.page)
    }
    LaunchedEffect(pager.settledPage) {
        if(vm.drag==null || pager.settledPage<count) vm.page=pager.settledPage
    }
    LaunchedEffect(lightRendering,px,look[Knob.Parallax]) {
        shift.floatValue=0f
        if(!lightRendering) snapshotFlow { pager.currentPage+pager.currentPageOffsetFraction }.collect {
            shift.floatValue=-sin(it*PI).toFloat()*look[Knob.Parallax]*px
        }
    }
    LaunchedEffect(pager.isScrollInProgress) {
        if(pager.isScrollInProgress) dots=true else {delay(650);dots=false}
    }
    LaunchedEffect(drag,target,drag?.center) {
        if(drag==null || target<0) return@LaunchedEffect
        if(target!=drag.tile.pos && (displayed!=vm.board || drag.center))
            haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
        val item=drag.base.find { it.pos==target && !it.widget }
        if(drag.center && item?.folder==true && item==vm.board.find { it.pos==target }) {
                delay(Motion.hover)
                vm.selected=target
                vm.folderOrigin=origin(target)
                vm.folderPage=0
                drag.index=item.ids.size
                drag.inside=item
                vm.screen=Screen.Folder
        }
    }
    val edge by remember(drag,px) { derivedStateOf { when {
        drag==null -> 0
        drag.finger.x<px*64 -> -1
        drag.finger.x>px*1016 -> 1
        else -> 0
    } } }
    LaunchedEffect(edge,drag,drag?.inside) {
        if(edge!=0 && drag!=null) while(vm.drag===drag) {
            delay(Motion.edge)
            val folder=drag.inside
            if(folder!=null) {
                val next=(vm.folderPage+edge).coerceIn(0,(folder.ids.size-1)/9)
                if(next==vm.folderPage) break
                vm.folderPage=next
            } else {
                val next=(pager.currentPage+edge).coerceIn(0,count)
                if(next==pager.currentPage) break
                pager.animateScrollToPage(next,animationSpec=Motion.page)
            }
            move(drag)
        }
    }
    val shake = if(edit && vm.screen==Screen.Home && !vm.reduced) {
        rememberInfiniteTransition(label="edit").animateFloat(0f,6.283185f,
            infiniteRepeatable(tween(320,easing=LinearEasing)),label="goyang")
    } else null
    val editScale=animateFloatAsState(if(edit && !vm.reduced) .965f else 1f, Motion.edit,label="Edit")
    fun wobble(item:Tile)=shake?.let { sin(it.value+item.pos*2.39f)*1.15f } ?: 0f
    @Composable fun Display(item:Tile) {
        val p=item.pos
        val s=delta(p)
        val label=p<DOCK
        val pos=coord(p)
        val pivot=origin(p)
        val destination=animateOffsetAsState(pos,if(vm.reduced) snap() else Motion.settle(),label="Geser")
        val scale=animateFloatAsState(if(target==p && merge) 1.1f else 1f,Motion.edit,label="Gabung")
        val hidden=drag?.tile?.ids==item.ids && !item.widget && drag.inside==null ||
            drag?.tile==item || (drop?.item?.ids==item.ids && !item.widget)
        val w=if(item.widget) s+u*((item.w-1)*stride) else s
        val h=if(item.widget) step*(item.h-1)+s else s
        Box(Modifier.offset { destination.value.pixels() }.graphicsLayer {
            rotationZ=wobble(item)
            alpha=if(hidden) .08f else 1f
            scaleX=scale.value*editScale.value;scaleY=scaleX
        }) {
            if(item.widget) WidgetTile(activity,item,w,h,power)
            else {
                val width=if(label) minOf(234.u,u*(stride-6f)) else s
                Box(Modifier.offset(x=(s-width)/2).width(width),contentAlignment=Alignment.TopCenter) {
                    TileView(activity,item,s,label) {
                        vm.folderOrigin=pivot
                        val pickup=Pickup(item,pos)
                        vm.armed=pickup
                        vm.menu=pickup
                    }
                }
            }
            if(edit && !hidden) {
                Box(Modifier.size(w,h).clickable { vm.folderOrigin=pivot;vm.options(item) })
                Box(Modifier.offset((-25).u,(-25).u).size(66.u).background(White.copy(.93f),CircleShape)
                    .clickable {vm.delete(item)},contentAlignment=Alignment.Center) { TextLine("−",50,600,ink) }
            }
        }
    }
    val front = vm.screen==Screen.Home
    Box(Modifier.fillMaxSize().then(if(front && !lib && !edit) Modifier.pointerInput(px, statusBottom) {
        val velocity=androidx.compose.ui.input.pointer.util.VelocityTracker()
        var total=0f
        var destination: Screen? = null
        try {
            detectDragGestures(orientationLock = Orientation.Vertical, shouldAwaitTouchSlop = { true },
                onDragStart={ down, _, _ ->
                val start = down.position
                destination = if (pager.isScrollInProgress || vm.drag != null) null
                    else Motion.homePull(start.x, start.y, size.width, size.height, statusBottom)
                total=0f
                velocity.resetTracking()
            },
                onDragCancel={vm.pull=0f},onDragEnd={
                    if(Motion.search(total,velocity.calculateVelocity().y/px)) {
                        when (destination) {
                            Screen.Controls -> vm.openControls()
                            Screen.Find -> { vm.query=""; vm.screen=Screen.Find }
                            else -> Unit
                        }
                    }
                    vm.pull=0f
                }) { change, amount ->
                if (destination == null) return@detectDragGestures
                velocity.addPosition(change.uptimeMillis,change.position)
                total+=amount.y/px
                vm.pull=(total/240f).coerceIn(0f,1f)
                change.consume()
            }
        } finally { vm.pull=0f }
    } else Modifier)) {
        HorizontalPager(pager,Modifier.fillMaxSize(),userScrollEnabled=drag==null && front,
            beyondViewportPageCount=adjacent,
            flingBehavior=PagerDefaults.flingBehavior(pager,snapAnimationSpec=Motion.page)) { index ->
            // Compose the nearest page while idle. During a swipe move cached layers only.
            val pageLayer=Modifier.fillMaxSize().graphicsLayer {
                val distance=abs(pager.getOffsetDistanceInPages(index)).coerceAtMost(1f)
                val zoom=if(vm.reduced) 1f else 1f-.065f*distance
                scaleX=zoom;scaleY=zoom
            }
            if(index==count && !edit) Box(pageLayer) { Library(activity,top) }
            else Box(pageLayer.pointerInput(edit) {
                detectTapGestures(onLongPress={vm.editing=true},onTap={if(edit)vm.back()})
            }) {
                displayed.filter { it.pos/capacity==index && it.pos<DOCK }.forEach { item ->
                    key(item.ids,item.kind,item.host,if(item.widget) item.pos else 0) { Display(item) }
                }
            }
        }
        if(!lib || pager.isScrollInProgress) {
            Box(Modifier.fillMaxSize().graphicsLayer {
                val progress=(pager.currentPage+pager.currentPageOffsetFraction-count+1).coerceIn(0f,1f)
                translationY=if(edit) 0f else size.height*.26f*progress
            }) {
            val dw=look[Knob.DockWidth].u
            val dc=if(look[Knob.DockCorner]==42) .417f else look[Knob.DockCorner]/100f
            Box(Modifier.offset((1080.u-dw)/2,dock).size(dw,dockHeight)
                .graphicsLayer { alpha=look[Knob.DockAlpha]/100f }
                .glass(dc,if(vm.style==Style.dark) .16f else .045f,elevation=9.dp,dockBlur=look[Knob.DockBlur])
                .background(hue(look[Knob.DockHue]).copy(look[Knob.DockTint]/100f)))
            displayed.filter {it.pos>=DOCK}.forEach { item -> key(item.ids) { Display(item) } }
            if(!edit) Box(Modifier.offset(412.u,dock-161.u+look[Knob.Indicator].u).size(256.u,148.u).clickable {
                vm.query="";vm.screen=Screen.Find
            },contentAlignment=Alignment.Center) {
                Row(Modifier.animateContentSize().height(80.u).width(if(dots) ((count+1)*29+50).coerceAtMost(240).u else 206.u)
                    .glass(.5f,.31f,capsule=true,elevation=3.dp),horizontalArrangement=Arrangement.Center,
                    verticalAlignment=Alignment.CenterVertically) {
                    if(dots) repeat(minOf(count+1,7)) {
                        Box(Modifier.padding(horizontal=6.u).size(15.u).background(White.copy(if(it==min(6,pager.currentPage)) 1f else .44f),CircleShape))
                    } else { SearchSymbol(35.u);Spacer(Modifier.width(14.u));TextLine("Cari",36,600) }
                }
            }
            }
        }
        if(edit && front) {
            if(target>=0 && drag!=null && displayed!=vm.board) {
                val p=coord(target)
                Box(Modifier.offset { p.pixels() }.size(delta(target)).background(White.copy(.22f),iconCurve))
            }
            drop?.let { d ->
                key(d) {
                    val snap=remember { Animatable(d.start,Offset.VectorConverter) }
                    LaunchedEffect(d) { snap.animateTo(d.end,Motion.settle()) }
                    if(!d.item.widget) Box(Modifier.offset { snap.value.pixels() }) {
                        TileView(activity,d.item,homeSize,false)
                    }
                }
            }
            Row(Modifier.offset(35.u,dock-161.u).size(1010.u,129.u).glass(.5f,.43f,true),
                horizontalArrangement=Arrangement.SpaceEvenly,verticalAlignment=Alignment.CenterVertically) {
                Tool("＋ App"){vm.query="";vm.screen=Screen.Add}
                Tool("Folder"){vm.editHomeFolder()}
                Tool("Widget"){vm.screen=Screen.Widgets}
                Tool("Sesuaikan"){vm.screen=Screen.Customize}
                Tool("Selesai"){vm.close()}
            }
        }
    }
}
@Composable fun TileView(activity:Activity,item:Tile,s:Dp,label:Boolean,hold:(()->Unit)?=null) {
    val vm=LocalModel.current
    val app=vm.lookup[item.ids.firstOrNull()]
    if(!item.folder && app==null) return
    Column(Modifier.press(tap={
        if(item.folder) {
            if(it!=null) vm.folderOrigin=TransformOrigin(it.exactCenterX()/activity.window.decorView.width.coerceAtLeast(1),
                it.exactCenterY()/activity.window.decorView.height.coerceAtLeast(1))
            vm.selected=item.pos;vm.screen=Screen.Folder}
        else if(app!=null) vm.open(activity,app,it)
    },hold=hold),horizontalAlignment=Alignment.CenterHorizontally) {
        if(item.folder) Box(Modifier.size(s).glass(.43f,.13f,elevation=3.dp)) {
            val mini=remember(item.ids){ Animatable(if(vm.reduced) 1f else .83f) }
            LaunchedEffect(mini){mini.animateTo(1f,Motion.edit)}
            item.ids.take(9).forEachIndexed { i,id ->
                vm.lookup[id]?.let { entry -> Box(Modifier.offset(s*(.143f+.252f*(i%3)),s*(.143f+.252f*(i/3))).graphicsLayer {scaleX=mini.value;scaleY=scaleX}) { AppArt(entry,s*.21f) } }
            }
        } else if(app!=null) AppArt(app,s)
        if(label && vm.labels && !vm.large) {
            Spacer(Modifier.height(10.u))
            HomeLabel(if(item.folder) item.title else app?.label.orEmpty(),Modifier.width(234.u))
        }
    }
}
@Composable fun HomeLabel(text:String,modifier:Modifier) {
    val vm=LocalModel.current
    val color=(LocalScene.current?.homeText ?: HomeText.Default).label(vm.labelMode,vm.look[Knob.LabelHue])
    TextLine(text,vm.look[Knob.Label],500,color,modifier,centered=true,glow=vm.shadow)
}

@Composable fun Tool(t:String,action:()->Unit) {
    Box(Modifier.fillMaxHeight().clickable(onClick=action).padding(horizontal=12.u),contentAlignment=Alignment.Center) { TextLine(t,34,600) }
}
@Composable fun SearchSymbol(s:Dp) {
    Canvas(Modifier.size(s)) {
        val z=size.width
        drawCircle(White,z*.35f,Offset(z*.405f,z*.405f),style=androidx.compose.ui.graphics.drawscope.Stroke(z*.11f))
        drawLine(White,Offset(z*.68f,z*.68f),Offset(z*.966f,z*.966f),z*.11f,StrokeCap.Round)
    }
}
