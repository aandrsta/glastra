package com.dimsseung.glastra

import android.view.KeyEvent
import org.junit.Assert.*
import org.junit.Test

class ControlActionsTest {
    @Test fun brightnessRequiresBothManualModeAndCurrentWriteAccess() {
        for (allowed in listOf(false, true)) {
            assertEquals(BrightnessAccess.Adaptive, brightnessAccess(1, 128, allowed))
            assertEquals(BrightnessAccess.Display, brightnessAccess(-1, 128, allowed))
            assertEquals(BrightnessAccess.Display, brightnessAccess(0, -1, allowed))
            assertEquals(BrightnessAccess.Display, brightnessAccess(0, 256, allowed))
        }
        assertEquals(BrightnessAccess.Manual, brightnessAccess(0, 128, true))
        assertEquals(BrightnessAccess.Request, brightnessAccess(0, 128, false))
    }

    @Test fun sliderUsesDeviceRangeAndRoundsToNearestStep() {
        assertEquals(128, controlLevel(.5f, 0, 255))
        assertEquals(8, controlLevel(.5f, 1, 15))
        assertEquals(2, controlLevel(-.1f, 2, 10))
        assertEquals(10, controlLevel(1.1f, 2, 10))
    }

    @Test fun invalidValuesNeverBecomeVolumeOrBrightnessWrites() {
        assertNull(controlLevel(Float.NaN, 0, 15))
        assertNull(controlLevel(Float.POSITIVE_INFINITY, 0, 255))
        assertNull(controlLevel(1f, 5, 5))
        assertNull(controlLevel(.5f, 10, 1))
    }

    @Test fun onlyTransportButtonsCanDispatch() {
        val supported = setOf(KeyEvent.KEYCODE_MEDIA_PREVIOUS, KeyEvent.KEYCODE_MEDIA_NEXT,
            KeyEvent.KEYCODE_MEDIA_PLAY, KeyEvent.KEYCODE_MEDIA_PAUSE, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
        assertEquals(supported, (-1..500).filter(::allowedMediaKey).toSet())
    }
}
