package fr.jarod.camijote.ui.voice

import app.cash.turbine.test
import fr.jarod.camijote.domain.model.Dish
import fr.jarod.camijote.domain.model.DishCategory
import fr.jarod.camijote.domain.model.DishId
import fr.jarod.camijote.domain.model.MealSlot
import fr.jarod.camijote.domain.planning.ResolveDishRef
import fr.jarod.camijote.domain.planning.SavePlannedMeal
import fr.jarod.camijote.speech.SpeechEvent
import fr.jarod.camijote.speech.SpeechFailure
import fr.jarod.camijote.speech.SpeechInput
import fr.jarod.camijote.testing.FakeDishRepository
import fr.jarod.camijote.testing.FakePlanningRepository
import fr.jarod.camijote.testing.FakeSettingsRepository
import fr.jarod.camijote.testing.MainDispatcherRule
import fr.jarod.camijote.testing.clockAt
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

private class FakeSpeechInput(
    override val isAvailable: Boolean = true,
    var events: List<SpeechEvent> = emptyList(),
) : SpeechInput {
    var stopped = false

    override fun listen(): Flow<SpeechEvent> = flowOf(*events.toTypedArray())

    override fun stop() {
        stopped = true
    }
}

class VoiceViewModelTest {
    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    private val wednesday = LocalDate.of(2026, 12, 16)
    private val clock = clockAt(LocalDateTime.of(2026, 12, 16, 10, 0))
    private val curry = Dish(DishId(1), "Poulet curry", DishCategory.MEAT)
    private val planning = FakePlanningRepository()
    private val dishes = FakeDishRepository(listOf(curry))

    private fun viewModel(speech: SpeechInput) =
        VoiceViewModel(
            speech,
            FakeSettingsRepository(),
            dishes,
            planning,
            SavePlannedMeal(planning, clock),
            ResolveDishRef(dishes),
            clock,
        )

    private fun heard(text: String) = FakeSpeechInput(events = listOf(SpeechEvent.Final(text)))

    @Test
    fun `mic without permission asks for an explanation first`() =
        runTest {
            val viewModel = viewModel(FakeSpeechInput())
            viewModel.onMicClick(permissionGranted = false)
            assertTrue(viewModel.uiState.value.showRationale)
            viewModel.onRationaleDismiss()
            assertEquals(false, viewModel.uiState.value.showRationale)
        }

    @Test
    fun `mic without in-app recognizer falls back to the system one`() =
        runTest {
            val viewModel = viewModel(FakeSpeechInput(isAvailable = false))
            viewModel.effects.test {
                viewModel.onMicClick(permissionGranted = true)
                assertEquals(VoiceEvent.UseSystemRecognizer, awaitItem())
            }
        }

    @Test
    fun `refused permission is reported`() =
        runTest {
            val viewModel = viewModel(FakeSpeechInput())
            viewModel.effects.test {
                viewModel.onPermissionResult(granted = false)
                assertEquals(VoiceEvent.PermissionDenied, awaitItem())
            }
        }

    @Test
    fun `a dictated sentence is shown for review without saving`() =
        runTest {
            val viewModel = viewModel(heard("mercredi midi poulet cari dessert yaourt"))
            viewModel.onMicClick(permissionGranted = true)
            val state = viewModel.uiState.value
            val row = state.rows.single()
            assertEquals(VoicePhase.REVIEW, state.phase)
            assertEquals(wednesday, row.date)
            assertEquals(MealSlot.LUNCH, row.slot)
            assertEquals("Poulet curry", row.mainText)
            assertEquals(curry.toRef(), row.mainRef)
            assertEquals("Yaourt", row.dessertText)
            assertEquals(14, state.dayChoices.size)
            assertTrue(planning.meals.value.isEmpty())
        }

