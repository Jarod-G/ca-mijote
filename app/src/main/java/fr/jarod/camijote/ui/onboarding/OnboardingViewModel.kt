package fr.jarod.camijote.ui.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import fr.jarod.camijote.domain.model.FunTone
import fr.jarod.camijote.domain.model.MealSchedule
import fr.jarod.camijote.domain.model.Settings
import fr.jarod.camijote.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class OnboardingUiState(
    val step: Int = 0,
    val settings: Settings = Settings.DEFAULT,
) {
    val isLastStep: Boolean get() = step == LAST_STEP

    companion object {
        const val LAST_STEP = 2
        const val STEP_COUNT = LAST_STEP + 1
    }
}

@HiltViewModel
class OnboardingViewModel
    @Inject
    constructor(
        private val repository: SettingsRepository,
    ) : ViewModel() {
        private val step = MutableStateFlow(0)

        val uiState: StateFlow<OnboardingUiState> =
            combine(step, repository.settings, ::OnboardingUiState)
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), OnboardingUiState())

        fun onNextClick() {
            if (step.value < OnboardingUiState.LAST_STEP) {
                step.update { it + 1 }
            } else {
                viewModelScope.launch { repository.completeOnboarding() }
            }
        }

        fun onBackClick() = step.update { (it - 1).coerceAtLeast(0) }

        fun onScheduleChange(schedule: MealSchedule) = update { it.withSchedule(schedule) }

        fun onLeadMinutesChange(minutes: Int) = update { it.copy(reminderLeadMinutes = minutes) }

        fun onToneChange(tone: FunTone) = update { it.copy(funTone = tone) }

        fun onFunEnabledChange(enabled: Boolean) = update { it.copy(funNotificationEnabled = enabled) }

        private fun update(transform: (Settings) -> Settings) {
            viewModelScope.launch { repository.update(transform) }
        }

        private companion object {
            const val STOP_TIMEOUT_MILLIS = 5_000L
        }
    }
