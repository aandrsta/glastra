package com.dimsseung.glastra

import org.json.JSONArray
import org.json.JSONObject

const val PAGE = 24
const val DOCK = 100000
enum class Style { light, dark, clear, tinted, auto }
enum class Screen { Home, Library, Find, Alphabet, Category, Folder, Customize, Add, Widgets, Packs, Weather, Options, GlobalBar, AppColors, CategoryEdit, Personalize, Shelves, ShelfEdit, HomeFolderEdit, Controls, Theme, Charging }
data class Tile(
    val pos: Int, val ids: List<String> = emptyList(), val title: String = "",
    val kind: String = "", val host: Int = -1, val w: Int = 1, val h: Int = 1, val photo: String = ""
) {
    val widget get() = kind.isNotEmpty()
    val folder get() = !widget && (ids.size > 1 || title.isNotBlank())
    fun cells(grid: Grid = Grid()): List<Int> =
        List(w * h) { pos + it % w + it / w * grid.columns }
}

data class Grid(val columns: Int = 4, val rows: Int = 6, val slots: Int = 4) {
    init { require(columns in 4..6 && rows in 4..8 && slots in 2..6) }
    val capacity get() = columns * rows
    fun contains(t: Tile): Boolean {
        if (t.pos >= DOCK) return t.pos < DOCK + slots && !t.widget && !t.folder && t.w == 1 && t.h == 1
        val slot = t.pos % capacity
        return t.pos >= 0 && t.w in 1..columns && t.h in 1..rows &&
            slot % columns + t.w <= columns && slot / columns + t.h <= rows && t.cells(this).last() < DOCK
    }
}

fun fits(tile: Tile, others: List<Tile>, grid: Grid = Grid()): Boolean {
    if (!grid.contains(tile)) return false
    val used = tile.cells(grid)
    return others.none { it.cells(grid).any(used::contains) }
}

fun validBoard(board: List<Tile>, grid: Grid): Boolean {
    val used = hashSetOf<Int>()
    val ids = hashSetOf<String>()
    val hosts = hashSetOf<Int>()
    return board.all { t ->
        grid.contains(t) && t.cells(grid).all(used::add) &&
            (if (t.widget) t.ids.isEmpty() && (t.host < 0 || hosts.add(t.host))
             else t.w == 1 && t.h == 1 && t.ids.isNotEmpty() && t.ids.all { it.isNotBlank() && ids.add(it) })
    }
}

fun vacancy(tile: Tile, board: List<Tile>, startPage: Int, grid: Grid = Grid()): Tile {
    require(tile.w in 1..grid.columns && tile.h in 1..grid.rows)
    val busy = board.flatMap { it.cells(grid) }.toSet()
    for (at in startPage * grid.capacity until DOCK - grid.capacity) {
        val t = tile.copy(pos = at)
        if (grid.contains(t) && t.cells(grid).none { it in busy }) return t
    }
    error("Beranda penuh")
}

// Reserve surviving positions first. Never resize a provider's widget or discard dock overflow.
fun migrate(board: List<Tile>, old: Grid, next: Grid): List<Tile> {
    if (old == next) return board
    require(board.all { it.w <= next.columns && it.h <= next.rows })
    val placed = mutableListOf<Tile>()
    val overflow = mutableListOf<Tile>()
    for (t in board.sortedBy { it.pos }) {
        val col = t.pos % old.capacity % old.columns
        val row = t.pos % old.capacity / old.columns
        val p = if (t.pos >= DOCK) t.pos else
            (t.pos / old.capacity) * next.capacity + row * next.columns + col
        val candidate = t.copy(pos = p)
        if ((t.pos >= DOCK || (row < next.rows && col < next.columns && p < DOCK)) &&
            fits(candidate, placed, next)) placed.add(candidate) else overflow.add(t)
    }
    for (t in overflow.sortedByDescending { it.widget }) {
        placed.add(vacancy(t, placed, if (t.pos >= DOCK) 0 else t.pos / old.capacity, next))
    }
    check(validBoard(placed, next))
    return placed
}

