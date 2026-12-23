package com.dimsseung.glastra

import android.content.res.Configuration
import android.view.KeyEvent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.*

private val islandSurface=Color(0xff090a0e)
private val muted=White.copy(.72f)
private val divider=White.copy(.12f)

@Composable internal fun IslandSettings(timer:IslandTimer) {
    Setting("Aktivitas langsung",timer.enabled.mark()) { timer.toggleEnabled() }
    TextLine("Ketuk kapsul di Beranda saat layar tegak untuk melihat baterai, mengontrol media, atau memakai timer visual tanpa alarm.",
        34,450,White.copy(.8f),Modifier.padding(horizontal=24.u,vertical=16.u),lines=5)
}

@Composable private fun islandAccent():Color {
    val color=LocalGlastraAccent.current
    return if(color.luminance()<.35f) lerp(color,White,.50f) else color
}

@Composable internal fun BoxScope.LiveIsland(activity:HomeActivity,power:Power,top:Dp,bottom:Dp,
                                              deckTop:Dp,timer:IslandTimer) {
    if(!timer.enabled || LocalConfiguration.current.orientation!=Configuration.ORIENTATION_PORTRAIT ||
        activity.isInMultiWindowMode) return
    val density=LocalDensity.current
    val cutout=with(density) { WindowInsets.displayCutout.getTop(this).toDp() }
    val height=70.u
    val y=maxOf(cutout+6.u,top-50.u)
    if(y+height>deckTop-4.u) return

    val media=rememberMediaControls(activity)
    val seconds=rememberTimerSeconds(timer)
    val reduced=LocalReduced.current
    var expanded by remember { mutableStateOf(false) }
    BackHandler(expanded) { expanded=false }
    if(!expanded) {
        Box(Modifier.align(Alignment.TopCenter).offset(y=y).width(306.u).height(height)
            .clip(CircleShape).background(islandSurface).border(1.u * 1.5f,divider,CircleShape)
            .clickable(role=Role.Button,onClickLabel="Buka aktivitas langsung") { expanded=true },
            contentAlignment=Alignment.Center) {
            CompactActivity(timer,seconds,power,media.playing)
        }
    }
    val pivot=TransformOrigin(.5f,0f)
    androidx.compose.animation.AnimatedVisibility(expanded,modifier=Modifier.fillMaxSize(),
        enter=fadeIn(tween(if(reduced) 70 else 150)),
        exit=fadeOut(tween(if(reduced) 70 else 125))) {
        Box(Modifier.fillMaxSize().background(Color.Black.copy(.33f))
            .clickable(interactionSource=null,indication=null,onClickLabel="Tutup aktivitas langsung") { expanded=false }
            .padding(top=y,bottom=bottom+12.dp,start=14.dp,end=14.dp),
            contentAlignment=Alignment.TopCenter) {
            val motion=if(reduced) Modifier else Modifier.animateEnterExit(
                enter=scaleIn(Motion.edit,.65f,pivot),exit=scaleOut(tween(120),.72f,pivot))
            val shape=RoundedCornerShape(32.dp)
            Column(Modifier.widthIn(max=420.dp).fillMaxWidth().then(motion)
                .clip(shape).background(islandSurface).border(1.dp,divider,shape)
                .clickable(interactionSource=null,indication=null) {}
                .semantics { paneTitle="Aktivitas langsung" }
                .verticalScroll(rememberScrollState()).padding(horizontal=18.dp,vertical=12.dp),
                verticalArrangement=Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(9.dp)) {
                    BatteryGlyph(power,26.dp)
                    Column(Modifier.weight(1f)) {
                        TextLine(power.pct?.let { "Baterai $it%" } ?: "Baterai",41,630)
                        if(power.charging || power.save) TextLine(if(power.charging) "Mengisi daya" else "Hemat daya",33,500,muted)
                    }
                    IslandButton(ControlIcon.Close,"Tutup aktivitas langsung",White.copy(.11f)) { expanded=false }
                }
                Box(Modifier.fillMaxWidth().height(1.dp).background(divider))
                TimerControls(timer,seconds)
                Box(Modifier.fillMaxWidth().height(1.dp).background(divider))
                MediaRow(media)
            }
        }
    }
}

@Composable private fun CompactActivity(timer:IslandTimer,seconds:Int,power:Power,playing:Boolean) {
    val accent=islandAccent()
    Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(15.u)) {
        if(timer.durationSeconds>0) {
            TimerDial(seconds.toFloat()/timer.durationSeconds,accent,42.u)
            TextLine(if(seconds==0) "Selesai" else islandTime(seconds),35,660,
                if(timer.running || seconds==0) accent else White)
            if(seconds>0 && !timer.running) ControlGlyph(ControlIcon.Pause,muted,34.u)
            else if(playing) ControlGlyph(ControlIcon.Wave,accent,41.u)
            else BatteryGlyph(power,45.u)
        } else {
            if(playing) ControlGlyph(ControlIcon.Wave,accent,46.u)
            else TimerDial(1f,accent,41.u)
            Box(Modifier.width(3.u).height(30.u).background(White.copy(.28f)))
            BatteryGlyph(power,52.u)
            TextLine(power.pct?.let { "$it%" } ?: "—",35,650)
        }
    }
}

