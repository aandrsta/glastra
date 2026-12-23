package com.dimsseung.glastra

import org.junit.Assert.assertEquals
import org.junit.Test

class ThemePolicyTest {
    @Test fun preservesCustomHueWhenSwitchingPalettes() {
        for (choice in AccentChoice.entries) for (degrees in listOf(0, 181, 359)) {
            val selection = AccentSelection(choice, degrees)
            assertEquals(selection, AccentSelection.decode(selection.encode()))
        }
        assertEquals("system|181", AccentSelection(AccentChoice.SystemPalette, 181).encode())
        assertEquals("sky|196", AccentSelection().encode())
        assertEquals("custom|359", AccentSelection(AccentChoice.Custom, 360).encode())
    }

    @Test fun defaultsToSkyOnUpgradeOrInvalidData() {
        for (raw in listOf(null, "", "custom", "custom|-1", "custom|360", "custom|1|2",
            "custom|2147483648", "SystemPalette|80", "unknown|1", "system|")) {
            assertEquals(AccentSelection(), AccentSelection.decode(raw))
        }
    }

    @Test fun pluginsTryGoodLockOnceAndRetainTheirOwnListing() {
        val host = GalaxyTool.GoodLock
        assertEquals(listOf(host), host.launchTargets())
        for (plugin in listOf(GalaxyTool.ThemePark, GalaxyTool.QuickStar)) {
            assertEquals(listOf(plugin, host), plugin.launchTargets())
            assertEquals("https://galaxystore.samsung.com/detail/${plugin.pkg}", plugin.storeUrl)
        }
    }
}
