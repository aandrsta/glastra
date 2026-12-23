package com.dimsseung.glasstra
import org.junit.Assert.*
import org.junit.Test

class FolderAndPhotoTest {
    private val apps=categories.mapIndexed { i,group -> Entry("p$i/.App","App $i",group,null,i.toLong()) }

    @Test fun threeDefaultsCoverEveryAppOnceAndRespectCorrections() {
        assertEquals(3,decodeShelves(null).size)
        val folders=defaultShelves.map { autoMembers(it.source,apps,mapOf("p0" to "Game"),emptyList()) }
        assertEquals(apps,folders.flatten().sortedBy { it.installed })
        assertTrue(apps.first() in folders[1])
    }

    @Test fun galleryAndManualLibraryEditsPersist() {
        val first=defaultShelves.first().copy(title="Teman")
        val automatic=autoMembers(first.source,apps,emptyMap(),emptyList())
        val ids=automatic.map { it.id }.toSet()
        val next=first.toggle(apps.first().id,ids).toggle(apps.last().id,ids)
        val custom=Shelf("Pilihanku",include=setOf(apps[2].id))
        val saved=decodeShelves(encodeShelves(listOf(custom,next)))
        assertEquals(listOf(custom,next),saved)
        assertEquals(listOf(apps.last()),saved.last().members(automatic,apps.associateBy { it.id }))
        assertTrue(decodeShelves("[]").isEmpty())
    }

    @Test fun homeEditorMovesShortcutsAndReturnsRemovedMembers() {
        val grid=Grid()
        val a=Tile(5,listOf("a"))
        val b=Tile(7,listOf("b"))
        val widget=Tile(0,kind=PHOTO,w=2,h=1,photo="widget-test.jpg")
        val first=assembleFolder(listOf(a,b,widget),grid,0,a,"Dua",linkedSetOf("a","b","c"))
        assertEquals(2,first.size)
        val folder=first.single { it.folder }
        assertEquals(a.pos,folder.pos)
        val edited=assembleFolder(first,grid,0,folder,"Musik",linkedSetOf("b","c"))
        assertTrue(validBoard(edited,grid))
        assertEquals("Musik",edited.single { it.folder }.title)
        assertTrue(edited.any { !it.folder && it.ids==listOf("a") })
        assertTrue(widget in edited)
        assertEquals(edited,decode(encode(edited)))
    }

    @Test fun dockAndOtherFoldersStayProtected() {
        val board=listOf(Tile(DOCK,listOf("call")),Tile(3,listOf("a","b"),"Sosial"))
        for(ids in listOf(setOf("c"),setOf("call","c"),setOf("b","c"))) {
            assertThrows(IllegalArgumentException::class.java) {assembleFolder(board,Grid(),0,null,"",ids)}
        }
    }

    @Test fun widgetBoundsAndGridChanges() {
        val large=Grid(6,8)
        val widget=Tile(0,kind=PHOTO,w=5,h=7,photo="widget-photo.jpg")
        assertTrue(validBoard(listOf(widget),large))
        assertThrows(IllegalArgumentException::class.java) {migrate(listOf(widget),large,Grid())}
        val board=listOf(Tile(0,kind=PHOTO,w=2,h=2),Tile(8,kind=PHOTO,w=4,h=4))
        assertTrue(validBoard(board,Grid()))
        assertEquals(board,decode(encode(board)))
    }

    @Test fun directDropMergesAndEdgeDropInserts() {
        val board=listOf(Tile(0,listOf("a")),Tile(1,listOf("b")),Tile(2,listOf("c")))
        val first=rearrange(board,0,1,true)
        assertEquals(listOf("b","a"),first.single { it.folder }.ids)
        assertEquals(3,rearrange(first,2,1,true).single().ids.size)
        assertFalse(rearrange(board,0,1,false).any { it.folder })
    }
}
