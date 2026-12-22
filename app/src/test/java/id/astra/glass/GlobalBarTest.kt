package com.dimsseung.glasstra

import org.junit.Assert.*
import org.junit.Test
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

class GlobalBarTest {
    private val connected = Radio(3, 2, mobile = true)

    @Test fun compactOverlayPreservesHomeAndAnchors() {
        val linked = BarOptions(followHome = true)
        assertEquals(82, linked.indicatorSize.percent)
        assertEquals(IndicatorSize.Compact, IndicatorSize.fromPercent(-1))
        for (size in (60..120).map { IndicatorSize.fromPercent(it) }) {
            val options = linked.copy(indicatorSize = IndicatorSize.fromPercent(size.percent))
            assertEquals(size, options.indicatorSize)
            assertEquals(122, options.clockInset)
            assertEquals(92, options.batteryInset)
            assertEquals(168f, options.indicatorHeight(80f, 168f), .01f)
        }
    }

    @Test fun independentOverridesAndSafeUpperEdge() {
        val base = BarOptions(shift = 9)
        assertEquals(base, BarAdjustment().applyTo(base))
        assertEquals(9, BarAdjustment(size = 79).applyTo(base).shift)
        assertEquals(82, BarAdjustment(shift = 0).applyTo(base).indicatorSize.percent)
        assertEquals(BarFrame(0,80), BarAdjustment(shift = 0).applyTo(base).frame(1080,2340,80,80))
        assertEquals(BarFrame(9,80), base.frame(1080,2340,80,80))
        for (size in 60..120) for (shift in -20..68) {
            val frame = BarAdjustment(size, shift).applyTo(base).frame(1080,2340,80,80)
            assertTrue(frame.y >= 0)
            assertTrue(frame.height >= 64 * size / 100f)
            assertEquals(maxOf(40 + shift, kotlin.math.ceil(32 * size / 100f).toInt()), frame.y + frame.height/2)
        }
    }

    @Test fun originalHomeAndSystemOverlayAreIndependentEvenWhenIconsAreLinked() {
        val defaults = BarOptions(followHome = true)
        assertEquals(84f, defaults.indicatorHeight(80f,168f)/2, .01f)
        assertEquals(0, barOffset(1080,2340,80,80,defaults.homeHeight))
        for (systemHome in listOf(true, false)) for (lower in listOf(true, false)) {
            val options = defaults.copy(systemHeightOnHome = systemHome, homeHeight = lower)
            assertEquals(if (systemHome) 40f else 84f, options.indicatorHeight(80f,168f)/2, .01f)
            assertEquals(if (lower) 84 else 40, barOffset(1080,2340,80,80,options.homeHeight) + 40)
        }
    }

    @Test fun linkedSystemModeAlignsBothCentersWithoutChangingGrid() {
        val linked = BarOptions(followHome = true, systemHeightOnHome = true)
        for (status in listOf(64, 80, 136)) {
            val header = homeBarHeight(1f, status.toFloat())
            val homeCenter = linked.indicatorHeight(status.toFloat(), header) / 2f
            val overlayY = barOffset(1080, 2340, status, status, linked.homeHeight)
            assertEquals(0, overlayY)
            assertEquals(overlayY + status / 2f, homeCenter, .01f)
            assertEquals(168f, header, .01f)
            if (status == 80) assertEquals(40f, homeCenter, .01f)
            assertEquals(header, linked.copy(systemHeightOnHome = false).indicatorHeight(status.toFloat(), header), .01f)
            assertEquals(status.toFloat(), linked.copy(followHome = false).indicatorHeight(status.toFloat(), header), .01f)
        }
    }

    @Test fun navyAndCharcoalGetWhiteInkEvenInDaytime() {
        assertFalse(darkInkOn(Color(0xff122d67).luminance()))
        assertFalse(darkInkOn(Color(0xff111723).luminance()))
        assertTrue(darkInkOn(Color(0xfff4f6fa).luminance()))
        assertTrue(darkInkOn(Color(0xffd5eef9).luminance()))
    }

