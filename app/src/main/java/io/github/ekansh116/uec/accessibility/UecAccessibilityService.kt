package io.github.ekansh116.uec.accessibility

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.view.accessibility.AccessibilityEvent
import io.github.ekansh116.uec.action.AccessibilityActionExecutor
import io.github.ekansh116.uec.action.AccessibilityActionHost
import io.github.ekansh116.uec.action.ActionExecutionResult
import io.github.ekansh116.uec.action.Direction
import io.github.ekansh116.uec.action.ExecutionMethod
import io.github.ekansh116.uec.action.SwipeConfig
import io.github.ekansh116.uec.diagnostics.EventLogRepository
import io.github.ekansh116.uec.diagnostics.EventSource

/**
 * Android [AccessibilityService] backing UEC's gesture injection, semantic scrolling,
 * global navigation, and foreground-application observation.
 */
class UecAccessibilityService : AccessibilityService(), AccessibilityActionHost {

    private val actionExecutor = AccessibilityActionExecutor.shared
    private val logRepository = EventLogRepository.shared

    private var gestureExecutor: GestureExecutor? = null
    private var semanticScrollExecutor: SemanticScrollExecutor? = null
    private var tornDown = false

    override fun onServiceConnected() {
        super.onServiceConnected()
        tornDown = false
        gestureExecutor = GestureExecutor(this)
        semanticScrollExecutor = SemanticScrollExecutor(this)
        actionExecutor.attachHost(this)
        actionExecutor.updateSettingsEnabled(
            AccessibilityServiceStatusChecker.isServiceEnabledInSettings(this)
        )

        val currentRootPkg = try {
            rootInActiveWindow?.packageName?.toString()?.takeIf { it.isNotBlank() }
        } catch (_: Exception) {
            null
        }
        if (currentRootPkg != null) {
            actionExecutor.updateForegroundWindow(
                packageName = currentRootPkg,
                className = null,
                ownPackageName = packageName,
            )
        }

        logRepository.record(
            source = EventSource.SYSTEM_INFO,
            summary = "UecAccessibilityService connected",
        )
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        if (event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            val pkg = event.packageName?.toString()?.takeIf { it.isNotBlank() } ?: return
            val cls = event.className?.toString()?.takeIf { it.isNotBlank() }
            actionExecutor.updateForegroundWindow(
                packageName = pkg,
                className = cls,
                ownPackageName = packageName,
            )
        }
    }

    override fun onInterrupt() {
        gestureExecutor?.reset()
        actionExecutor.updateGestureInFlight(false)
        logRepository.record(
            source = EventSource.SYSTEM_INFO,
            summary = "UecAccessibilityService interrupted",
        )
    }

    override fun onUnbind(intent: Intent?): Boolean {
        teardown("onUnbind")
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        teardown("onDestroy")
        super.onDestroy()
    }

    private fun teardown(reason: String) {
        if (tornDown) return
        tornDown = true
        gestureExecutor?.reset()
        gestureExecutor = null
        semanticScrollExecutor = null
        actionExecutor.detachHost(this)
        actionExecutor.updateSettingsEnabled(
            AccessibilityServiceStatusChecker.isServiceEnabledInSettings(this)
        )
        logRepository.record(
            source = EventSource.SYSTEM_INFO,
            summary = "UecAccessibilityService disconnected ($reason)",
        )
    }

    override fun performSemanticScroll(direction: Direction): ActionExecutionResult {
        val executor = semanticScrollExecutor
            ?: return ActionExecutionResult.Unavailable("SemanticScrollExecutor not initialized")
        return executor.scroll(direction)
    }

    override fun dispatchSwipe(
        fingerDirection: Direction,
        config: SwipeConfig,
        onDone: (ActionExecutionResult) -> Unit,
    ) {
        val executor = gestureExecutor
        if (executor == null) {
            onDone(ActionExecutionResult.Unavailable("GestureExecutor not initialized"))
            return
        }
        executor.dispatchSwipe(fingerDirection, config, onDone)
    }

    override fun dispatchTap(
        xFraction: Float,
        yFraction: Float,
        durationMs: Long,
        onDone: (ActionExecutionResult) -> Unit,
    ) {
        val executor = gestureExecutor
        if (executor == null) {
            onDone(ActionExecutionResult.Unavailable("GestureExecutor not initialized"))
            return
        }
        executor.dispatchTap(xFraction, yFraction, durationMs, onDone)
    }

    override fun performGlobalNavigation(globalActionId: Int, label: String): ActionExecutionResult {
        val succeeded = try {
            performGlobalAction(globalActionId)
        } catch (e: Exception) {
            return ActionExecutionResult.Failed(
                method = ExecutionMethod.GLOBAL_ACTION,
                reason = "${e.javaClass.simpleName}: ${e.message}",
            )
        }
        return if (succeeded) {
            ActionExecutionResult.Completed(
                method = ExecutionMethod.GLOBAL_ACTION,
                detail = label,
            )
        } else {
            ActionExecutionResult.Failed(
                method = ExecutionMethod.GLOBAL_ACTION,
                reason = "performGlobalAction($label) returned false",
            )
        }
    }
}
