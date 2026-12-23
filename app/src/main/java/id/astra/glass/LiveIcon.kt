package com.dimsseung.glasstra

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.*

@Composable fun LiveIcon(name:String,style:Style,tint:Color) {
    val today=Instant.ofEpochMilli(LocalMoment.current).atZone(ZoneId.systemDefault())
    val day=today.format(DateTimeFormatter.ofPattern("EEEE",Locale.forLanguageTag("id-ID"))).uppercase()
    val light=style==Style.light
    val text=if(light)Color(0xff12141f) else if(style==Style.tinted)tint else White
    val paint=remember { Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign=Paint.Align.CENTER } }
    Canvas(Modifier.fillMaxSize()) {
        scale(size.width/100f,size.height/100f,Offset.Zero) {
            fun textAt(str:String,x:Float,y:Float,s:Float,c:Color,bold:Boolean=false) {
                paint.color=c.toArgb();paint.textSize=s
                paint.typeface=if(bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
                drawContext.canvas.nativeCanvas.drawText(str,x,y,paint)
            }
            if(name=="Kalender") {
                if(light)drawRect(Brush.verticalGradient(listOf(White,Color(0xffeff1f7)),endY=100f),size=Size(100f,100f))
                textAt(day,50f,26f,14f,if(style==Style.clear || style==Style.tinted) text else Color(0xfffa4644),true)
                textAt(today.dayOfMonth.toString(),50f,84f,65f,text)
            } else {
                if(light) {
                    drawRect(Brush.verticalGradient(listOf(Color(0xff313136),Color(0xff111117)),endY=100f),size=Size(100f,100f))
                    drawCircle(White,44f,Offset(50f,50f))
                }
                val center=Offset(50f,50f)
                repeat(60){ i-> rotate(i*6f,center) {
                    drawLine(text,Offset(50f,8f),Offset(50f,if(i%5==0)12f else 10f),if(i%5==0)1.45f else .6f)
                }}
                for(n in 1..12) textAt(n.toString(),50f+31*sin(n*PI/6).toFloat(),54f-31*cos(n*PI/6).toFloat(),11f,text)
                fun hand(angle:Float,r:Float,w:Float)=rotate(angle,center) {
                    drawLine(text,center,Offset(50f,50f-r),w,StrokeCap.Round)
                }
                hand(30f*today.hour+.5f*today.minute,19f,4.3f)
                hand(today.minute*6f,33f,3f)
                drawCircle(text,3.3f,center)
                drawCircle(if(style==Style.clear) White else Color(0xffff8500),1.6f,center)
            }
        }
    }
}
