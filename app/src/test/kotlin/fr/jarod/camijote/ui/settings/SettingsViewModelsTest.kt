package fr.jarod.camijote.ui.settings

import app.cash.turbine.test
import fr.jarod.camijote.domain.model.FunTiming
import fr.jarod.camijote.domain.model.FunTone
import fr.jarod.camijote.domain.model.MealSlot
import fr.jarod.camijote.notification.ReminderNotifier
import fr.jarod.camijote.testing.FakeSettingsRepository
import fr.jarod.camijote.testing.MainDispatcherRule
import fr.jarod.camijote.ui.onboarding.OnboardingViewModel
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class SettingsViewModelsTest {
    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    private val repository = FakeSettingsRepository()
    private val notifier = mockk<ReminderNotifier>(relaxed = true)

    @Test
    fun `settings screen changes are persisted and exposed`() =
        runTest {
            val viewModel = SettingsViewModel(repository, notifier)
            viewModel.uiState.test {
                viewModel.onLeadMinutesChange(30)
                viewModel.onToneChange(FunTone.CHEF)
                viewModel.onFunTimingChange(FunTiming.RIGHT_AFTER_MENU)
                viewModel.onFunEnabledChange(false)
                val settings = expectMostRecentItem().settings
                assertEquals(30, settings.reminderLeadMinutes)
                assertEquals(FunTone.CHEF, settings.funTone)
                assertEquals(FunTiming.RIGHT_AFTER_MENU, settings.funTiming)
                assertFalse(settings.funNotificationEnabled)
            }
        }

    @Test
    fun `schedule change touches only its slot`() =
        runTest {
            val viewModel = SettingsViewModel(repository, notifier)
            viewModel.uiState.test {
                val snack = checkNotNull(expectMostRecentItem().settings.scheduleOf(MealSlot.SNACK))
                viewModel.onScheduleChange(snack.copy(enabled = true))
                val settings = expectMostRecentItem().settings
                assertTrue(settings.scheduleOf(MealSlot.SNACK)?.enabled == true)
                assertTrue(settings.scheduleOf(MealSlot.LUNCH)?.enabled == true)
            }
        }

    @Test
    fun `test notification button posts a notification`() =
        runTest {
            SettingsViewModel(repository, notifier).onTestNotificationClick()
            coVerify { notifier.postTest() }
        }

    @Test
    fun `onboarding walks through the three steps then completes`() =
        runTest {
            val viewModel = OnboardingViewModel(repository)
            viewModel.uiState.test {
                assertEquals(0, expectMostRecentItem().step)
                viewModel.onNextClick()
                viewModel.onNextClick()
                val last = expectMostRecentItem()
                assertEquals(2, last.step)
                assertTrue(last.isLastStep)
                viewModel.onNextClick()
                assertTrue(repository.onboardingDone.first())
            }
        }

    @Test
    fun `onboarding back never goes below the first step`() =
        runTest {
            val viewModel = OnboardingViewModel(repository)
            viewModel.uiState.test {
                viewModel.onBackClick()
                assertEquals(0, expectMostRecentItem().step)
            }
        }

    @Test
    fun `onboarding choices are saved in the settings`() =
        runTest {
            val viewModel = OnboardingViewModel(repository)
            viewModel.uiState.test {
                viewModel.onLeadMinutesChange(90)
                viewModel.onToneChange(FunTone.DRAMATIQUE)
                assertEquals(90, expectMostRecentItem().settings.reminderLeadMinutes)
                assertEquals(FunTone.DRAMATIQUE, repository.settings.first().funTone)
            }
        }
}
