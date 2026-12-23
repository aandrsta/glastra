package com.dimsseung.glastra

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

internal enum class ControlIcon(val path:String, val solid:Boolean=false) {
    Wifi("M2 8Q12 -0.5 22 8M5.3 11.6Q12 6 18.7 11.6M8.5 15.2Q12 12.3 15.5 15.2M11.7 19H12.3"),
    Bluetooth("M5.8 6.1L17.7 17 12 22V2L17.7 7 5.8 17.9"),
    Plane("M10.5 4Q12 -0.5 13.5 4L14 9 22 14V16L14 13.7 13.4 18.3 16 20V22L12 21 8 22V20L10.6 18.3 10 13.7 2 16V14L10 9Z", true),
    Signal("M4 19V17M9.3 19V13M14.7 19V9M20 19V5"),
    Saver("M20 4C20 15 18 21 10 20C2 19 2 9 10 7Q17 6 20 4ZM3 22L14 11"),
    Torch("M5.5 3H18.5V8L15 12V21H9V12L5.5 8ZM6 7H18M12 13V15"),
    Calculator("M6 2H18Q20 2 20 4V20Q20 22 18 22H6Q4 22 4 20V4Q4 2 6 2ZM8 7H16M8 12v.2M12 12v.2M16 12v5M8 17v.2M12 17v.2"),
    Camera("M4 7H7L9 4H15L17 7H20Q22 7 22 9V18Q22 20 20 20H4Q2 20 2 18V9Q2 7 4 7ZM16 13a4 4 0 1 1 -8 0a4 4 0 1 1 8 0Z"),
    Settings("M10 2H14L15 5 17 6 20 5.5 22 9 20 11V13L22 15 20 18.5 17 18 15 19 14 22H10L9 19 7 18 4 18.5 2 15 4 13V11L2 9 4 5.5 7 6 9 5ZM15.5 12a3.5 3.5 0 1 1 -7 0a3.5 3.5 0 1 1 7 0Z"),
    Sun("M17 12a5 5 0 1 1 -10 0a5 5 0 1 1 10 0ZM12 2V4M12 20V22M2 12H4M20 12H22M5 5L6.4 6.4M17.6 17.6L19 19M5 19L6.4 17.6M17.6 6.4L19 5"),
    Volume("M3 9H7L12 5V19L7 15H3ZM16 9Q19 12 16 15M19 6Q25 12 19 18"),
    Muted("M3 9H7L12 5V19L7 15H3ZM16 10L21 15M16 15L21 10"),
    Play("M6 4Q6 2 8 3L21 11Q22.5 12 21 13L8 21Q6 22 6 20Z",true),
    Pause("M6 4H10V20H6ZM14 4H18V20H14Z",true),
    Next("M4 5L16 12 4 19ZM16 5H19V19H16Z",true),
    Previous("M20 5L8 12 20 19ZM8 5H5V19H8Z",true),
    Wave("M3 10V14M7.5 6V18M12 3V21M16.5 8V16M21 10V14"),
    Edit("M4 16L16 4Q17 3 18 4L20 6Q21 7 20 8L8 20 3 21ZM13.5 6.5L17.5 10.5"),
    Close("M6 6L18 18M6 18L18 6"),
    Plus("M5 12H19M12 5V19"),
    Minus("M5 12H19"),
    Up("M6 15L12 9 18 15"),
    Down("M6 9L12 15 18 9"),
    Check("M4 12L10 18 20 6")
}

internal val Control.icon get()=when(this) {
    Control.Wifi -> ControlIcon.Wifi
    Control.Bluetooth -> ControlIcon.Bluetooth
    Control.Airplane -> ControlIcon.Plane
    Control.Network -> ControlIcon.Signal
    Control.Saver -> ControlIcon.Saver
    Control.Torch -> ControlIcon.Torch
    Control.Calculator -> ControlIcon.Calculator
    Control.Camera -> ControlIcon.Camera
    Control.Settings -> ControlIcon.Settings
}

@Composable internal fun ControlGlyph(icon:ControlIcon, tint:Color=White, extent:Dp=22.dp) {
    val path=remember(icon) { PathParser().parsePathString(icon.path).toPath() }
    Canvas(Modifier.size(extent)) {
        val width=if(icon==ControlIcon.Signal) 3.2f else 2f
        scale(size.width/24f,pivot=Offset.Zero) {
            drawPath(path,tint,style=if(icon.solid) Fill else Stroke(width,cap=StrokeCap.Round,join=StrokeJoin.Round))
        }
    }
}