fun Tile.withMembers(members: List<String>) =
    if (members.isEmpty()) null else copy(ids=members, title=if (members.size==1) "" else title)

fun reorderFolder(folder: Tile, id: String, index: Int): Tile {
    if (id !in folder.ids || !folder.folder) return folder
    val members = (folder.ids-id).toMutableList()
    members.add(index.coerceIn(0,members.size),id)
    return folder.copy(ids=members)
}

fun rearrange(board: List<Tile>, from: Int, to: Int, merge: Boolean, grid: Grid = Grid(),
              name: String = "Folder"): List<Tile> {
    val a = board.find { it.pos == from } ?: return board
    val other = board - a
    if (from == to || to < 0) return board
    val b = other.find { it.pos == to }
    if (b != null && merge && !a.widget && !a.folder && !b.widget && to < DOCK) {
        if (b.ids.any { it in a.ids }) return board
        return other-b+b.copy(ids=b.ids+a.ids,title=b.title.ifBlank { name })
    }
    val moving = a.copy(pos=to)
    if (!grid.contains(moving)) return board
    if (b == null) return if (fits(moving,other,grid)) other+moving else board
    if (a.widget || b.widget) return board

    // Move a contiguous run into a hole. Skip every covered widget cell.
    val byPos = other.associateBy { it.pos }
    val blocked = other.filter { it.widget }.flatMap { it.cells(grid) }.toSet()
    val start = if (to >= DOCK) DOCK else to / grid.capacity * grid.capacity
    val end = if (to >= DOCK) DOCK + grid.slots else start + grid.capacity
    val slots = (start until end).filterNot { it in blocked }
    val at = slots.indexOf(to)
    if (at < 0) return board
    val direction = if (from in start until to) -1 else 1
    fun hole(step:Int):Int? {
        var i=at+step
        while (i in slots.indices) {
            if (slots[i] !in byPos) return i
            i+=step
        }
        return null
    }
    val space = hole(direction) ?: hole(-direction)
    val result = other.toMutableList()
    val step = if (space != null && space < at) -1 else 1
    val limit = space ?: slots.size
    var i=at
    while (i != limit) {
        val old = byPos.getValue(slots[i])
        result.remove(old)
        val dest = slots.getOrNull(i+step) ?: when {
            from >= 0 && from < DOCK -> from
            from >= DOCK && !old.folder -> from
            else -> vacancy(old,other,start.takeIf { it < DOCK }?.div(grid.capacity) ?: 0,grid).pos
        }
        result.add(old.copy(pos=dest))
        i+=step
    }
    result.add(moving)
    return if (validBoard(result,grid)) result else board
}
fun encode(board: List<Tile>) = JSONArray().apply {
    board.forEach { t -> put(JSONObject().put("p",t.pos).put("i",JSONArray(t.ids)).put("n",t.title)
        .put("k",t.kind).put("a",t.host).put("w",t.w).put("h",t.h).apply { if(t.photo.isNotEmpty()) put("photo",t.photo) }) }
}.toString()
fun decode(raw: String, grid: Grid = Grid()): List<Tile> {
    val array = JSONArray(raw)
    return buildList {
        for (i in 0 until array.length()) {
            val o = array.getJSONObject(i)
            val ids = o.getJSONArray("i")
            val tile = Tile(o.getInt("p"),List(ids.length()){ids.getString(it)},o.getString("n"),
                o.getString("k"),o.getInt("a"),o.getInt("w"),o.getInt("h"),o.optString("photo",""))
            add(tile)
        }
    }.also { require(validBoard(it,grid)) }
}
fun rank(label: String, query: String) = when {
    label.equals(query,true) -> 0
    label.startsWith(query,true) -> 1
    label.contains(query,true) -> 2
    else -> 3
}
