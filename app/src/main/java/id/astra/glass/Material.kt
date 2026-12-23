package com.dimsseung.glasstra

import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.RuntimeShader
import android.graphics.Shader
import androidx.core.graphics.get
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.*
import androidx.compose.ui.platform.*
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.style.*
import androidx.compose.ui.unit.*
import kotlinx.coroutines.*
import java.io.File
import kotlin.math.*

@OptIn(ExperimentalTextApi::class)
val inter = FontFamily(*listOf(400,500,600,680).map {
    Font(R.font.inter,weight=FontWeight(it),variationSettings=FontVariation.Settings(FontVariation.weight(it)))
}.toTypedArray())
val White = Color.White
val sky = Color(0xffa1e6ff)
val ink = Color(0xff101a30)
val LocalModel = staticCompositionLocalOf<HomeState> { error("No model") }
val LocalScene = staticCompositionLocalOf<Scene?> { null }
val LocalUnit = staticCompositionLocalOf { 0.36.dp }
val LocalMoment = compositionLocalOf { 0L }
val LocalLightweight = compositionLocalOf { false }
private val iconWorker = Dispatchers.IO.limitedParallelism(2)
val Int.u: Dp @Composable get() = LocalUnit.current * this

class Scene(val image:Bitmap,val blur:Bitmap,val deep:Bitmap) {
    internal val homeText = HomeText.sample { x,y ->
        Color(blur[(blur.width*x).toInt(),(blur.height*y).toInt()]).luminance()
    }
    fun darkAt(x:Float,y:Float):Boolean {
        val p=blur[(blur.width*x).toInt().coerceIn(0,blur.width-1),(blur.height*y).toInt().coerceIn(0,blur.height-1)]
        return darkInkOn(Color(p).luminance())
    }
    val wallpaper = image.asImageBitmap()
    val blurred = deep.copy(Bitmap.Config.ARGB_8888,true).also {
        android.graphics.Canvas(it).drawColor(0x4d101a30)
        it.prepareToDraw()
    }.asImageBitmap()
}

// Three separable box passes approximate a Gaussian on the reduced wallpaper.
private fun softened(source:Bitmap, radius:Int): Bitmap {
    val w=source.width; val h=source.height
    val a=IntArray(w*h);val b=IntArray(a.size)
    source.getPixels(a,0,w,0,0,w,h)
    fun pass(src:IntArray,dst:IntArray,n:Int,rows:Int,stride:Int,step:Int) {
        val size=radius*2+1
        for(row in 0 until rows) {
            val start=row*step
            var r=0;var g=0;var blue=0
            for(i in -radius until n+radius) {
                val p=src[start+i.coerceIn(0,n-1)*stride]
                r+=p shr 16 and 255;g+=p shr 8 and 255;blue+=p and 255
                if(i>=radius) {
                    dst[start+(i-radius)*stride]= -0x1000000 or ((r/size) shl 16) or ((g/size) shl 8) or (blue/size)
                    val q=src[start+max(0,i-radius*2)*stride]
                    r-=q shr 16 and 255;g-=q shr 8 and 255;blue-=q and 255
                }
            }
        }
    }
    repeat(3) { pass(a,b,w,h,1,w);pass(b,a,h,w,w,1) }
    return Bitmap.createBitmap(a,w,h,Bitmap.Config.ARGB_8888)
}
fun loadBackdrop(app:Application,name:String):Bitmap {
    if(name=="solid" || name=="gradient") return Bitmap.createBitmap(1,1,Bitmap.Config.ARGB_8888)
    val photo=if(name.startsWith("foto-")) BitmapFactory.decodeFile(File(app.filesDir,name).path) else null
    return photo ?: BitmapFactory.decodeResource(app.resources,if(name=="dark") R.drawable.selat_malam else R.drawable.selat_siang)
}

fun hue(deg:Int,sat:Int=65)=Color.hsv(deg.toFloat(),sat/100f,1f)

