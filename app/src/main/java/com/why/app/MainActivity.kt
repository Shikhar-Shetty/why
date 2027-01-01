package com.why.app

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.why.app.ui.main.MainScreen
import com.why.app.ui.main.MainViewModel
import com.why.app.ui.theme.WhyTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )

        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            LaunchedEffect(uiState.settings.isDarkTheme) {
                val barStyle = if (uiState.settings.isDarkTheme) {
                    SystemBarStyle.dark(Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                }
                enableEdgeToEdge(
                    statusBarStyle = barStyle,
                    navigationBarStyle = barStyle,
                )
            }

            WhyTheme(darkTheme = uiState.settings.isDarkTheme) {
                MainScreen(
                    uiState = uiState,
                    onSelectTab = viewModel::selectTab,
                    onOpenAccessibilitySettings = viewModel::openAccessibilitySettings,
                    onSearchQueryChange = viewModel::onSearchQueryChange,
                    onToggleAppMonitored = { app ->
                        viewModel.toggleAppMonitored(
                            packageName = app.packageName,
                            displayName = app.displayName,
                            currentlyMonitored = app.isMonitored,
                        )
                    },
                    onRefreshApps = viewModel::refreshInstalledApps,
                    onToggleTheme = viewModel::toggleTheme,
                    onUpdateInactivityReset = viewModel::updateInactivityResetMinutes,
                    onDeleteReasonLog = viewModel::deleteReasonLog,
                    onClearReasonLogs = viewModel::clearReasonLogs,
                    onOpenAddWindowDialog = viewModel::openAddWindowDialog,
                    onDismissAddWindowDialog = viewModel::dismissAddWindowDialog,
                    onWindowLabelChange = viewModel::onWindowLabelChange,
                    onWindowStartChange = viewModel::onWindowStartChange,
                    onWindowEndChange = viewModel::onWindowEndChange,
                    onWindowMaxOpensChange = viewModel::onWindowMaxOpensChange,
                    onWindowMaxDurationChange = viewModel::onWindowMaxDurationChange,
                    onSaveTimeWindow = viewModel::saveTimeWindow,
                    onToggleTimeWindow = viewModel::toggleTimeWindow,
                    onDeleteTimeWindow = viewModel::deleteTimeWindow,
                    formatWindowRange = viewModel::formatWindowRange,
                    loadAppIcon = viewModel::getAppIcon,
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshMonitoringStatus()
    }
}
