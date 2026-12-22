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

class Scene(val image:Bitmap,val blur:Bitmap,val deep:Bitmap,val lightTop:Boolean,val bright:Boolean) {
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
fun makeScene(app:Application, name:String, low:Boolean):Scene {
    val photo=if(name.startsWith("foto-")) BitmapFactory.decodeFile(File(app.filesDir,name).path) else null
    val base=photo ?: BitmapFactory.decodeResource(app.resources,if(name=="dark") R.drawable.selat_malam else R.drawable.selat_siang)
    val w=if(low) 144 else 270
    val sm=Bitmap.createScaledBitmap(base,w,w*13/6,true)
    val blur=softened(sm,if(low) 4 else 6)
    val deep=softened(blur,if(low) 9 else 16)
    fun luminance(x:Float,y:Float)=Color(deep.getPixel((deep.width*x).toInt(),(deep.height*y).toInt())).luminance()
    val dim = photo!=null && (1..4).any { y->(1..4).any { x->luminance(x/5f,y/6f)>.45f } }
    // Sample only GlassOS's own wallpaper, where the clock and radios will be drawn.
    val light = listOf(.12f,.17f,.22f,.73f,.81f,.89f).map { x ->
        val color = Color(sm[(sm.width*x).toInt(),(sm.height*.025f).toInt()])
        if (dim) Color(color.red*.68f,color.green*.68f,color.blue*.68f).luminance() else color.luminance()
    }.average().toFloat()
    return Scene(base,blur,deep,darkInkOn(light),dim)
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
                              high:Boolean=false, elevation:Dp=5.dp):Modifier {
    val scene=LocalScene.current
    // Small repeated surfaces reuse cached blur without running a separate shader.
    val low=LocalLightweight.current || elevation<8.dp
    val layer=if(high) scene?.deep else scene?.blur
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
        shadow=if(glow) Shadow(Color.Black.copy(alpha=.73f),Offset(0f,2f),8f) else null),
        maxLines=lines,overflow=TextOverflow.Ellipsis)
}
@Composable fun AppArt(e:Entry, size:Dp, style:Style=LocalModel.current.style) {
    val vm=LocalModel.current
    val pack=vm.pack
    val live=pack.isEmpty() && (e.art=="Kalender" || e.art=="Jam")
    val cached=remember(e.id,style,pack,vm.generation) { if(live) null else vm.art.cached(e,style,pack) }
    val bmp=if (cached!=null || live) cached else key(e.id,style,pack,vm.generation) {
        produceState<Bitmap?>(null) { value=withContext(iconWorker) { vm.art.icon(e,style,pack) } }.value
    }
    val clear=style==Style.clear
    val known=e.art!=null && pack.isEmpty()
    val modifier=Modifier.size(size).then(when {
        clear && size>30.dp->Modifier.glass(.43f,.095f,elevation=2.dp)
        else -> Modifier.then(if(live) Modifier.clip(iconCurve) else Modifier)
            .then(if(style==Style.tinted || (style==Style.dark && (!known || live)))
                Modifier.background(Color(0xff23242b),iconCurve) else Modifier)
    })
    Box(modifier,contentAlignment=Alignment.Center) {
        if(live) LiveIcon(e.art!!,style) else bmp?.let {
            val filter=when {
                style==Style.tinted && known -> ColorFilter.tint(sky)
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
        .pointerInput(hold!=null) {
            var release: Job?=null
            detectTapGestures(
                onPress={
                    release?.cancel()
                    val start=android.os.SystemClock.uptimeMillis()
                    // Show feedback on the down event, even for a tap shorter than one frame.
                    scale.snapTo(.915f)
                    val success=tryAwaitRelease()
                    release=scope.launch {
                        if(success) delay((70L-(android.os.SystemClock.uptimeMillis()-start)).coerceAtLeast(0L))
                        scale.animateTo(1f, spring(.76f,635f))
                    }
                },
                onLongPress=if(hold!=null) { _ -> currentHold?.invoke() } else null,
                onTap={ currentTap(anchor.bounds()) }
            )
        }
}