fun makeScene(source:Bitmap,name:String,low:Boolean,look:Look,ratio:Float,preview:Boolean):Scene {
    val w=if(low) 144 else 270
    val h=(w/ratio).roundToInt()
    val width=if(preview) w*2 else 1080
    val height=(width/ratio).roundToInt()
    val crop=crop(source.width,source.height,ratio,look)
    val base=Bitmap.createBitmap(width,height,Bitmap.Config.ARGB_8888)
    val canvas=android.graphics.Canvas(base)
    val paint=android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG)
    val light=look[Knob.Bright]/100f
    val matrix=android.graphics.ColorMatrix().apply {
        setSaturation(look[Knob.Saturation]/100f)
        postConcat(android.graphics.ColorMatrix().apply { setScale(light,light,light,1f) })
    }
    paint.colorFilter=android.graphics.ColorMatrixColorFilter(matrix)
    val tint=hue(look[Knob.Hue]).toArgb()
    if(name=="solid" || name=="gradient") {
        paint.color=tint
        if(name=="gradient") paint.shader=android.graphics.LinearGradient(0f,0f,width.toFloat(),height.toFloat(),tint,
            hue(look[Knob.EndHue]).toArgb(),Shader.TileMode.CLAMP)
        canvas.drawPaint(paint)
    } else {
        canvas.drawColor(android.graphics.Color.BLACK)
        canvas.drawBitmap(source,android.graphics.Rect(crop.x,crop.y,crop.x+crop.width,crop.y+crop.height),
            android.graphics.Rect(0,0,width,height),paint)
    }
    canvas.drawColor(Color(tint).copy(alpha=look[Knob.Tint]/100f).toArgb())
    canvas.drawColor(Color.Black.copy(alpha=look[Knob.Dim]/100f).toArgb())
    if(look[Knob.Gradient]>0) {
        paint.reset()
        paint.shader=android.graphics.LinearGradient(0f,0f,0f,height.toFloat(),0,
            Color.Black.copy(alpha=look[Knob.Gradient]/100f).toArgb(),Shader.TileMode.CLAMP)
        canvas.drawPaint(paint)
    }
    val sm=Bitmap.createScaledBitmap(base,w,h,true)
    val radius=look[Knob.Blur]
    val image=if(radius>0) softened(sm,max(1,radius*w/1350)) else base
    val blur=softened(if(radius>0) image else sm,if(low) 4 else 6)
    val deep=softened(blur,if(low) 9 else 16)
    image.prepareToDraw()
    return Scene(image,blur,deep)
}
class Curve(val amount: Float=0.43f) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val w=size.width;val h=size.height;val r=min(w,h)*amount
        val k=r*.72f
        return Outline.Generic(Path().apply {
            moveTo(r,0f);lineTo(w-r,0f);cubicTo(w-r+k,0f,w,r-k,w,r)
            lineTo(w,h-r);cubicTo(w,h-r+k,w-r+k,h,w-r,h)
            lineTo(r,h);cubicTo(r-k,h,0f,h-r+k,0f,h-r)
            lineTo(0f,r);cubicTo(0f,r-k,r-k,0f,r,0f);close()
        })
    }
}
val iconCurve = Curve()
private const val LENS = """
uniform shader source;
uniform float2 origin;
uniform float2 factor;
uniform float2 extent;
uniform float radius;
uniform float depth;
uniform float shade;
half4 main(float2 p) {
    float2 halfSize = extent * .5;
    float2 a = p - halfSize;
    float2 v = max(abs(a) - halfSize + radius, float2(0));
    float d = max(0.,radius-length(v));
    float2 n = sign(a) * v / max(length(v),.01);
    float f = 1. - smoothstep(0.,depth,d);
    half3 c = source.eval((origin+p-n*f*depth*.72)*factor).rgb;
    float intensity = dot(n,float2(-.60,-.80));
    float light = pow(abs(intensity),4.) * f;
    c = mix(c,half3(.80,.92,1.),.16);
    c = mix(c,half3(.015,.055,.16),shade);
    c += half3(light*.15 - .035*f);
    return half4(c,1.);
}
"""
@Composable fun Modifier.glass(curve:Float=.36f, shade:Float=.12f, capsule:Boolean=false,
                              high:Boolean=false, elevation:Dp=5.dp, dockBlur:Int?=null):Modifier {
    val scene=LocalScene.current
    // Small repeated surfaces reuse cached blur without running a separate shader.
    val low=LocalLightweight.current || elevation<8.dp
    val layer=if(high || (dockBlur ?: 0)>50) scene?.deep else if(dockBlur==0) scene?.image else scene?.blur
    val shape=remember(curve,capsule){if(capsule) CircleShape else Curve(curve)}
    val offset=remember { mutableStateOf(Offset.Zero) }
    val rootView=LocalView.current
    // Store the local position only when the item is placed. Pager and press transforms
    // happen in graphics layers; moving those layers should not redraw the glass.
    val extent=remember { mutableStateOf(IntSize(1080,2340)) }
    val effect=remember(layer,low) {
        if(low || layer==null) null else runCatching {
            RuntimeShader(LENS).apply {
                setInputShader("source",BitmapShader(layer,Shader.TileMode.CLAMP,Shader.TileMode.CLAMP))
            }
        }.getOrNull()
    }
    val fallback=remember(layer) {layer?.let { BitmapShader(it,Shader.TileMode.CLAMP,Shader.TileMode.CLAMP) }}
    return this.onPlaced { coordinates ->
        val w=rootView.width.coerceAtLeast(1)
        val h=rootView.height.coerceAtLeast(1)
        val pos=coordinates.positionInRoot()
        offset.value=Offset(((pos.x % w) + w) % w,pos.y)
        extent.value=IntSize(w,h)
    }.then(if (low) Modifier else Modifier.shadow(elevation,shape,clip=false,ambientColor=ink,spotColor=ink))
        .clip(shape).drawWithCache {
            val outline=shape.createOutline(size,layoutDirection,this)
            val rim=Brush.linearGradient(listOf(White.copy(.72f),White.copy(.06f),White.copy(.10f),White.copy(.52f)))
            val paint=android.graphics.Paint(3)
            val r=if(capsule) size.minDimension/2 else size.minDimension*curve
            val edge=min(size.minDimension*.09f,18.dp.toPx()/3)
            effect?.apply {
                setFloatUniform("extent",size.width,size.height)
                setFloatUniform("radius",r);setFloatUniform("depth",edge);setFloatUniform("shade",shade)
            }
            onDrawBehind {
                if(layer!=null) {
                    val full=extent.value
                    val x=(offset.value.x+full.width*.015f)
                    val scaleX=layer.width/(full.width*1.03f)
                    val scaleY=layer.height/full.height.toFloat()
                    if(effect!=null) {
                        effect.setFloatUniform("origin",x,offset.value.y)
                        effect.setFloatUniform("factor",scaleX,scaleY)
                        paint.shader=effect
                    } else {
                        fallback?.setLocalMatrix(android.graphics.Matrix().apply {
                            setScale(1f/scaleX,1f/scaleY);postTranslate(-x,-offset.value.y)
                        })
                        paint.shader=fallback
                    }
                    drawContext.canvas.nativeCanvas.drawRect(0f,0f,size.width,size.height,paint)
                }
                if(effect==null) {
                    drawRect(White.copy(.16f)); drawRect(ink.copy(shade))
                }
                if(dockBlur!=null && scene!=null && dockBlur in 1..99 && dockBlur!=50) {
                    val under=if(dockBlur<50) scene.image else scene.blur
                    val mix=if(dockBlur<50) 1f-dockBlur/50f else (100-dockBlur)/50f
                    val full=extent.value
                    val dx=offset.value.x+full.width*.015f
                    val dy=offset.value.y
                    drawImage(under.asImageBitmap(),dstOffset=IntOffset(-dx.toInt(),-dy.toInt()),
                        dstSize=IntSize((full.width*1.03f).toInt(),full.height),alpha=mix*.78f)
                }
                if(scene!=null && shade>=.22f && scene.darkAt((offset.value.x+size.width/2)/extent.value.width,
                    (offset.value.y+size.height/2)/extent.value.height)) drawRect(ink.copy(.26f))
                drawOutline(outline,rim,style=Stroke(min(1.4.dp.toPx(),size.minDimension*.035f)))
            }
        }
}
@Composable fun TextLine(value:String, sz:Int=41, weight:Int=500, color:Color=White,
                        modifier:Modifier=Modifier, centered:Boolean=false, lines:Int=1, glow:Boolean=false) {
    val unit=LocalUnit.current
    val density=LocalDensity.current
    BasicText(value,modifier,style=TextStyle(color=color,fontFamily=inter,fontSize=with(density) {
        (unit*sz).toSp()*fontScale.coerceIn(.85f,1.3f)
    },fontWeight=FontWeight(weight),textAlign=if(centered) TextAlign.Center else TextAlign.Start,
        shadow=when {
            !glow -> null
            darkInkOn(color.luminance()) -> Shadow(Color.Black.copy(alpha=.78f),Offset(0f,2f),8f)
            else -> Shadow(White.copy(alpha=.82f),Offset.Zero,7f)
        }),
        maxLines=lines,overflow=TextOverflow.Ellipsis)
}
@Composable fun AppArt(e:Entry, size:Dp, style:Style=LocalModel.current.style) {
    val vm=LocalModel.current
    if(style==Style.auto) {
        AppArt(e,size,if(isSystemInDarkTheme()) Style.dark else Style.light)
        return
    }
    val shape=remember(vm.look[Knob.Corner]) { Curve(vm.look[Knob.Corner]/100f) }
    val file=vm.icons[e.pkg]
    val tint=hue(vm.look[Knob.IconHue],vm.look[Knob.IconSat])
    val pack=if(file!=null) "file:"+file else vm.pack
    val live=pack.isEmpty() && (e.art=="Kalender" || e.art=="Jam")
    val cached=remember(e.id,style,pack,vm.generation) { if(live) null else vm.art.cached(e,style,pack) }
    val bmp=if (cached!=null || live) cached else key(e.id,style,pack,vm.generation) {
        produceState<Bitmap?>(null) { value=withContext(iconWorker) { vm.art.icon(e,style,pack) } }.value
    }
    val clear=style==Style.clear
    val known=e.art!=null && pack.isEmpty()
    val modifier=Modifier.size(size).clip(shape).then(when {
        clear && size>30.dp->Modifier.glass(.43f,.095f,elevation=2.dp)
        else -> Modifier.then(if(live) Modifier.clip(iconCurve) else Modifier)
            .then(if(style==Style.tinted || (style==Style.dark && (!known || live)))
                Modifier.background(Color(0xff23242b),iconCurve) else Modifier)
    })
    Box(modifier,contentAlignment=Alignment.Center) {
        if(live) LiveIcon(e.art!!,style,tint) else bmp?.let {
            val filter=when {
                file!=null -> null
                style==Style.tinted && known -> ColorFilter.tint(tint)
                style==Style.tinted -> ColorFilter.colorMatrix(ColorMatrix(floatArrayOf(
                    .21f*tint.red,.72f*tint.red,.07f*tint.red,0f,12f,
                    .21f*tint.green,.72f*tint.green,.07f*tint.green,0f,12f,
                    .21f*tint.blue,.72f*tint.blue,.07f*tint.blue,0f,12f,0f,0f,0f,1f,0f)))
                (clear || style==Style.tinted) && !known -> ColorFilter.colorMatrix(ColorMatrix(floatArrayOf(
                    .15f,.48f,.07f,0f,30f, .19f,.65f,.06f,0f,35f, .2f,.69f,.07f,0f,40f, 0f,0f,0f,.90f,0f)))
                else -> null
            }
            Image(remember(it){it.asImageBitmap()},e.label,Modifier.fillMaxSize(),colorFilter=filter)
        }
    }
}
// Capture coordinates lazily just for a real tap. No per-icon global position observer.
private class Anchor {
    var layout: LayoutCoordinates? = null
    fun bounds(): android.graphics.Rect? {
        val element=layout?.takeIf { it.isAttached } ?: return null
        val b=element.boundsInRoot()
        return android.graphics.Rect(b.left.roundToInt(),b.top.roundToInt(),b.right.roundToInt(),b.bottom.roundToInt())
    }
}

