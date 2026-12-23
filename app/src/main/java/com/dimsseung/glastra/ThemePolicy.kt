package com.dimsseung.glastra

// Storage IDs are independent of translated labels, list order and R8 names.
internal enum class AccentChoice(val id: String, val label: String) {
    Sky("sky", "Langit Glastra"),
    SystemPalette("system", "Palet sistem"),
    Mint("mint", "Mint"),
    Peach("peach", "Persik"),
    Lilac("lilac", "Lila"),
    Custom("custom", "Kustom")
}

internal data class AccentSelection(val choice: AccentChoice = AccentChoice.Sky, val degrees: Int = 196) {
    fun encode() = "${choice.id}|${degrees.coerceIn(0, 359)}"

    companion object {
        fun decode(raw: String?): AccentSelection {
            if (raw == null) return AccentSelection()
            val id = raw.substringBefore('|')
            val choice = AccentChoice.entries.firstOrNull { it.id == id } ?: return AccentSelection()
            val hue = raw.substringAfter('|', "").toIntOrNull() ?: return AccentSelection()
            return if (hue in 0..359) AccentSelection(choice, hue) else AccentSelection()
        }
    }
}

internal enum class GalaxyTool(val label: String, val pkg: String) {
    GoodLock("Good Lock", "com.samsung.android.goodlock"),
    ThemePark("Theme Park", "com.samsung.android.themedesigner"),
    QuickStar("QuickStar", "com.samsung.android.qstuner");

    // Some plug-ins expose no launcher activity, even when installed.
    fun launchTargets() = listOf(this, GoodLock).distinct()
    val storeUrl get() = "https://galaxystore.samsung.com/detail/$pkg"
}
