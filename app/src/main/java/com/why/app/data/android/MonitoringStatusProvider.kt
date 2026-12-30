package com.why.app.data.android

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.provider.Settings
import com.why.app.domain.model.MonitoringStatus
import com.why.app.service.WhyAccessibilityService
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MonitoringStatusProvider @Inject constructor(
    @param:ApplicationContext private val context: Context,
) {
    private val serviceConnected = MutableStateFlow(false)
    private val _status = MutableStateFlow(computeStatus())
    val status: StateFlow<MonitoringStatus> = _status.asStateFlow()

    fun setServiceConnected(connected: Boolean) {
        serviceConnected.value = connected
        refresh()
    }

    fun refresh(): MonitoringStatus {
        val updated = computeStatus()
        _status.value = updated
        return updated
    }

    fun isAccessibilityEnabled(): Boolean {
        val expected = ComponentName(context, WhyAccessibilityService::class.java).flattenToString()
        val enabled = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
        ) ?: return false
        return enabled.split(':').any { it.equals(expected, ignoreCase = true) }
    }

    fun openAccessibilitySettings() {
        val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        runCatching { context.startActivity(intent) }
    }

    private fun computeStatus(): MonitoringStatus = when {
        !isAccessibilityEnabled() -> MonitoringStatus.PERMISSION_REQUIRED
        serviceConnected.value -> MonitoringStatus.ACTIVE
        else -> MonitoringStatus.DISCONNECTED
    }
}
