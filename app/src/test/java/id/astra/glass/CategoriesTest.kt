package com.dimsseung.glasstra
import org.junit.Assert.*
import org.junit.Test

class CategoriesTest {
    @Test fun knownPackagesWinAndNamesAreExact() {
        assertEquals("Perjalanan",classify("com.gojek.app.android","DANA",null,0))
        assertEquals("Produktivitas & Keuangan",classify("id.co.bri.brimo","BRI",null,-1))
        assertEquals("Lainnya",classify("tools.fake","My GoPay guide",null,-1))
        assertEquals("Kreativitas",classify("a","CapCut",null,-1))
        assertEquals("Game",classify("x","Clock",null,0))
    }
    @Test fun manualAppliesToAliasesAndReset() {
        val e=Entry("x/.Alias","X","Sosial",null,123L)
        assertEquals("Game",effectiveCategory(e,mapOf("x" to "Game")))
        assertEquals("Sosial",effectiveCategory(e,emptyMap()))
    }
}
