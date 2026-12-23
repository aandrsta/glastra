package com.dimsseung.glasstra
import org.junit.Assert.*
import org.junit.Test

class TelephonyTest {
    @Test fun wifiAndOfflineNeverClaimLte() {
        val active=Radio(mobile=true,type=13)
        assertEquals("4G",active.label())
        assertEquals("LTE",active.label(true))
        assertNull(active.copy(wifi=2).label())
        assertNull(active.copy(mobile=false).label())
        assertNull(active.copy(airplane=true).label())
        assertNull(active.copy(unavailable=true).label())
        assertNull(active.copy(type=0).label())
        assertEquals("5G",radioLabel(20))
        assertEquals("4G+",radioLabel(13,1))
        assertEquals("H+",radioLabel(15))
        assertEquals("E",radioLabel(2))
    }
    @Test fun profileOverlayPreservesUnchangedFields() {
        val detail=Details().set(Part.Gap,23).set(Part.Clock,125)
        assertEquals(detail,Details.load(detail.encode()))
        val base=BarOptions(detail=detail)
        val custom=BarAdjustment(detail=Details().set(Part.Clock,85)).applyTo(base)
        assertEquals(85,custom.detail[Part.Clock])
        assertEquals(23,custom.detail[Part.Gap])
        assertEquals(125,base.detail[Part.Clock])
        assertEquals(base,BarAdjustment().applyTo(base))
    }
}
