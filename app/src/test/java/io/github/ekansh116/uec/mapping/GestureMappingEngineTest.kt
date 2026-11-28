package io.github.ekansh116.uec.mapping

import android.view.KeyEvent
import io.github.ekansh116.uec.action.AccessibilityActionExecutor
import io.github.ekansh116.uec.action.AccessibilityActionHost
import io.github.ekansh116.uec.action.ActionExecutionResult
import io.github.ekansh116.uec.action.Direction
import io.github.ekansh116.uec.action.ExecutionMethod
import io.github.ekansh116.uec.action.SwipeConfig
import io.github.ekansh116.uec.diagnostics.EventLogRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GestureMappingEngineTest {

    private class RecordingActionHost : AccessibilityActionHost {
        val scrollDirections = mutableListOf<Direction>()
        val swipeDirections = mutableListOf<Direction>()
        val globalLabels = mutableListOf<String>()

        override fun performSemanticScroll(direction: Direction): ActionExecutionResult {
            scrollDirections += direction
            return ActionExecutionResult.Completed(ExecutionMethod.SEMANTIC_NODE, direction.name)
        }

        override fun dispatchSwipe(
            fingerDirection: Direction,
            config: SwipeConfig,
            onDone: (ActionExecutionResult) -> Unit,
        ) {
            swipeDirections += fingerDirection
            onDone(ActionExecutionResult.Completed(ExecutionMethod.DISPATCH_GESTURE, fingerDirection.name))
        }

        override fun dispatchTap(
            xFraction: Float,
            yFraction: Float,
            durationMs: Long,
            onDone: (ActionExecutionResult) -> Unit,
        ) = Unit

        override fun performGlobalNavigation(globalActionId: Int, label: String): ActionExecutionResult {
            globalLabels += label
            return ActionExecutionResult.Completed(ExecutionMethod.GLOBAL_ACTION, label)
        }
    }

    private data class Harness(
        val engine: GestureMappingEngine,
        val mappingRepo: MappingRepository,
        val host: RecordingActionHost,
        val logRepo: EventLogRepository,
        val executor: AccessibilityActionExecutor,
    )

    private fun createHarness(
        debounceWindowMs: Long = 250L,
        clockMs: () -> Long = { 1_000L },
    ): Harness {
        val logRepo = EventLogRepository(wallClock = clockMs, monotonicClock = clockMs)
        val executor = AccessibilityActionExecutor(logRepository = logRepo, clock = clockMs)
        val host = RecordingActionHost()
        executor.attachHost(host)

        val mappingRepo = MappingRepository(InMemoryMappingStorage())
        val normalizer = InputNormalizer(debounceWindowMs = debounceWindowMs, monotonicClock = clockMs)
        val engine = GestureMappingEngine(
            inputNormalizer = normalizer,
            mappingRepository = mappingRepo,
            actionExecutor = executor,
            logRepository = logRepo,
        )
        return Harness(engine, mappingRepo, host, logRepo, executor)
    }

    @Test
    fun `default mappings dispatch NEXT to Scroll Down and PREVIOUS to Scroll Up once per DOWN-UP pair`() {
        var now = 1_000L
        val (engine, _, host) = createHarness { now }

        assertTrue(engine.onMediaKeyEvent(KeyEvent.KEYCODE_MEDIA_NEXT, KeyEvent.ACTION_DOWN))
        now += 30L
        assertFalse(engine.onMediaKeyEvent(KeyEvent.KEYCODE_MEDIA_NEXT, KeyEvent.ACTION_UP))

        now += 300L
        assertTrue(engine.onMediaKeyEvent(KeyEvent.KEYCODE_MEDIA_PREVIOUS, KeyEvent.ACTION_DOWN))
        now += 30L
        assertFalse(engine.onMediaKeyEvent(KeyEvent.KEYCODE_MEDIA_PREVIOUS, KeyEvent.ACTION_UP))

        assertEquals(listOf(Direction.DOWN, Direction.UP), host.scrollDirections)
    }

    @Test
    fun `PLAY_PAUSE, PLAY, PAUSE, and unconfigured events trigger no action by default`() {
        var now = 1_000L
        val (engine, _, host) = createHarness { now }

        assertFalse(engine.onMediaKeyEvent(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE, KeyEvent.ACTION_DOWN))
        now += 300L
        assertFalse(engine.onMediaKeyEvent(KeyEvent.KEYCODE_MEDIA_PLAY, KeyEvent.ACTION_DOWN))
        now += 300L
        assertFalse(engine.onMediaKeyEvent(KeyEvent.KEYCODE_MEDIA_PAUSE, KeyEvent.ACTION_DOWN))
        now += 300L
        assertFalse(engine.onMediaKeyEvent(KeyEvent.KEYCODE_MEDIA_STOP, KeyEvent.ACTION_DOWN))

        assertTrue(host.scrollDirections.isEmpty())
        assertTrue(host.swipeDirections.isEmpty())
        assertTrue(host.globalLabels.isEmpty())
    }

    @Test
    fun `disabling master switch suppresses all mapped actions`() {
        var now = 1_000L
        val (engine, repo, host) = createHarness { now }
        repo.setMappingEnabled(false)

        assertFalse(engine.onMediaKeyEvent(KeyEvent.KEYCODE_MEDIA_NEXT, KeyEvent.ACTION_DOWN))
        now += 300L
        assertFalse(engine.onMediaKeyEvent(KeyEvent.KEYCODE_MEDIA_PREVIOUS, KeyEvent.ACTION_DOWN))

        assertTrue(host.scrollDirections.isEmpty())
    }

    @Test
    fun `user mapping changes dispatch configured actions and resetDefaults restores defaults`() {
        var now = 1_000L
        val (engine, repo, host) = createHarness { now }

        repo.setMapping(NormalizedTrigger.PLAY_PAUSE, MappedActionType.SWIPE_LEFT)
        repo.setMapping(NormalizedTrigger.PLAY_OR_PAUSE, MappedActionType.GLOBAL_BACK)

        assertTrue(engine.onMediaKeyEvent(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE, KeyEvent.ACTION_DOWN))
        now += 300L
        assertTrue(engine.onMediaKeyEvent(KeyEvent.KEYCODE_MEDIA_PLAY, KeyEvent.ACTION_DOWN))

        assertEquals(listOf(Direction.LEFT), host.swipeDirections)
        assertEquals(listOf("Back"), host.globalLabels)

        repo.resetDefaults()
        now += 300L
        assertFalse(engine.onMediaKeyEvent(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE, KeyEvent.ACTION_DOWN))
        assertEquals(MappedActionType.SCROLL_DOWN, repo.configuration.value.actionFor(NormalizedTrigger.NEXT))
        assertEquals(MappedActionType.SCROLL_UP, repo.configuration.value.actionFor(NormalizedTrigger.PREVIOUS))
    }

    @Test
    fun `transport callback shares debounce window with media key event`() {
        var now = 1_000L
        val (engine, _, host) = createHarness { now }

        assertTrue(engine.onMediaKeyEvent(KeyEvent.KEYCODE_MEDIA_NEXT, KeyEvent.ACTION_DOWN))
        now += 20L
        assertFalse(engine.onTransportCommand(NormalizedTrigger.NEXT))

        assertEquals(listOf(Direction.DOWN), host.scrollDirections)
    }

    @Test
    fun `every MappedActionType executes accurately and live mapping updates apply immediately`() {
        var now = 1_000L
        val harness = createHarness(debounceWindowMs = InputNormalizer.DEFAULT_DEBOUNCE_WINDOW_MS) { now }
        val (engine, repo, host) = harness

        // Test every MappedActionType individually on NEXT without restarting the engine.
        repo.setMapping(NormalizedTrigger.NEXT, MappedActionType.SCROLL_DOWN)
        assertTrue(engine.onMediaKeyEvent(KeyEvent.KEYCODE_MEDIA_NEXT, KeyEvent.ACTION_DOWN))
        now += 200L

        repo.setMapping(NormalizedTrigger.NEXT, MappedActionType.SCROLL_UP)
        assertTrue(engine.onMediaKeyEvent(KeyEvent.KEYCODE_MEDIA_NEXT, KeyEvent.ACTION_DOWN))
        now += 200L

        repo.setMapping(NormalizedTrigger.NEXT, MappedActionType.SWIPE_LEFT)
        assertTrue(engine.onMediaKeyEvent(KeyEvent.KEYCODE_MEDIA_NEXT, KeyEvent.ACTION_DOWN))
        now += 200L

        repo.setMapping(NormalizedTrigger.NEXT, MappedActionType.SWIPE_RIGHT)
        assertTrue(engine.onMediaKeyEvent(KeyEvent.KEYCODE_MEDIA_NEXT, KeyEvent.ACTION_DOWN))
        now += 200L

        repo.setMapping(NormalizedTrigger.NEXT, MappedActionType.GLOBAL_BACK)
        assertTrue(engine.onMediaKeyEvent(KeyEvent.KEYCODE_MEDIA_NEXT, KeyEvent.ACTION_DOWN))
        now += 200L

        repo.setMapping(NormalizedTrigger.NEXT, MappedActionType.NONE)
        assertFalse(engine.onMediaKeyEvent(KeyEvent.KEYCODE_MEDIA_NEXT, KeyEvent.ACTION_DOWN))

        assertEquals(listOf(Direction.DOWN, Direction.UP), host.scrollDirections)
        assertEquals(listOf(Direction.LEFT, Direction.RIGHT), host.swipeDirections)
        assertEquals(listOf("Back"), host.globalLabels)
    }

    @Test
    fun `repeatCount greater than zero and ACTION_UP never trigger extra executions`() {
        var now = 1_000L
        val harness = createHarness(debounceWindowMs = 0L) { now }
        val (engine, _, host) = harness

        assertTrue(engine.onMediaKeyEvent(KeyEvent.KEYCODE_MEDIA_NEXT, KeyEvent.ACTION_DOWN, repeatCount = 0))
        now += 10L
        assertFalse(engine.onMediaKeyEvent(KeyEvent.KEYCODE_MEDIA_NEXT, KeyEvent.ACTION_DOWN, repeatCount = 1))
        now += 10L
        assertFalse(engine.onMediaKeyEvent(KeyEvent.KEYCODE_MEDIA_NEXT, KeyEvent.ACTION_UP, repeatCount = 0))

        assertEquals(listOf(Direction.DOWN), host.scrollDirections)
    }

    @Test
    fun `default 120ms debounce suppresses rapid duplicate but accepts deliberate next tap`() {
        var now = 1_000L
        val harness = createHarness(debounceWindowMs = InputNormalizer.DEFAULT_DEBOUNCE_WINDOW_MS) { now }
        val (engine, _, host) = harness

        assertTrue(engine.onMediaKeyEvent(KeyEvent.KEYCODE_MEDIA_NEXT, KeyEvent.ACTION_DOWN))
        now += 50L
        assertFalse(engine.onMediaKeyEvent(KeyEvent.KEYCODE_MEDIA_NEXT, KeyEvent.ACTION_DOWN))
        now += 130L
        assertTrue(engine.onMediaKeyEvent(KeyEvent.KEYCODE_MEDIA_NEXT, KeyEvent.ACTION_DOWN))

        assertEquals(listOf(Direction.DOWN, Direction.DOWN), host.scrollDirections)
    }

    @Test
    fun `traceId correlates engine normalization, mapping resolution, and executor completion logs`() {
        var now = 1_000L
        val harness = createHarness { now }
        val (engine, _, _, logRepo, executor) = harness

        assertTrue(engine.onMediaKeyEvent(KeyEvent.KEYCODE_MEDIA_NEXT, KeyEvent.ACTION_DOWN))
        now += 300L
        assertTrue(engine.onMediaKeyEvent(KeyEvent.KEYCODE_MEDIA_PREVIOUS, KeyEvent.ACTION_DOWN))

        val summaries = logRepo.events.value.map { it.summary }
        val regex = Regex("""^\[id=(\d+)] (Normalized|Resolved|Request|Result):""")
        val groupedIds = summaries.mapNotNull { line ->
            regex.find(line)?.let { match -> match.groupValues[1].toLong() to match.groupValues[2] }
        }.groupBy({ it.first }, { it.second })

        assertEquals(2, groupedIds.size)
        groupedIds.values.forEach { stages ->
            assertEquals(setOf("Normalized", "Resolved", "Request", "Result"), stages.toSet())
        }
        assertTrue(executor.state.value.lastResultLabel.startsWith("[id="))
    }
}
