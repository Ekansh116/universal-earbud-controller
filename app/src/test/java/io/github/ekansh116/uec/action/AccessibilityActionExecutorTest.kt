package io.github.ekansh116.uec.action

import io.github.ekansh116.uec.diagnostics.EventLogRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AccessibilityActionExecutorTest {

    private class FakeActionHost(
        var semanticResult: ActionExecutionResult = ActionExecutionResult.Completed(
            ExecutionMethod.SEMANTIC_NODE,
            "ACTION_SCROLL_DOWN",
        ),
        var swipeResult: ActionExecutionResult = ActionExecutionResult.Completed(
            ExecutionMethod.DISPATCH_GESTURE,
            "UP",
        ),
    ) : AccessibilityActionHost {
        var semanticCalls = 0
        var swipeCalls = 0
        var lastSwipeDirection: Direction? = null
        var lastSwipeConfig: SwipeConfig? = null

        override fun performSemanticScroll(direction: Direction): ActionExecutionResult {
            semanticCalls++
            return semanticResult
        }

        override fun dispatchSwipe(
            fingerDirection: Direction,
            config: SwipeConfig,
            onDone: (ActionExecutionResult) -> Unit,
        ) {
            swipeCalls++
            lastSwipeDirection = fingerDirection
            lastSwipeConfig = config
            onDone(swipeResult)
        }

        override fun dispatchTap(
            xFraction: Float,
            yFraction: Float,
            durationMs: Long,
            onDone: (ActionExecutionResult) -> Unit,
        ) {
            onDone(ActionExecutionResult.Completed(ExecutionMethod.DISPATCH_GESTURE, "Tap"))
        }

        override fun performGlobalNavigation(globalActionId: Int, label: String): ActionExecutionResult {
            return ActionExecutionResult.Completed(ExecutionMethod.GLOBAL_ACTION, label)
        }
    }

    @Test
    fun `execute returns Unavailable when service host is not attached`() {
        val repo = EventLogRepository(wallClock = { 1_000L }, monotonicClock = { 100L })
        val executor = AccessibilityActionExecutor(logRepository = repo, clock = { 1_000L })

        var captured: ActionExecutionResult? = null
        executor.execute(UecAction.Scroll(Direction.DOWN)) { captured = it }

        assertTrue(captured is ActionExecutionResult.Unavailable)
        assertFalse(executor.state.value.isServiceConnected)
        assertEquals(ExecutionMethod.NONE, executor.state.value.lastResultMethod)
        assertTrue(executor.state.value.lastResultLabel.contains("Unavailable"))
    }

    @Test
    fun `semantic then gesture uses semantic node first and skips gesture on success`() {
        val repo = EventLogRepository(wallClock = { 1_000L }, monotonicClock = { 100L })
        val executor = AccessibilityActionExecutor(logRepository = repo, clock = { 2_000L })
        val host = FakeActionHost()
        executor.attachHost(host)

        var captured: ActionExecutionResult? = null
        executor.execute(UecAction.Scroll(Direction.DOWN, ScrollExecutionStrategy.SEMANTIC_THEN_GESTURE)) {
            captured = it
        }

        assertEquals(1, host.semanticCalls)
        assertEquals(0, host.swipeCalls)
        assertTrue(captured is ActionExecutionResult.Completed)
        assertEquals(ExecutionMethod.SEMANTIC_NODE, captured?.method)
        assertEquals(ExecutionMethod.SEMANTIC_NODE, executor.state.value.lastResultMethod)
    }

    @Test
    fun `semantic then gesture falls back to inverted finger swipe when semantic fails`() {
        val repo = EventLogRepository(wallClock = { 1_000L }, monotonicClock = { 100L })
        val executor = AccessibilityActionExecutor(logRepository = repo, clock = { 3_000L })
        val host = FakeActionHost(
            semanticResult = ActionExecutionResult.Failed(ExecutionMethod.SEMANTIC_NODE, "No scrollable node"),
        )
        executor.attachHost(host)

        var captured: ActionExecutionResult? = null
        val customConfig = SwipeConfig(distanceFraction = 0.60f, durationMs = 320L)
        executor.execute(
            UecAction.Scroll(
                direction = Direction.DOWN,
                strategy = ScrollExecutionStrategy.SEMANTIC_THEN_GESTURE,
                swipeFallback = customConfig,
            )
        ) { captured = it }

        assertEquals(1, host.semanticCalls)
        assertEquals(1, host.swipeCalls)
        assertEquals(Direction.UP, host.lastSwipeDirection)
        assertEquals(customConfig, host.lastSwipeConfig)
        assertTrue(captured is ActionExecutionResult.Completed)
        assertEquals(ExecutionMethod.DISPATCH_GESTURE, captured?.method)
        assertFalse(executor.state.value.isGestureInFlight)
    }

    @Test
    fun `gesture only and swipe actions invoke dispatchSwipe directly`() {
        val repo = EventLogRepository(wallClock = { 1_000L }, monotonicClock = { 100L })
        val executor = AccessibilityActionExecutor(logRepository = repo, clock = { 4_000L })
        val host = FakeActionHost()
        executor.attachHost(host)

        executor.execute(UecAction.Scroll(Direction.UP, ScrollExecutionStrategy.GESTURE_ONLY))
        assertEquals(0, host.semanticCalls)
        assertEquals(1, host.swipeCalls)
        assertEquals(Direction.DOWN, host.lastSwipeDirection)

        executor.execute(UecAction.Swipe(Direction.LEFT))
        assertEquals(2, host.swipeCalls)
        assertEquals(Direction.LEFT, host.lastSwipeDirection)
    }

    @Test
    fun `foreground package tracking preserves last external package`() {
        val repo = EventLogRepository(wallClock = { 1_000L }, monotonicClock = { 100L })
        val executor = AccessibilityActionExecutor(logRepository = repo)

        executor.updateForegroundWindow("com.android.chrome", "Main", "io.github.ekansh116.uec")
        assertEquals("com.android.chrome", executor.state.value.foregroundPackage)
        assertEquals("com.android.chrome", executor.state.value.lastExternalPackage)

        executor.updateForegroundWindow("io.github.ekansh116.uec", "MainActivity", "io.github.ekansh116.uec")
        assertEquals("io.github.ekansh116.uec", executor.state.value.foregroundPackage)
        assertEquals("com.android.chrome", executor.state.value.lastExternalPackage)
    }

    @Test
    fun `stale host detach does not clear newly attached host`() {
        val repo = EventLogRepository(wallClock = { 1_000L }, monotonicClock = { 100L })
        val executor = AccessibilityActionExecutor(logRepository = repo)
        val oldHost = FakeActionHost()
        val newHost = FakeActionHost()

        executor.attachHost(oldHost)
        executor.attachHost(newHost)
        executor.detachHost(oldHost)

        assertTrue(executor.state.value.isServiceConnected)
        executor.detachHost(newHost)
        assertFalse(executor.state.value.isServiceConnected)
    }

    @Test
    fun `all four core gestures execute with accurate directions for semantic and swipe modes`() {
        val repo = EventLogRepository(wallClock = { 1_000L }, monotonicClock = { 100L })
        val executor = AccessibilityActionExecutor(logRepository = repo)
        val recordedSemantic = mutableListOf<Direction>()
        val recordedSwipes = mutableListOf<Direction>()

        executor.attachHost(object : AccessibilityActionHost {
            override fun performSemanticScroll(direction: Direction): ActionExecutionResult {
                recordedSemantic += direction
                return ActionExecutionResult.Completed(ExecutionMethod.SEMANTIC_NODE, direction.name)
            }

            override fun dispatchSwipe(
                fingerDirection: Direction,
                config: SwipeConfig,
                onDone: (ActionExecutionResult) -> Unit,
            ) {
                recordedSwipes += fingerDirection
                onDone(ActionExecutionResult.Completed(ExecutionMethod.DISPATCH_GESTURE, fingerDirection.name))
            }

            override fun dispatchTap(
                xFraction: Float,
                yFraction: Float,
                durationMs: Long,
                onDone: (ActionExecutionResult) -> Unit,
            ) = Unit

            override fun performGlobalNavigation(globalActionId: Int, label: String): ActionExecutionResult =
                ActionExecutionResult.Completed(ExecutionMethod.GLOBAL_ACTION, label)
        })

        executor.execute(UecAction.Scroll(Direction.UP))
        executor.execute(UecAction.Scroll(Direction.DOWN))
        executor.execute(UecAction.Swipe(Direction.LEFT))
        executor.execute(UecAction.Swipe(Direction.RIGHT))

        assertEquals(listOf(Direction.UP, Direction.DOWN), recordedSemantic)
        assertEquals(listOf(Direction.LEFT, Direction.RIGHT), recordedSwipes)
    }
}
