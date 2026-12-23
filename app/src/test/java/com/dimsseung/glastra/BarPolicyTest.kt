package com.dimsseung.glastra

import org.junit.Assert.*
import org.junit.Test

class BarPolicyTest {
    @Test fun onlyEnabledPortraitHomeUsesCustomIndicators() {
        for (mask in 0..7) {
            assertEquals(mask == 3, useHomeIndicators(
                mask and 1 != 0, mask and 2 != 0, mask and 4 != 0))
        }
    }

    @Test fun enablingHomeIndicatorsNeverRequiresAnOverlay() {
        for (enabled in listOf(true, false)) {
            assertEquals(enabled, useHomeIndicators(enabled, portrait = true, multiWindow = false))
            assertFalse(showOverlay(home = true, interactive = true, locked = false, portrait = true))
        }
    }

    @Test fun galaxyA15KeepsBothPositionsAndManualShift() {
        val header = homeBarHeight(1f, 80f)
        for (linked in listOf(true, false)) {
            val options = BarOptions(followHome = linked)
            for (shift in -36..36) {
                assertEquals(84f + shift,
                    homeIndicatorCenter(1f, 80f, header, options, Details(), shift), .01f)
                assertEquals(maxOf(32f, 40f + shift), homeIndicatorCenter(1f, 80f, header,
                    options.copy(systemHeightOnHome = true), Details(), shift), .01f)
            }
        }
    }

    @Test fun oversizedIndicatorsStillClearTheTopEdge() {
        val detail = Details().set(Part.Clock, 140)
        val center = homeIndicatorCenter(.75f, 60f, 126f,
            BarOptions(systemHeightOnHome = true), detail, -36)
        assertEquals(33.6f, center, .01f)
    }
}
