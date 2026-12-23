package com.dimsseung.glasstra
import org.junit.Assert.*
import org.junit.Test

class AppearanceTest {
    @Test fun portraitAndWideImagesAlwaysStayCovered() {
        for(w in listOf(1,400,1600)) for(h in listOf(500,2400)) for(p in listOf(-100,0,100)) {
            val look=Look().set(Knob.PanX,p).set(Knob.PanY,p).set(Knob.Zoom,145)
            val rect=crop(w,h,1080f/2340f,look)
            assertTrue(rect.x>=0 && rect.y>=0 && rect.x+rect.width<=w && rect.y+rect.height<=h)
            assertEquals(look,Look.parse(look.encode()))
        }
    }
    @Test fun savedWallpaperDoesNotResetIconSize() {
        val saved=Look().set(Knob.Dim,32)
        val current=Look().set(Knob.Icon,150).replaceWall(saved)
        assertEquals(150,current[Knob.Icon])
        assertEquals(32,current[Knob.Dim])
        assertEquals(Look(),Look.parse("bad"))
    }
}
