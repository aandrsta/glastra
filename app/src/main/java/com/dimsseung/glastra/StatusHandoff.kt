package com.dimsseung.glastra

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.app.Activity
import android.graphics.Insets
import android.os.CancellationSignal
import android.view.View
import android.view.WindowInsets.Type.statusBars as platformStatusBars
import android.view.WindowInsetsAnimationControlListener
import android.view.WindowInsetsAnimationController
import android.view.WindowInsetsController
import android.view.accessibility.AccessibilityManager
import android.view.animation.DecelerateInterpolator
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.roundToInt

internal enum class BarAction { WAIT_FOR_FOCUS, HIDE_NOW, HIDE_AFTER_IDLE, NONE }

// Returning from the shade needs a fresh hide request. While the shade has
// focus, leave it alone even if the timeout for the first swipe expires.
internal class BarPolicy {
    private var hadFocus = false

    fun update(focused: Boolean, visible: Boolean): BarAction {
        val regained = focused && !hadFocus
        hadFocus = focused
        return when {
            !focused -> BarAction.WAIT_FOR_FOCUS
            regained -> BarAction.HIDE_NOW
            visible -> BarAction.HIDE_AFTER_IDLE
            else -> BarAction.NONE
        }
    }
}

internal fun showGlastraBar(focused: Boolean, visible: Boolean, occupied: Boolean, pulling: Boolean) =
    focused && !visible && !occupied && !pulling

// Ask Android for the shorter upward slide only for the hide operation.
// Restore the regular mode immediately so the next swipe reports real insets.
private fun WindowInsetsController.retractStatusBar() {
    val previous = systemBarsBehavior
    try {
        systemBarsBehavior = WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        hide(platformStatusBars())
    } finally {
        systemBarsBehavior = previous
    }
}

// Android owns the open shade. Once it returns control, move only the status
// bar out in a few frames instead of waiting for the full OS animation.
private class StatusRetraction(
    private val view: View,
    private val window: WindowInsetsController
) {
    private var pending: CancellationSignal? = null

    fun cancel() {
        val request = pending
        pending = null
        request?.cancel()
    }

    fun start() {
        if (pending != null || !view.hasWindowFocus()) return
        val request = CancellationSignal()
        pending = request
        val curve = DecelerateInterpolator()
        val durationMs = 70L
        val listener = object : WindowInsetsAnimationControlListener {
            private var motion: ValueAnimator? = null

            override fun onReady(bar: WindowInsetsAnimationController, types: Int) {
                if (pending !== request || !view.hasWindowFocus()) {
                    request.cancel()
                    return
                }
                val top = bar.currentInsets.top
                val alpha = bar.currentAlpha
                if (top == 0 || !ValueAnimator.areAnimatorsEnabled()) {
                    bar.finish(false)
                    return
                }
                val animation = ValueAnimator.ofFloat(0f, 1f)
                motion = animation
                animation.duration = durationMs
                animation.interpolator = curve
                animation.addUpdateListener {
                    if (!bar.isReady) return@addUpdateListener
                    val progress = it.animatedFraction
                    val remaining = 1f - progress
                    bar.setInsetsAndAlpha(Insets.of(0, (top * remaining).roundToInt(), 0, 0),
                        alpha * remaining, progress)
                }
                animation.addListener(object : AnimatorListenerAdapter() {
                    override fun onAnimationEnd(animation: Animator) {
                        if (pending === request && bar.isReady) bar.finish(false)
                    }
                })
                animation.start()
            }

            override fun onFinished(controller: WindowInsetsAnimationController) {
                if (pending === request) pending = null
            }

            override fun onCancelled(controller: WindowInsetsAnimationController?) {
                val denied = pending === request && controller == null
                if (pending === request) pending = null
                motion?.cancel()
                if (denied && view.hasWindowFocus()) window.retractStatusBar()
            }
        }
        window.controlWindowInsetsAnimation(platformStatusBars(), durationMs, curve, request, listener)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun StatusHandoff(
    activity: Activity,
    height: Dp,
    edge: Dp,
    content: @Composable () -> Unit
) {
    val controller = activity.window.insetsController ?: return
    val view = LocalView.current
    val focused = LocalWindowInfo.current.isWindowFocused
    val visible = WindowInsets.areStatusBarsVisible
    val insets = WindowInsets.statusBars
    val density = LocalDensity.current
    // isVisible flips before a hiding animation finishes. Keep the two sets
    // of indicators separate until the animated inset has actually cleared.
    val occupied by remember(insets, density) { derivedStateOf { insets.getTop(density) > 0 } }
    val policy = remember(controller) { BarPolicy() }
    val retraction = remember(controller, view) { StatusRetraction(view, controller) }
    val timeout = remember(activity) {
        activity.getSystemService(AccessibilityManager::class.java)
            .getRecommendedTimeoutMillis(2400, AccessibilityManager.FLAG_CONTENT_ICONS or
                AccessibilityManager.FLAG_CONTENT_CONTROLS).toLong()
    }

    DisposableEffect(controller, retraction) {
        val previous = controller.systemBarsBehavior
        // Transient bars intentionally do not report their presence to apps.
        // Use regular insets for the swipe and restore immersive mode ourselves.
        controller.systemBarsBehavior = WindowInsetsController.BEHAVIOR_DEFAULT
        controller.retractStatusBar()
        onDispose {
            retraction.cancel()
            controller.systemBarsBehavior = previous
            controller.show(platformStatusBars())
        }
    }
    LaunchedEffect(controller, focused, visible) {
        when (policy.update(focused, visible)) {
            BarAction.WAIT_FOR_FOCUS -> {
                retraction.cancel()
                return@LaunchedEffect
            }
            BarAction.NONE -> return@LaunchedEffect
            BarAction.HIDE_AFTER_IDLE -> delay(timeout)
            BarAction.HIDE_NOW -> Unit
        }
        if (visible) retraction.start()
        else if (view.hasWindowFocus()) controller.hide(platformStatusBars())
    }

    // The first movement can precede the system inset event. This strip also
    // prevents a pull starting on the clock from opening Search underneath.
    var pulling by remember { mutableStateOf(false) }
    LaunchedEffect(pulling) {
        if (pulling) {
            delay(280)
            pulling = false
        }
    }
    val show = showGlastraBar(focused, visible, occupied, pulling)
    val opacity = animateFloatAsState(
        if (show) 1f else 0f,
        if (show) tween(85, easing = LinearOutSlowInEasing)
        else tween(65, easing = LinearOutSlowInEasing),
        label = "Bilah Glastra"
    )
    Box(Modifier.fillMaxWidth().height(height).pointerInput(edge) {
        val edgePx = edge.toPx()
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            if (down.position.y > edgePx) return@awaitEachGesture
            while (true) {
                val point = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                if (!point.pressed) break
                val delta = point.position - down.position
                if (delta.getDistance() > viewConfiguration.touchSlop) {
                    if (delta.y > abs(delta.x)) pulling = true
                    break
                }
            }
        }
    }) {
        Box(Modifier.then(if (show) Modifier else Modifier.clearAndSetSemantics {})
            .graphicsLayer {
                alpha = if (occupied) 0f else opacity.value
                translationY = (alpha - 1f) * 3f * this.density
            }) {
            content()
        }
    }
}
