package com.dimsseung.glasstra

import androidx.compose.runtime.*
import org.json.JSONObject

enum class Part(val title:String,val initial:Int=100,val range:IntRange=60..140,val suffix:String="%") {
    Clock("Jam"), Battery("Baterai"), Signal("Sinyal"), Wifi("Wi-Fi"), Data("Teks jaringan"),
    Gap("Jarak indikator",17,4..42," px"), Left("Margin kiri",0,-120..120," px"),
    Right("Margin kanan",0,-120..120," px"), Offset("Geser horizontal",0,-100..100," px"),
    Stroke("Ketebalan",100,60..150), Weight("Bobot jam",680,400..850,""),
    Format("Format jam",0,0..2,""), LTE("LTE untuk 4G",0,0..1),
    HideClock("Jam",0,0..1), HideBattery("Baterai",0,0..1), HideSignal("Sinyal",0,0..1),
    HideWifi("Wi-Fi",0,0..1), HideData("Teks jaringan",0,0..1), Percent("Persentase",0,0..2)
}

data class Details(val values:Map<Part,Int> = emptyMap()) {
    operator fun get(p:Part)=values[p] ?: p.initial
    fun scale(p:Part)=get(p)/100f
    val maxScale get()=maxOf(1f,scale(Part.Clock),scale(Part.Signal),scale(Part.Wifi),scale(Part.Battery),scale(Part.Data))
    fun set(p:Part,v:Int)=Details(values+(p to v.coerceIn(p.range)))
    fun encode()=JSONObject().also { o->values.forEach { (k,v)->o.put(k.name,v) } }.toString()
    companion object {
        fun load(raw:String?)=runCatching {
            val obj=JSONObject(raw ?: "{}")
            Part.entries.filter { obj.has(it.name) }.fold(Details()) { d,k -> d.set(k,obj.getInt(k.name)) }
        }.getOrDefault(Details())
    }
}

@Composable fun DetailControls(current:Details, changes:Details=current, onChange:(Details)->Unit) {
    var expanded by remember { mutableStateOf(false) }
    Setting("Detail indikator",if(expanded)"Tutup" else "Atur"){expanded=!expanded}
    if(!expanded) return
    TextLine("Margin relatif terhadap posisi semula. Ukuran dibatasi agar tidak mengenai kamera.",33,450,sky,lines=3)
    Part.entries.forEach { p ->
        val v=current[p]
        when {
            p==Part.Format || p==Part.Percent -> {
                val values=if(p==Part.Format) listOf("Sistem","12 jam","24 jam") else listOf("Ikuti","Aktif","Mati")
                Setting(p.title,values[v]) { onChange(changes.set(p,(v+1)%3)) }
            }
            p==Part.LTE -> Setting(p.title,(v==1).mark()){onChange(changes.set(p,1-v))}
            p>=Part.HideClock -> Setting("Tampilkan "+p.title,(v==0).mark()){onChange(changes.set(p,1-v))}
            else -> StepSlider(p.title,v,p.range,p.suffix) {onChange(changes.set(p,it))}
        }
    }
    Setting("Reset detail"){onChange(Details())}
}
