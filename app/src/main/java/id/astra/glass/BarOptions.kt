package com.dimsseung.glasstra

import kotlin.math.roundToInt

/** Keep grid spacing independent of the indicator row. */
fun homeBarHeight(unit: Float, inset: Float) = maxOf(inset + unit * 12f, unit * 168f)

fun barOffset(width: Int, height: Int, status: Int, cutout: Int, alignHome: Boolean): Int {
    if (!alignHome) return 0
    val unit = minOf(width / 1080f, height / 2020f)
    return ((homeBarHeight(unit, maxOf(status, cutout).toFloat()) - status) / 2f).roundToInt()
}

enum class BarInk { Auto, White, Black }
data class IndicatorSize private constructor(val percent: Int) {
    companion object {
        val Compact = IndicatorSize(82)
        fun fromPercent(value: Int) = if (value in 60..120) IndicatorSize(value) else Compact
    }
}

data class BarAdjustment(val size: Int? = null, val shift: Int? = null, val detail: Details = Details()) {
    fun applyTo(base: BarOptions) = base.copy(
        indicatorSize = size?.let { IndicatorSize.fromPercent(it) } ?: base.indicatorSize,
        shift = shift ?: base.shift,
        detail = Details(base.detail.values+detail.values)
    )
}

data class BarFrame(val y: Int, val height: Int)

fun BarOptions.frame(width: Int, height: Int, status: Int, cutout: Int): BarFrame {
    val unit = width / 1080f
    val offset = shift?.let { (it.coerceIn(-20, 68) * unit).roundToInt() }
        ?: barOffset(width, height, status, cutout, homeHeight)
    val minimum = kotlin.math.ceil(32 * unit * indicatorSize.percent / 100f * detail.maxScale).toInt()
    val half = maxOf(minimum, status / 2 + minOf(offset, 0))
    return BarFrame(maxOf(0, status / 2 + offset - half), half * 2)
}

// Compare the WCAG relative contrast of #10141D (luminance ~0.007) and white.
fun darkInkOn(luminance: Float): Boolean {
    val adjusted = luminance.coerceIn(0f, 1f) + .05f
    return adjusted / .057f >= 1.05f / adjusted
}

fun BarInk.forLaunch(override: BarInk) = if (override == BarInk.Auto) this else override

fun BarInk.darkInk(darkTheme: Boolean) = when (this) {
    BarInk.Auto -> !darkTheme
    BarInk.Black -> true
    BarInk.White -> false
}

/** Spacing is in the launcher's 1080-wide portrait coordinate system. */
data class BarOptions(
    val clock: Boolean = false,
    val wifi: Boolean = false,
    val cell: Boolean = false,
    val percent: Boolean = true,
    val ink: BarInk = BarInk.Auto,
    val margin: Int = 240,
    val followHome: Boolean = false,
    val homeHeight: Boolean = false,
    val systemHeightOnHome: Boolean = false,
    val indicatorSize: IndicatorSize = IndicatorSize.Compact,
    val shift: Int? = null,
    val detail: Details = Details()
) {
    companion object {
        const val HOME_CLOCK = 122
        const val HOME_BATTERY = 92
    }

    // Keep the manual settings intact so that unlinking restores the previous layout.
    val clockInset get() = if (followHome) HOME_CLOCK else inset
    val batteryInset get() = if (followHome) HOME_BATTERY else inset
    val showClock get() = followHome || clock
    fun showPercent(home: Boolean) = if (followHome) home else percent
    fun indicatorHeight(status: Float, header: Float) =
        if (systemHeightOnHome) status else header
    // Keep the area around the front camera clear even if both radios come online.
    val maxMargin get() = when {
        wifi && cell -> 180
        wifi || cell -> 260
        else -> 300
    }
    val inset get() = margin.coerceIn(48, maxMargin)

    fun filter(radio: Radio) = if (followHome) radio else Radio(
        bars = radio.bars.takeIf { cell },
        wifi = radio.wifi.takeIf { wifi },
        mobile = cell && radio.mobile,
        airplane = cell && radio.airplane,
        type = if(cell) radio.type else 0, override = if(cell) radio.override else 0,
        unavailable = cell && radio.unavailable
    )
}

fun showOverlay(home: Boolean, interactive: Boolean, locked: Boolean, portrait: Boolean) =
    !home && interactive && !locked && portrait
