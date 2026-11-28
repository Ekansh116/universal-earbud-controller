package io.github.ekansh116.uec.action

import android.util.Log
import io.github.ekansh116.uec.diagnostics.EventLogRepository
import io.github.ekansh116.uec.diagnostics.EventSource
import io.github.ekansh116.uec.diagnostics.TraceIdGenerator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Bridge implemented by [io.github.ekansh116.uec.accessibility.UecAccessibilityService] so
 * [AccessibilityActionExecutor] stays decoupled from Android framework lifecycle classes
 * and can be unit-tested in isolation.
 */
interface AccessibilityActionHost {
    fun performSemanticScroll(direction: Direction): ActionExecutionResult
    fun dispatchSwipe(fingerDirection: Direction, config: SwipeConfig, onDone: (ActionExecutionResult) -> Unit)
    fun dispatchTap(xFraction: Float, yFraction: Float, durationMs: Long, onDone: (ActionExecutionResult) -> Unit)
    fun performGlobalNavigation(globalActionId: Int, label: String): ActionExecutionResult
}

data class AccessibilityEngineState(
    val isServiceEnabledInSettings: Boolean = false,
    val isServiceConnected: Boolean = false,
    val foregroundPackage: String? = null,
    val foregroundWindowClass: String? = null,
    val lastExternalPackage: String? = null,
    val isGestureInFlight: Boolean = false,
    val lastResultLabel: String = "Not executed yet",
    val lastResultMethod: ExecutionMethod = ExecutionMethod.NONE,
    val lastResultTimeMs: Long? = null,
)

/**
 * Reusable action execution coordinator shared between the engineering test UI and the
 * earbud mapping engine. Preserves unique `traceId` correlation across async gesture callbacks.
 */
