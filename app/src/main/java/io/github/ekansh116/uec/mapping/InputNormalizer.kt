package io.github.ekansh116.uec.mapping

import android.view.KeyEvent

/**
 * Converts raw Android media-button [KeyEvent]s (and optional transport callbacks) into
 * deduplicated [NormalizedTrigger]s.
 *
 * Processing rules:
 * - Only fires on `ACTION_DOWN` with `repeatCount == 0` so each physical press triggers once
 *   (ignoring paired `ACTION_UP` and key-repeat callbacks).
 * - Applies a short monotonic debounce window per trigger to suppress duplicate deliveries
 *   from repeated system callbacks or receiver/session overlap without impeding human presses.
 * - Normalizes `KEYCODE_MEDIA_PLAY` and `KEYCODE_MEDIA_PAUSE` identically to [NormalizedTrigger.PLAY_OR_PAUSE].
 */
class InputNormalizer(
    private val debounceWindowMs: Long = DEFAULT_DEBOUNCE_WINDOW_MS,
    private val monotonicClock: () -> Long = { android.os.SystemClock.elapsedRealtime() },
) {
    private val lock = Any()
    private val lastAcceptedByTrigger = mutableMapOf<NormalizedTrigger, Long>()

    sealed interface NormalizationOutcome {
        data class Accepted(val trigger: NormalizedTrigger) : NormalizationOutcome
        data class Dropped(val reason: String) : NormalizationOutcome
    }

    fun evaluateKeyEvent(keyCode: Int, action: Int, repeatCount: Int): NormalizationOutcome {
        if (action != KeyEvent.ACTION_DOWN) {
            return NormalizationOutcome.Dropped("ignored action=$action (only ACTION_DOWN triggers)")
        }
        if (repeatCount != 0) {
            return NormalizationOutcome.Dropped("ignored repeatCount=$repeatCount")
        }
        val trigger = mapKeyCodeToTrigger(keyCode)
            ?: return NormalizationOutcome.Dropped("unmapped keyCode=$keyCode")

        return if (acceptIfNotDebounced(trigger) != null) {
            NormalizationOutcome.Accepted(trigger)
        } else {
            NormalizationOutcome.Dropped("debounced duplicate ${trigger.name} (<${debounceWindowMs}ms)")
        }
    }

    fun normalizeKeyEvent(keyCode: Int, action: Int, repeatCount: Int): NormalizedTrigger? =
        (evaluateKeyEvent(keyCode, action, repeatCount) as? NormalizationOutcome.Accepted)?.trigger

    fun normalizeKeyEvent(event: KeyEvent): NormalizedTrigger? =
        normalizeKeyEvent(
            keyCode = event.keyCode,
            action = event.action,
            repeatCount = event.repeatCount,
        )

    fun normalizeTransportTrigger(trigger: NormalizedTrigger): NormalizedTrigger? =
        acceptIfNotDebounced(trigger)

    fun reset() {
        synchronized(lock) {
            lastAcceptedByTrigger.clear()
        }
    }

    private fun acceptIfNotDebounced(trigger: NormalizedTrigger): NormalizedTrigger? {
        val now = monotonicClock()
        synchronized(lock) {
            val previous = lastAcceptedByTrigger[trigger]
            if (previous != null && (now - previous) in 0L until debounceWindowMs) {
                return null
            }
            lastAcceptedByTrigger[trigger] = now
            return trigger
        }
    }

    companion object {
        const val DEFAULT_DEBOUNCE_WINDOW_MS = 120L

        fun mapKeyCodeToTrigger(keyCode: Int): NormalizedTrigger? = when (keyCode) {
            KeyEvent.KEYCODE_MEDIA_NEXT -> NormalizedTrigger.NEXT
            KeyEvent.KEYCODE_MEDIA_PREVIOUS -> NormalizedTrigger.PREVIOUS
            KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE -> NormalizedTrigger.PLAY_PAUSE
            KeyEvent.KEYCODE_MEDIA_PLAY,
            KeyEvent.KEYCODE_MEDIA_PAUSE -> NormalizedTrigger.PLAY_OR_PAUSE
            else -> null
        }
    }
}
