package io.github.ekansh116.uec.input

import android.view.KeyEvent
import io.github.ekansh116.uec.diagnostics.KeyEventMetadata

/**
 * Normalizes Android [KeyEvent] objects into human-readable metadata for logs and tests.
 */
object KeyEventFormatter {

    fun toMetadata(event: KeyEvent): KeyEventMetadata = KeyEventMetadata(
        keyCode = event.keyCode,
        keyCodeLabel = KeyEvent.keyCodeToString(event.keyCode),
        action = event.action,
        actionLabel = actionToLabel(event.action),
        repeatCount = event.repeatCount,
        flags = event.flags,
        source = event.source,
        deviceId = event.deviceId,
        scanCode = event.scanCode,
        downTimeMs = event.downTime,
        eventTimeMs = event.eventTime,
    )

    fun actionToLabel(action: Int): String = when (action) {
        KeyEvent.ACTION_DOWN -> "DOWN"
        KeyEvent.ACTION_UP -> "UP"
        KeyEvent.ACTION_MULTIPLE -> "MULTIPLE"
        else -> "UNKNOWN($action)"
    }

    fun formatSummary(meta: KeyEventMetadata): String {
        val repeatSuffix = if (meta.repeatCount > 0) " x${meta.repeatCount}" else ""
        return "${meta.keyCodeLabel} [${meta.actionLabel}$repeatSuffix]"
    }

    fun formatDetails(meta: KeyEventMetadata): String {
        val heldDurationMs = if (meta.action == KeyEvent.ACTION_UP && meta.eventTimeMs >= meta.downTimeMs) {
            meta.eventTimeMs - meta.downTimeMs
        } else {
            null
        }
        return buildString {
            append(
                "keyCode=${meta.keyCode}, action=${meta.actionLabel}(${meta.action}), " +
                    "repeatCount=${meta.repeatCount}, eventTime=${meta.eventTimeMs}, " +
                    "downTime=${meta.downTimeMs}, deviceId=${meta.deviceId}, " +
                    "source=0x${meta.source.toString(16)}, scanCode=${meta.scanCode}, " +
                    "flags=0x${meta.flags.toString(16)}"
            )
            if (heldDurationMs != null) {
                append(", pressDuration=${heldDurationMs}ms")
            }
        }
    }
}
