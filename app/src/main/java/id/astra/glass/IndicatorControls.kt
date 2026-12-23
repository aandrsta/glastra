@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
package com.dimsseung.glasstra

import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.*
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.*
import androidx.compose.ui.semantics.*
import kotlin.math.roundToInt

@Composable internal fun StepSlider(label:String, value:Int, range:IntRange, suffix:String, change:(Int)->Unit) {
    val callback by rememberUpdatedState(change)
    val span = range.last - range.first
    val radius = with(LocalDensity.current) { 29.u.toPx() }
    fun move(x:Float, width:Int) {
        val ratio = ((x-radius)/(width-2*radius).coerceAtLeast(1f)).coerceIn(0f,1f)
        callback(range.first + (ratio * span).roundToInt())
    }
    Row(Modifier.fillMaxWidth().padding(horizontal=20.u)) {
        TextLine(label,37,520,modifier=Modifier.weight(1f))
        TextLine("$value$suffix",38,620,sky)
    }
    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
        @Composable fun Step(delta:Int) {
            Box(Modifier.size(116.u).clickable(enabled=value+delta in range) { change(value+delta) },
                contentAlignment=Alignment.Center) { TextLine(if(delta<0)"−" else "+",55) }
        }
        Step(-1)
        Canvas(Modifier.weight(1f).height(116.u).semantics {
            contentDescription=label
            progressBarRangeInfo=ProgressBarRangeInfo(value.toFloat(),range.first.toFloat()..range.last.toFloat(),span-1)
            setProgress { change(it.roundToInt().coerceIn(range)); true }
        }.pointerInput(range,radius) {
            detectTapGestures { move(it.x,size.width) }
        }.pointerInput(range,radius) {
            detectHorizontalDragGestures { point,_ -> point.consume(); move(point.position.x,size.width) }
        }) {
            val x=radius+(value-range.first)*(size.width-2*radius)/span
            val start=Offset(radius,center.y)
            drawLine(White.copy(.24f),start,Offset(size.width-radius,center.y),radius*.44f,StrokeCap.Round)
            drawLine(Color(0xff52adff),start,Offset(x,center.y),radius*.44f,StrokeCap.Round)
            drawCircle(White,radius,Offset(x,center.y))
        }
        Step(1)
    }
}

@Composable internal fun IndicatorPreview(options:BarOptions) {
    val dark=options.ink.darkInk(isSystemInDarkTheme())
    val screen=LocalWindowInfo.current.containerSize
    val width=screen.width.coerceAtLeast(1)
    val density=LocalDensity.current
    val bar=WindowInsets.statusBarsIgnoringVisibility.getTop(density).takeIf {it>0} ?: (24*density.density).roundToInt()
    val frame=options.frame(width,screen.height,bar,WindowInsets.displayCutout.getTop(density))
    BoxWithConstraints(Modifier.fillMaxWidth().background(if(dark) Color(0xffedf2fa) else Color(0xff1c2333),Curve(.15f))) {
        val pixel=maxWidth/width
        Box(Modifier.fillMaxWidth().height(pixel*bar + maxWidth/13)) {
            Box(Modifier.offset(y=pixel*bar).fillMaxWidth().height(2.u)
                .background(if(dark) Color.Black.copy(.14f) else White.copy(.22f)))
            GlobalIndicators(options,LocalModel.current.percent,
                Modifier.offset(y=pixel*frame.y).fillMaxWidth().height(pixel*frame.height))
        }
    }
}

@Composable internal fun IndicatorControls(options:BarOptions, adjustment:BarAdjustment?, update:(BarAdjustment)->Unit) {
    val screen=LocalWindowInfo.current.containerSize
    val density=LocalDensity.current
    val status=WindowInsets.statusBarsIgnoringVisibility.getTop(density)
    val width=screen.width.coerceAtLeast(1)
    val shift=options.shift ?: (barOffset(width,screen.height,status,WindowInsets.displayCutout.getTop(density),
        options.homeHeight)*1080f/width).roundToInt()
    val current=adjustment ?: BarAdjustment(options.indicatorSize.percent,shift)
    val size=options.indicatorSize.percent
    StepSlider("Ukuran ikon dan jam",size,60..120,"%") { update(current.copy(size=it)) }
    val min=(kotlin.math.ceil(32*size/100f).toInt() - status*540/width).coerceIn(-20,40)
    StepSlider("Posisi vertikal",shift.coerceIn(min,68),min..68," px") { update(current.copy(shift=it)) }
    Row(Modifier.fillMaxWidth().padding(horizontal=18.u),verticalAlignment=Alignment.CenterVertically) {
        TextLine("Nilai positif menggeser ikon ke bawah. Garis menunjukkan batas sistem.",31,440,
            White.copy(.78f),Modifier.weight(1f),lines=3)
        TextLine(if(adjustment==null) "Reset" else "Ikuti global",35,560,sky,
            Modifier.clickable { update(if(adjustment==null) BarAdjustment(82,0) else BarAdjustment()) }.padding(20.u))
    }
}
