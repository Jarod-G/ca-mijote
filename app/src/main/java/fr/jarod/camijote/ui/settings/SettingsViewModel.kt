package fr.jarod.camijote.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import fr.jarod.camijote.domain.model.FunTiming
import fr.jarod.camijote.domain.model.FunTone
import fr.jarod.camijote.domain.model.MealSchedule
import fr.jarod.camijote.domain.model.Settings
import fr.jarod.camijote.domain.repository.SettingsRepository
import fr.jarod.camijote.notification.ReminderNotifier
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SettingsUiState(
    val settings: Settings = Settings.DEFAULT,
)

@HiltViewModel
class SettingsViewModel
    @Inject
    constructor(
        private val repository: SettingsRepository,
        private val notifier: ReminderNotifier,
    ) : ViewModel() {
        val uiState: StateFlow<SettingsUiState> =
            repository.settings
                .map { SettingsUiState(it) }
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), SettingsUiState())

        fun onScheduleChange(schedule: MealSchedule) = update { it.withSchedule(schedule) }

        fun onLeadMinutesChange(minutes: Int) = update { it.copy(reminderLeadMinutes = minutes) }

        fun onToneChange(tone: FunTone) = update { it.copy(funTone = tone) }

        fun onFunEnabledChange(enabled: Boolean) = update { it.copy(funNotificationEnabled = enabled) }

        fun onFunTimingChange(timing: FunTiming) = update { it.copy(funTiming = timing) }

        fun onDynamicColorsChange(enabled: Boolean) = update { it.copy(dynamicColors = enabled) }

        fun onTestNotificationClick() {
            viewModelScope.launch { notifier.postTest() }
        }

        private fun update(transform: (Settings) -> Settings) {
            viewModelScope.launch { repository.update(transform) }
        }

        private companion object {
            const val STOP_TIMEOUT_MILLIS = 5_000L
        }
    }