@Composable private fun BatteryGlyph(power:Power,extent:Dp) {
    val color=when {
        power.charging -> Color(0xff67eb9d)
        power.save -> Color(0xffffd765)
        (power.pct ?: 100)<=20 -> Color(0xffff766f)
        else -> White
    }
    Canvas(Modifier.size(extent,extent*.56f).semantics {
        contentDescription=when {
            power.charging -> "Mengisi daya"
            power.save -> "Hemat daya"
            else -> "Baterai"
        }
    }) {
        val u=size.width/26f
        drawRoundRect(color.copy(.6f),Offset(u,u),Size(21*u,12*u),CornerRadius(3*u),style=Stroke(1.7f*u))
        drawLine(color.copy(.6f),Offset(25*u,5*u),Offset(25*u,9*u),2*u,StrokeCap.Round)
        power.pct?.let {
            drawRoundRect(color,Offset(3*u,3*u),Size(17*u*it/100,8*u),CornerRadius(1.5f*u))
        }
    }
}

@Composable private fun TimerDial(fraction:Float,color:Color,extent:Dp) {
    Canvas(Modifier.size(extent)) {
        val s=size.width
        val stroke=Stroke(s*.095f,cap=StrokeCap.Round)
        drawCircle(White.copy(.2f),s*.44f,style=stroke)
        drawArc(color,-90f,360f*fraction,false,Offset(s*.06f,s*.06f),Size(s*.88f,s*.88f),style=stroke)
        drawLine(color,center,Offset(s*.5f,s*.26f),s*.085f,StrokeCap.Round)
        drawLine(color,center,Offset(s*.66f,s*.6f),s*.085f,StrokeCap.Round)
    }
}

@Composable private fun TimerControls(timer:IslandTimer,seconds:Int) {
    val accent=islandAccent()
    val active=timer.durationSeconds>0
    val running=timer.running
    val action=when {
        seconds==0 -> "Ulangi"
        running -> "Jeda"
        else -> "Lanjut"
    }
    Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)) {
        TimerDial(if(active) seconds.toFloat()/timer.durationSeconds else 1f,accent,36.dp)
        Column(Modifier.weight(1f)) {
            if(active) {
                TextLine(when {
                    seconds==0 -> "Selesai"
                    running -> "Timer"
                    else -> "Dijeda"
                },34,530,muted)
                TextLine(islandTime(seconds),56,640,accent)
            } else {
                TextLine("Timer visual",43,630)
                TextLine("Pilih durasi · Tanpa alarm",34,460,muted,lines=2)
            }
        }
        if(active) {
            Box(Modifier.height(48.dp).clip(CircleShape).background(accent)
                .clickable(role=Role.Button) {
                    when {
                        seconds==0 -> timer.start(timer.durationSeconds)
                        running -> timer.pause()
                        else -> timer.resume()
                    }
                }.padding(horizontal=13.dp),contentAlignment=Alignment.Center) {
                TextLine(action,37,650,islandSurface)
            }
            IslandButton(ControlIcon.Close,"Reset timer",White.copy(.11f)) { timer.reset() }
        }
    }
    if(!active) Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
        for(minutes in listOf(1,5,15,25)) {
            Box(Modifier.weight(1f).height(48.dp).clip(CircleShape).background(accent.copy(.15f))
                .clickable(role=Role.Button,onClickLabel="Mulai timer $minutes menit") { timer.start(minutes*60) },
                contentAlignment=Alignment.Center) { TextLine("$minutes mnt",34,620,accent) }
        }
    }
}

@Composable private fun IslandButton(icon:ControlIcon,label:String,fill:Color=Color.Transparent,click:()->Unit) {
    Box(Modifier.size(48.dp).clip(CircleShape).background(fill).clickable(role=Role.Button,onClick=click)
        .semantics { contentDescription=label },contentAlignment=Alignment.Center) {
        ControlGlyph(icon,if(fill==White) islandSurface else White,22.dp)
    }
}

@Composable private fun MediaRow(media:MediaControls) {
    val playing=media.playing
    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
        ControlGlyph(ControlIcon.Wave,islandAccent(),23.dp)
        Column(Modifier.weight(1f).padding(start=10.dp)) {
            TextLine("Media",41,610)
            TextLine(if(playing) "Diputar" else "Tidak diputar",33,460,muted,lines=2)
        }
        IslandButton(ControlIcon.Previous,"Sebelumnya") { media.media(KeyEvent.KEYCODE_MEDIA_PREVIOUS) }
        IslandButton(if(playing) ControlIcon.Pause else ControlIcon.Play,if(playing) "Jeda media" else "Putar media",White) {
            media.media(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
        }
        IslandButton(ControlIcon.Next,"Berikutnya") { media.media(KeyEvent.KEYCODE_MEDIA_NEXT) }
    }
}
