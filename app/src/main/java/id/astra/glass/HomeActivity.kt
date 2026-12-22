package com.dimsseung.glasstra

import android.app.*
import android.app.role.RoleManager
import android.appwidget.*
import android.content.*
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.*
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts.*
import androidx.activity.viewModels
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.*
import kotlinx.coroutines.*

class HomeActivity : ComponentActivity() {
    val vm: HomeState by viewModels()
    val widgets get() = AppWidgetManager.getInstance(this)
    private val gallery = registerForActivityResult(PickVisualMedia()) { uri -> if(uri!=null) vm.importWall(uri) }
    private var pending = -1
    private val bind = registerForActivityResult(StartActivityForResult()) {
        if(it.resultCode==RESULT_OK) configure() else cancelWidget()
    }
    private val configureResult = registerForActivityResult(StartActivityForResult()) {
        if(it.resultCode==RESULT_OK) finishWidget() else cancelWidget()
    }
    fun photo() = gallery.launch(PickVisualMediaRequest(PickVisualMedia.ImageOnly))
    fun defaultHome() {
        val roles = getSystemService(RoleManager::class.java)
        if(roles.isRoleHeld(RoleManager.ROLE_HOME)) vm.toast("GlassOS sudah menjadi Beranda utama")
        else runCatching { startActivity(roles.createRequestRoleIntent(RoleManager.ROLE_HOME)) }
            .onFailure { runCatching { startActivity(Intent(Settings.ACTION_HOME_SETTINGS)) } }
    }
    private fun cancelWidget() {
        if(pending>=0) runCatching { vm.host.deleteAppWidgetId(pending) }
        pending=-1
    }
    fun pickProvider(provider: AppWidgetProviderInfo) {
        cancelWidget()
        runCatching {
            pending=vm.host.allocateAppWidgetId()
            if(widgets.bindAppWidgetIdIfAllowed(pending, provider.profile, provider.provider, null)) configure()
            else bind.launch(Intent(AppWidgetManager.ACTION_APPWIDGET_BIND)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,pending)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER,provider.provider)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER_PROFILE,provider.profile))
        }.onFailure { cancelWidget();vm.toast("Widget ini tidak bisa ditambahkan") }
    }
    private fun configure() {
        val info = widgets.getAppWidgetInfo(pending) ?: return cancelWidget()
        if(info.configure==null) return finishWidget()
        runCatching {
            configureResult.launch(Intent(AppWidgetManager.ACTION_APPWIDGET_CONFIGURE)
                .setComponent(info.configure).putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,pending))
        }.onFailure {
            runCatching { vm.host.startAppWidgetConfigureActivityForResult(this,pending,0,512,null) }
                .onFailure { cancelWidget();vm.toast("Konfigurasi widget tidak tersedia") }
        }
    }
    @Deprecated("AppWidgetHost uses request codes")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        if(requestCode==512) { if(resultCode==RESULT_OK) finishWidget() else cancelWidget() }
        else super.onActivityResult(requestCode,resultCode,data)
    }
    private fun finishWidget() {
        if(pending>=0 && widgets.getAppWidgetInfo(pending)!=null) {
            vm.addWidget("Android",pending);pending=-1
        } else cancelWidget()
    }
    override fun onSaveInstanceState(out:Bundle) {
        out.putInt("hostId",pending);out.putInt("span",vm.requestedSize);super.onSaveInstanceState(out)
    }
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.action == GlobalBarService.OPEN) {
            vm.screen = Screen.GlobalBar
            return
        }
        vm.close();vm.page=0
    }
    override fun onPause() {vm.leaving();super.onPause()}
    override fun onResume() {
        super.onResume()
        vm.returned()
        GlobalBarService.resumeIfEnabled(this)
    }
    override fun onStart() {
        super.onStart()
        GlobalBarService.homeVisible = true
        runCatching {vm.host.startListening()}
    }
    override fun onStop() {
        GlobalBarService.homeVisible = false
        runCatching {vm.host.stopListening()}
        super.onStop()
    }
    override fun onCreate(savedInstanceState:Bundle?) {
        super.onCreate(savedInstanceState)
        if (intent.action == GlobalBarService.OPEN) vm.screen = Screen.GlobalBar
        pending=savedInstanceState?.getInt("hostId",-1) ?: -1
        vm.requestedSize=savedInstanceState?.getInt("span",0) ?: 0
        enableEdgeToEdge(statusBarStyle=androidx.activity.SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle=androidx.activity.SystemBarStyle.dark(android.graphics.Color.TRANSPARENT))
        setContent { CompositionLocalProvider(LocalModel provides vm) { Launcher(this) } }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable private fun Launcher(activity: HomeActivity) {
    val vm=LocalModel.current
    val dark=vm.style==Style.dark
    val backdrop=if(vm.wall=="auto") (if(dark) "dark" else "light") else vm.wall
    val power=powerState()
    val lightRendering=vm.lite || power.save
    LaunchedEffect(backdrop,lightRendering) {
        vm.scene=withContext(Dispatchers.Default) { makeScene(vm.app,backdrop,lightRendering) }
    }
    val scene=vm.scene
    val moment=minuteState()
    BackHandler { vm.back() }
    val shift=remember { mutableFloatStateOf(0f) }
    val overlay = vm.screen !in listOf(Screen.Home,Screen.Library)
    val modal = overlay && vm.screen!=Screen.Customize
    val blur=animateFloatAsState(if(modal) 1f else 0f,tween(220,easing=FastOutSlowInEasing),label="kabut")
    val cover by remember { derivedStateOf { blur.value>0f } }
    val returning=remember { Animatable(1f) }
    val arrival=vm.homeArrival
    val origin=remember(arrival) {vm.launchOrigin}
    LaunchedEffect(arrival) {
        if(arrival>0 && origin!=null) {
            returning.snapTo(.926f)
            returning.animateTo(1f,spring(.88f,425f))
        }
    }
    BoxWithConstraints(Modifier.fillMaxSize().background(Color(0xff102952))) {
        val unit=minOf(maxWidth/1080,maxHeight/2020)
        val ds=LocalDensity.current
        val bottom=with(ds){WindowInsets.navigationBars.getBottom(this).toDp()}
        val status = with(ds) {
            val pixels = WindowInsets.statusBarsIgnoringVisibility.getTop(this)
            if (pixels > 0) pixels.toDp() else 24.dp
        }
        val inset = with(ds) { maxOf(WindowInsets.displayCutout.getTop(this).toDp(), status) }
        val special=vm.customBar && maxWidth<maxHeight && !activity.isInMultiWindowMode
        SideEffect {
            val appearance = android.view.WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
            activity.window.insetsController?.setSystemBarsAppearance(
                if (scene?.lightTop == true && !modal) appearance else 0, appearance)
        }
        val top=homeBarHeight(unit.value, inset.value).dp
        val left=(maxWidth-unit*1080)/2
        CompositionLocalProvider(LocalUnit provides unit,LocalScene provides scene,
            LocalLightweight provides lightRendering,LocalMoment provides moment) {
            if(scene!=null) {
                Image(scene.wallpaper,null,Modifier.fillMaxSize().graphicsLayer {
                    scaleX=1.03f
                    translationX=if(lightRendering) 0f else shift.floatValue
                },contentScale=ContentScale.FillBounds)
                if(scene.bright) Box(Modifier.fillMaxSize().background(Color.Black.copy(.32f)))
            }
            val deckTop=max(top+26.u,206.u)
            val dockY=maxHeight-bottom-302.u
            val step=minOf(270.u,(dockY-deckTop-188.u)/6)
            Box(Modifier.fillMaxSize().offset(x=left).width(1080.u).graphicsLayer {
                val zoom=returning.value * (1f - .044f * blur.value)
                scaleX=zoom;scaleY=zoom
                if(origin!=null && returning.value<1f) transformOrigin=TransformOrigin(
                    (origin.exactCenterX()/size.width).coerceIn(0f,1f),
                    (origin.exactCenterY()/size.height).coerceIn(0f,1f))
                else transformOrigin=TransformOrigin.Center
            }) {
                Deck(activity,deckTop,step,dockY,power,shift)
            }
            if(scene!=null && (modal || cover)) {
                // The tint is baked into one small blurred texture. Fade it in a single pass.
                Image(scene.blurred,null,Modifier.fillMaxSize().graphicsLayer {
                    compositingStrategy=CompositingStrategy.ModulateAlpha
                    alpha=blur.value
                },contentScale=ContentScale.FillBounds)
            }
            Panels(activity,top,bottom)
            if (special) {
                // Keep the original touch strip and grid. Only the indicators move.
                val row = GlobalBarService.options.indicatorHeight(status.value, top.value).dp
                val iconUnit = minOf(unit, row / 64)
                StatusHandoff(activity, top, inset) {
                    AstraStatus(iconUnit, power, vm.percent, row/2, scene?.lightTop == true && !modal)
                }
            }
        }
    }
}
