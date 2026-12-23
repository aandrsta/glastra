package com.dimsseung.glastra

import org.junit.Assert.*
import org.junit.Test

class InteractiveWidgetsTest {
    @Test fun legacyTilesKeepTheirOwnRenderers() {
        for (kind in listOf("Galeri Foto", "Android", "Jam", "Baterai", "Kalender", "")) {
            assertFalse(Tile(0, kind = kind).interactive)
        }
        assertFalse(Tile(0, kind = TIMER_WIDGET, host = 8).interactive)
    }

    @Test fun nativeWidgetsMoveResizeAndRoundTripBesideExistingWidgets() {
        val old = listOf(
            Tile(0, kind = "Galeri Foto", photo = "widget-1", w = 2, h = 2),
            Tile(2, kind = "Android", host = 42, w = 2, h = 2)
        )
        for (kind in listOf(TIMER_WIDGET, POWER_WIDGET, CONTROLS_WIDGET)) {
            val tile = vacancy(Tile(0, kind = kind, w = 2, h = 2), old, 0)
            assertTrue(tile.interactive)
            assertEquals(8, tile.pos)
            val moved = rearrange(old + tile, tile.pos, PAGE, false)
            assertEquals(old + tile.copy(pos = PAGE), moved)
            assertEquals(moved, rearrange(moved, PAGE, DOCK, false))
            for ((w, h) in spans) {
                val resized = moved.last().copy(w = w, h = h)
                assertTrue(fits(resized, old))
                val restored = decode(encode(old + resized))
                assertEquals(old + resized, restored)
                assertEquals(old, restored - resized)
                val dense = Grid(6, 8)
                val migrated = migrate(restored, Grid(), dense)
                assertTrue(validBoard(migrated, dense))
                assertEquals(resized.copy(pos = dense.capacity), migrated.single { it.interactive })
            }
        }
    }
}
