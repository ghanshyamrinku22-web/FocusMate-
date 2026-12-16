package com.focusmate.app.service

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.view.accessibility.AccessibilityEvent
import com.focusmate.app.ui.blocker.BlockingOverlayActivity

/**
 * Restricts only user-selected distracting apps while a FocusMate focus session is running.
 *
 * Privacy guarantee:
 * - Configured with canRetrieveWindowContent="false" in accessibility_service_config.xml.
 * - Reads only event.packageName on TYPE_WINDOW_STATE_CHANGED.
 * - Never inspects text, messages, notifications, or keystrokes of any application.
 * - Unselected apps and essential system apps are completely unaffected.
 */
class AppBlockerAccessibilityService : AccessibilityService() {

    private var lastRedirectedPackage: String? = null
    private var lastRedirectTimeMillis: Long = 0L

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null || event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            return
        }

        val currentState = FocusSessionStateHolder.state.value
        if (!currentState.isBlockingActive) {
            return
        }

        val foregroundPackage = event.packageName?.toString() ?: return

        // Never block FocusMate itself or essential Android system UI components
        if (
            foregroundPackage == packageName ||
            foregroundPackage == "com.android.systemui" ||
            foregroundPackage.startsWith("com.android.launcher")
        ) {
            return
        }

        if (currentState.blockedPackages.contains(foregroundPackage)) {
            val now = System.currentTimeMillis()
            if (foregroundPackage == lastRedirectedPackage && now - lastRedirectTimeMillis < 1200L) {
                return
            }
            lastRedirectedPackage = foregroundPackage
            lastRedirectTimeMillis = now

            FocusSessionStateHolder.incrementBlockedAttempts()

            val overlayIntent = Intent(this, BlockingOverlayActivity::class.java).apply {
                addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_CLEAR_TOP or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP
                )
                putExtra(BlockingOverlayActivity.EXTRA_BLOCKED_PACKAGE, foregroundPackage)
            }
            startActivity(overlayIntent)
        }
    }

    override fun onInterrupt() {
        // No persistent resources to release
    }
}
