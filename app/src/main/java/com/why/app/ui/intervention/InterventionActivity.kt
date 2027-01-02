package com.why.app.ui.intervention

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalFocusManager
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.why.app.ui.theme.WhyTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class InterventionActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )

        val packageName = intent.getStringExtra(EXTRA_PACKAGE_NAME).orEmpty()
        val modeName = intent.getStringExtra(EXTRA_MODE) ?: InterventionMode.INTENTION.name
        val mode = runCatching { InterventionMode.valueOf(modeName) }
            .getOrDefault(InterventionMode.INTENTION)

        if (packageName.isBlank()) {
            finish()
            return
        }

        setContent {
            val viewModel: InterventionViewModel = hiltViewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val focusManager = LocalFocusManager.current

            LaunchedEffect(packageName, mode) {
                focusManager.clearFocus(force = true)
                WindowInsetsControllerCompat(window, window.decorView)
                    .hide(WindowInsetsCompat.Type.ime())
                viewModel.initialize(packageName, mode)
            }

            LaunchedEffect(uiState.completed) {
                if (uiState.completed) {
                    finishAndRemoveTask()
                }
            }

            LaunchedEffect(Unit) {
                onBackPressedDispatcher.addCallback(
                    this@InterventionActivity,
                    object : OnBackPressedCallback(true) {
                        override fun handleOnBackPressed() {
                            viewModel.exitToHome()
                        }
                    },
                )
            }

            WhyTheme(darkTheme = uiState.settings.isDarkTheme) {
                InterventionScreen(
                    uiState = uiState,
                    onReasonChange = viewModel::onReasonChange,
                    onPresetDurationSelected = viewModel::onPresetDurationSelected,
                    onCustomDurationChange = viewModel::onCustomDurationChange,
                    onChallengeSubmissionChange = viewModel::onChallengeSubmissionChange,
                    onHideMemorySequence = viewModel::hideMemorySequence,
                    onReplayMemorySequence = viewModel::replayMemorySequence,
                    onStartSession = viewModel::startIntentionSession,
                    onSubmitChallenge = viewModel::submitChallenge,
                    onRetryLoadChallenge = viewModel::retryLoadChallenge,
                    onExitHome = viewModel::exitToHome,
                )
            }
        }
    }

    companion object {
        private const val EXTRA_PACKAGE_NAME = "extra_package_name"
        private const val EXTRA_MODE = "extra_mode"

        fun createIntentionIntent(context: Context, packageName: String): Intent =
            Intent(context, InterventionActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(EXTRA_PACKAGE_NAME, packageName)
                putExtra(EXTRA_MODE, InterventionMode.INTENTION.name)
            }

        fun createChallengeIntent(context: Context, packageName: String): Intent =
            Intent(context, InterventionActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(EXTRA_PACKAGE_NAME, packageName)
                putExtra(EXTRA_MODE, InterventionMode.CHALLENGE.name)
            }

        fun createBlockedIntent(context: Context, packageName: String): Intent =
            Intent(context, InterventionActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(EXTRA_PACKAGE_NAME, packageName)
                putExtra(EXTRA_MODE, InterventionMode.BLOCKED.name)
            }
    }
}
