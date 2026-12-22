package com.dimsseung.glasstra

import org.json.JSONArray
import org.json.JSONObject

const val PAGE = 24
const val DOCK = 100000
enum class Style { light, dark, clear, tinted }
enum class Screen { Home, Library, Find, Alphabet, Category, Folder, Customize, Add, Widgets, Packs, Weather, Options, GlobalBar, AppColors }
data class Tile(
    val pos: Int, val ids: List<String> = emptyList(), val title: String = "",
    val kind: String = "", val host: Int = -1, val w: Int = 1, val h: Int = 1
) {
    val widget get() = kind.isNotEmpty()
    val folder get() = !widget && (ids.size > 1 || title.isNotBlank())
    fun cells(): List<Int> = List(w * h) { pos + it % w + it / w * 4 }
}

fun fits(tile: Tile, others: List<Tile>): Boolean {
    if (tile.pos >= DOCK) return tile.pos < DOCK + 4 && !tile.widget && !tile.folder && others.none { it.pos == tile.pos }
    if (tile.pos < 0 || tile.w !in 1..4 || tile.h !in 1..6 || tile.pos%4 + tile.w > 4 ||
        tile.pos%PAGE/4 + tile.h > 6 || tile.cells().last() >= DOCK) return false
    val used = tile.cells()
    return others.none { it.cells().any(used::contains) }
}
fun vacancy(tile: Tile, board: List<Tile>, startPage: Int): Tile {
    val busy = board.flatMap { it.cells() }.toSet()
    for (at in startPage * PAGE until DOCK - PAGE) {
        val t = tile.copy(pos = at)
        if (fits(t, emptyList()) && t.cells().none { it in busy }) return t
    }
    error("Beranda penuh")
}
fun rearrange(board: List<Tile>, from: Int, to: Int, merge: Boolean): List<Tile> {
    val a = board.find { it.pos == from } ?: return board
    if (from == to || to < 0) return board
    val b = board.find { it.pos == to }
    val other = board - a
    if (b == null) {
        val item = a.copy(pos = to)
        return if (fits(item, other)) other+item else board
    }
    val rest = other-b
    if (merge && !a.widget && !b.widget && !a.folder && to < DOCK)
        return rest + b.copy(ids=(b.ids+a.ids).distinct(), title=b.title.ifBlank { "Folder" })
    val first = a.copy(pos=to)
    val second = b.copy(pos=from)
    return if (fits(first,rest) && fits(second,rest+first)) rest+first+second else board
}
fun encode(board: List<Tile>) = JSONArray().apply {
    board.forEach { t -> put(JSONObject().put("p",t.pos).put("i",JSONArray(t.ids)).put("n",t.title)
        .put("k",t.kind).put("a",t.host).put("w",t.w).put("h",t.h)) }
}.toString()
fun decode(raw: String): List<Tile> {
    val array = JSONArray(raw)
    return buildList {
        for (i in 0 until array.length()) {
            val o = array.getJSONObject(i)
            val ids = o.getJSONArray("i")
            val tile = Tile(o.getInt("p"),List(ids.length()){ids.getString(it)},o.getString("n"),
                o.getString("k"),o.getInt("a"),o.getInt("w"),o.getInt("h"))
            if (fits(tile,this) && (tile.widget || tile.ids.isNotEmpty())) add(tile)
        }
    }
}
fun rank(label: String, query: String) = when {
    label.equals(query,true) -> 0
    label.startsWith(query,true) -> 1
    label.contains(query,true) -> 2
    else -> 3
}
