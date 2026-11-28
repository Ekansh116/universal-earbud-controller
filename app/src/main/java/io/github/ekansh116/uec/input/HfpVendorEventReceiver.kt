package io.github.ekansh116.uec.input

import android.bluetooth.BluetoothAssignedNumbers
import android.bluetooth.BluetoothHeadset
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import io.github.ekansh116.uec.diagnostics.EventLogRepository
import io.github.ekansh116.uec.diagnostics.EventSource

/**
 * Listens for standard Android HFP vendor-specific AT command broadcasts
 * ([BluetoothHeadset.ACTION_VENDOR_SPECIFIC_HEADSET_EVENT]).
 *
 * Android attaches a company-ID category to these broadcasts, so common headset
 * and chipset SIG company IDs are registered on the dynamic [IntentFilter].
 */
class HfpVendorEventReceiver(
    private val logRepository: EventLogRepository = EventLogRepository.shared,
) : BroadcastReceiver() {

    private var registered = false

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != BluetoothHeadset.ACTION_VENDOR_SPECIFIC_HEADSET_EVENT) return

        val command = intent.getStringExtra(BluetoothHeadset.EXTRA_VENDOR_SPECIFIC_HEADSET_EVENT_CMD)
            ?: "<none>"
        val cmdType = intent.getIntExtra(BluetoothHeadset.EXTRA_VENDOR_SPECIFIC_HEADSET_EVENT_CMD_TYPE, -1)
        val argsSummary = extractArgsSummary(intent)
        val categories = intent.categories?.joinToString(", ").orEmpty()

        logRepository.record(
            source = EventSource.HFP_VENDOR_AT,
            summary = "HFP AT cmd=$command type=$cmdType",
            details = "args=[$argsSummary], categories=[$categories]",
        )
    }

    fun register(context: Context) {
        if (registered) return
        val filter = IntentFilter(BluetoothHeadset.ACTION_VENDOR_SPECIFIC_HEADSET_EVENT).apply {
            COMMON_COMPANY_IDS.forEach { companyId ->
                addCategory("${BluetoothHeadset.VENDOR_SPECIFIC_HEADSET_EVENT_COMPANY_ID_CATEGORY}.$companyId")
            }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.registerReceiver(this, filter, Context.RECEIVER_EXPORTED)
        } else {
            context.registerReceiver(this, filter)
        }
        registered = true
    }

    fun unregister(context: Context) {
        if (!registered) return
        try {
            context.unregisterReceiver(this)
        } catch (iae: IllegalArgumentException) {
            logRepository.record(
                source = EventSource.SYSTEM_INFO,
                summary = "HFP receiver already unregistered",
                details = iae.message.orEmpty(),
            )
        } finally {
            registered = false
        }
    }

    @Suppress("DEPRECATION")
    private fun extractArgsSummary(intent: Intent): String {
        val raw = intent.extras?.get(BluetoothHeadset.EXTRA_VENDOR_SPECIFIC_HEADSET_EVENT_ARGS)
        return when (raw) {
            is Array<*> -> raw.joinToString(", ") { it?.toString() ?: "null" }
            is List<*> -> raw.joinToString(", ") { it?.toString() ?: "null" }
            null -> ""
            else -> raw.toString()
        }
    }

    companion object {
        // Common Bluetooth SIG Company IDs used by Android/headset OEMs for HFP AT commands.
        private val COMMON_COMPANY_IDS = listOf(
            BluetoothAssignedNumbers.GOOGLE,               // 0x00E0 (224)
            BluetoothAssignedNumbers.APPLE,                // 0x004C (76)
            BluetoothAssignedNumbers.SONY_ERICSSON,        // 0x000A (10)
            BluetoothAssignedNumbers.BOSE,                 // 0x009E (158)
            BluetoothAssignedNumbers.QUALCOMM,             // 0x001D (29)
            BluetoothAssignedNumbers.PLANTRONICS,          // 0x0055 (85)
            BluetoothAssignedNumbers.GN_NETCOM,            // 0x0067 (103, Jabra)
            BluetoothAssignedNumbers.HARMAN_INTERNATIONAL, // 0x0057 (87, JBL/Harman)
            BluetoothAssignedNumbers.MEDIATEK,             // 0x0046 (70)
            0x0075, // Samsung Electronics
            0x012D, // Sony Corporation
            0x0103, // Sennheiser
            0x005D, // Realtek
            0x00DA, // Logitech
            0x02E5, // Bestechnic (BES)
            0x038F, // Xiaomi
            0x058E, // Meta / Ray-Ban
            0x07A8, // Nothing / OEM partner IDs
        ).distinct()
    }
}
