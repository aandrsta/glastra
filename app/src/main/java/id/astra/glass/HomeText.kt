package com.dimsseung.glasstra

import androidx.compose.ui.graphics.Color

/** Pick one foreground for the whole wallpaper, independent of grid occupancy or page. */
internal data class HomeText(val dark: Boolean, val outlineStatus: Boolean) {
    fun label(mode: Int, hueDegrees: Int): Color = when (mode) {
        1 -> White
        2 -> ink
        3 -> hue(hueDegrees)
        else -> if (dark) ink else White
    }

    companion object {
        val Default = HomeText(dark = false, outlineStatus = false)

        fun sample(luminance: (Float, Float) -> Float): HomeText {
            // Prefer white on mixed photos. Use dark text only on predominantly light backgrounds.
            var lightAreas = 0
            for (row in 0 until 8) for (column in 0 until 6) {
                if (darkInkOn(luminance((column + .5f) / 6, (row + .5f) / 8))) lightAreas++
            }
            val dark = lightAreas >= 32
            val outline = listOf(.12f, .17f, .22f, .73f, .81f, .89f).any {
                darkInkOn(luminance(it, .034f)) != dark
            }
            return HomeText(dark, outline)
        }
    }
}
