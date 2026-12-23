package com.dimsseung.glasstra
import org.junit.Assert.*
import org.junit.Test

class TransactionsTest {
    @Test fun serialMovesKeepEveryIdAcrossPagesDockAndWidgets() {
        val random=kotlin.random.Random(42)
        val g=Grid()
        val widget=Tile(8,kind="Android",host=85,w=2,h=2)
        var board=List(40){Tile(it,listOf("app$it"))}.filterNot{it.pos in widget.cells()}+
            widget+List(4){Tile(DOCK+it,listOf("dock$it"))}
        val ids=board.flatMap{it.ids}.sorted()
        repeat(500) {
            val source=board.filter { !it.widget }.random(random)
            val to=if(random.nextBoolean()) random.nextInt(72) else DOCK+random.nextInt(4)
            val next=rearrange(board,source.pos,to,random.nextInt(8)==0,g)
            assertTrue(validBoard(next,g))
            assertTrue(widget in next)
            assertEquals(ids,next.flatMap{it.ids}.sorted())
            board=decode(encode(next),g)
        }
    }

    @Test fun externalAppEntersFullDockAndNeverLeavesTemporaryPosition() {
        val dock=List(4){Tile(DOCK+it,listOf("d$it"))}
        val fromLibrary=Tile(-2,listOf("new"))
        val result=rearrange(dock+fromLibrary,-2,DOCK+2,false)
        assertTrue(validBoard(result,Grid()))
        assertEquals(5,result.size)
        assertEquals("new",result.single{it.pos==DOCK+2}.ids.single())
        assertTrue(result.any{it.pos==0})
    }

    @Test fun serializedProfileRestoresAndSupportsPartialReset() {
        val details=Details().set(Part.Gap,27).set(Part.HideData,1)
        val saved=mapOf("detail:app" to details.encode(),"shift:app" to 5)
        assertEquals(details,profileFor(saved,"app").geometry.detail)
        assertEquals(Details(),profileFor(saved,"other").geometry.detail)
        assertEquals(Details(),profileFor(saved-"detail:app","app").geometry.detail)
    }
}
