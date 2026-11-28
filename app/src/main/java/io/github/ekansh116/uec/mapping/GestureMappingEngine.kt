package io.github.ekansh116.uec.mapping

import android.util.Log
import android.view.KeyEvent
import io.github.ekansh116.uec.action.AccessibilityActionExecutor
import io.github.ekansh116.uec.action.SwipeConfig
import io.github.ekansh116.uec.diagnostics.EventLogRepository
import io.github.ekansh116.uec.diagnostics.EventSource
import io.github.ekansh116.uec.diagnostics.TraceIdGenerator
import io.github.ekansh116.uec.input.KeyEventFormatter

/**
 * Connects normalized earbud triggers from [InputNormalizer] to user-configured actions
 * in [MappingRepository] and dispatches them through [AccessibilityActionExecutor].
 *
 * Emits a unique `traceId` per incoming event so every step from raw `KeyEvent` through
 * mapping lookup and final gesture result can be correlated unambiguously.
 */
class GestureMappingEngine(
    private val inputNormalizer: InputNormalizer = InputNormalizer(),
    private val mappingRepository: MappingRepository,
    private val actionExecutor: AccessibilityActionExecutor = AccessibilityActionExecutor.shared,
    private val logRepository: EventLogRepository = EventLogRepository.shared,
    private val swipeConfigProvider: () -> SwipeConfig = { SwipeConfig() },
) {

    fun onMediaKeyEvent(event: KeyEvent): Boolean =
        onMediaKeyEvent(
            keyCode = event.keyCode,
            action = event.action,
            repeatCount = event.repeatCount,
            eventTimeMs = event.eventTime,
            deviceId = event.deviceId,
            source = event.source,
        )

    fun onMediaKeyEvent(
        keyCode: Int,
        action: Int,
        repeatCount: Int = 0,
        eventTimeMs: Long = 0L,
        deviceId: Int = -1,
        source: Int = 0,
    ): Boolean {
        val traceId = TraceIdGenerator.nextId()
        val keyLabel = safeKeyCodeToString(keyCode)
        val actionLabel = KeyEventFormatter.actionToLabel(action)

        traceLog(
            traceId,
            "RAW_INPUT: $keyLabel($keyCode) action=$actionLabel($action) repeat=$repeatCount " +
                "eventTime=$eventTimeMs deviceId=$deviceId source=0x${source.toString(16)}",
        )

        return when (val outcome = inputNormalizer.evaluateKeyEvent(keyCode, action, repeatCount)) {
            is InputNormalizer.NormalizationOutcome.Dropped -> {
                traceLog(traceId, "NORMALIZED: DROPPED (${outcome.reason})")
                false
            }
            is InputNormalizer.NormalizationOutcome.Accepted -> {
                traceLog(traceId, "NORMALIZED: ${outcome.trigger.name}")
                logRepository.record(
                    source = EventSource.MAPPING_ENGINE,
                    summary = "[id=$traceId] Normalized: ${outcome.trigger.name}",
                    details = "raw=$keyLabel($keyCode) $actionLabel",
                )
                dispatchTrigger(traceId, outcome.trigger)
            }
        }
    }

    fun onTransportCommand(trigger: NormalizedTrigger): Boolean {
        val traceId = TraceIdGenerator.nextId()
        traceLog(traceId, "RAW_INPUT: TRANSPORT_${trigger.name}")
        val accepted = inputNormalizer.normalizeTransportTrigger(trigger)
        if (accepted == null) {
            traceLog(traceId, "NORMALIZED: DROPPED (debounced transport ${trigger.name})")
            return false
        }
        traceLog(traceId, "NORMALIZED: ${accepted.name} (from transport callback)")
        logRepository.record(
            source = EventSource.MAPPING_ENGINE,
            summary = "[id=$traceId] Normalized: ${accepted.name} (transport)",
        )
        return dispatchTrigger(traceId, accepted)
    }

    private fun dispatchTrigger(traceId: Long, trigger: NormalizedTrigger): Boolean {
        val config = mappingRepository.currentSnapshot()
        val mappingSnapshotText = NormalizedTrigger.entries.joinToString(", ") {
            "${it.name}->${config.actionFor(it).name}"
        }
        traceLog(traceId, "MAPPING: enabled=${config.isEnabled} | [$mappingSnapshotText]")

        if (!config.isEnabled) {
            traceLog(traceId, "RESOLVED_ACTION: NONE (master switch disabled)")
            logRepository.record(
                source = EventSource.MAPPING_ENGINE,
                summary = "[id=$traceId] Resolved: Ignored (mapping disabled)",
            )
            return false
        }

        val mappedAction = config.actionFor(trigger)
        val uecAction = mappedAction.toUecAction(swipeConfigProvider())
        traceLog(traceId, "RESOLVED_ACTION: ${mappedAction.name} (${mappedAction.label})")

        if (uecAction == null) {
            traceLog(traceId, "RESULT: NO_ACTION (${trigger.name} mapped to Disabled)")
            logRepository.record(
                source = EventSource.MAPPING_ENGINE,
                summary = "[id=$traceId] Resolved: ${trigger.name} -> Disabled (no action)",
            )
            return false
        }

        logRepository.record(
            source = EventSource.MAPPING_ENGINE,
            summary = "[id=$traceId] Resolved: ${trigger.name} -> ${mappedAction.label}",
            details = "config=[$mappingSnapshotText]",
        )
        actionExecutor.execute(uecAction, traceId = traceId)
        return true
    }

    private fun safeKeyCodeToString(keyCode: Int): String = try {
        KeyEvent.keyCodeToString(keyCode)
    } catch (_: RuntimeException) {
        "KEYCODE($keyCode)"
    }

    private fun traceLog(traceId: Long, line: String) {
        try {
            Log.i(TAG, "[UEC_TRACE][id=$traceId] $line")
        } catch (_: RuntimeException) {
            // Android Log stub in pure JVM unit tests.
        }
    }

    companion object {
        private const val TAG = "UEC_TRACE"
    }
}
