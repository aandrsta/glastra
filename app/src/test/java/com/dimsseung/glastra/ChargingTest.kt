package com.dimsseung.glastra

import org.junit.Assert.*
import org.junit.Test

class ChargingTest {
    @Test fun defaultsRemainQuietAcrossUpgradeAndInvalidPreferences() {
        assertEquals(ChargingStyle.Off, ChargingStyle.load(null))
        assertEquals(ChargingStyle.Off, ChargingStyle.load("unknown"))
        for (style in ChargingStyle.entries) assertEquals(style, ChargingStyle.load(style.name))
    }

    @Test fun stickyReadingsAndReturningToHomeDoNotRepeatTheAnimation() {
        val transition = ChargeTransition()
        assertFalse(transition.started(Power()))
        assertFalse(transition.started(Power(72, charging = true)))
        assertFalse(transition.started(Power(73, charging = true, save = true)))
        assertFalse(ChargeTransition().started(Power(73, charging = true)))
    }

    @Test fun oneAnimationPerObservedStart() {
        val transition = ChargeTransition()
        repeat(3) {
            assertFalse(transition.started(Power(38)))
            assertTrue(transition.started(Power(38, charging = true)))
            assertFalse(transition.started(Power(39, charging = true)))
        }
    }
}
