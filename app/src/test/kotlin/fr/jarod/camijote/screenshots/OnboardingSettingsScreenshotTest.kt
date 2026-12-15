package fr.jarod.camijote.screenshots

import fr.jarod.camijote.ui.onboarding.OnboardingActions
import fr.jarod.camijote.ui.onboarding.OnboardingScreen
import fr.jarod.camijote.ui.onboarding.OnboardingUiState
import fr.jarod.camijote.ui.settings.SettingsActions
import fr.jarod.camijote.ui.settings.SettingsScreen
import fr.jarod.camijote.ui.settings.SettingsUiState
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class OnboardingSettingsScreenshotTest : ScreenshotTest() {
    private val onboardingActions = OnboardingActions({}, {}, {}, {}, {}, {}, {})
    private val settingsActions = SettingsActions({}, {}, {}, {}, {}, {}, {}, {})

    private fun onboarding(
        name: String,
        step: Int,
        granted: Boolean = false,
    ) = capture(name) {
        OnboardingScreen(OnboardingUiState(step = step), granted, { "$it min" }, onboardingActions)
    }

    @Test
    fun onboardingWelcome() = onboarding("onboarding_1_welcome", 0)

    @Test
    fun onboardingSchedules() = onboarding("onboarding_2_schedules", 1, granted = true)

    @Test
    fun onboardingReminders() = onboarding("onboarding_3_reminders", 2, granted = true)

    @Test
    fun settings() =
        capture("settings") {
            SettingsScreen(
                SettingsUiState(),
                exactAlarmsMissing = true,
                formatLead = { "$it min" },
                actions = settingsActions,
            )
        }
}
