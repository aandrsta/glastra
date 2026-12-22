package com.dimsseung.glasstra

import org.junit.Assert.*
import org.junit.Test

class AppBarColorsTest {
    @Test fun readsOldShortcutsAndPrefersPackageChoices() {
        assertEquals(mapOf("one" to BarInk.Black, "two" to BarInk.White), savedAppColors(mapOf(
            "appInk:one" to "Black", "shortcut:one/.Alias" to "White",
            "shortcut:two/.Main" to "White", "appInk:bad" to "Other",
            "shortcut:three/.Main" to "Black", "appInk:three" to "Auto",
            "ink" to "Black", "appInk:" to "White"
        )))
    }

    @Test fun searchesAliasesAndLocalNamesWithoutDuplicatePackages() {
        val main = Entry("one/.Main", "Clock", "", "Jam", 0)
        val alias = main.copy(id = "one/.Alias", label = "Alarm")
        val other = Entry("net.two/.Main", "Calendar", "", "Kalender", 0)
        val apps = listOf(main, alias, other)
        assertEquals(listOf(main, other), colorEntries(apps, ""))
        assertEquals(listOf(main), colorEntries(apps, " JAM "))
        assertEquals(listOf(alias), colorEntries(apps, "alarm"))
        assertEquals(listOf(other), colorEntries(apps, "net.two"))
        assertTrue(colorEntries(apps, "missing").isEmpty())
    }
}
