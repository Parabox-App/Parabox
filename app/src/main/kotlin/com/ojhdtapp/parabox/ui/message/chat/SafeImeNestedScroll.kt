package com.ojhdtapp.parabox.ui.message.chat

import android.graphics.Insets
import android.os.Build
import android.os.CancellationSignal
import android.view.View
import android.view.WindowInsets as PlatformWindowInsets
import android.view.WindowInsetsAnimationControlListener
import android.view.WindowInsetsAnimationController
import androidx.annotation.RequiresApi
import androidx.compose.animation.SplineBasedFloatDecayAnimationSpec
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDecay
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Velocity
import kotlinx.coroutines.CancellableContinuation
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.math.roundToInt

/**
 * Crash-safe replacement for Compose's experimental `Modifier.imeNestedScroll()`.
 *
 * Compose's `WindowInsetsNestedScrollConnection.dispose()` resumes its pending
 * `CancellableContinuation` with `null` without clearing the reference or cancelling the
 * platform `CancellationSignal`. If the platform's `InsetsController` subsequently invokes
 * `onReady()` on the next `onPreDraw`, Compose attempts to resume the same continuation a
 * second time, crashing with `IllegalStateException: Already resumed`.
 */
internal fun Modifier.safeImeNestedScroll(
    onImeAnimationSettled: ((shown: Boolean) -> Unit)? = null,
): Modifier {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
        return this
    }
    return composed {
        val connection = rememberSafeImeNestedScrollConnection(onImeAnimationSettled)
        nestedScroll(connection)
    }
}

@RequiresApi(Build.VERSION_CODES.R)
@Composable
private fun rememberSafeImeNestedScrollConnection(
    onImeAnimationSettled: ((shown: Boolean) -> Unit)?,
): NestedScrollConnection {
    val view = LocalView.current
    val density = LocalDensity.current
    val connection = remember(view, density) {
        SafeImeNestedScrollConnection(view = view, density = density)
    }
    connection.onImeAnimationSettled = onImeAnimationSettled
    DisposableEffect(connection) {
        onDispose { connection.dispose() }
    }
    return connection
}

