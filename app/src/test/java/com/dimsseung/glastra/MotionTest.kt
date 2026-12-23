package com.dimsseung.glastra
import org.junit.Assert.*
import org.junit.Test

class MotionTest {
    @Test fun upperRightStartsBelowTheSystemBarAndKeepsSearchElsewhere() {
        fun route(x:Float,y:Float)=Motion.homePull(x,y,1080,2340,80)
        assertNull(route(950f,79f))
        assertNull(route(10f,0f))
        assertEquals(Screen.Controls,route(720f,80f))
        assertEquals(Screen.Controls,route(990f,779f))
        assertEquals(Screen.Find,route(719f,90f))
        assertEquals(Screen.Find,route(721f,780f))
        assertEquals(Screen.Find,route(520f,700f))
    }

    @Test fun pullTargetAdaptsToDifferentScreensAndCutouts() {
        assertNull(Motion.homePull(700f,119f,720,1600,120))
        assertEquals(Screen.Controls,Motion.homePull(480f,120f,720,1600,120))
        assertEquals(Screen.Find,Motion.homePull(2130f,520f,2340,1080,0))
        assertFalse(Motion.search(41f,1000f))
        assertFalse(Motion.search(-100f,-500f))
    }

    @Test fun slowAndFastSearch() {
        assertFalse(Motion.search(25f,2000f))
        assertTrue(Motion.search(50f,1000f))
        assertFalse(Motion.search(50f,-1000f))
        assertTrue(Motion.search(110f,0f))
    }
}
