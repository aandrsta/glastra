package com.dimsseung.glasstra
import org.junit.Assert.*
import org.junit.Test

class GridTest {
    private fun tile(i:Int)=Tile(i,listOf("app$i"))
    @Test fun insertsWithoutSwappingAndKeepsGaps() {
        val row=List(4,::tile)
        val moved=rearrange(row,0,3,false)
        assertEquals(listOf(1,2,3,0).map { tile(it).ids },moved.sortedBy { it.pos }.map { it.ids })
        assertTrue(rearrange(row,0,14,false).none { it.pos==0 })
        assertEquals(row,rearrange(row,0,-1,false))
    }
    @Test fun cannotOverwriteEvenSecondaryWidgetCells() {
        val widget=Tile(1,kind="Android",host=9,w=2,h=2)
        val board=listOf(tile(0),widget,tile(3))
        for(p in widget.cells()) assertEquals(board,rearrange(board,0,p,true))
        assertTrue(widget in rearrange(board,0,3,false))
    }
    @Test fun fullDockOverflowAndMigrationRoundTrip() {
        val widget=Tile(24,kind="Android",host=42,w=4,h=4)
        val board=List(24,::tile)+widget+List(4){ tile(DOCK+it) }
        for(c in 4..6) for(r in 4..8) for(s in 2..6) {
            val g=Grid(c,r,s)
            val next=migrate(rearrange(board,0,DOCK,false),Grid(),g)
            assertEquals(next,decode(encode(next),g))
            assertEquals(board.flatMap{it.ids}.sorted(),next.flatMap{it.ids}.sorted())
            assertEquals(42,next.single { it.widget }.host)
        }
    }
    @Test fun folderBoundaryAndCorruptData() {
        val f=Tile(1,List(11){ "i$it" },"F")
        assertEquals("i0",reorderFolder(f,"i0",10).ids.last())
        assertNull(f.withMembers(emptyList()))
        assertFalse(f.withMembers(listOf("a"))!!.folder)
        assertThrows(IllegalArgumentException::class.java) { decode(encode(listOf(tile(1),tile(1)))) }
    }
}
