package com.dimsseung.glasstra

import android.app.Application
import android.content.*
import android.content.pm.*
import android.content.res.Resources
import android.graphics.*
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import android.os.Process
import android.os.UserHandle
import android.util.LruCache
import org.xmlpull.v1.XmlPullParser

data class Entry(val id: String, val label: String, val group: String, val art: String?, val installed: Long) {
    val component get() = ComponentName.unflattenFromString(id)!!
    val pkg get() = component.packageName
}
val defaultApps = listOf("Kalender","Galeri","Kamera","Jam","Email","Catatan","Peta","Cuaca",
    "File","Play Store","Pengaturan","Alat","WhatsApp","Instagram","YouTube","Spotify")
val defaultDock = listOf("Telepon","Pesan","Chrome","Musik")
val tools = listOf("Kalkulator","Perekam","Kompas","Kontak","Pemindai","Unduhan","Radio","Senter","Terjemah")
private val artwork = buildMap {
    fun add(name: String, vararg pkgs: String) = pkgs.forEach { put(it,name) }
    add("Telusuri","com.android.quicksearchbox")
    add("Web","org.chromium.webview_shell","com.android.browser")
    add("SIM","com.android.stk")
    add("Kalender","com.samsung.android.calendar","com.google.android.calendar","com.android.calendar")
    add("Galeri","com.sec.android.gallery3d","com.android.gallery3d","com.google.android.apps.photos")
    add("Kamera","com.sec.android.app.camera","com.android.camera2","com.android.camera","com.google.android.GoogleCamera")
    add("Jam","com.sec.android.app.clockpackage","com.google.android.deskclock","com.android.deskclock")
    add("Email","com.google.android.gm","com.samsung.android.email.provider","com.android.email")
    add("Catatan","com.samsung.android.app.notes","com.google.android.keep")
    add("Peta","com.google.android.apps.maps")
    add("Cuaca","com.sec.android.daemonapp","com.google.android.apps.weather")
    add("File","com.sec.android.app.myfiles","com.google.android.apps.nbu.files","com.android.documentsui")
    add("Play Store","com.android.vending")
    add("Pengaturan","com.android.settings")
    add("WhatsApp","com.whatsapp")
    add("YouTube","com.google.android.youtube")
    add("Instagram","com.instagram.android")
    add("Spotify","com.spotify.music")
    add("Telepon","com.samsung.android.dialer","com.google.android.dialer","com.android.dialer")
    add("Pesan","com.samsung.android.messaging","com.google.android.apps.messaging","com.android.messaging")
    add("Chrome","com.android.chrome")
    add("Musik","com.sec.android.app.music","com.google.android.apps.youtube.music","com.android.music")
    add("Kontak","com.samsung.android.app.contacts","com.google.android.contacts","com.android.contacts")
    add("Kalkulator","com.sec.android.app.popupcalculator","com.google.android.calculator","com.android.calculator2")
    add("Perekam","com.sec.android.app.voicenote","com.android.soundrecorder")
    add("Terjemah","com.google.android.apps.translate")
    add("Telegram","org.telegram.messenger")
    add("Radio","com.sec.android.app.fm")
    add("Kesehatan","com.sec.android.app.shealth")
    add("Buku","com.google.android.apps.books")
    add("Dompet","com.google.android.apps.walletnfcrel")
}
private fun group(art: String?, category: Int): String = when {
    art in tools || art in listOf("File","Pengaturan","Jam","Play Store") -> "Utilitas"
    art in listOf("Telepon","Pesan","Instagram","WhatsApp","Telegram") -> "Sosial"
    art in listOf("Kamera","Galeri") -> "Kreativitas"
    art in listOf("Musik","YouTube","Spotify","Buku") -> "Hiburan"
    art in listOf("Peta","Cuaca","Kesehatan") -> "Informasi"
    art != null -> "Produktivitas"
    else -> when(category) {
        ApplicationInfo.CATEGORY_GAME -> "Game"
        ApplicationInfo.CATEGORY_SOCIAL -> "Sosial"
        ApplicationInfo.CATEGORY_AUDIO, ApplicationInfo.CATEGORY_VIDEO -> "Hiburan"
        ApplicationInfo.CATEGORY_IMAGE -> "Kreativitas"
        ApplicationInfo.CATEGORY_MAPS, ApplicationInfo.CATEGORY_NEWS -> "Informasi"
        ApplicationInfo.CATEGORY_PRODUCTIVITY -> "Produktivitas"
        else -> "Lainnya"
    }
}
fun Context.queryApps(): List<Entry> {
    val pm = packageManager
    val launch = getSystemService(LauncherApps::class.java)
    return launch.getActivityList(null,Process.myUserHandle()).filter { it.componentName.packageName != packageName }
        .mapNotNull { app -> runCatching {
            val key=app.componentName
            val art=artwork[key.packageName]
            Entry(key.flattenToString(),app.label.toString(),group(art,app.applicationInfo.category),art,
                runCatching { pm.getPackageInfo(key.packageName,PackageManager.PackageInfoFlags.of(0)).firstInstallTime }.getOrDefault(0L))
        }.getOrNull() }.distinctBy { it.id }.sortedBy { it.label.lowercase() }
}
fun initialBoard(list: List<Entry>): List<Tile> {
    val remaining = list.toMutableList()
    fun take(name: String) = remaining.find { it.art == name }?.also { remaining.remove(it) }
    val dock = defaultDock.map { take(it) }.toMutableList()
    val home = defaultApps.map { take(it) }.toMutableList()
    val folder = tools.mapNotNull { take(it)?.id }
    for(i in dock.indices) if(dock[i]==null) dock[i] = remaining.removeFirstOrNull()
    for(i in home.indices) if(home[i]==null && (i!=11 || folder.isEmpty())) home[i]=remaining.removeFirstOrNull()
    return buildList {
        dock.forEachIndexed { i,e -> if(e!=null) add(Tile(DOCK+i,listOf(e.id))) }
        val visible=home.mapIndexedNotNull { i,e ->
            if(i==11 && folder.isNotEmpty()) Tile(i,folder,"Alat") else e?.let { Tile(i,listOf(it.id)) }
        }
        visible.forEachIndexed { index, tile -> add(tile.copy(pos=index)) }
    }
}

