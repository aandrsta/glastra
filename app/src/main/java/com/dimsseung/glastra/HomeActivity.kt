package com.dimsseung.glastra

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
    private val gallery = registerForActivityResult(PickVisualMedia()) { uri -> if(uri!=null) vm.importWall(uri,vm.iconTarget); vm.iconTarget=null }
    private var replacePhoto:String?=null
    private val photoWidget = registerForActivityResult(PickVisualMedia()) { uri ->
        val old=replacePhoto
        replacePhoto=null
        if(uri!=null) vm.importWidgetPhoto(uri,old)
    }
    fun chooseWidgetPhoto(previous:String?=null) {
        replacePhoto=previous
        runCatching { photoWidget.launch(PickVisualMediaRequest(PickVisualMedia.ImageOnly)) }
            .onFailure { replacePhoto=null;vm.toast("Pemilih foto tidak tersedia") }
    }
    private var pending = -1
    private val bind = registerForActivityResult(StartActivityForResult()) {
        if(it.resultCode==RESULT_OK) configure() else cancelWidget()
    }
    private val configureResult = registerForActivityResult(StartActivityForResult()) {
        if(it.resultCode==RESULT_OK) finishWidget() else cancelWidget()
    }
    fun photo(pkg:String?=null) {
        vm.iconTarget=pkg
        gallery.launch(PickVisualMediaRequest(PickVisualMedia.ImageOnly))
    }
    fun restartGlastra() {
        if (isFinishing || isDestroyed || isChangingConfigurations) return
        // Recreate the launcher window while retaining the widget host and stored preferences.
        // A previous launch from the overlay notification must not reopen its settings.
        if (intent.action == GlobalBarService.OPEN || intent.action == ControlTileService.OPEN)
            setIntent(Intent(this, HomeActivity::class.java))
        vm.restartHome()
        recreate()
    }
    fun defaultHome() {
        val roles = getSystemService(RoleManager::class.java)
        if(roles.isRoleHeld(RoleManager.ROLE_HOME)) vm.toast("Glastra sudah menjadi Beranda utama")
        else runCatching { startActivity(roles.createRequestRoleIntent(RoleManager.ROLE_HOME)) }
            .onFailure { runCatching { startActivity(Intent(Settings.ACTION_HOME_SETTINGS)) } }
    }
    private fun cancelWidget() {
        if(pending>=0) runCatching { vm.host.deleteAppWidgetId(pending) }
        pending=-1
    }
    fun pickProvider(provider: AppWidgetProviderInfo) {
        if(provider.provider.packageName != DAERI_PACKAGE) return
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
        out.putString("replacePhoto",replacePhoto)
        out.putInt("photoW",vm.photoWidth)
        out.putInt("photoH",vm.photoHeight)
        out.putString("iconTarget",vm.iconTarget);out.putInt("hostId",pending);out.putInt("span",vm.requestedSize);super.onSaveInstanceState(out)
    }
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.action == ControlTileService.OPEN) {
            vm.close()
            vm.openControls()
            return
        }
        if (intent.action == GlobalBarService.OPEN) {
            vm.screen = Screen.GlobalBar
            return
        }
        vm.close();vm.page=0
    }
    override fun onPause() {vm.drag=null; vm.armed=null;vm.leaving();super.onPause()}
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
        if (intent.action == ControlTileService.OPEN && savedInstanceState == null) vm.openControls()
        if (intent.action == GlobalBarService.OPEN) vm.screen = Screen.GlobalBar
        replacePhoto=savedInstanceState?.getString("replacePhoto")
        vm.photoWidth=savedInstanceState?.getInt("photoW",2) ?: 2
        vm.photoHeight=savedInstanceState?.getInt("photoH",2) ?: 2
        vm.iconTarget=savedInstanceState?.getString("iconTarget")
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
    val dark=vm.style==Style.dark || (vm.style==Style.auto && isSystemInDarkTheme())
    val backdrop=when(vm.wall) {
        "auto" -> if(dark) "dark" else "light"
        "system" -> if(isSystemInDarkTheme()) "dark" else "light"
        else -> vm.wall
    }
    val power=powerState()
    val lightRendering=vm.lite || power.save
    val container=androidx.compose.ui.platform.LocalWindowInfo.current.containerSize
    val ratio=(container.width.toFloat()/container.height.coerceAtLeast(1)).coerceIn(.32f,2.5f)
    val wallpaper=vm.look.wall()
    val source by produceState<android.graphics.Bitmap?>(null,backdrop) {
        value=null
        value=withContext(Dispatchers.IO) { loadBackdrop(vm.app,backdrop) }
    }
    val preview=vm.screen==Screen.Personalize && vm.section==0
    LaunchedEffect(source,wallpaper,ratio,lightRendering,preview) {
        val bitmap=source ?: return@LaunchedEffect
        if(preview) {
            vm.scene=withContext(Dispatchers.Default) { makeScene(bitmap,backdrop,lightRendering,wallpaper,ratio,true) }
            delay(240)
        }
        vm.scene=withContext(Dispatchers.Default) { makeScene(bitmap,backdrop,lightRendering,wallpaper,ratio,false) }
    }
    val scene=vm.scene
    val text=scene?.homeText ?: HomeText.Default
    val moment=minuteState()
    BackHandler { vm.back() }
    val shift=remember { mutableFloatStateOf(0f) }
    val overlay = vm.screen !in listOf(Screen.Home,Screen.Library)
    val modal = overlay && vm.screen!=Screen.Customize && vm.screen!=Screen.Personalize
    val blur=animateFloatAsState(if(modal) 1f else 0f,tween(220,easing=FastOutSlowInEasing),label="kabut")
    val pull=animateFloatAsState(vm.pull, if(vm.pull>0f) snap() else Motion.recover,label="Tarik")
    val veil=remember { derivedStateOf { maxOf(blur.value,pull.value*.78f) } }
    val cover by remember { derivedStateOf { veil.value>0f } }
    val returning=remember { Animatable(1f) }
    val arrival=vm.homeArrival
    val origin=remember(arrival) {vm.launchOrigin}
    LaunchedEffect(arrival) {
        if(arrival>0 && !vm.reduced && origin!=null) {
            returning.snapTo(.926f)
            returning.animateTo(1f,spring(.88f,425f))
        }
    }
    BoxWithConstraints(Modifier.fillMaxSize().trackDrag(vm).background(Color(0xff102952))) {
        val unit=minOf(maxWidth/1080,maxHeight/2020)
        val ds=LocalDensity.current
        val bottom=with(ds){WindowInsets.navigationBars.getBottom(this).toDp()}
        val status = with(ds) {
            val pixels = WindowInsets.statusBarsIgnoringVisibility.getTop(this)
            if (pixels > 0) pixels.toDp() else 24.dp
        }
        val inset = with(ds) { maxOf(WindowInsets.displayCutout.getTop(this).toDp(), status) }
        val special = useHomeIndicators(vm.customBar, maxWidth < maxHeight, activity.isInMultiWindowMode)
        SideEffect {
            val appearance = android.view.WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
            activity.window.insetsController?.setSystemBarsAppearance(
                if (text.dark && !modal) appearance else 0, appearance)
        }
        val top=homeBarHeight(unit.value, inset.value).dp
        val left=(maxWidth-unit*1080)/2
        SideEffect { vm.deckLeft=with(ds){left.toPx()} }
        CompositionLocalProvider(LocalGlastraAccent provides vm.theme.accent(),
            LocalReduced provides vm.reduced,LocalUnit provides unit,LocalScene provides scene,
            LocalLightweight provides lightRendering,LocalMoment provides moment) {
            if(scene!=null) {
                Image(scene.wallpaper,null,Modifier.fillMaxSize().graphicsLayer {
                    scaleX=maxOf(1.03f,1f+vm.look[Knob.Parallax]/540f)
                    translationX=shift.floatValue
                },contentScale=ContentScale.FillBounds)
            }
            val deckTop=max(top+26.u,206.u)+vm.look[Knob.Top].u
            val dockY=maxHeight-bottom-(12+vm.look[Knob.DockHeight]+vm.look[Knob.DockY]).u
            val step=minOf(270.u*(vm.look[Knob.Vertical]/100f),
                (dockY-deckTop-(188+vm.look[Knob.Bottom]-minOf(0,vm.look[Knob.Indicator])).u)/vm.grid.rows)
            Box(Modifier.fillMaxSize().offset(x=left).width(1080.u).graphicsLayer {
                val zoom=returning.value * (if(vm.reduced) 1f else 1f - .044f * veil.value)
                scaleX=zoom;scaleY=zoom
                if(origin!=null && returning.value<1f) transformOrigin=TransformOrigin(
                    (origin.exactCenterX()/size.width).coerceIn(0f,1f),
                    (origin.exactCenterY()/size.height).coerceIn(0f,1f))
                else transformOrigin=TransformOrigin.Center
            }) {
                key(vm.restartCount) {
                    Deck(activity,deckTop,step,dockY,power,shift,with(ds) { inset.roundToPx() })
                }
            }
            if(scene!=null && (modal || cover)) {
                // The tint is baked into one small blurred texture. Fade it in a single pass.
                Image(scene.blurred,null,Modifier.fillMaxSize().graphicsLayer {
                    compositingStrategy=CompositingStrategy.ModulateAlpha
                    alpha=veil.value
                },contentScale=ContentScale.FillBounds)
            }
            Panels(activity,top,bottom,power)
            DragOverlay(activity,left,top)
            if (vm.screen == Screen.Home && vm.page < vm.pages && !vm.editing &&
                vm.drag == null && vm.menu == null && maxWidth < maxHeight &&
                !activity.isInMultiWindowMode && androidx.compose.ui.platform.LocalWindowInfo.current.isWindowFocused) {
                HomeActivities(activity, power, top, bottom, deckTop)
            }
            if (special) {
                val center = homeIndicatorCenter(unit.value, status.value, top.value,
                    GlobalBarService.options, vm.homeDetail, vm.homeShift).dp
                val iconUnit = minOf(unit, center / 32)
                StatusHandoff(top) {
                    GlastraStatus(iconUnit,power,vm.percent,center,text.dark && !modal,
                        outlineHome=!modal && text.outlineStatus)
                }
            }
        }
    }
}
