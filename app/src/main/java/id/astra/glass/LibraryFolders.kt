package com.dimsseung.glasstra

import org.json.JSONArray
import org.json.JSONObject

const val MANUAL = "Pilih sendiri"
const val MEDIA = "Media"
const val OTHER = "Kategori lainnya"
const val ALL_APPS = "Semua aplikasi"
const val RECENT_APPS = "Baru ditambahkan"
const val SUGGESTED = "Saran"
val folderSources = listOf(MANUAL, ALL_APPS, SUGGESTED, RECENT_APPS, MEDIA, OTHER) + categories

data class Shelf(
    val title: String,
    val source: String = MANUAL,
    val include: Set<String> = emptySet(),
    val exclude: Set<String> = emptySet()
) {
    fun toggle(id: String, automatic: Set<String>): Shelf {
        val checked = id in include || (id in automatic && id !in exclude)
        return copy(
            include = if (!checked && id !in automatic) include+id else include-id,
            exclude = if (checked && id in automatic) exclude+id else exclude-id
        )
    }

    fun members(auto: List<Entry>, lookup: Map<String,Entry>): List<Entry> =
        (include.mapNotNull(lookup::get) + auto.filterNot { it.id in exclude }).distinctBy { it.id }
}

val defaultShelves = listOf(Shelf("Sosial","Sosial"),Shelf("Media",MEDIA),Shelf("Lainnya",OTHER))
private val mediaCategories = setOf("Kreativitas","Hiburan","Game")

fun autoMembers(source: String, apps: List<Entry>, overrides: Map<String,String>, suggestions: List<Entry>): List<Entry> =
    when(source) {
        MANUAL -> emptyList()
        ALL_APPS -> apps
        SUGGESTED -> suggestions
        RECENT_APPS -> apps.sortedByDescending { it.installed }.take(12)
        else -> apps.filter {
            val group = effectiveCategory(it,overrides)
            when (source) {
                MEDIA -> group in mediaCategories
                OTHER -> group != "Sosial" && group !in mediaCategories
                else -> group == source
            }
        }
    }

fun encodeShelves(shelves: List<Shelf>) = JSONArray().apply {
    shelves.forEach { s -> put(JSONObject().put("title",s.title).put("source",s.source)
        .put("include",JSONArray(s.include)).put("exclude",JSONArray(s.exclude))) }
}.toString()

fun decodeShelves(raw: String?): List<Shelf> {
    if (raw == null) return defaultShelves
    return runCatching {
        val list = JSONArray(raw)
        List(list.length()) { i ->
            val o=list.getJSONObject(i)
            fun ids(key: String) = o.getJSONArray(key).let { array ->
                List(array.length()) { array.getString(it) }.toSet()
            }
            Shelf(o.getString("title"),o.getString("source"),ids("include"),ids("exclude"))
        }
    }.getOrDefault(defaultShelves)
}

// Only move standalone shortcuts. Never take members from other folders or the dock.
fun assembleFolder(board: List<Tile>, grid: Grid, page: Int, anchor: Tile?, title: String, ids: Set<String>): List<Tile> {
    require(ids.size >= 2 && ids.none(String::isBlank))
    require(anchor == null || (anchor in board && !anchor.widget && anchor.pos < DOCK))
    val rest = board.filterNot { it == anchor || (!it.widget && !it.folder && it.pos < DOCK && it.ids.single() in ids) }
    require(rest.none { tile -> tile.ids.any { it in ids } })
    val folder = Tile(0,ids.toList(),title.trim().ifEmpty { "Folder" })
    val start = page.coerceAtLeast(0)
    val slot = anchor?.pos ?: board.firstOrNull {
        it.pos < DOCK && it.pos/grid.capacity==start && it !in rest
    }?.pos ?: vacancy(folder,rest,start,grid).pos
    val result = (rest + folder.copy(pos=slot)).toMutableList()
    for (id in anchor?.ids.orEmpty()-ids) {
        result.add(vacancy(Tile(0,listOf(id)),result,slot/grid.capacity,grid))
    }
    require(validBoard(result,grid))
    return result
}
