package com.dimsseung.glastra

import org.junit.Assert.*
import org.junit.Test

class ControlLayoutTest {
    @Test fun existingUsersAndBrokenDataGetUsableDefaults() {
        for (raw in listOf(null, "{", "[]", "{}", """{"order":[null,"Old"],"columns":8}""")) {
            assertEquals(ControlLayout(), ControlLayout.decode(raw))
        }
    }

    @Test fun editorRoundTripKeepsOnlyVisibleControlsInOrder() {
        val original = ControlLayout()
        val changed = original.toggle(Control.Airplane).move(Control.Bluetooth, -1)
            .toggleApp("my.app/.Main").copy(columns = 4)
        assertEquals(Control.Bluetooth, changed.order.first())
        assertFalse(Control.Airplane in changed.order)
        assertEquals(changed, ControlLayout.decode(changed.encode()))
        assertEquals(Control.entries, original.order)
        assertTrue(original.apps.isEmpty())
        assertEquals(Control.Airplane, changed.toggle(Control.Airplane).order.last())
    }

    @Test fun hidingEverythingIsDifferentFromCorruptData() {
        val empty = ControlLayout(order = emptyList())
        assertEquals(empty, ControlLayout.decode(empty.encode()))
        assertEquals(empty, empty.move(Control.Wifi, 1))
        assertEquals(listOf(Control.Wifi), empty.toggle(Control.Wifi).order)
    }

    @Test fun corruptAndDuplicateEntriesNeverCreateExtraShortcuts() {
        val layout = ControlLayout.decode("""
            {"order":["Torch","invalid","Torch","Wifi"],"columns":1,
             "apps":[null,"","a","b/","/x","a/b/c","a/A","a/A","b/B","c/C","d/D","e/E"]}
        """)
        assertEquals(listOf(Control.Torch, Control.Wifi), layout.order)
        assertEquals(3, layout.columns)
        assertEquals(listOf("a/A","b/B","c/C","d/D"), layout.apps)
        assertEquals(layout, layout.toggleApp("e/E"))
        assertEquals(listOf("a/A","c/C","d/D","e/E"), layout.toggleApp("b/B").toggleApp("e/E").apps)
    }

    @Test fun movingWithinTheGridCannotLoseOrDuplicateButtons() {
        val layout = ControlLayout()
        for (control in layout.order) for (step in listOf(-1, 1)) {
            val target = layout.order.indexOf(control) + step
            val changed = layout.move(control, step)
            if (target !in layout.order.indices) assertEquals(layout, changed)
            else {
                assertEquals(control, changed.order[target])
                assertEquals(layout, changed.move(control, -step))
            }
        }
    }
}