class AccessibilityActionExecutor(
    private val logRepository: EventLogRepository = EventLogRepository.shared,
    private val clock: () -> Long = { System.currentTimeMillis() },
) {
    private val _state = MutableStateFlow(AccessibilityEngineState())
    val state: StateFlow<AccessibilityEngineState> = _state.asStateFlow()

    @Volatile
    private var host: AccessibilityActionHost? = null

    fun attachHost(actionHost: AccessibilityActionHost) {
        host = actionHost
        _state.value = _state.value.copy(
            isServiceConnected = true,
            isGestureInFlight = false,
        )
        safeLog("[A11Y_HOST] attachHost connected=true")
    }

    fun detachHost(actionHost: AccessibilityActionHost? = null) {
        if (actionHost != null && host !== actionHost) return
        host = null
        _state.value = _state.value.copy(
            isServiceConnected = false,
            isGestureInFlight = false,
            foregroundPackage = null,
            foregroundWindowClass = null,
        )
        safeLog("[A11Y_HOST] detachHost connected=false")
    }

    fun updateSettingsEnabled(enabled: Boolean) {
        _state.value = _state.value.copy(isServiceEnabledInSettings = enabled)
    }

    fun updateGestureInFlight(inFlight: Boolean) {
        _state.value = _state.value.copy(isGestureInFlight = inFlight)
    }

    fun updateForegroundWindow(
        packageName: String,
        className: String?,
        ownPackageName: String,
    ) {
        val prev = _state.value
        val updatedExternal = if (packageName != ownPackageName && !isTransientSystemPackage(packageName)) {
            packageName
        } else {
            prev.lastExternalPackage
        }
        val packageChanged = packageName != prev.foregroundPackage
        _state.value = prev.copy(
            foregroundPackage = packageName,
            foregroundWindowClass = className ?: prev.foregroundWindowClass,
            lastExternalPackage = updatedExternal,
        )
        if (packageChanged) {
            safeLog("[WINDOW] Foreground app=$packageName class=$className")
            logRepository.record(
                source = EventSource.ACCESSIBILITY_WINDOW,
                summary = "Foreground app: $packageName",
                details = className?.let { "windowClass=$it" }.orEmpty(),
            )
        }
    }

    fun execute(
        action: UecAction,
        traceId: Long? = null,
        onComplete: ((ActionExecutionResult) -> Unit)? = null,
    ) {
        val resolvedTraceId = traceId ?: TraceIdGenerator.nextId()
        val snapshot = _state.value
        val currentHost = host
        val actionLabel = formatActionLabel(action)

        logTrace(
            resolvedTraceId,
            "FOREGROUND_APP: ${snapshot.foregroundPackage ?: "<unknown>"} (lastExternal=${snapshot.lastExternalPackage ?: "<none>"}) | " +
                "A11Y_SERVICE: enabledInSettings=${snapshot.isServiceEnabledInSettings}, connected=${snapshot.isServiceConnected}, hostAttached=${currentHost != null}",
        )
        logTrace(resolvedTraceId, "EXECUTOR_REQUEST: $actionLabel")

        logRepository.record(
            source = EventSource.ACCESSIBILITY_ACTION,
            summary = "[id=$resolvedTraceId] Request: $actionLabel",
            details = "fg=${snapshot.foregroundPackage ?: "<unknown>"}, a11yConnected=${snapshot.isServiceConnected}",
        )

        if (currentHost == null) {
            val unavailable = ActionExecutionResult.Unavailable(
                "UecAccessibilityService is not connected. Enable it in Android Accessibility Settings."
            )
            recordResult(resolvedTraceId, action, unavailable)
            onComplete?.invoke(unavailable)
            return
        }

        when (action) {
            is UecAction.Scroll -> executeScroll(resolvedTraceId, currentHost, action, onComplete)
            is UecAction.Swipe -> {
                logTrace(resolvedTraceId, "DISPATCH: Swipe(finger=${action.fingerDirection}, dist=${action.config.distanceFraction}, dur=${action.config.durationMs}ms)")
                updateGestureInFlight(true)
                currentHost.dispatchSwipe(action.fingerDirection, action.config) { result ->
                    updateGestureInFlight(false)
                    logGestureDetail(resolvedTraceId, result)
                    recordResult(resolvedTraceId, action, result)
                    onComplete?.invoke(result)
                }
            }
            is UecAction.Tap -> {
                logTrace(resolvedTraceId, "DISPATCH: Tap(${action.xFraction}, ${action.yFraction}, ${action.durationMs}ms)")
                updateGestureInFlight(true)
                currentHost.dispatchTap(action.xFraction, action.yFraction, action.durationMs) { result ->
                    updateGestureInFlight(false)
                    logGestureDetail(resolvedTraceId, result)
                    recordResult(resolvedTraceId, action, result)
                    onComplete?.invoke(result)
                }
            }
            is UecAction.GlobalNavigation -> {
                logTrace(resolvedTraceId, "DISPATCH: GlobalNavigation(${action.label})")
                val result = currentHost.performGlobalNavigation(action.globalActionId, action.label)
                logGestureDetail(resolvedTraceId, result)
                recordResult(resolvedTraceId, action, result)
                onComplete?.invoke(result)
            }
        }
    }

    private fun executeScroll(
        traceId: Long,
        currentHost: AccessibilityActionHost,
        action: UecAction.Scroll,
        onComplete: ((ActionExecutionResult) -> Unit)?,
    ) {
        when (action.strategy) {
            ScrollExecutionStrategy.SEMANTIC_ONLY -> {
                val semanticResult = currentHost.performSemanticScroll(action.direction)
                logGestureDetail(traceId, semanticResult)
                recordResult(traceId, action, semanticResult)
                onComplete?.invoke(semanticResult)
            }
            ScrollExecutionStrategy.GESTURE_ONLY -> {
                val swipeDir = action.direction.toSwipeDirectionForScroll()
                logTrace(traceId, "DISPATCH: GestureOnly Swipe(finger=$swipeDir for Scroll(${action.direction}))")
                updateGestureInFlight(true)
                currentHost.dispatchSwipe(swipeDir, action.swipeFallback) { res ->
                    updateGestureInFlight(false)
                    logGestureDetail(traceId, res)
                    recordResult(traceId, action, res)
                    onComplete?.invoke(res)
                }
            }
            ScrollExecutionStrategy.SEMANTIC_THEN_GESTURE -> {
                val semanticResult = currentHost.performSemanticScroll(action.direction)
                if (semanticResult is ActionExecutionResult.Completed) {
                    logGestureDetail(traceId, semanticResult)
                    recordResult(traceId, action, semanticResult)
                    onComplete?.invoke(semanticResult)
                } else {
                    val fallbackReason = when (semanticResult) {
                        is ActionExecutionResult.Failed -> semanticResult.reason
                        is ActionExecutionResult.Cancelled -> semanticResult.reason
                        is ActionExecutionResult.Unavailable -> semanticResult.reason
                        is ActionExecutionResult.Completed -> ""
                    }
                    val swipeDir = action.direction.toSwipeDirectionForScroll()
                    logTrace(traceId, "SEMANTIC_SKIPPED: $fallbackReason -> FALLBACK_GESTURE: finger=$swipeDir")
                    updateGestureInFlight(true)
                    currentHost.dispatchSwipe(swipeDir, action.swipeFallback) { gestureRes ->
                        updateGestureInFlight(false)
                        logGestureDetail(traceId, gestureRes)
                        val enriched = when (gestureRes) {
                            is ActionExecutionResult.Completed -> gestureRes.copy(
                                detail = "${gestureRes.detail} (fallback after semantic: $fallbackReason)"
                            )
                            else -> gestureRes
                        }
                        recordResult(traceId, action, enriched)
                        onComplete?.invoke(enriched)
                    }
                }
            }
        }
    }

    private fun logGestureDetail(traceId: Long, result: ActionExecutionResult) {
        val line = when (result) {
            is ActionExecutionResult.Completed -> "GESTURE[${result.method.label}]: ${result.detail}"
            is ActionExecutionResult.Cancelled -> "GESTURE[${result.method.label}]: CANCELLED (${result.reason})"
            is ActionExecutionResult.Failed -> "GESTURE[${result.method.label}]: FAILED (${result.reason})"
            is ActionExecutionResult.Unavailable -> "GESTURE: UNAVAILABLE (${result.reason})"
        }
        logTrace(traceId, line)
    }

    private fun recordResult(traceId: Long, action: UecAction, result: ActionExecutionResult) {
        val actionLabel = formatActionLabel(action)
        val statusText = when (result) {
            is ActionExecutionResult.Completed -> "SUCCESS [${result.method.label}]: ${result.detail}"
            is ActionExecutionResult.Cancelled -> "CANCELLED [${result.method.label}]: ${result.reason}"
            is ActionExecutionResult.Failed -> "FAILED [${result.method.label}]: ${result.reason}"
            is ActionExecutionResult.Unavailable -> "Unavailable: ${result.reason}"
        }
        logTrace(traceId, "RESULT: $statusText")
        _state.value = _state.value.copy(
            lastResultLabel = "[id=$traceId] $actionLabel -> $statusText",
            lastResultMethod = result.method,
            lastResultTimeMs = clock(),
        )
        logRepository.record(
            source = EventSource.ACCESSIBILITY_ACTION,
            summary = "[id=$traceId] Result: $statusText",
            details = actionLabel,
        )
    }

    private fun formatActionLabel(action: UecAction): String = when (action) {
        is UecAction.Scroll -> "Scroll(${action.direction.name}, ${action.strategy.name})"
        is UecAction.Swipe -> "Swipe(${action.fingerDirection.name})"
        is UecAction.Tap -> "Tap(${(action.xFraction * 100).toInt()}%, ${(action.yFraction * 100).toInt()}%)"
        is UecAction.GlobalNavigation -> "Global(${action.label})"
    }

    private fun isTransientSystemPackage(pkg: String): Boolean =
        pkg == "com.android.systemui" || pkg.contains("inputmethod")

    private fun logTrace(traceId: Long, line: String) {
        safeLog("[UEC_TRACE][id=$traceId] $line")
    }

    private fun safeLog(message: String) {
        try {
            Log.i(TAG, message)
        } catch (_: RuntimeException) {
            // Android Log stub in pure JVM unit tests.
        }
    }

    companion object {
        private const val TAG = "UEC_TRACE"
        val shared: AccessibilityActionExecutor by lazy { AccessibilityActionExecutor() }
    }
}
