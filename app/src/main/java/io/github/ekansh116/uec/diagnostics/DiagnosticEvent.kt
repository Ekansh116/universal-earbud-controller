package io.github.ekansh116.uec.diagnostics

/**
 * Origin channel for a recorded diagnostic observation.
 */
enum class EventSource(val label: String, val isCapturedInput: Boolean) {
    MEDIA_SESSION_BUTTON("MediaSession.Button", isCapturedInput = true),
    MEDIA_SESSION_TRANSPORT("MediaSession.Transport", isCapturedInput = true),
    MEDIA_BUTTON_RECEIVER("MediaButton.Receiver", isCapturedInput = false),
    ACTIVITY_KEY_EVENT("Activity.KeyEvent", isCapturedInput = true),
    BT_AUDIO_DEVICE("Bluetooth.Audio", isCapturedInput = false),
    HFP_VENDOR_AT("Bluetooth.HfpVendor", isCapturedInput = true),
    BLE_GATT("Bluetooth.BleGatt", isCapturedInput = true),
    MAPPING_ENGINE("Mapping.Engine", isCapturedInput = false),
    ACCESSIBILITY_ACTION("Accessibility.Action", isCapturedInput = false),
    ACCESSIBILITY_WINDOW("Accessibility.Window", isCapturedInput = false),
    SYNTHETIC_TEST("Synthetic.Test", isCapturedInput = false),
    SYSTEM_INFO("System", isCapturedInput = false),
}

/**
 * Snapshot of raw Android KeyEvent fields preserved for hardware behavior analysis.
 */
data class KeyEventMetadata(
    val keyCode: Int,
    val keyCodeLabel: String,
    val action: Int,
    val actionLabel: String,
    val repeatCount: Int,
    val flags: Int,
    val source: Int,
    val deviceId: Int,
    val scanCode: Int,
    val downTimeMs: Long,
    val eventTimeMs: Long,
)

/**
 * Single immutable observation recorded by a diagnostic probe.
 */
data class DiagnosticEvent(
    val id: Long,
    val wallTimeMs: Long,
    val monotonicTimeMs: Long,
    val deltaFromPreviousMs: Long?,
    val source: EventSource,
    val summary: String,
    val details: String = "",
    val keyMetadata: KeyEventMetadata? = null,
    val isSynthetic: Boolean = false,
)
