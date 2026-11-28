package io.github.ekansh116.uec.input

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import android.view.KeyEvent
import io.github.ekansh116.uec.diagnostics.EventLogRepository
import io.github.ekansh116.uec.diagnostics.EventSource

/**
 * Observational receiver registered with [android.media.session.MediaSession] for Android
 * `ACTION_MEDIA_BUTTON` fallback deliveries.
 *
 * Security boundary: broadcasts arriving at an exported `MEDIA_BUTTON` receiver can be sent by
 * untrusted third-party apps because Android `system_server` does not hold app signature
 * permissions. Therefore this receiver records diagnostic observations only and never forwards
 * unauthenticated broadcasts to [DiagnosticMediaService] or gesture mapping execution; live
 * earbud inputs flow directly through [android.media.session.MediaSession.Callback].
 */
class DiagnosticMediaButtonReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action
        Log.i(TAG, "[STAGE 1: RECEIVER_ON_RECEIVE] action=$action, serviceRunning=${DiagnosticMediaService.status.value.serviceRunning}")
        if (action != Intent.ACTION_MEDIA_BUTTON) return

        val logRepository = EventLogRepository.shared
        val keyEvent = extractKeyEvent(intent)
        if (keyEvent != null) {
            val meta = KeyEventFormatter.toMetadata(keyEvent)
            val details = KeyEventFormatter.formatDetails(meta)
            Log.i(
                TAG,
                "[STAGE 1: RECEIVER_KEY_EVENT] ${KeyEventFormatter.formatSummary(meta)} | $details " +
                    "(diagnostic only; broadcast forwarding disabled)",
            )
            logRepository.record(
                source = EventSource.MEDIA_BUTTON_RECEIVER,
                summary = "[STAGE 1: Receiver] ${KeyEventFormatter.formatSummary(meta)}",
                details = "diagnostic-only (not forwarded to mappings); $details",
                keyMetadata = meta,
            )
        } else {
            val extras = intent.extras?.keySet()?.joinToString() ?: "none"
            Log.w(TAG, "[STAGE 1: RECEIVER_NO_KEY_EVENT] extras=$extras")
            logRepository.record(
                source = EventSource.MEDIA_BUTTON_RECEIVER,
                summary = "[STAGE 1: Receiver] ACTION_MEDIA_BUTTON without EXTRA_KEY_EVENT",
                details = "diagnostic-only; extras=$extras",
            )
        }
    }

    @Suppress("DEPRECATION")
    private fun extractKeyEvent(intent: Intent): KeyEvent? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(Intent.EXTRA_KEY_EVENT, KeyEvent::class.java)
        } else {
            intent.getParcelableExtra(Intent.EXTRA_KEY_EVENT)
        }
    }

    companion object {
        private const val TAG = "UEC_PIPE"
        internal const val ALLOWS_UNAUTHENTICATED_FORWARDING = false
    }
}