    @Test fun shortcutCanForceWhiteOrReturnToGlobal() {
        for (global in BarInk.entries) {
            assertEquals(global, global.forLaunch(BarInk.Auto))
            assertEquals(BarInk.White, global.forLaunch(BarInk.White))
            assertEquals(BarInk.Black, global.forLaunch(BarInk.Black))
        }
    }

    @Test fun a15MatchesHomeAt84AndRetainsSystemPositionOnDemand() {
        assertEquals(44, barOffset(1080, 2340, 80, 80, true))
        assertEquals(84f, homeBarHeight(1f, 80f) / 2f, .01f)
        assertEquals(0, barOffset(1080, 2340, 80, 80, false))
    }

    @Test fun shorterScreensAndTallCutoutsUseTheSameCenter() {
        for ((w,h,status,cutout) in listOf(listOf(720,1600,54,60),
            listOf(1080,2340,136,198), listOf(1080,1800,78,80))) {
            val unit = minOf(w / 1080f, h / 2020f)
            val center = homeBarHeight(unit, maxOf(cutout,status).toFloat()) / 2f
            assertEquals(center, status / 2f + barOffset(w,h,status,cutout,true), .51f)
        }
    }

    @Test fun linkedModeUsesHomeGeometryDataAndBatteryPreference() {
        val original = BarOptions(margin = 240, percent = true)
        val linked = original.copy(followHome = true)
        assertEquals(122, linked.clockInset)
        assertEquals(92, linked.batteryInset)
        assertTrue(linked.showClock)
        assertFalse(linked.showPercent(false))
        assertTrue(linked.showPercent(true))
        assertEquals(connected, linked.filter(connected))
        assertEquals(Radio(), linked.filter(Radio()))
        assertEquals(original, linked.copy(followHome = false))
    }

    @Test fun manualInkOverridesSystemAndAutoTracksDarkTheme() {
        assertTrue(BarInk.Auto.darkInk(false))
        assertFalse(BarInk.Auto.darkInk(true))
        for (night in listOf(true, false)) {
            assertFalse(BarInk.White.darkInk(night))
            assertTrue(BarInk.Black.darkInk(night))
        }
    }

    @Test fun pilotShowsOnlyBattery() {
        val options = BarOptions()
        assertFalse(options.clock)
        assertEquals(Radio(), options.filter(connected))
        assertEquals(Radio(), options.filter(Radio(airplane = true)))
    }

    @Test fun optionalNetworksNeverFillMissingReadings() {
        assertEquals(Radio(wifi = 2), BarOptions(wifi = true).filter(connected))
        assertEquals(Radio(bars = 3, mobile = true), BarOptions(cell = true).filter(connected))
        val both = BarOptions(wifi = true, cell = true)
        assertEquals(connected, both.filter(connected))
        assertEquals(Radio(), both.filter(Radio()))
        assertTrue(both.filter(Radio(airplane = true)).airplane)
    }

    @Test fun marginProtectsCameraAndEdgeWhenRadiosReconnect() {
        for (wifi in listOf(false, true)) for (cell in listOf(false, true)) {
            val bar = BarOptions(clock = true, wifi = wifi, cell = cell, margin = 500)
            val rightWidth = when {
                wifi && cell -> 236
                wifi || cell -> 169
                else -> 93
            }
            assertTrue(1080 - bar.inset - rightWidth >= 640)
            assertTrue(bar.inset + 174 <= 480)
            assertEquals(48, bar.copy(margin = -1).inset)
        }
    }

    @Test fun windowOnlyWhenUnlockedPortraitForegroundAppIsNotHome() {
        for (mask in 0..15) {
            assertEquals(mask == 10, showOverlay(mask and 1 != 0, mask and 2 != 0,
                mask and 4 != 0, mask and 8 != 0))
        }
    }
}
