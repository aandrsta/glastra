package com.dimsseung.glasstra

import org.junit.Assert.*
import org.junit.Test

class LayoutTest {
    private val a=Tile(0,listOf("a"))
    private val b=Tile(1,listOf("b"))
    private val widget=Tile(4,kind="Baterai",w=2,h=2)
    private val board=listOf(a,b,widget)
    @Test fun loadPercentFromSystemScale() {
        assertEquals(75,batteryPercent(150,200))
        assertEquals(0,batteryPercent(0,100))
        assertEquals(100,batteryPercent(100,100))
        assertNull(batteryPercent(-1,100))
        assertNull(batteryPercent(13,0))
        assertNull(batteryPercent(101,100))
    }
    @Test fun widgetRespectsRowsAndDock() {
        assertFalse(fits(widget.copy(pos=3),emptyList()))
        assertFalse(fits(widget.copy(pos=20),emptyList()))
        assertFalse(fits(widget.copy(pos=DOCK),emptyList()))
        assertTrue(fits(widget.copy(pos=18),board))
        assertFalse(fits(a.copy(pos=9),board))
    }
    @Test fun moveAndSwap() {
        assertEquals(b.ids,rearrange(board,0,1,false).single{it.pos==0}.ids)
        assertEquals(a.ids,rearrange(board,0,DOCK,false).single{it.pos==DOCK}.ids)
        assertEquals(board,rearrange(board,0,9,false))
        assertEquals(board,rearrange(board,4,DOCK,false))
        assertTrue(rearrange(board,4,24,false).any {it.pos==24 && it.kind=="Baterai"})
    }
    @Test fun mergeAndSerialize() {
        val grouped=rearrange(board,0,1,true)
        assertEquals(listOf("b","a"),grouped.single {it.folder}.ids)
        assertEquals(grouped,decode(encode(grouped)))
        assertEquals(grouped,rearrange(grouped,1,DOCK,true))
    }
    @Test fun pagination() {
        val full = List(24) {Tile(it,listOf("app$it"))}
        assertEquals(24,vacancy(widget,full,0).pos)
        assertEquals(48,vacancy(a,full,2).pos)
    }
    @Test fun suggestedAppsNotDuplicated() {
        val apps=List(12) {i->Entry("a$i/.A","A$i","Tes",if(i==0)"Jam" else null,0)}
        val initial=initialBoard(apps)
        assertEquals(12,initial.flatMap { it.ids }.distinct().size)
        assertEquals(4,initial.count {it.pos>=DOCK})
    }
    @Test fun searchIsLocalAndCaseInsensitive() {
        assertEquals(0,rank("Kamera","kamera"))
        assertEquals(1,rank("Kalender","ka"))
        assertEquals(2,rank("Kalkulator","LAT"))
        assertEquals(3,rank("Galeri","Jam"))
    }
}
