package com.dimsseung.glasstra

import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import java.util.Locale

private const val work="Produktivitas & Keuangan"
private const val shop="Belanja & Kuliner"
private const val travel="Perjalanan"
private const val info="Informasi & Bacaan"
private const val health="Kesehatan & Kebugaran"
val categories=listOf("Sosial",work,"Utilitas","Kreativitas","Hiburan","Game",info,shop,travel,health,"Pendidikan","Lainnya")

private val packages=buildMap {
    fun add(group:String, names:String) = names.split(' ').forEach { put(it,group) }
    add("Sosial","com.whatsapp com.whatsapp.w4b org.telegram.messenger com.instagram.android com.discord com.facebook.katana com.facebook.orca com.twitter.android com.instagram.barcelona jp.naver.line.android com.zhiliaoapp.musically com.ss.android.ugc.trill com.google.android.apps.tachyon")
    add(work,"com.bca id.co.bca.mybca id.co.bri.brimo id.bmri.livin id.dana com.gojek.gopay id.co.bni.wondr com.ovo.id com.google.android.apps.docs com.google.android.apps.docs.editors.docs com.google.android.apps.docs.editors.sheets com.microsoft.office.officehubrow com.samsung.android.spay com.google.android.apps.meetings")
    add(shop,"com.shopee.id com.tokopedia.tkpd com.lazada.android com.bukalapak.android com.blibli.mobile.commerce com.alfamart.alfagift com.traveloka.eats")
    add(travel,"com.google.android.apps.maps com.google.android.apps.mapslite com.grabtaxi.passenger com.gojek.app.android com.traveloka.android com.tiket.gits id.go.kai.kaiticketing com.waze")
    add("Hiburan","com.netflix.mediaclient com.google.android.youtube com.spotify.music com.google.android.videos com.disney.disneyplus com.google.android.apps.youtube.kids com.samsung.android.tvplus")
    add("Kreativitas","com.adobe.lrmobile com.lemon.lvoverseas com.canva.editor com.adobe.psmobile com.niksoftware.snapseed com.sec.android.app.camera com.sec.android.gallery3d com.google.android.apps.photos")
    add("Utilitas","com.sec.android.app.samsungapps com.samsung.android.goodlock com.samsung.android.qstuner com.samsung.android.oneconnect com.samsung.android.lool com.google.android.apps.authenticator2 com.google.android.apps.chromecast.app com.sec.android.app.sbrowser com.android.chrome com.android.settings")
    add(health,"com.sec.android.app.shealth com.google.android.apps.fitness com.strava com.fitbit.fitbitmobile com.linkdokter.halodoc.android id.go.pedulilindungi")
    add(info,"com.google.android.apps.magazines com.detik.main com.kompas.app com.google.android.googlequicksearchbox com.amazon.kindle")
    add("Pendidikan","com.duolingo com.google.android.apps.classroom com.ruangguru.livestudents com.khanacademy.android")
}

private val labels=mapOf(
    "bca mobile" to work,"brimo" to work,"livin' by mandiri" to work,"gopay" to work,"dana" to work,
    "tokopedia" to shop,"shopee" to shop,"lazada" to shop,"grab" to travel,"gojek" to travel,
    "traveloka" to travel,"capcut" to "Kreativitas","canva" to "Kreativitas","lightroom" to "Kreativitas",
    "calculator" to "Utilitas","files" to "Utilitas","clock" to "Utilitas","camera" to "Kreativitas",
    "discord" to "Sosial","telegram" to "Sosial","netflix" to "Hiburan"
)

fun classify(pkg:String,label:String,art:String?,category:Int,hint:String?=null):String =
    packages[pkg] ?: when(art) {
        "Kesehatan" -> health
        "Peta" -> travel
        "Buku","Cuaca","Telusuri" -> info
        "Pesan","Telepon","Kontak","WhatsApp","Telegram","Instagram" -> "Sosial"
        "Email","Kalender","Catatan","Dompet" -> work
        "Kamera","Galeri","Perekam","Pemindai" -> "Kreativitas"
        "Video","Radio","Musik","YouTube","Spotify" -> "Hiburan"
        null -> when(category) {
            ApplicationInfo.CATEGORY_GAME -> "Game"
            ApplicationInfo.CATEGORY_SOCIAL -> "Sosial"
            ApplicationInfo.CATEGORY_AUDIO,ApplicationInfo.CATEGORY_VIDEO -> "Hiburan"
            ApplicationInfo.CATEGORY_IMAGE -> "Kreativitas"
            ApplicationInfo.CATEGORY_MAPS -> travel
            ApplicationInfo.CATEGORY_NEWS -> info
            ApplicationInfo.CATEGORY_PRODUCTIVITY -> work
            else -> labels[label.trim().lowercase(Locale.ROOT)] ?: hint ?: "Lainnya"
        }
        else -> "Utilitas"
    }

fun PackageManager.appHints()=buildMap {
    for((intent,group) in listOf(
        Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_MAPS) to travel,
        Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_EMAIL) to work,
        Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_MUSIC) to "Hiburan",
        Intent(android.provider.MediaStore.ACTION_IMAGE_CAPTURE) to "Kreativitas"
    )) runCatching {
        queryIntentActivities(intent,PackageManager.ResolveInfoFlags.of(0)).forEach {
            putIfAbsent(it.activityInfo.packageName,group)
        }
    }
}

fun effectiveCategory(e:Entry,overrides:Map<String,String>) =
    overrides[e.id.substringBefore('/')]?.takeIf { it in categories } ?: e.group
