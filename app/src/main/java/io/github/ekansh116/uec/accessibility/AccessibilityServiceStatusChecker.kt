package io.github.ekansh116.uec.accessibility

import android.accessibilityservice.AccessibilityServiceInfo
import android.content.ComponentName
import android.content.Context
import android.view.accessibility.AccessibilityManager

/**
 * Checks whether [UecAccessibilityService] is enabled in Android's system Accessibility
 * settings using public [AccessibilityManager] APIs.
 */
object AccessibilityServiceStatusChecker {

    fun isServiceEnabledInSettings(context: Context): Boolean {
        val am = context.getSystemService(Context.ACCESSIBILITY_SERVICE) as? AccessibilityManager
            ?: return false
        val expectedComponent = ComponentName(context, UecAccessibilityService::class.java)
        val enabledServices = am.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
        return enabledServices.any { info ->
            val svcInfo = info.resolveInfo?.serviceInfo ?: return@any false
            ComponentName(svcInfo.packageName, svcInfo.name) == expectedComponent
        }
    }
}
