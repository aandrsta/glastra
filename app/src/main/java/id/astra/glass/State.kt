package com.dimsseung.glasstra

import android.app.*
import android.appwidget.*
import android.content.*
import android.content.pm.LauncherApps
import android.graphics.*
import android.net.Uri
import android.os.*
import android.widget.Toast
import androidx.compose.runtime.*
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.*
import org.json.JSONObject
import java.io.File
import java.time.*
import kotlin.math.*

class HomeState(val app: Application) : AndroidViewModel(app) {
    val prefs = app.getSharedPreferences("layout1", Context.MODE_PRIVATE)
    val appColors = AppBarColors(app.getSharedPreferences("global_bar", Context.MODE_PRIVATE))
    val art = Artwork(app)
    private val launcher = app.getSystemService(LauncherApps::class.java)
    val host = AppWidgetHost(app, 1414)
    var entries by mutableStateOf(emptyList<Entry>())
    var lookup by mutableStateOf(emptyMap<String,Entry>())
    var generation by mutableIntStateOf(0)
    var board by mutableStateOf(runCatching { decode(prefs.getString("board","[]")!!) }.getOrDefault(emptyList()))
        private set
    var ready by mutableStateOf(false)
    var recent by mutableStateOf(prefs.getString("recent","")!!.split('|').filter(String::isNotBlank))
    var style by mutableStateOf(Style.valueOf(prefs.getString("style","light")!!))
    var pack by mutableStateOf(prefs.getString("pack","")!!)
    var wall by mutableStateOf(prefs.getString("wall","auto")!!)
    var customBar by mutableStateOf(prefs.getBoolean("customBar",true))
    var percent by mutableStateOf(prefs.getBoolean("percent",false))
    // Limit blur cost independently of the motion system. Keep explicit user choices.
    var lite by mutableStateOf(prefs.getBoolean("lite",Build.MODEL.startsWith("SM-A155")))
    var page by mutableIntStateOf(0)
    var screen by mutableStateOf(Screen.Home)
    var editing by mutableStateOf(false)
    var selected by mutableIntStateOf(-1)
    var group by mutableStateOf("")
    var query by mutableStateOf("")
    var requestedSize by mutableIntStateOf(0)
    var scene by mutableStateOf<Scene?>(null)
    var launchOrigin by mutableStateOf<Rect?>(null)
    var homeArrival by mutableIntStateOf(0)
    private var away = false
    private var lastHome = 0L
    fun leaving() { away = launchOrigin != null }
    fun returned() {
        if (away) {
            away = false
            if (SystemClock.elapsedRealtime()-lastHome < 120_000L) homeArrival++
            else launchOrigin = null
        }
    }
    val pages by derivedStateOf { 1 + (board.maxOfOrNull { if (it.pos < DOCK) it.pos / PAGE else 0 } ?: 0) }
    private var refreshJob: Job? = null
    private val callback = object : LauncherApps.Callback() {
        override fun onPackageAdded(p:String,u:UserHandle) = refresh()
        override fun onPackageChanged(p:String,u:UserHandle) = refresh()
        override fun onPackageRemoved(p:String,u:UserHandle) {
            if(u==android.os.Process.myUserHandle()) removePackage(p)
            refresh()
        }
        override fun onPackagesAvailable(p:Array<out String>,u:UserHandle,r:Boolean) = refresh()
        override fun onPackagesUnavailable(p:Array<out String>,u:UserHandle,r:Boolean) = refresh()
    }
    init {
        launcher.registerCallback(callback,Handler(Looper.getMainLooper()))
        refresh()
    }
    fun toast(text: String) = Toast.makeText(app,text,Toast.LENGTH_SHORT).show()
    private fun removePackage(pkg: String) {
        appColors.set(pkg, BarInk.Auto)
        appColors.adjust(pkg, BarAdjustment())
        save(board.mapNotNull { t ->
            val ids=t.ids.filterNot { it.startsWith("$pkg/") }
            if(ids.isEmpty() && !t.widget) null else t.copy(ids=ids)
        })
    }
    fun refresh() {
        refreshJob?.cancel()
        refreshJob=viewModelScope.launch {
            val data=withContext(Dispatchers.IO) {
                art.clear()
                runCatching { app.queryApps() }.getOrNull()
            } ?: return@launch
            if (data.isNotEmpty() && !prefs.contains("board")) save(initialBoard(data))
            entries=data;lookup=data.associateBy { it.id };generation++; ready=true
            if (data.isNotEmpty()) {
                val missing = board.flatMap { it.ids }.filterNot { it in lookup }.map { it.substringBefore('/') }.distinct()
                val removed=withContext(Dispatchers.IO) { missing.filter {
                    try { app.packageManager.getApplicationInfo(it,0); false }
                    catch(e: android.content.pm.PackageManager.NameNotFoundException) { true }
                } }
                removed.forEach(::removePackage)
            }
        }
    }
    override fun onCleared() { launcher.unregisterCallback(callback) }
    fun save(next: List<Tile>) {
        board=next
        prefs.edit().putString("board",encode(next)).apply()
    }
    fun preferences() {
        prefs.edit().putString("style",style.name).putString("pack",pack).putString("wall",wall)
            .putBoolean("customBar",customBar).putBoolean("percent",percent).putBoolean("lite",lite).apply()
    }
    fun rememberRecent(ids: List<String>) {
        recent=ids.take(12)
        prefs.edit().putString("recent",recent.joinToString("|")).apply()
    }
    fun open(activity: Activity, e: Entry, bounds: Rect?) {
        val opts=bounds?.let { ActivityOptions.makeScaleUpAnimation(activity.window.decorView,it.left,it.top,it.width(),it.height()).toBundle() }
        runCatching { launcher.startMainActivity(e.component,android.os.Process.myUserHandle(),bounds,opts) }
            .onSuccess {
                GlobalBarService.launched(appColors[e.pkg], appColors.geometry(e.pkg))
                launchOrigin=bounds
                lastHome=SystemClock.elapsedRealtime()
                rememberRecent(listOf(e.id)+recent.filterNot { it==e.id })
                if(screen in listOf(Screen.Find,Screen.Alphabet)) close()
            }.onFailure { toast("Aplikasi tidak dapat dibuka");refresh() }
    }
    // Retain the folder key through its exit transition. A new selection replaces it.
    fun close() { screen=Screen.Home;query="";editing=false }
    fun back() {
        query=""
        when (screen) {
            Screen.Home -> if(editing) editing=false else page=0
            Screen.Alphabet,Screen.Category -> screen=Screen.Home
            Screen.Packs, Screen.GlobalBar -> screen=Screen.Customize
            Screen.AppColors -> screen=Screen.GlobalBar
            Screen.Library -> {page=pages-1;close()}
            Screen.Options,Screen.Widgets,Screen.Add -> {screen=Screen.Home; editing=true}
            else -> close()
        }
    }
    fun options(t:Tile) { selected=t.pos;screen=Screen.Options }
    fun delete(t: Tile) {
        if(t.host>=0) runCatching { host.deleteAppWidgetId(t.host) }
        save(board-t)
        page=min(page,pages-1)
    }
    fun addTile(tile: Tile) {
        val next = vacancy(tile,board,page)
        save(board+next)
        page=next.pos/PAGE
        screen=Screen.Home; editing=true
    }
    fun addApp(e: Entry) {
        val current = board.find { e.id in it.ids }
        if(current!=null) {
            if(current.pos<DOCK) page=current.pos/PAGE
            toast("Aplikasi sudah ada di Beranda")
            close()
        } else { query=""; addTile(Tile(0,listOf(e.id))) }
    }
    fun resize(t:Tile, w:Int,h:Int) {
        val next=t.copy(w=w,h=h)
        val others=board-t
        val target=if(fits(next,others)) next else vacancy(next,others,page)
        save(others+target);page=target.pos/PAGE;back()
    }
    fun addWidget(kind: String, id:Int = -1) {
        val (w,h) = spans[requestedSize]
        addTile(Tile(0,kind=kind,host=id,w=w,h=h))
    }
    fun extract(t:Tile,id:String) {
        val rest=t.ids-id
        val next=if(rest.isEmpty()) board-t else board-t+t.copy(ids=rest)
        val item=vacancy(Tile(0,listOf(id)),next,page)
        save(next+item);page=item.pos/PAGE;screen=Screen.Home;editing=true
    }
    fun importWall(uri: Uri) {
        viewModelScope.launch {
            val ok=withContext(Dispatchers.IO) { runCatching {
                val bitmap=ImageDecoder.decodeBitmap(ImageDecoder.createSource(app.contentResolver,uri)) { dec,info,_ ->
                    val f=min(1.0,2800.0/max(info.size.width,info.size.height))
                    dec.allocator=ImageDecoder.ALLOCATOR_SOFTWARE
                    dec.setTargetSize(max(1,(info.size.width*f).roundToInt()),max(1,(info.size.height*f).roundToInt()))
                }
                val name="foto-${System.currentTimeMillis()}.jpg"
                File(app.filesDir,name).outputStream().use { check(bitmap.compress(Bitmap.CompressFormat.JPEG,95,it)) }
                name
            }.getOrNull() }
            if(ok!=null) {
                wall=ok;preferences()
                app.filesDir.listFiles()?.filter { it.name.startsWith("foto-") && it.name!=ok }?.forEach { it.delete() }
            } else toast("Foto tidak bisa dibaca")
        }
    }
}
val spans=listOf(2 to 2,4 to 2,4 to 4)
