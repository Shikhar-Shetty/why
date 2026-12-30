package com.why.app.ui.intervention

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.why.app.data.android.InstalledAppsProvider
import com.why.app.data.android.WhyRuntimeController
import com.why.app.domain.challenge.ChallengeGenerationResult
import com.why.app.domain.model.AppSettings
import com.why.app.domain.model.ChallengeInstance
import com.why.app.domain.model.ChallengeResult
import com.why.app.domain.model.SessionState
import com.why.app.domain.repository.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class InterventionMode {
    INTENTION,
    CHALLENGE,
}

data class InterventionUiState(
    val packageName: String = "",
    val appLabel: String = "",
    val mode: InterventionMode = InterventionMode.INTENTION,
    val settings: AppSettings = AppSettings(),
    val reason: String = "",
    val durationMinutes: Int = 5,
    val customDurationText: String = "",
    val challenge: ChallengeInstance? = null,
    val challengeSubmission: String = "",
    val challengeFeedback: String? = null,
    val challengeError: String? = null,
    val isMemorySequenceVisible: Boolean = true,
    val memoryReplayToken: Int = 0,
    val isBusy: Boolean = false,
    val completed: Boolean = false,
)

@HiltViewModel
class InterventionViewModel @Inject constructor(
    private val runtimeController: WhyRuntimeController,
    private val installedAppsProvider: InstalledAppsProvider,
    private val settingsRepository: SettingsRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(InterventionUiState())
    val uiState: StateFlow<InterventionUiState> = _uiState.asStateFlow()

    fun initialize(packageName: String, mode: InterventionMode) {
        if (_uiState.value.packageName == packageName && _uiState.value.mode == mode && _uiState.value.challenge != null) {
            return
        }
        viewModelScope.launch {
            val settings = settingsRepository.getSettings()
            val label = installedAppsProvider.getAppLabel(packageName)
            _uiState.update {
                it.copy(
                    packageName = packageName,
                    appLabel = label,
                    mode = mode,
                    settings = settings,
                    challengeFeedback = null,
                    challengeError = null,
                )
            }
            if (mode == InterventionMode.CHALLENGE) {
                loadChallenge(packageName)
            }
        }
    }

    fun onReasonChange(value: String) {
        _uiState.update { it.copy(reason = value) }
    }

    fun onPresetDurationSelected(minutes: Int) {
        _uiState.update {
            it.copy(
                durationMinutes = minutes.coerceIn(
                    SessionState.MIN_DURATION_MINUTES,
                    SessionState.MAX_DURATION_MINUTES,
                ),
                customDurationText = "",
            )
        }
    }

    fun onCustomDurationChange(text: String) {
        val digitsOnly = text.filter { it.isDigit() }.take(2)
        val parsed = digitsOnly.toIntOrNull()
        _uiState.update {
            it.copy(
                customDurationText = digitsOnly,
                durationMinutes = parsed?.coerceIn(
                    SessionState.MIN_DURATION_MINUTES,
                    SessionState.MAX_DURATION_MINUTES,
                ) ?: it.durationMinutes,
            )
        }
    }

    fun onChallengeSubmissionChange(value: String) {
        _uiState.update { it.copy(challengeSubmission = value, challengeFeedback = null) }
    }

    fun hideMemorySequence() {
        _uiState.update { it.copy(isMemorySequenceVisible = false) }
    }

    fun replayMemorySequence() {
        _uiState.update {
            it.copy(
                isMemorySequenceVisible = true,
                memoryReplayToken = it.memoryReplayToken + 1,
            )
        }
    }

    fun startIntentionSession() {
        val state = _uiState.value
        val reason = state.reason.trim()
        if (reason.isEmpty() || state.isBusy) return

        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true) }
            runtimeController.startSession(
                packageName = state.packageName,
                reason = reason,
                durationMinutes = state.durationMinutes,
            )
            _uiState.update { it.copy(isBusy = false, completed = true) }
        }
    }

    fun submitChallenge() {
        val state = _uiState.value
        if (state.isBusy || state.challenge == null) return

        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, challengeFeedback = null) }
            when (
                val result = runtimeController.submitChallengeAnswer(
                    packageName = state.packageName,
                    submission = state.challengeSubmission,
                    reflectionReason = state.reason.trim(),
                    nextDurationMinutes = state.durationMinutes,
                )
            ) {
                ChallengeResult.Passed -> {
                    _uiState.update { it.copy(isBusy = false, completed = true) }
                }
                is ChallengeResult.Failed -> {
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            challengeFeedback = result.feedback,
                        )
                    }
                }
            }
        }
    }

    fun retryLoadChallenge() {
        val pkg = _uiState.value.packageName
        if (pkg.isBlank()) return
        viewModelScope.launch {
            loadChallenge(pkg)
        }
    }

    fun exitToHome() {
        runtimeController.declineAndExitHome()
        _uiState.update { it.copy(completed = true) }
    }

    private suspend fun loadChallenge(packageName: String) {
        _uiState.update { it.copy(isBusy = true, challengeError = null) }
        when (val result = runtimeController.ensureChallengeForPackage(packageName)) {
            is ChallengeGenerationResult.Success -> {
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        challenge = result.instance,
                        challengeError = null,
                        isMemorySequenceVisible = true,
                        memoryReplayToken = it.memoryReplayToken + 1,
                    )
                }
            }
            is ChallengeGenerationResult.Failure -> {
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        challenge = null,
                        challengeError = result.message,
                    )
                }
            }
        }
    }
}
