package com.dimsseung.glastra

import android.app.*
import android.appwidget.*
import android.content.*
import android.content.pm.LauncherApps
import android.graphics.*
import android.net.Uri
import android.os.*
import android.widget.Toast
import androidx.compose.runtime.*
import androidx.core.content.edit
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.*
import org.json.JSONObject
import java.time.*
import kotlin.math.*

class HomeState(val app: Application) : AndroidViewModel(app) {
    val prefs = app.getSharedPreferences("layout1", Context.MODE_PRIVATE)
    internal val theme = GlastraTheme(app)
    internal val islandTimer = IslandTimer(app)
    internal var chargingStyle by mutableStateOf(ChargingStyle.load(prefs.getString("chargingStyle", null)))
        private set

    internal fun saveChargingStyle(value: ChargingStyle) {
        prefs.edit { putString("chargingStyle", value.name) }
        chargingStyle = value
    }
    val appColors = AppBarColors(app.getSharedPreferences("global_bar", Context.MODE_PRIVATE))
    val art = Artwork(app)
    private val launcher = app.getSystemService(LauncherApps::class.java)
    val host = AppWidgetHost(app, 1414)
    var entries by mutableStateOf(emptyList<Entry>())
    var lookup by mutableStateOf(emptyMap<String,Entry>())
    var generation by mutableIntStateOf(0)
    var grid by mutableStateOf(Grid(prefs.getInt("columns",4),prefs.getInt("rows",6),prefs.getInt("slots",4)))
        private set
    private val restored = runCatching { decode(prefs.getString("board","[]")!!,grid) }
    var board by mutableStateOf(restored.getOrDefault(emptyList()))
        private set
    var ready by mutableStateOf(false)
    var overrides by mutableStateOf(prefs.all.filterKeys {it.startsWith("group:")}
        .mapKeys { it.key.substringAfter(':') }.mapValues { it.value.toString() })
    var counts by mutableStateOf(prefs.all.filterKeys {it.startsWith("count:")}
        .mapKeys { it.key.substringAfter(':') }.mapValues { it.value as? Int ?: 0 })
    var correction by mutableStateOf<Entry?>(null)
    var previous=Screen.Home
    fun correct(e:Entry) {
        previous=screen
        menu=null
        correction=e
        screen=Screen.CategoryEdit
    }
    fun classifyAs(e:Entry,choice:String?) {
        overrides=if(choice==null) overrides-e.pkg else overrides+(e.pkg to choice)
        prefs.edit().putString("group:"+e.pkg,choice).apply()
        screen=previous
    }
    var recent by mutableStateOf(prefs.getString("recent","")!!.split('|').filter(String::isNotBlank))
    var style by mutableStateOf(Style.valueOf(prefs.getString("style","light")!!))
    var pack by mutableStateOf(prefs.getString("pack","")!!)
    var look by mutableStateOf(Look.parse(prefs.getString("look",null)))
    var labels by mutableStateOf(prefs.getBoolean("labels",true))
    var shadow by mutableStateOf(prefs.getBoolean("shadow",true))
    var large by mutableStateOf(prefs.getBoolean("large",false))
    var labelMode by mutableIntStateOf(prefs.getInt("labelMode",0))
    var section by mutableIntStateOf(0)
    var iconTarget:String?=null
    var icons by mutableStateOf(prefs.all.filterKeys {it.startsWith("icon:")}
        .mapKeys { it.key.substringAfter(':') }.mapValues { it.value.toString() })
    fun customIcon(pkg:String,file:String?) {
        icons=if(file==null) icons-pkg else icons+(pkg to file)
        prefs.edit().putString("icon:"+pkg,file).apply()
    }
    var wall by mutableStateOf(prefs.getString("wall","auto")!!)
    var homeDetail by mutableStateOf(Details.load(prefs.getString("homeDetail",null)))
    var homeShift by mutableIntStateOf(prefs.getInt("homeShift",0))
    var customBar by mutableStateOf(prefs.getBoolean("customBar",true))
    var percent by mutableStateOf(prefs.getBoolean("percent",false))
    // Limit blur cost independently of the motion system. Keep explicit user choices.
    var reduced by mutableStateOf(prefs.getBoolean("reduceMotion",false))
    var pull by mutableFloatStateOf(0f)
    var lite by mutableStateOf(prefs.getBoolean("lite",Build.MODEL.startsWith("SM-A155")))
    var restartCount by mutableIntStateOf(0)
        private set
    var page by mutableIntStateOf(0)
    var screen by mutableStateOf(Screen.Home)
    internal var controlLayout by mutableStateOf(ControlLayout.decode(prefs.getString("controlLayout.v1", null)))
        private set
    private var controlsFromCustomize = false

