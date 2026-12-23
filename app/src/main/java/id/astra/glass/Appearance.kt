package com.dimsseung.glasstra

import org.json.JSONObject
import kotlin.math.*

enum class Knob(val title:String,val range:IntRange,val initial:Int,val suffix:String="%") {
    Zoom("Perbesar",100..350,100),
    PanX("Geser horizontal",-100..100,0), PanY("Geser vertikal",-100..100,0),
    Blur("Buram",0..100,0), Bright("Kecerahan",30..150,100),
    Dim("Redup",0..90,0), Saturation("Saturasi",0..180,100),
    Gradient("Gradasi gelap",0..100,0), Tint("Kekuatan warna",0..85,0),
    Hue("Rona",0..359,210,"°"), EndHue("Rona akhir",0..359,274,"°"),
    Parallax("Paralaks",0..28,14," px"),
    Icon("Ukuran ikon",110..210,174," px"), Corner("Lengkung ikon",15..50,43),
    Label("Ukuran nama",26..46,34," px"), IconHue("Rona ikon",0..359,191,"°"),
    IconSat("Saturasi ikon",0..100,37), LabelHue("Rona nama",0..359,191,"°"),
    Horizontal("Jarak kolom",80..104,100), Vertical("Jarak baris",70..112,100),
    Top("Ruang atas",-12..160,0," px"), Bottom("Ruang bawah",0..140,0," px"),
    Indicator("Posisi Cari",-38..14,0," px"),
    DockHeight("Tinggi",210..370,290," px"), DockWidth("Lebar",780..1060,1012," px"),
    DockCorner("Lengkung",10..50,42), DockAlpha("Opasitas",0..100,100),
    DockBlur("Buram dock",0..100,50), DockHue("Rona dock",0..359,210,"°"),
    DockTint("Kekuatan warna",0..70,0), DockIcon("Ikon dock",110..210,174," px"),
    DockY("Angkat dock",0..150,0," px")
}

data class Look(val values:Map<Knob,Int> = emptyMap()) {
    operator fun get(k:Knob)=values[k] ?: k.initial
    fun set(k:Knob,value:Int)=copy(values=if(value==k.initial) values-k else values+(k to value.coerceIn(k.range)))
    fun encode()=JSONObject().also { obj -> values.forEach { (k,v)->obj.put(k.name,v) } }.toString()
    fun wall()=Look(values.filterKeys { it<=Knob.Parallax })
    fun replaceWall(preset:Look)=Look(values.filterKeys { it>Knob.Parallax }+preset.wall().values)
    companion object {
        fun parse(text:String?)=runCatching {
            val obj=JSONObject(text ?: "{}")
            Knob.entries.fold(Look()) { result,k -> result.set(k,obj.optInt(k.name,k.initial)) }
        }.getOrDefault(Look())
    }
}

data class Crop(val x:Int,val y:Int,val width:Int,val height:Int)
fun crop(width:Int,height:Int,ratio:Float,look:Look):Crop {
    val scale=100f/look[Knob.Zoom]
    val w=(min(width.toFloat(),height*ratio)*scale).roundToInt().coerceIn(1,width)
    val h=(min(height.toFloat(),width/ratio)*scale).roundToInt().coerceIn(1,height)
    return Crop((width-w)*(100-look[Knob.PanX])/200,(height-h)*(100-look[Knob.PanY])/200,w,h)
}
