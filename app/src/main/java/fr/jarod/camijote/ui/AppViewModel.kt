package fr.jarod.camijote.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import fr.jarod.camijote.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/** Tells the root whether to show the onboarding; `null` while the preference is still loading. */
@HiltViewModel
class AppViewModel
    @Inject
    constructor(
        settings: SettingsRepository,
    ) : ViewModel() {
        val onboardingDone: StateFlow<Boolean?> =
            settings.onboardingDone.stateIn(viewModelScope, SharingStarted.Eagerly, null)
        val dynamicColors: StateFlow<Boolean> =
            settings.settings.map { it.dynamicColors }.stateIn(viewModelScope, SharingStarted.Eagerly, false)
    }
