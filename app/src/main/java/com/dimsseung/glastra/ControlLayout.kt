package com.dimsseung.glastra

import org.json.JSONArray
import org.json.JSONObject

internal data class ControlLayout(
    val order: List<Control> = Control.entries,
    val columns: Int = 3,
    val apps: List<String> = emptyList()
) {
    fun move(control: Control, delta: Int): ControlLayout {
        val from = order.indexOf(control)
        val to = from + delta
        if (from < 0 || to !in order.indices || from == to) return this
        val updated = order.toMutableList()
        updated.add(to, updated.removeAt(from))
        return copy(order = updated)
    }

    fun toggle(control: Control) =
        copy(order = if (control in order) order - control else order + control)

    fun toggleApp(id: String) = when {
        id in apps -> copy(apps = apps - id)
        apps.size >= MAX_APPS || !validShortcut(id) -> this
        else -> copy(apps = apps + id)
    }

    fun encode(): String = JSONObject()
        .put("order", JSONArray(order.map { it.name }))
        .put("columns", columns)
        .put("apps", JSONArray(apps))
        .toString()

    companion object {
        const val MAX_APPS = 4

        // Only IDs found in HomeState.lookup are ever launched.
        private fun validShortcut(id: String) =
            id.indexOf('/') in 1 until id.lastIndex && id.indexOf('/') == id.lastIndexOf('/')

        private fun JSONArray.strings() =
            (0 until length()).mapNotNull { opt(it) as? String }.distinct()

        fun decode(raw: String?): ControlLayout {
            if (raw == null) return ControlLayout()
            val json = runCatching { JSONObject(raw) }.getOrNull() ?: return ControlLayout()
            val saved = json.optJSONArray("order")
            val controls = saved?.strings()?.mapNotNull { name ->
                Control.entries.find { it.name == name }
            }
            return ControlLayout(
                // An explicitly empty grid is valid. Recover unknown or malformed lists.
                order = controls?.takeIf { it.isNotEmpty() || saved.length() == 0 } ?: Control.entries,
                columns = if (json.optInt("columns") == 4) 4 else 3,
                apps = json.optJSONArray("apps")?.strings().orEmpty().filter(::validShortcut).take(MAX_APPS)
            )
        }
    }
}