    internal fun openControls() {
        controlsFromCustomize = screen == Screen.Customize
        if (!controlsFromCustomize) close()
        screen = Screen.Controls
    }

    internal fun saveControls(value: ControlLayout) {
        controlLayout = value
        prefs.edit { putString("controlLayout.v1", value.encode()) }
    }

    var editing by mutableStateOf(false)
    var deckLeft=0f
    var deckUnit=1f
    var armed by mutableStateOf<Pickup?>(null)
    var menu by mutableStateOf<Pickup?>(null)
    var drag by mutableStateOf<DragSession?>(null)
    var pickAt:((androidx.compose.ui.geometry.Offset)->Pickup?)?=null
    var moveDrag:((DragSession)->Unit)?=null
    var finishDrag:((DragSession)->Unit)?=null
    var folderOrigin by mutableStateOf(androidx.compose.ui.graphics.TransformOrigin.Center)
    var folderPage by mutableIntStateOf(0)
    var selected by mutableIntStateOf(-1)
    var shelves by mutableStateOf(decodeShelves(prefs.getString("shelves",null)))
        private set
    var shelfIndex by mutableIntStateOf(-1)
    var group by mutableStateOf("")
    fun saveShelves(next:List<Shelf>) {
        shelves=next
        prefs.edit().putString("shelves",encodeShelves(next)).apply()
    }
    fun editShelf(index:Int) {
        shelfIndex=index
        screen=Screen.ShelfEdit
    }
    fun editHomeFolder(anchor:Tile?=null) {
        menu=null
        selected=anchor?.pos ?: -1
        screen=Screen.HomeFolderEdit
    }
    var query by mutableStateOf("")
    var photoWidth by mutableIntStateOf(2)
    var photoHeight by mutableIntStateOf(2)
    var importingPhoto by mutableStateOf(false)
        private set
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
    val pages by derivedStateOf { 1 + (board.maxOfOrNull { if (it.pos < DOCK) it.pos / grid.capacity else 0 } ?: 0) }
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
        if(restored.isFailure) toast("Tata letak tidak valid. Data lama dipertahankan.")
        launcher.registerCallback(callback,Handler(Looper.getMainLooper()))
        refresh()
    }
    fun toast(text: String) = Toast.makeText(app,text,Toast.LENGTH_SHORT).show()
    private fun removePackage(pkg: String) {
        val remaining = controlLayout.apps.filterNot { it.startsWith("$pkg/") }
        if (remaining != controlLayout.apps) saveControls(controlLayout.copy(apps = remaining))
        appColors.set(pkg, BarInk.Auto)
        appColors.adjust(pkg, BarAdjustment())
        save(board.mapNotNull { t ->
            val ids=t.ids.filterNot { it.startsWith("$pkg/") }
            if(ids == t.ids) t else t.withMembers(ids)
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
    fun save(next: List<Tile>, dimensions: Grid = grid) {
        if(restored.isFailure || !validBoard(next,dimensions)) {
            toast("Perubahan tata letak dibatalkan")
            return
        }
        val edit=prefs.edit()
        if (!prefs.contains("before040") && prefs.contains("board"))
            edit.putString("before040",prefs.getString("board",null))
        edit.putString("board",encode(next)).putInt("columns",dimensions.columns)
            .putInt("rows",dimensions.rows).putInt("slots",dimensions.slots).apply()
        grid=dimensions
        board=next
    }
    fun changeGrid(dimensions:Grid) {
        runCatching { migrate(board,grid,dimensions) }.onSuccess {
            save(it,dimensions)
            page=page.coerceAtMost(pages-1)
        }.onFailure { toast("Perkecil widget sebelum mengurangi ukuran grid") }
    }
    fun preferences() {
        prefs.edit().putString("look",look.encode()).putBoolean("labels",labels)
            .putBoolean("shadow",shadow).putBoolean("large",large).putInt("labelMode",labelMode)
            .putString("style",style.name).putString("pack",pack).putString("wall",wall)
            .putString("homeDetail",homeDetail.encode()).putInt("homeShift",homeShift)
            .putBoolean("customBar",customBar).putBoolean("percent",percent).putBoolean("reduceMotion",reduced).putBoolean("lite",lite).apply()
    }
    fun rememberRecent(ids: List<String>) {
        if(ids.isEmpty()) {
            val editor=prefs.edit()
            counts.keys.forEach { editor.remove("count:"+it) }
            editor.apply()
            counts=emptyMap()
        }
        recent=ids.take(12)
        prefs.edit().putString("recent",recent.joinToString("|")).apply()
    }
    fun open(activity: Activity, e: Entry, bounds: Rect?) {
        val opts=bounds?.takeUnless { reduced }?.let { ActivityOptions.makeScaleUpAnimation(activity.window.decorView,it.left,it.top,it.width(),it.height()).toBundle() }
        runCatching { launcher.startMainActivity(e.component,android.os.Process.myUserHandle(),bounds,opts) }
            .onSuccess {
                GlobalBarService.launched(appColors[e.pkg], appColors.geometry(e.pkg))
                launchOrigin=bounds
                lastHome=SystemClock.elapsedRealtime()
                val count=(counts[e.id] ?: 0)+1
                counts=counts+(e.id to count)
                prefs.edit().putInt("count:"+e.id,count).apply()
                rememberRecent(listOf(e.id)+recent.filterNot { it==e.id })
                if(screen in listOf(Screen.Find,Screen.Alphabet)) close()
            }.onFailure { toast("Aplikasi tidak dapat dibuka");refresh() }
    }
    // Retain the folder key through its exit transition. A new selection replaces it.
    fun close() { menu=null;drag=null;armed=null;screen=Screen.Home;query="";editing=false }
    fun restartHome() {
        close()
        page=0
        pull=0f
        selected=-1
        folderPage=0
        group=""
        correction=null
        launchOrigin=null
        away=false
        homeArrival=0
        restartCount++
        refresh()
    }
    fun back() {
        if(menu!=null || drag!=null) { menu=null;drag=null;armed=null;return }
        query=""
        when (screen) {
            Screen.Controls -> if (controlsFromCustomize) screen = Screen.Customize else close()
            Screen.CategoryEdit -> screen=previous
            Screen.Home -> if(editing) editing=false else page=0
            Screen.Alphabet,Screen.Category -> screen=Screen.Home
            Screen.Personalize, Screen.Packs, Screen.GlobalBar, Screen.Theme, Screen.Charging -> screen=Screen.Customize
            Screen.AppColors -> screen=Screen.GlobalBar
            Screen.Library -> {page=pages-1;close()}
            Screen.ShelfEdit -> screen=Screen.Shelves
            Screen.Shelves -> screen=Screen.Home
            Screen.HomeFolderEdit,Screen.Options,Screen.Widgets,Screen.Add -> {screen=Screen.Home; editing=true}
            else -> close()
        }
    }
    fun options(t:Tile) { selected=t.pos;screen=Screen.Options }
    fun delete(t: Tile) {
        if(t.host>=0) runCatching { host.deleteAppWidgetId(t.host) }
        save(board-t)
        if(t.kind==PHOTO && t !in board) discardPhoto(t.photo)
        page=min(page,pages-1)
    }
    fun addTile(tile: Tile) {
        val next = vacancy(tile,board,page.coerceAtMost(pages-1),grid)
        save(board+next)
        page=next.pos/grid.capacity
        screen=Screen.Home; editing=true
    }
    fun addApp(e: Entry) {
        val current = board.find { e.id in it.ids }
        if(current!=null) {
            if(current.pos<DOCK) page=current.pos/grid.capacity
            toast("Aplikasi sudah ada di Beranda")
            close()
        } else { query=""; addTile(Tile(0,listOf(e.id))) }
    }
    fun resize(t:Tile, w:Int,h:Int) {
        val next=t.copy(w=w,h=h)
        val others=board-t
        val target=if(fits(next,others,grid)) next else vacancy(next,others,page,grid)
        save(others+target);page=target.pos/grid.capacity;back()
    }
    fun addWidget(kind: String, id:Int = -1) {
        val (w,h) = spans[requestedSize]
        addTile(Tile(0,kind=kind,host=id,w=w,h=h))
    }
    fun extract(t:Tile,id:String) {
        val rest=t.ids-id
        val next=board-t+listOfNotNull(t.withMembers(rest))
        val item=vacancy(Tile(0,listOf(id)),next,page,grid)
        save(next+item);page=item.pos/grid.capacity;screen=Screen.Home;editing=true
    }
    private fun discardPhoto(name:String) {
        if(board.none { it.photo==name } && name.startsWith("widget-") && '/' !in name) {
            viewModelScope.launch(Dispatchers.IO) { app.deleteFile(name) }
        }
    }
    fun importWidgetPhoto(uri:Uri,previous:String?) {
        if(importingPhoto) return
        importingPhoto=true
        val width=photoWidth
        val height=photoHeight
        viewModelScope.launch {
            try {
                val name=withContext(Dispatchers.IO) { readPhoto(uri,1600,"widget-") }
                    ?: return@launch toast("Foto tidak bisa dibaca")
                if(previous!=null) {
                    val tile=board.find { it.kind==PHOTO && it.photo==previous }
                    if(tile!=null) {
                        save(board-tile+tile.copy(photo=name))
                        discardPhoto(previous)
                        back()
                    }
                } else {
                    addTile(Tile(0,kind=PHOTO,photo=name,w=width.coerceIn(1,grid.columns),h=height.coerceIn(1,grid.rows)))
                }
                if(board.none { it.photo==name }) discardPhoto(name)
            } finally { importingPhoto=false }
        }
    }
    private fun readPhoto(uri:Uri,limit:Int,prefix:String):String? {
        val name=prefix+java.util.UUID.randomUUID().toString()+".jpg"
        return runCatching {
            val bitmap=ImageDecoder.decodeBitmap(ImageDecoder.createSource(app.contentResolver,uri)) { dec,info,_ ->
                val f=min(1.0,limit.toDouble()/max(info.size.width,info.size.height))
                dec.allocator=ImageDecoder.ALLOCATOR_SOFTWARE
                dec.setTargetSize(max(1,(info.size.width*f).roundToInt()),max(1,(info.size.height*f).roundToInt()))
            }
            app.openFileOutput(name,Context.MODE_PRIVATE).use { check(bitmap.compress(Bitmap.CompressFormat.JPEG,95,it)) }
            name
        }.onFailure { app.deleteFile(name) }.getOrNull()
    }
    fun importWall(uri: Uri, target:String?=null) {
        viewModelScope.launch {
            val ok=withContext(Dispatchers.IO) {
                if(target==null) readPhoto(uri,2800,"foto-") else readPhoto(uri,512,"ikon-")
            }
            if(ok!=null) {
                if(target!=null) customIcon(target,ok)
                else { wall=ok; preferences() }
            } else toast("Foto tidak bisa dibaca")
        }
    }
}
val spans=listOf(2 to 2,4 to 2,4 to 4)
