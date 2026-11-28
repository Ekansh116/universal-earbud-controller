package io.github.ekansh116.uec.mapping

import android.view.KeyEvent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class InputNormalizerTest {

    @Test
    fun `emits once on ACTION_DOWN and ignores paired ACTION_UP`() {
        var now = 1_000L
        val normalizer = InputNormalizer(debounceWindowMs = 250L, monotonicClock = { now })

        val down = normalizer.normalizeKeyEvent(KeyEvent.KEYCODE_MEDIA_NEXT, KeyEvent.ACTION_DOWN, 0)
        now += 40L
        val up = normalizer.normalizeKeyEvent(KeyEvent.KEYCODE_MEDIA_NEXT, KeyEvent.ACTION_UP, 0)

        assertEquals(NormalizedTrigger.NEXT, down)
        assertNull(up)
    }

    @Test
    fun `ignores key repeats and debounces duplicate callbacks within window`() {
        var now = 5_000L
        val normalizer = InputNormalizer(debounceWindowMs = 250L, monotonicClock = { now })

        val first = normalizer.normalizeKeyEvent(KeyEvent.KEYCODE_MEDIA_PREVIOUS, KeyEvent.ACTION_DOWN, 0)
        now += 50L
        val repeat = normalizer.normalizeKeyEvent(KeyEvent.KEYCODE_MEDIA_PREVIOUS, KeyEvent.ACTION_DOWN, 1)
        now += 50L
        val duplicateDown = normalizer.normalizeKeyEvent(KeyEvent.KEYCODE_MEDIA_PREVIOUS, KeyEvent.ACTION_DOWN, 0)
        val duplicateTransport = normalizer.normalizeTransportTrigger(NormalizedTrigger.PREVIOUS)

        assertEquals(NormalizedTrigger.PREVIOUS, first)
        assertNull(repeat)
        assertNull(duplicateDown)
        assertNull(duplicateTransport)

        now += 250L
        val afterWindow = normalizer.normalizeKeyEvent(KeyEvent.KEYCODE_MEDIA_PREVIOUS, KeyEvent.ACTION_DOWN, 0)
        assertEquals(NormalizedTrigger.PREVIOUS, afterWindow)
    }

    @Test
    fun `normalizes PLAY and PAUSE identically to PLAY_OR_PAUSE`() {
        var now = 10_000L
        val normalizer = InputNormalizer(debounceWindowMs = 250L, monotonicClock = { now })

        val play = normalizer.normalizeKeyEvent(KeyEvent.KEYCODE_MEDIA_PLAY, KeyEvent.ACTION_DOWN, 0)
        assertEquals(NormalizedTrigger.PLAY_OR_PAUSE, play)

        // Immediately receiving PAUSE within debounce window is suppressed as the same trigger group.
        now += 100L
        assertNull(normalizer.normalizeKeyEvent(KeyEvent.KEYCODE_MEDIA_PAUSE, KeyEvent.ACTION_DOWN, 0))

        now += 300L
        val pause = normalizer.normalizeKeyEvent(KeyEvent.KEYCODE_MEDIA_PAUSE, KeyEvent.ACTION_DOWN, 0)
        assertEquals(NormalizedTrigger.PLAY_OR_PAUSE, pause)
    }

    @Test
    fun `ignores unmapped keycodes`() {
        val normalizer = InputNormalizer(monotonicClock = { 1_000L })

        assertNull(normalizer.normalizeKeyEvent(KeyEvent.KEYCODE_MEDIA_STOP, KeyEvent.ACTION_DOWN, 0))
        assertNull(normalizer.normalizeKeyEvent(KeyEvent.KEYCODE_VOLUME_UP, KeyEvent.ACTION_DOWN, 0))
    }
}
