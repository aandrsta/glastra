package com.dimsseung.glasstra

import org.junit.Assert.*
import org.junit.Test

class SmartProfilesTest {
    private val saved = mapOf("appInk:one" to "White", "size:one" to 77, "shift:two" to 5)

    @Test fun manualWinsEvenInLightMode() {
        val profile = profileFor(saved, "one")
        assertFalse(BarInk.Auto.forLaunch(profile.ink).darkInk(false))
        assertEquals(BarAdjustment(77, null), profile.geometry)
    }

    @Test fun switchingToAnotherPackageClearsPreviousOverrides() {
        assertEquals(AppBarProfile(BarInk.Auto, BarAdjustment(null,5)), profileFor(saved, "two"))
        assertEquals(AppBarProfile(BarInk.Auto, BarAdjustment()), profileFor(saved, "unknown"))
    }
}
