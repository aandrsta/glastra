package com.dimsseung.glasstra
import org.junit.Assert.*
import org.junit.Test

class MotionTest {
    @Test fun slowAndFastSearch() {
        assertFalse(Motion.search(25f,2000f))
        assertTrue(Motion.search(50f,1000f))
        assertFalse(Motion.search(50f,-1000f))
        assertTrue(Motion.search(110f,0f))
    }
}