private class ImeAnimationCancelledException : CancellationException("IME animation cancelled") {
    override fun fillInStackTrace(): Throwable {
        stackTrace = emptyArray()
        return this
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
@RequiresApi(Build.VERSION_CODES.R)
private class SafeImeNestedScrollConnection(
    private val view: View,
    private val density: Density,
) : NestedScrollConnection, WindowInsetsAnimationControlListener {

    var onImeAnimationSettled: ((Boolean) -> Unit)? = null

    private var animationController: WindowInsetsAnimationController? = null
    private var isControllerRequested = false
    private var isDisposed = false
    private var cancellationSignal: CancellationSignal? = null
    private var partialConsumption = 0f
    private var animationJob: Job? = null
    private var continuation: CancellableContinuation<WindowInsetsAnimationController?>? = null

    private fun isImeVisible(): Boolean =
        view.rootWindowInsets?.isVisible(PlatformWindowInsets.Type.ime()) == true

    private fun resumeContinuation(controller: WindowInsetsAnimationController?) {
        val cont = continuation ?: return
        continuation = null
        if (cont.isActive) {
            cont.resume(controller) { _, _, _ -> }
        }
    }

    private fun requestAnimationController() {
        if (isDisposed || isControllerRequested) return
        val insetsController = view.windowInsetsController ?: run {
            resumeContinuation(null)
            return
        }
        isControllerRequested = true
        val signal = CancellationSignal()
        cancellationSignal = signal
        insetsController.controlWindowInsetsAnimation(
            PlatformWindowInsets.Type.ime(),
            -1L,
            null,
            signal,
            this,
        )
    }

    private suspend fun getAnimationController(): WindowInsetsAnimationController? {
        if (isDisposed) return null
        animationController?.let { return it }
        return suspendCancellableCoroutine { cont ->
            resumeContinuation(null)
            if (isDisposed) {
                if (cont.isActive) cont.resume(null) { _, _, _ -> }
                return@suspendCancellableCoroutine
            }
            continuation = cont
            cont.invokeOnCancellation {
                if (continuation === cont) {
                    continuation = null
                }
            }
            requestAnimationController()
        }
    }

    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset =
        scroll(available, (-available.y).coerceAtMost(0f))

    override fun onPostScroll(
        consumed: Offset,
        available: Offset,
        source: NestedScrollSource,
    ): Offset = scroll(available, (-available.y).coerceAtLeast(0f))

    private fun scroll(available: Offset, scrollAmount: Float): Offset {
        if (isDisposed) return Offset.Zero
        animationJob?.let {
            it.cancel(ImeAnimationCancelledException())
            animationJob = null
        }

        val controller = animationController
        if (scrollAmount == 0f || (isImeVisible() == (scrollAmount > 0f) && controller == null)) {
            return Offset.Zero
        }

        if (controller == null) {
            partialConsumption = 0f
            requestAnimationController()
            return Offset(0f, available.y)
        }

        if (!controller.isReady) {
            animationController = null
            return Offset.Zero
        }

        val hidden = controller.hiddenStateInsets.bottom
        val shown = controller.shownStateInsets.bottom
        val currentInsets = controller.currentInsets
        val current = currentInsets.bottom
        val target = if (scrollAmount > 0f) shown else hidden

        if (current == target) {
            partialConsumption = 0f
            return Offset.Zero
        }

        val total = current + scrollAmount + partialConsumption
        val next = total.roundToInt().coerceIn(hidden, shown)
        partialConsumption = total - total.roundToInt()

        if (next != current) {
            controller.setInsetsAndAlpha(
                Insets.of(currentInsets.left, currentInsets.top, currentInsets.right, next),
                1f,
                0f,
            )
        }
        return Offset(0f, available.y)
    }

    override suspend fun onPreFling(available: Velocity): Velocity =
        fling(available, (-available.y).coerceAtMost(0f), towardShown = false)

    override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity =
        fling(available, (-available.y).coerceAtLeast(0f), towardShown = true)

    private suspend fun fling(
        available: Velocity,
        flingAmount: Float,
        towardShown: Boolean,
    ): Velocity {
        animationJob?.cancel(ImeAnimationCancelledException())
        animationJob = null
        partialConsumption = 0f

        if (isDisposed) return Velocity.Zero
        if (
            (flingAmount == 0f && animationController == null && !isControllerRequested) ||
            (flingAmount == 0f && !towardShown) ||
            (animationController == null && !isControllerRequested && isImeVisible() == towardShown)
        ) {
            return Velocity.Zero
        }

        val controller = getAnimationController() ?: return Velocity.Zero
        if (isDisposed || !controller.isReady) {
            if (controller.isReady) controller.finish(isImeVisible())
            animationController = null
            return Velocity.Zero
        }

        val hidden = controller.hiddenStateInsets.bottom
        val shown = controller.shownStateInsets.bottom
        val current = controller.currentInsets.bottom

        if (shown <= hidden || (flingAmount <= 0f && current == hidden) || (flingAmount >= 0f && current == shown)) {
            val settledShown = current == shown
            if (controller.isReady) controller.finish(settledShown)
            animationController = null
            onImeAnimationSettled?.invoke(settledShown)
            return Velocity.Zero
        }

        val spec = SplineBasedFloatDecayAnimationSpec(density)
        val distance = current + spec.getTargetValue(0f, flingAmount)
        val endPercent = (distance - hidden) / (shown - hidden)
        val targetShown = endPercent > 0.5f
        val target = if (targetShown) shown else hidden

        if (distance > shown || distance < hidden) {
            var endVelocity = 0f
            var finished = false
            coroutineScope {
                animationJob = launch {
                    animateDecay(
                        initialValue = current.toFloat(),
                        initialVelocity = flingAmount,
                        animationSpec = spec,
                    ) { value, velocity ->
                        if (value in hidden.toFloat()..shown.toFloat()) {
                            adjustInsets(value)
                        } else {
                            endVelocity = velocity
                            if (controller.isReady) controller.finish(targetShown)
                            animationController = null
                            finished = true
                            animationJob?.cancel(ImeAnimationCancelledException())
                        }
                    }
                }
                animationJob?.join()
                animationJob = null
            }
            if (finished) {
                onImeAnimationSettled?.invoke(targetShown)
            }
            return Velocity(0f, available.y + endVelocity)
        } else {
            var finished = false
            coroutineScope {
                animationJob = launch {
                    val animatedValue = Animatable(current.toFloat())
                    animatedValue.animateTo(target.toFloat(), initialVelocity = flingAmount) {
                        adjustInsets(value)
                    }
                    if (controller.isReady) controller.finish(targetShown)
                    animationController = null
                    finished = true
                }
            }
            if (finished) {
                onImeAnimationSettled?.invoke(targetShown)
            }
            return Velocity(0f, available.y)
        }
    }

    private fun adjustInsets(inset: Float) {
        val controller = animationController ?: return
        if (!controller.isReady) return
        val currentInsets = controller.currentInsets
        val next = inset.roundToInt().coerceIn(
            controller.hiddenStateInsets.bottom,
            controller.shownStateInsets.bottom,
        )
        controller.setInsetsAndAlpha(
            Insets.of(currentInsets.left, currentInsets.top, currentInsets.right, next),
            1f,
            0f,
        )
    }

    override fun onReady(controller: WindowInsetsAnimationController, types: Int) {
        isControllerRequested = false
        cancellationSignal = null
        if (isDisposed) {
            if (controller.isReady) {
                controller.finish(isImeVisible())
            }
            return
        }
        animationController = controller
        resumeContinuation(controller)
    }

    override fun onFinished(controller: WindowInsetsAnimationController) {
        animationEnded()
    }

    override fun onCancelled(controller: WindowInsetsAnimationController?) {
        animationEnded()
    }

    fun dispose() {
        isDisposed = true
        isControllerRequested = false
        cancellationSignal?.cancel()
        cancellationSignal = null
        resumeContinuation(null)
        animationJob?.cancel(ImeAnimationCancelledException())
        animationJob = null
        val controller = animationController
        animationController = null
        if (controller != null && controller.isReady) {
            val visible = controller.currentInsets != controller.hiddenStateInsets
            controller.finish(visible)
        }
    }

    private fun animationEnded() {
        val controller = animationController
        animationController = null
        if (controller != null && controller.isReady) {
            controller.finish(isImeVisible())
        }
        resumeContinuation(null)
        animationJob?.cancel(ImeAnimationCancelledException())
        animationJob = null
        partialConsumption = 0f
        isControllerRequested = false
        cancellationSignal = null
    }
}
