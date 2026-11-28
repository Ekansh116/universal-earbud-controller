package io.github.ekansh116.uec.action

/**
 * Cardinal directions used by both viewport scroll requests and finger swipe paths.
 */
enum class Direction {
    UP,
    DOWN,
    LEFT,
    RIGHT,
}

/**
 * Execution policy for [UecAction.Scroll].
 */
enum class ScrollExecutionStrategy {
    /** Try [AccessibilityNodeInfo] semantic scrolling first; fall back to `dispatchGesture` if unsupported. */
    SEMANTIC_THEN_GESTURE,
    /** Inject a screen-relative touch swipe via `dispatchGesture` directly. */
    GESTURE_ONLY,
    /** Only attempt [AccessibilityNodeInfo] semantic scrolling without touch injection. */
    SEMANTIC_ONLY,
}

/**
 * Screen-relative coordinates for a swipe gesture.
 */
data class ScreenSwipeCoordinates(
    val startX: Float,
    val startY: Float,
    val endX: Float,
    val endY: Float,
)

/**
 * Normalized, device-independent swipe parameters.
 */
data class SwipeConfig(
    val distanceFraction: Float = DEFAULT_DISTANCE_FRACTION,
    val durationMs: Long = DEFAULT_DURATION_MS,
    val anchorXFraction: Float = 0.5f,
    val anchorYFraction: Float = 0.5f,
) {
    /**
     * Converts normalized fractions into pixel coordinates clamped away from system
     * edge-navigation zones ([SAFE_MIN_FRACTION]..[SAFE_MAX_FRACTION]).
     */
    fun computeSwipeCoordinates(
        screenWidthPx: Int,
        screenHeightPx: Int,
        fingerDirection: Direction,
    ): ScreenSwipeCoordinates {
        val width = screenWidthPx.coerceAtLeast(100).toFloat()
        val height = screenHeightPx.coerceAtLeast(100).toFloat()
        val clampedDist = distanceFraction.coerceIn(MIN_DISTANCE_FRACTION, MAX_DISTANCE_FRACTION)
        val halfDist = clampedDist / 2f
        val anchorX = anchorXFraction.coerceIn(SAFE_MIN_FRACTION, SAFE_MAX_FRACTION)
        val anchorY = anchorYFraction.coerceIn(SAFE_MIN_FRACTION, SAFE_MAX_FRACTION)

        val (startXFrac, startYFrac, endXFrac, endYFrac) = when (fingerDirection) {
            Direction.UP -> Quad(
                anchorX,
                (anchorY + halfDist).coerceIn(SAFE_MIN_FRACTION, SAFE_MAX_FRACTION),
                anchorX,
                (anchorY - halfDist).coerceIn(SAFE_MIN_FRACTION, SAFE_MAX_FRACTION),
            )
            Direction.DOWN -> Quad(
                anchorX,
                (anchorY - halfDist).coerceIn(SAFE_MIN_FRACTION, SAFE_MAX_FRACTION),
                anchorX,
                (anchorY + halfDist).coerceIn(SAFE_MIN_FRACTION, SAFE_MAX_FRACTION),
            )
            Direction.LEFT -> Quad(
                (anchorX + halfDist).coerceIn(SAFE_MIN_FRACTION, SAFE_MAX_FRACTION),
                anchorY,
                (anchorX - halfDist).coerceIn(SAFE_MIN_FRACTION, SAFE_MAX_FRACTION),
                anchorY,
            )
            Direction.RIGHT -> Quad(
                (anchorX - halfDist).coerceIn(SAFE_MIN_FRACTION, SAFE_MAX_FRACTION),
                anchorY,
                (anchorX + halfDist).coerceIn(SAFE_MIN_FRACTION, SAFE_MAX_FRACTION),
                anchorY,
            )
        }

        return ScreenSwipeCoordinates(
            startX = width * startXFrac,
            startY = height * startYFrac,
            endX = width * endXFrac,
            endY = height * endYFrac,
        )
    }

    private data class Quad(val sx: Float, val sy: Float, val ex: Float, val ey: Float)

    companion object {
        const val DEFAULT_DISTANCE_FRACTION = 0.45f
        const val DEFAULT_DURATION_MS = 260L
        const val MIN_DISTANCE_FRACTION = 0.10f
        const val MAX_DISTANCE_FRACTION = 0.78f
        const val SAFE_MIN_FRACTION = 0.08f
        const val SAFE_MAX_FRACTION = 0.92f
    }
}

/**
 * Viewport scroll direction maps to the opposite finger swipe direction:
 * scrolling down moves a finger up; scrolling right moves a finger left.
 */
fun Direction.toSwipeDirectionForScroll(): Direction = when (this) {
    Direction.DOWN -> Direction.UP
    Direction.UP -> Direction.DOWN
    Direction.RIGHT -> Direction.LEFT
    Direction.LEFT -> Direction.RIGHT
}

/**
 * Actions executable by [AccessibilityActionExecutor], designed to be invoked directly
 * by the future gesture-mapping engine.
 */
sealed interface UecAction {
    data class Scroll(
        val direction: Direction,
        val strategy: ScrollExecutionStrategy = ScrollExecutionStrategy.SEMANTIC_THEN_GESTURE,
        val swipeFallback: SwipeConfig = SwipeConfig(),
    ) : UecAction

    data class Swipe(
        val fingerDirection: Direction,
        val config: SwipeConfig = SwipeConfig(),
    ) : UecAction

    data class Tap(
        val xFraction: Float = 0.5f,
        val yFraction: Float = 0.5f,
        val durationMs: Long = 60L,
    ) : UecAction

    data class GlobalNavigation(
        val globalActionId: Int,
        val label: String,
    ) : UecAction
}

enum class ExecutionMethod(val label: String) {
    SEMANTIC_NODE("SemanticNode"),
    DISPATCH_GESTURE("DispatchGesture"),
    GLOBAL_ACTION("GlobalAction"),
    NONE("None"),
}

sealed interface ActionExecutionResult {
    val method: ExecutionMethod

    data class Completed(
        override val method: ExecutionMethod,
        val detail: String,
    ) : ActionExecutionResult

    data class Cancelled(
        override val method: ExecutionMethod,
        val reason: String,
    ) : ActionExecutionResult

    data class Unavailable(
        val reason: String,
    ) : ActionExecutionResult {
        override val method: ExecutionMethod = ExecutionMethod.NONE
    }

    data class Failed(
        override val method: ExecutionMethod,
        val reason: String,
    ) : ActionExecutionResult
}
