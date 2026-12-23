package com.dimsseung.glasstra
import org.junit.Assert.*
import org.junit.Test

class HomeTextTest {
    @Test fun mixedWallpaperDoesNotSplitForegroundBetweenSides() {
        val mixed=HomeText.sample { x, _ -> if(x<.5f) .9f else .02f }
        assertEquals(White,mixed.label(0,0))
        assertTrue(mixed.outlineStatus)
    }

    @Test fun darkLabelsOnlyOnPredominantlyLightWallpaper() {
        val bright=HomeText.sample { _,y -> if(y<.22f) .01f else .9f }
        assertEquals(ink,bright.label(0,0))
        assertTrue(bright.outlineStatus)
        assertFalse(HomeText.sample { _,_ -> 1f }.outlineStatus)
        assertEquals(HomeText.Default, HomeText.sample { _,_ -> .01f })
    }

    @Test fun manualModesIgnoreWallpaper() {
        for (light in listOf(0f,1f)) {
            val palette=HomeText.sample { _,_ -> light }
            assertEquals(White,palette.label(1,190))
            assertEquals(ink,palette.label(2,190))
            assertEquals(hue(190),palette.label(3,190))
        }
    }
}
