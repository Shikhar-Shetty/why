package com.why.app.service

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import com.why.app.data.android.MonitoringStatusProvider
import com.why.app.data.android.WhyRuntimeController
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

/**
 * Lightweight Accessibility Service that observes foreground package changes ONLY.
 * Never reads window content, keystrokes, passwords, messages, or screenshots.
 * Contains zero session or challenge business logic.
 */
@AndroidEntryPoint
class WhyAccessibilityService : AccessibilityService() {

    @Inject
    lateinit var runtimeController: WhyRuntimeController

    @Inject
    lateinit var monitoringStatusProvider: MonitoringStatusProvider

    override fun onServiceConnected() {
        super.onServiceConnected()
        monitoringStatusProvider.setServiceConnected(true)
        runtimeController.recoverPersistedState()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event?.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val pkg = event.packageName?.toString() ?: return
        if (pkg.isBlank()) return
        runtimeController.onForegroundAppChanged(pkg)
    }

    override fun onInterrupt() {
        // No continuous feedback or polling to interrupt.
    }

    override fun onDestroy() {
        monitoringStatusProvider.setServiceConnected(false)
        super.onDestroy()
    }
}
