package com.why.app

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.why.app.ui.home.HomeScreen
import com.why.app.ui.home.HomeViewModel
import com.why.app.ui.theme.WhyTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )

        setContent {
            val viewModel: HomeViewModel = hiltViewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            LaunchedEffect(uiState.isDarkTheme) {
                val barStyle = if (uiState.isDarkTheme) {
                    SystemBarStyle.dark(Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                }
                enableEdgeToEdge(
                    statusBarStyle = barStyle,
                    navigationBarStyle = barStyle,
                )
            }

            WhyTheme(darkTheme = uiState.isDarkTheme) {
                HomeScreen(
                    uiState = uiState,
                    onToggleTheme = viewModel::toggleTheme,
                    onDraftTitleChange = viewModel::onDraftTitleChange,
                    onAddEntryClick = viewModel::openAddDialog,
                    onDismissDialog = viewModel::dismissAddDialog,
                    onSubmitDraft = viewModel::submitDraft,
                    onToggleArchived = { entry ->
                        viewModel.toggleArchived(entry.id, entry.isArchived)
                    },
                    onDeleteEntry = { entry ->
                        viewModel.deleteEntry(entry.id)
                    },
                )
            }
        }
    }
}
