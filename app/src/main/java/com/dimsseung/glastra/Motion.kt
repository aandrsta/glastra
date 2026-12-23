package com.dimsseung.glastra

import androidx.compose.animation.core.spring
import androidx.compose.runtime.compositionLocalOf

val LocalReduced = compositionLocalOf { false }

object Motion {
    const val hover = 710L
    const val edge = 520L
    const val press = .947f
    val recover = spring<Float>(.86f, 840f)
    val page = spring<Float>(.95f, 440f)
    val folder = spring<Float>(.90f, 370f)
    val edit = spring<Float>(.93f, 570f)
    fun <T> settle() = spring<T>(.92f, 500f)
    fun search(distance: Float, velocity: Float) =
        distance >= 92f || (distance >= 42f && velocity > 850f)

    // Classify once at drag start. Crossing the boundary must not change destinations.
    fun homePull(x: Float, y: Float, width: Int, height: Int, statusBottom: Int): Screen? = when {
        y < statusBottom -> null
        x >= width * 2f / 3 && y < height / 3f -> Screen.Controls
        else -> Screen.Find
    }
}
