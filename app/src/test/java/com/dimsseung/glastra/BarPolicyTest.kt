package com.dimsseung.glastra

import org.junit.Assert.*
import org.junit.Test

class BarPolicyTest {
    @Test fun firstSwipeAllowsReadingThenRequestsHide() {
        val policy = BarPolicy()
        assertEquals(BarAction.HIDE_NOW, policy.update(true, true))
        assertEquals(BarAction.NONE, policy.update(true, false))
        assertEquals(BarAction.HIDE_AFTER_IDLE, policy.update(true, true))
        assertEquals(BarAction.NONE, policy.update(true, false))
    }

    @Test fun openingTheShadeCancelsTheTimeoutUntilFocusReturns() {
        val policy = BarPolicy()
        policy.update(true, false)
        assertEquals(BarAction.HIDE_AFTER_IDLE, policy.update(true, true))
        assertEquals(BarAction.WAIT_FOR_FOCUS, policy.update(false, true))
        assertEquals(BarAction.WAIT_FOR_FOCUS, policy.update(false, false))
        assertEquals(BarAction.HIDE_NOW, policy.update(true, true))
    }

    @Test fun animatedInsetBlocksReturnEvenAfterVisibilityChanged() {
        assertFalse(showGlastraBar(true, false, true, false))
        assertFalse(showGlastraBar(true, true, false, false))
        assertFalse(showGlastraBar(false, false, false, false))
        assertTrue(showGlastraBar(true, false, false, false))
    }

    @Test fun cancelledPullCanRestoreIconsWithoutAVisibilityEvent() {
        assertFalse(showGlastraBar(true, false, false, true))
        assertTrue(showGlastraBar(true, false, false, false))
    }
}
