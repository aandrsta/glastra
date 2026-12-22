package com.dimsseung.glasstra

import android.app.Activity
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

@Composable fun Deck(activity: HomeActivity, top:Dp, step:Dp, dock:Dp, power:Power, shift:MutableFloatState) {
    val vm=LocalModel.current
    val count=vm.pages
    val edit=vm.editing
    val lightRendering=LocalLightweight.current
    val pager=rememberPagerState(initialPage=vm.page) { count+1 }
    val ds=LocalDensity.current
    val u=LocalUnit.current
    val px=with(ds){u.toPx()}
    var source by remember { mutableIntStateOf(-1) }
    var target by remember { mutableIntStateOf(-1) }
    var pointer by remember { mutableStateOf(Offset.Zero) }
    var merge by remember { mutableStateOf(false) }
    var dots by remember { mutableStateOf(false) }
    val lib=pager.currentPage==count && !edit
    var adjacent by remember { mutableIntStateOf(0) }
    LaunchedEffect(vm.ready) {
        if(vm.ready) {delay(480);adjacent=1}
    }
    val coord:(Int)->Offset = { pos ->
        val index=pos%4
        val x=if(pos>=DOCK) listOf(181,420,660,899)[index] else 165+index*250
        val y=if(pos>=DOCK) dock+58*u else top+step*((pos%PAGE)/4)
        Offset((x-87)*px,with(ds){y.toPx()})
    }
    val hit:(Offset)->Int = { p ->
        val x=p.x/px
        val y=with(ds){p.y.toDp()}
        if(y>=dock && y<=dock+290*u && x in 20f..1060f) DOCK+((x-60)/240).toInt().coerceIn(0,3)
        else if(y>=top-18*u && y<top+step*6-18*u && x in 30f..1050f)
            pager.currentPage*PAGE+((y-top+18*u)/step).toInt().coerceIn(0,5)*4+((x-40)/250).toInt().coerceIn(0,3)
        else -1
    }
    val latestHit by rememberUpdatedState(hit)
    LaunchedEffect(vm.page,count) {
        if(vm.page!=pager.currentPage && !pager.isScrollInProgress) pager.animateScrollToPage(vm.page.coerceIn(0,count),animationSpec=spring(.92f,435f))
    }
    LaunchedEffect(pager.settledPage) {
        vm.page=pager.settledPage
    }
    LaunchedEffect(lightRendering,px) {
        shift.floatValue=0f
        if(!lightRendering) snapshotFlow { pager.currentPage+pager.currentPageOffsetFraction }.collect {
            shift.floatValue=-sin(it*PI).toFloat()*14*px
        }
    }
    LaunchedEffect(pager.isScrollInProgress) {
        if(pager.isScrollInProgress) dots=true else {delay(650);dots=false}
    }
    LaunchedEffect(target,source) {
        merge=false
        if(target>=0 && target!=source && target<DOCK && vm.board.any {it.pos==target && !it.widget}) {
            delay(470);merge=true
        }
    }
    val edge by remember(px) { derivedStateOf { when {
        source<0 -> 0
        pointer.x<px*43 -> -1
        pointer.x>px*1037 -> 1
        else -> 0
    } } }
    LaunchedEffect(edge) {
        if(edge!=0) {
            delay(520)
            pager.animateScrollToPage((pager.currentPage+edge).coerceIn(0,count),animationSpec=spring(.95f,415f))
            target=latestHit(pointer)
        }
    }
    val shake = if(edit && vm.screen==Screen.Home && !lightRendering) {
        rememberInfiniteTransition(label="edit").animateFloat(-1.15f,1.15f,
            infiniteRepeatable(tween(160,easing=LinearEasing),RepeatMode.Reverse),label="goyang")
    } else null
    val front = vm.screen==Screen.Home
    Box(Modifier.fillMaxSize().then(if(front && !lib && !edit) Modifier.pointerInput(Unit) {
        var total=0f
        detectVerticalDragGestures(onDragStart={total=0f},onDragEnd={ if(total>92*px) {
            vm.query="";vm.screen=Screen.Find
        }}) { change, amount->total+=amount;change.consume() }
    } else Modifier)) {
        HorizontalPager(pager,Modifier.fillMaxSize(),userScrollEnabled=source<0 && front,
            beyondViewportPageCount=adjacent,
            flingBehavior=PagerDefaults.flingBehavior(pager,snapAnimationSpec=spring(.95f,440f))) { index ->
            // Compose the nearest page while idle. During a swipe move cached layers only.
            val pageLayer=Modifier.fillMaxSize().graphicsLayer {
                val distance=abs(pager.getOffsetDistanceInPages(index)).coerceAtMost(1f)
                val zoom=1f-.065f*distance
                scaleX=zoom;scaleY=zoom
            }
            if(index==count && !edit) Box(pageLayer) { Library(activity,top) }
            else Box(pageLayer.pointerInput(edit) {
                detectTapGestures(onLongPress={vm.editing=true},onTap={if(edit)vm.back()})
            }) {
                vm.board.filter { it.pos/PAGE==index && it.pos<DOCK }.forEach { item ->
                    key(item.ids,item.kind,item.host) {
                        val pos=coord(item.pos)
                        val destination=animateOffsetAsState(pos,spring(.92f,500f),label="pindah sel")
                        val s=minOf(174.u,step-78.u)
                        val animated=animateFloatAsState(if(target==item.pos && merge) 1.09f else 1f,spring(.92f,500f),label="gabung")
                        Box(Modifier.offset { val p=destination.value;IntOffset(p.x.roundToInt(),p.y.roundToInt()) }.graphicsLayer {
                            rotationZ=(shake?.value ?: 0f)*(if(item.pos%2==0) 1 else -1)
                            alpha=if(item.pos==source) .24f else 1f
                            scaleX=animated.value;scaleY=animated.value
                        }) {
                            if(item.widget) WidgetTile(activity,item,(174+(item.w-1)*250).u,step*(item.h-1)+s,power)
                            else Box(Modifier.offset(x=(-30).u).width(234.u),contentAlignment=Alignment.TopCenter) {
                                TileView(activity,item,s,true)
                            }
                        }
                    }
                }
            }
        }
        if(!lib || pager.isScrollInProgress) {
            Box(Modifier.fillMaxSize().graphicsLayer {
                val progress=(pager.currentPage+pager.currentPageOffsetFraction-count+1).coerceIn(0f,1f)
                translationY=if(edit) 0f else size.height*.26f*progress
            }) {
            Box(Modifier.offset(34.u,dock).size(1012.u,290.u).glass(.417f,if(vm.style==Style.dark) .16f else .045f,elevation=9.dp))
            vm.board.filter {it.pos>=DOCK}.forEach { item ->
                val xy=coord(item.pos)
                Box(Modifier.offset { IntOffset(xy.x.roundToInt(),xy.y.roundToInt()) }.graphicsLayer {
                    alpha=if(item.pos==source) .2f else 1f
                    rotationZ=shake?.value ?: 0f
                }) { TileView(activity,item,174.u,false) }
            }
            if(!edit) Box(Modifier.offset(412.u,dock-161.u).size(256.u,148.u).clickable {
                vm.query="";vm.screen=Screen.Find
            },contentAlignment=Alignment.Center) {
                Row(Modifier.height(80.u).width(if(dots) ((count+1)*29+50).coerceAtMost(240).u else 206.u)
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
            Box(Modifier.fillMaxWidth().height(dock+290.u).pointerInput(Unit) {
                detectTapGestures { p ->
                    val t=vm.board.find { latestHit(p) in it.cells() }
                    if(t!=null)vm.options(t)
                }
            }.pointerInput(Unit) {
                detectDragGestures(onDragStart={ p ->
                    source=vm.board.find { latestHit(p) in it.cells() }?.pos ?: -1
                    pointer=p
                },onDragCancel={source=-1;target=-1},onDragEnd={
                    if(source>=0) vm.save(rearrange(vm.board,source,target,merge))
                    source=-1;target=-1
                    if(pager.currentPage>=vm.pages) vm.page=vm.pages-1
                }) { change,_->
                    if(source>=0){change.consume();pointer=change.position;target=latestHit(pointer)}
                }
            })
            if(target>=0 && source>=0) {
                val p=coord(target)
                Box(Modifier.offset { IntOffset(p.x.roundToInt(),p.y.roundToInt()) }
                    .size(174.u).background(White.copy(.22f),iconCurve))
            }
            vm.board.find {it.pos==source}?.let { moving ->
                Box(Modifier.offset {IntOffset((pointer.x-90*px).toInt(),(pointer.y-115*px).toInt())}
                    .graphicsLayer { scaleX=1.08f;scaleY=1.08f }) {
                    if(moving.widget) Box(Modifier.size(210.u,174.u).glass(),contentAlignment=Alignment.Center) { TextLine(moving.kind,34) }
                    else TileView(activity,moving,174.u,false)
                }
            }
            Row(Modifier.offset(35.u,dock-161.u).size(1010.u,129.u).glass(.5f,.43f,true),
                horizontalArrangement=Arrangement.SpaceEvenly,verticalAlignment=Alignment.CenterVertically) {
                Tool("＋ App"){vm.query="";vm.screen=Screen.Add}
                Tool("Widget"){vm.screen=Screen.Widgets}
                Tool("Sesuaikan"){vm.screen=Screen.Customize}
                Tool("Selesai"){vm.close()}
            }
        }
    }
}
@Composable fun TileView(activity:Activity,item:Tile,s:Dp,label:Boolean) {
    val vm=LocalModel.current
    val app=vm.lookup[item.ids.firstOrNull()]
    if(!item.folder && app==null) return
    Column(Modifier.press(tap={
        if(item.folder) {vm.selected=item.pos;vm.screen=Screen.Folder}
        else if(app!=null) vm.open(activity,app,it)
    },hold={vm.editing=true}),horizontalAlignment=Alignment.CenterHorizontally) {
        if(item.folder) Box(Modifier.size(s).glass(.43f,.13f,elevation=3.dp)) {
            item.ids.take(9).forEachIndexed { i,id ->
                vm.lookup[id]?.let { entry -> Box(Modifier.offset(s*(.143f+.252f*(i%3)),s*(.143f+.252f*(i/3)))) { AppArt(entry,s*.21f) } }
            }
        } else if(app!=null) AppArt(app,s)
        if(label) {
            Spacer(Modifier.height(10.u))
            TextLine(if(item.folder) item.title else app?.label.orEmpty(),34,500,
                modifier=Modifier.width(234.u),centered=true,glow=true)
        }
    }
}
@Composable fun Tool(t:String,action:()->Unit) {
    Box(Modifier.fillMaxHeight().clickable(onClick=action).padding(horizontal=28.u),contentAlignment=Alignment.Center) { TextLine(t,36,600) }
}
@Composable fun SearchSymbol(s:Dp) {
    Canvas(Modifier.size(s)) {
        val z=size.width
        drawCircle(White,z*.35f,Offset(z*.405f,z*.405f),style=androidx.compose.ui.graphics.drawscope.Stroke(z*.11f))
        drawLine(White,Offset(z*.68f,z*.68f),Offset(z*.966f,z*.966f),z*.11f,StrokeCap.Round)
    }
}
