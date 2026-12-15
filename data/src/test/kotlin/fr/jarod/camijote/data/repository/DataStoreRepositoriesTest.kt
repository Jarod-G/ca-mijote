package fr.jarod.camijote.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import fr.jarod.camijote.domain.model.FunTone
import fr.jarod.camijote.domain.model.MealSlot
import fr.jarod.camijote.domain.model.Settings
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalTime

class DataStoreRepositoriesTest {
    private fun dataStore(): DataStore<Preferences> = InMemoryPreferencesDataStore()

    @Test
    fun `settings default to the specified values`() =
        runTest {
            val settings = DataStoreSettingsRepository(dataStore()).settings.first()
            assertEquals(Settings.DEFAULT, settings)
            assertEquals(LocalTime.of(12, 30), settings.scheduleOf(MealSlot.LUNCH)?.weekdayTime)
            assertFalse(settings.scheduleOf(MealSlot.SNACK)?.enabled ?: true)
        }

    @Test
    fun `updated settings are persisted across repository instances`() =
        runTest {
            val store = dataStore()
            DataStoreSettingsRepository(store).update {
                it.copy(reminderLeadMinutes = 30, funTone = FunTone.CHEF, funNotificationEnabled = false)
            }
            val reloaded = DataStoreSettingsRepository(store).settings.first()
            assertEquals(30, reloaded.reminderLeadMinutes)
            assertEquals(FunTone.CHEF, reloaded.funTone)
            assertFalse(reloaded.funNotificationEnabled)
        }

    @Test
    fun `schedule changes are persisted`() =
        runTest {
            val repository = DataStoreSettingsRepository(dataStore())
            repository.update { settings ->
                settings.copy(
                    schedules =
                        settings.schedules.map {
                            if (it.slot ==
                                MealSlot.SNACK
                            ) {
                                it.copy(enabled = true, weekdayTime = LocalTime.of(17, 0))
                            } else {
                                it
                            }
                        },
                )
            }
            val snack = repository.settings.first().scheduleOf(MealSlot.SNACK)
            assertEquals(true, snack?.enabled)
            assertEquals(LocalTime.of(17, 0), snack?.weekdayTime)
        }

    @Test
    fun `onboarding flag starts false then stays true`() =
        runTest {
            val repository = DataStoreSettingsRepository(dataStore())
            assertFalse(repository.onboardingDone.first())
            repository.completeOnboarding()
            assertTrue(repository.onboardingDone.first())
        }

    @Test
    fun `fun history keeps the ten newest phrases first`() =
        runTest {
            val repository = DataStoreFunMessageRepository(dataStore(), readCatalogJson = { "{}" })
            repeat(12) { repository.markSent("phrase $it") }
            val history = repository.recentlySent()
            assertEquals(10, history.size)
            assertEquals("phrase 11", history.first())
            assertEquals("phrase 2", history.last())
        }
}