fun Context.iconPacks() = listOf("org.adw.launcher.THEMES","com.novalauncher.THEME").flatMap { action ->
    packageManager.queryIntentActivities(Intent(action),PackageManager.ResolveInfoFlags.of(0)).map {
        it.activityInfo.packageName to it.loadLabel(packageManager).toString()
    }
}.distinctBy { it.first }

class Artwork(private val app: Application) {
    private val cache = object : LruCache<String,Bitmap>(18*1024*1024) {
        override fun sizeOf(key:String, item:Bitmap)=item.allocationByteCount
    }
    private var lastPack = ""
    private var names = emptyMap<String,String>()
    private var resources: Resources? = null
    @Synchronized fun clear() { cache.evictAll(); lastPack=""; names=emptyMap(); resources=null }

    @Suppress("DiscouragedApi")
    private fun packed(pack: String, id: String): Drawable? {
        if (pack.isEmpty()) return null
        if (lastPack!=pack) {
            val res = app.packageManager.getResourcesForApplication(pack)
            val map=mutableMapOf<String,String>()
            val xml=res.getIdentifier("appfilter","xml",pack)
            val source=if(xml!=0) res.getXml(xml) else android.util.Xml.newPullParser().apply {
                setInput(res.assets.open("appfilter.xml"),"UTF-8")
            }
            while(source.eventType!=XmlPullParser.END_DOCUMENT) {
                if(source.eventType==XmlPullParser.START_TAG && source.name=="item") {
                    val key=source.getAttributeValue(null,"component")
                    val value=source.getAttributeValue(null,"drawable")
                    if(key!=null && value!=null) map[key.removePrefix("ComponentInfo{").removeSuffix("}")]=value
                }
                source.next()
            }
            (source as? AutoCloseable)?.close()
            resources=res;names=map;lastPack=pack
        }
        val res=resources ?: return null
        val resource=res.getIdentifier(names[id] ?: return null,"drawable",pack)
        return if(resource!=0) res.getDrawable(resource,null) else null
    }

    // LruCache protects individual reads. A hot hit must never wait for decoding.
    fun cached(e: Entry, style: Style, pack: String): Bitmap? = cache.get("${e.id}:$style:$pack")
    @Synchronized fun icon(e: Entry, style: Style, pack: String): Bitmap? {
        val key = "${e.id}:$style:$pack"
        cache.get(key)?.let { return it }
        val custom=runCatching { packed(pack,e.id) }.getOrNull()
        val mode=if(style==Style.tinted) Style.clear else style
        val art = if(custom==null && e.art!=null) runCatching {
            app.assets.open("icons/${mode.name}-${e.art}.webp").use { BitmapFactory.decodeStream(it) }
        }.getOrNull() else null
        val bitmap=art ?: runCatching {
            val d = custom ?: app.packageManager.getActivityIcon(e.component)
            Bitmap.createBitmap(176,176,Bitmap.Config.ARGB_8888).also { target ->
                val canvas=Canvas(target)
                canvas.scale(176f / 216f,176f / 216f)
                // Mask an unfamiliar icon once at load time, instead of clipping every frame.
                canvas.clipPath(Path().apply {
                    moveTo(91f,0f); lineTo(125f,0f); cubicTo(191f,0f,216f,25f,216f,91f)
                    lineTo(216f,125f); cubicTo(216f,191f,191f,216f,125f,216f)
                    lineTo(91f,216f); cubicTo(25f,216f,0f,191f,0f,125f)
                    lineTo(0f,91f); cubicTo(0f,25f,25f,0f,91f,0f); close()
                })
                fun draw(layer: Drawable) { layer.setBounds(-35,-35,251,251); layer.draw(canvas) }
                if(d is AdaptiveIconDrawable && custom==null) {
                    val mono=d.monochrome
                    if((mode==Style.clear || mode==Style.dark) && mono!=null) {
                        mono.mutate().setTint(Color.WHITE);draw(mono)
                    } else {
                        d.background?.let(::draw)
                        d.foreground?.let(::draw)
                    }
                } else { d.setBounds(0,0,216,216); d.draw(canvas) }
            }
        }.getOrNull()
        if(bitmap!=null) {
            bitmap.prepareToDraw()
            cache.put(key,bitmap)
        }
        return bitmap
    }
}
