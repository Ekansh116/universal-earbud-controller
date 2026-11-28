package io.github.ekansh116.uec.input

import android.view.KeyEvent
import io.github.ekansh116.uec.diagnostics.KeyEventMetadata
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class KeyEventFormatterTest {

    @Test
    fun `actionToLabel maps standard KeyEvent actions`() {
        assertEquals("DOWN", KeyEventFormatter.actionToLabel(KeyEvent.ACTION_DOWN))
        assertEquals("UP", KeyEventFormatter.actionToLabel(KeyEvent.ACTION_UP))
        assertEquals("MULTIPLE", KeyEventFormatter.actionToLabel(KeyEvent.ACTION_MULTIPLE))
        assertEquals("UNKNOWN(99)", KeyEventFormatter.actionToLabel(99))
    }

    @Test
    fun `formatSummary includes repeat count only when positive`() {
        val single = KeyEventMetadata(
            keyCode = 85,
            keyCodeLabel = "KEYCODE_MEDIA_PLAY_PAUSE",
            action = KeyEvent.ACTION_DOWN,
            actionLabel = "DOWN",
            repeatCount = 0,
            flags = 0,
            source = 0x101,
            deviceId = 4,
            scanCode = 164,
            downTimeMs = 1000L,
            eventTimeMs = 1000L,
        )
        assertEquals("KEYCODE_MEDIA_PLAY_PAUSE [DOWN]", KeyEventFormatter.formatSummary(single))

        val repeated = single.copy(repeatCount = 3)
        assertEquals("KEYCODE_MEDIA_PLAY_PAUSE [DOWN x3]", KeyEventFormatter.formatSummary(repeated))
    }

    @Test
    fun `formatDetails computes press duration on ACTION_UP`() {
        val upMeta = KeyEventMetadata(
            keyCode = 87,
            keyCodeLabel = "KEYCODE_MEDIA_NEXT",
            action = KeyEvent.ACTION_UP,
            actionLabel = "UP",
            repeatCount = 0,
            flags = 8,
            source = 0x101,
            deviceId = 7,
            scanCode = 163,
            downTimeMs = 2000L,
            eventTimeMs = 2340L,
        )

        val details = KeyEventFormatter.formatDetails(upMeta)
        assertTrue(details.contains("deviceId=7"))
        assertTrue(details.contains("scanCode=163"))
        assertTrue(details.contains("pressDuration=340ms"))
    }
}
