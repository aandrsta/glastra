package com.dimsseung.glastra

import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp

internal fun useHomeIndicators(enabled: Boolean, portrait: Boolean, multiWindow: Boolean) =
    enabled && portrait && !multiWindow

// Use the stable status bar height, even while System UI animates the shade.
internal fun homeIndicatorCenter(
    unit: Float, status: Float, header: Float, options: BarOptions, detail: Details, shift: Int
): Float {
    val row = options.indicatorHeight(status, header)
    return maxOf(unit * 32f * detail.maxScale, row / 2 + unit * shift)
}

@Composable
internal fun StatusHandoff(height: Dp, content: @Composable () -> Unit) {
    // A pinned heads-up can leave Home focused. Let System UI draw above us.
    // When the shade takes focus, fade only our own indicators.
    val focused = LocalWindowInfo.current.isWindowFocused
    val opacity = animateFloatAsState(
        if (focused) 1f else 0f,
        tween(if (focused) 85 else 65, easing = LinearOutSlowInEasing),
        label = "Bilah Glastra"
    )
    Box(Modifier.fillMaxWidth().height(height)
        .then(if (focused) Modifier else Modifier.clearAndSetSemantics {})
        .graphicsLayer {
            alpha = opacity.value
            translationY = (alpha - 1f) * 3f * density
        }) {
        content()
    }
}