@Composable fun Modifier.press(tap:(android.graphics.Rect?)->Unit, hold:(()->Unit)?=null):Modifier {
    val reduced=LocalReduced.current
    val haptic=LocalHapticFeedback.current
    val anchor=remember { Anchor() }
    val currentTap by rememberUpdatedState(tap)
    val currentHold by rememberUpdatedState(hold)
    val scale=remember { Animatable(1f) }
    val scope=rememberCoroutineScope()
    return this.onPlaced { anchor.layout=it }
        .graphicsLayer {
            scaleX=scale.value
            scaleY=scale.value
            compositingStrategy=CompositingStrategy.ModulateAlpha
            alpha=(1f-(1f-scale.value)*1.55f).coerceIn(.8f,1f)
        }
        .pointerInput(hold!=null,reduced) {
            var release: Job?=null
            detectTapGestures(
                onPress={
                    release?.cancel()
                    val start=android.os.SystemClock.uptimeMillis()
                    // Show feedback on the down event, even for a tap shorter than one frame.
                    scale.snapTo(if(reduced) .985f else .972f)
                    val down=scope.launch { if(!reduced) scale.animateTo(Motion.press,tween(64)) }
                    val success=try { tryAwaitRelease() } finally { down.cancel() }
                    release=scope.launch {
                        if(success) delay((70L-(android.os.SystemClock.uptimeMillis()-start)).coerceAtLeast(0L))
                        scale.animateTo(1f, if(reduced) tween(70) else Motion.recover)
                    }
                },
                onLongPress=if(hold!=null) { _ -> haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress); currentHold?.invoke() } else null,
                onTap={ currentTap(anchor.bounds()) }
            )
        }
}