    @Test
    fun `confirming saves the edited meals`() =
        runTest {
            val viewModel = viewModel(heard("lundi soir pizza mardi midi salade"))
            viewModel.onMicClick(permissionGranted = true)
            val first =
                viewModel.uiState.value.rows
                    .first()
            viewModel.onRowDishChange(first.id, DishField.MAIN, "Pizza maison")
            viewModel.onRowDelete(
                viewModel.uiState.value.rows
                    .last()
                    .id,
            )
            viewModel.effects.test {
                viewModel.onConfirm()
                assertEquals(VoiceEvent.Saved(1), awaitItem())
            }
            val saved = planning.meals.value.single()
            assertEquals("Pizza maison", saved.main?.name)
            assertEquals(MealSlot.DINNER, saved.slot)
            assertEquals(VoicePhase.IDLE, viewModel.uiState.value.phase)
        }

    @Test
    fun `new dishes get the category guessed from their name`() =
        runTest {
            val viewModel = viewModel(heard("ce soir lasagnes et flan"))
            viewModel.onMicClick(permissionGranted = true)
            viewModel.effects.test {
                viewModel.onConfirm()
                awaitItem()
            }
            val saved = dishes.dishes.value
            assertEquals(DishCategory.PASTA, saved.first { it.name == "Lasagnes" }.category)
            assertEquals(DishCategory.DESSERT, saved.first { it.name == "Flan" }.category)
        }

    @Test
    fun `changing the day or the meal clears the assumed hints`() =
        runTest {
            val viewModel = viewModel(heard("salade"))
            viewModel.onMicClick(permissionGranted = true)
            val id =
                viewModel.uiState.value.rows
                    .single()
                    .id
            viewModel.onRowDayChange(id, wednesday.plusDays(1))
            viewModel.onRowSlotChange(id, MealSlot.LUNCH)
            val row =
                viewModel.uiState.value.rows
                    .single()
            assertEquals(wednesday.plusDays(1), row.date)
            assertEquals(MealSlot.LUNCH, row.slot)
            assertEquals(false, row.dateAssumed)
            assertEquals(false, row.slotAssumed)
        }

    @Test
    fun `noise gives a message and no review`() =
        runTest {
            val viewModel = viewModel(heard("euh"))
            viewModel.effects.test {
                viewModel.onMicClick(permissionGranted = true)
                assertEquals(VoiceEvent.NothingUnderstood, awaitItem())
            }
            assertEquals(VoicePhase.IDLE, viewModel.uiState.value.phase)
        }

    @Test
    fun `recognizer failure is reported and listening ends`() =
        runTest {
            val speech = FakeSpeechInput(events = listOf(SpeechEvent.Failed(SpeechFailure.NETWORK)))
            val viewModel = viewModel(speech)
            viewModel.effects.test {
                viewModel.onMicClick(permissionGranted = true)
                assertEquals(VoiceEvent.NetworkFailure, awaitItem())
            }
            assertEquals(VoicePhase.IDLE, viewModel.uiState.value.phase)
        }

    @Test
    fun `partial text and level are shown while listening`() =
        runTest {
            val speech =
                FakeSpeechInput(events = listOf(SpeechEvent.Level(0.5f), SpeechEvent.Partial("ce soir pâtes")))
            val viewModel = viewModel(speech)
            viewModel.onMicClick(permissionGranted = true)
            val state = viewModel.uiState.value
            assertEquals(VoicePhase.LISTENING, state.phase)
            assertEquals("ce soir pâtes", state.partialText)
            assertEquals(0.5f, state.level)
            viewModel.onStopClick()
            assertTrue(speech.stopped)
            viewModel.onCancel()
            assertEquals(VoicePhase.IDLE, viewModel.uiState.value.phase)
        }

    @Test
    fun `system recognizer text goes through the same review`() =
        runTest {
            val viewModel = viewModel(FakeSpeechInput(isAvailable = false))
            viewModel.onSystemTranscript("demain matin pancakes")
            assertNotNull(
                viewModel.uiState.value.rows
                    .singleOrNull(),
            )
            assertEquals(
                MealSlot.BREAKFAST,
                viewModel.uiState.value.rows
                    .single()
                    .slot,
            )
        }
}
