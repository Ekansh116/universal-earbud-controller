package io.github.ekansh116.uec.accessibility

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.hardware.display.DisplayManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.Display
import android.view.WindowManager
import io.github.ekansh116.uec.action.ActionExecutionResult
import io.github.ekansh116.uec.action.Direction
import io.github.ekansh116.uec.action.ExecutionMethod
import io.github.ekansh116.uec.action.SwipeConfig
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Dispatches screen-relative touch gestures using [AccessibilityService.dispatchGesture]
 * with concurrency protection and explicit completion/cancellation callbacks.
 */
class GestureExecutor(
    private val service: AccessibilityService,
    private val mainHandler: Handler = Handler(Looper.getMainLooper()),
) {
    private val inFlight = AtomicBoolean(false)

    fun dispatchSwipe(
        fingerDirection: Direction,
        config: SwipeConfig,
        onResult: (ActionExecutionResult) -> Unit,
    ) {
        val (widthPx, heightPx) = resolveDisplaySizePx()
        val coords = config.computeSwipeCoordinates(widthPx, heightPx, fingerDirection)
        val duration = config.durationMs.coerceIn(MIN_DURATION_MS, MAX_DURATION_MS)

        val path = Path().apply {
            moveTo(coords.startX, coords.startY)
            lineTo(coords.endX, coords.endY)
        }
        val detail = "${fingerDirection.name} (${coords.startX.toInt()},${coords.startY.toInt()} -> ${coords.endX.toInt()},${coords.endY.toInt()}, ${duration}ms)"
        dispatchStroke(path = path, durationMs = duration, detail = detail, onResult = onResult)
    }

    fun dispatchTap(
        xFraction: Float,
        yFraction: Float,
        durationMs: Long,
        onResult: (ActionExecutionResult) -> Unit,
    ) {
        val (widthPx, heightPx) = resolveDisplaySizePx()
        val x = (widthPx * xFraction.coerceIn(0.02f, 0.98f))
        val y = (heightPx * yFraction.coerceIn(0.02f, 0.98f))
        val duration = durationMs.coerceIn(20L, 1_000L)

        val path = Path().apply {
            moveTo(x, y)
            // Non-zero stroke length avoids immediate rejection on some Android builds.
            lineTo(x, (y + 1f).coerceAtMost(heightPx.toFloat()))
        }
        val detail = "Tap (${x.toInt()},${y.toInt()}, ${duration}ms)"
        dispatchStroke(path = path, durationMs = duration, detail = detail, onResult = onResult)
    }

    fun reset() {
        mainHandler.removeCallbacksAndMessages(null)
        inFlight.set(false)
    }

    private fun dispatchStroke(
        path: Path,
        durationMs: Long,
        detail: String,
        onResult: (ActionExecutionResult) -> Unit,
    ) {
        if (!inFlight.compareAndSet(false, true)) {
            onResult(
                ActionExecutionResult.Cancelled(
                    method = ExecutionMethod.DISPATCH_GESTURE,
                    reason = "Concurrent gesture rejected while another stroke is executing",
                )
            )
            return
        }

        val stroke = GestureDescription.StrokeDescription(path, 0L, durationMs)
        val gesture = GestureDescription.Builder().addStroke(stroke).build()
        val watchdog = Runnable {
            if (inFlight.compareAndSet(true, false)) {
                onResult(
                    ActionExecutionResult.Cancelled(
                        method = ExecutionMethod.DISPATCH_GESTURE,
                        reason = "Gesture callback timed out after ${durationMs + WATCHDOG_BUFFER_MS}ms",
                    )
                )
            }
        }
        mainHandler.postDelayed(watchdog, durationMs + WATCHDOG_BUFFER_MS)

        val accepted = try {
            service.dispatchGesture(
                gesture,
                object : AccessibilityService.GestureResultCallback() {
                    override fun onCompleted(gestureDescription: GestureDescription?) {
                        mainHandler.removeCallbacks(watchdog)
                        if (inFlight.compareAndSet(true, false)) {
                            onResult(
                                ActionExecutionResult.Completed(
                                    method = ExecutionMethod.DISPATCH_GESTURE,
                                    detail = detail,
                                )
                            )
                        }
                    }

                    override fun onCancelled(gestureDescription: GestureDescription?) {
                        mainHandler.removeCallbacks(watchdog)
                        if (inFlight.compareAndSet(true, false)) {
                            onResult(
                                ActionExecutionResult.Cancelled(
                                    method = ExecutionMethod.DISPATCH_GESTURE,
                                    reason = "System or user touch cancelled $detail",
                                )
                            )
                        }
                    }
                },
                mainHandler,
            )
        } catch (e: Exception) {
            mainHandler.removeCallbacks(watchdog)
            inFlight.set(false)
            onResult(
                ActionExecutionResult.Failed(
                    method = ExecutionMethod.DISPATCH_GESTURE,
                    reason = "${e.javaClass.simpleName}: ${e.message}",
                )
            )
            return
        }

        if (!accepted) {
            mainHandler.removeCallbacks(watchdog)
            inFlight.set(false)
            onResult(
                ActionExecutionResult.Failed(
                    method = ExecutionMethod.DISPATCH_GESTURE,
                    reason = "dispatchGesture() returned false ($detail)",
                )
            )
        }
    }

    private fun resolveDisplaySizePx(): Pair<Int, Int> {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            try {
                val dm = service.getSystemService(DisplayManager::class.java)
                val display = dm?.getDisplay(Display.DEFAULT_DISPLAY)
                if (display != null) {
                    val displayContext = service.createDisplayContext(display)
                    val wm = displayContext.getSystemService(WindowManager::class.java)
                    val bounds = wm?.currentWindowMetrics?.bounds
                    if (bounds != null && bounds.width() > 0 && bounds.height() > 0) {
                        return bounds.width() to bounds.height()
                    }
                }
            } catch (_: Exception) {
                // Fall back to service display metrics below.
            }
        }
        val metrics = service.resources.displayMetrics
        return metrics.widthPixels to metrics.heightPixels
    }

    companion object {
        private const val MIN_DURATION_MS = 50L
        private const val MAX_DURATION_MS = 5_000L
        private const val WATCHDOG_BUFFER_MS = 2_000L
    }
}
