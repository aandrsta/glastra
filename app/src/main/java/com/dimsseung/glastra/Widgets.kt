package com.dimsseung.glastra

import android.graphics.BitmapFactory
import androidx.compose.ui.platform.LocalDensity
import android.graphics.Bitmap
import androidx.compose.ui.layout.ContentScale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import android.os.Bundle
import android.util.SizeF
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.unit.*
import androidx.compose.ui.viewinterop.AndroidView
import java.time.*
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.*

const val PHOTO = "Galeri Foto"
const val DAERI_PACKAGE = "com.dimsseung.daeri"

@Composable private fun PhotoTile(activity: HomeActivity,item:Tile) {
    val bound=with(LocalDensity.current) { maxOf(item.w,item.h)*260.u.toPx() }.toInt().coerceAtLeast(256)
    val image by produceState<Bitmap?>(null,item.photo,bound) {
        value=withContext(Dispatchers.IO) {
            runCatching {
                val options=BitmapFactory.Options().apply { inJustDecodeBounds=true }
                activity.openFileInput(item.photo).use { BitmapFactory.decodeStream(it,null,options) }
                options.inJustDecodeBounds=false
                while(maxOf(options.outWidth,options.outHeight)/2/options.inSampleSize.coerceAtLeast(1) >= bound)
                    options.inSampleSize=options.inSampleSize.coerceAtLeast(1)*2
                activity.openFileInput(item.photo).use { BitmapFactory.decodeStream(it,null,options) }
            }.getOrNull()
        }
    }
    Box(Modifier.fillMaxSize().clip(Curve(.19f)).clickable {activity.vm.options(item)},
        contentAlignment=Alignment.Center) {
        if(image==null) TextLine("Galeri Foto",36)
        else Image(image!!.asImageBitmap(),"Foto pilihan",Modifier.fillMaxSize(),contentScale=ContentScale.Crop)
    }
}

@Composable fun WidgetTile(activity:HomeActivity,item:Tile,w:Dp,h:Dp,power:Power) {
    val vm=LocalModel.current
    val info=remember(item.host,vm.generation) { if(item.host>=0) activity.widgets.getAppWidgetInfo(item.host) else null }
    Box(Modifier.size(w,h).glass(.19f,.32f),contentAlignment=Alignment.Center) {
        if(item.kind==PHOTO) PhotoTile(activity,item)
        else if(item.host>=0) {
            if(info!=null) AndroidView(factory={context->
                vm.host.createView(context,item.host,info)
            },modifier=Modifier.fillMaxSize().clip(Curve(.19f)),update={
                it.updateAppWidgetSize(Bundle(),listOf(SizeF(w.value,h.value)))
            }) else TextLine("Widget tidak tersedia",34,500,centered=true,lines=2)
        } else if (item.interactive) {
            InteractiveWidget(activity, item, w, h, power)
        } else {
            val moment=Instant.ofEpochMilli(LocalMoment.current).atZone(ZoneId.systemDefault())
            val id=Locale.forLanguageTag("id-ID")
            val large=if(item.w==2) 80 else 113
            when(item.kind) {
                "Jam" -> Row(Modifier.padding(30.u),verticalAlignment=Alignment.CenterVertically) {
                    Canvas(Modifier.size(minOf(w,h)*.79f)) {
                        val radius=size.minDimension/2
                        drawCircle(White)
                        repeat(60) { i ->rotate(i*6f) {
                            drawLine(ink,Offset(center.x,radius*.06f),Offset(center.x,radius*(if(i%5==0).19f else .11f)),
                                if(i%5==0) radius*.025f else radius*.009f)
                        }}
                        fun hand(angle:Float,length:Float,thickness:Float) = rotate(angle) {
                            drawLine(ink,center,Offset(center.x,center.y-length*radius),thickness*radius,StrokeCap.Round)
                        }
                        hand(moment.hour*30f+moment.minute*.5f,.48f,.084f)
                        hand(moment.minute*6f,.74f,.049f)
                        drawCircle(Color(0xffff7a1b),radius*.046f)
                    }
                    if(item.w==4 && item.h<4) Column(Modifier.padding(start=43.u)) {
                        TextLine(moment.format(DateTimeFormatter.ofPattern("HH:mm")),92,610)
                        TextLine(moment.format(DateTimeFormatter.ofPattern("EEEE",id)),44)
                    }
                }
                "Kalender" -> Column(horizontalAlignment=Alignment.CenterHorizontally) {
                    TextLine(moment.format(DateTimeFormatter.ofPattern("EEEE",id)).uppercase(id),39,650,sky)
                    TextLine(moment.dayOfMonth.toString(),large+50,480)
                    TextLine(moment.format(DateTimeFormatter.ofPattern("MMMM yyyy",id)),37)
                    if(item.h==4) {
                        Spacer(Modifier.height(52.u))
                        val start=moment.withDayOfMonth(1).dayOfWeek.value-1
                        val days=moment.toLocalDate().lengthOfMonth()
                        (List(start){0}+(1..days)).chunked(7).forEach { week ->
                            Row(Modifier.width(714.u)) { week.forEach { d ->
                                Box(Modifier.size(102.u,79.u).background(if(d==moment.dayOfMonth) White.copy(.28f) else Color.Transparent,CircleShape),
                                    contentAlignment=Alignment.Center) { if(d!=0)TextLine(d.toString(),39) }
                            } }
                        }
                    }
                }
                "Baterai" -> Column(horizontalAlignment=Alignment.CenterHorizontally) {
                    Box(Modifier.size(minOf(w,h)*.65f),contentAlignment=Alignment.Center) {
                        Canvas(Modifier.fillMaxSize()) {
                            val line=size.width*.062f
                            val d=size.width-line
                            drawCircle(White.copy(.2f),d/2,style=Stroke(line))
                            power.pct?.let {
                                drawArc(if(it<20 && !power.charging) Color(0xffff7068) else Color(0xff57ea99),
                                    -90f,it*3.6f,false,Offset(line/2,line/2),Size(d,d),style=Stroke(line,cap=StrokeCap.Round))
                            }
                        }
                        TextLine(power.pct?.let {"$it%"} ?: "—",if(item.h==4)110 else 72,620)
                    }
                    Spacer(Modifier.height(14.u));TextLine(if(power.charging)"Mengisi daya" else "Baterai",37)
                }
            }
        }
    }
}
