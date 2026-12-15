package fr.jarod.camijote.ui.planning

import app.cash.turbine.test
import fr.jarod.camijote.domain.model.Dish
import fr.jarod.camijote.domain.model.DishCategory
import fr.jarod.camijote.domain.model.DishId
import fr.jarod.camijote.domain.model.DishRef
import fr.jarod.camijote.domain.model.MealSlot
import fr.jarod.camijote.domain.model.PlannedMeal
import fr.jarod.camijote.domain.planning.DuplicateCurrentWeek
import fr.jarod.camijote.domain.planning.PlanningWeek
import fr.jarod.camijote.domain.planning.ResolveDishRef
import fr.jarod.camijote.domain.planning.SavePlannedMeal
import fr.jarod.camijote.testing.FakeDishRepository
import fr.jarod.camijote.testing.FakePlanningRepository
import fr.jarod.camijote.testing.FakeSettingsRepository
import fr.jarod.camijote.testing.MainDispatcherRule
import fr.jarod.camijote.testing.clockAt
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

class PlanningViewModelTest {
    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    private val clock = clockAt(LocalDateTime.of(2026, 12, 16, 10, 0))
    private val wednesday = LocalDate.of(2026, 12, 16)
    private val lasagnes = Dish(DishId(1), "Lasagnes", DishCategory.PASTA)
    private val tiramisu = Dish(DishId(2), "Tiramisu", DishCategory.DESSERT)
    private val planning = FakePlanningRepository()
    private val dishes = FakeDishRepository(listOf(lasagnes, tiramisu))

    private fun viewModel() =
        PlanningViewModel(
            FakeSettingsRepository(),
            planning,
            dishes,
            SavePlannedMeal(planning, clock),
            DuplicateCurrentWeek(planning, clock),
            ResolveDishRef(dishes),
            clock,
        )

    @Test
    fun `current week shows seven days with the enabled slots only`() =
        runTest {
            viewModel().uiState.test {
                val state = expectMostRecentItem()
                assertEquals(7, state.days.size)
                assertEquals(LocalDate.of(2026, 12, 14), state.days.first().date)
                assertEquals(
                    listOf(MealSlot.BREAKFAST, MealSlot.LUNCH, MealSlot.DINNER),
                    state.days
                        .first()
                        .slots
                        .map { it.slot },
                )
            }
        }

    @Test
    fun `next meal is the first upcoming planned meal with its countdown`() =
        runTest {
            planning.save(PlannedMeal(wednesday, MealSlot.BREAKFAST, DishRef(DishId(1), "Pancakes"), null, null))
            planning.save(PlannedMeal(wednesday, MealSlot.DINNER, DishRef(DishId(2), "Pizza"), null, null))
            planning.save(PlannedMeal(wednesday, MealSlot.LUNCH, DishRef(DishId(3), "Curry"), null, null))
            viewModel().uiState.test {
                val next = expectMostRecentItem().nextMeal
                assertEquals("Curry", next?.meal?.main?.name)
                assertEquals(150L, next?.minutesUntil)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `next week tab shows the following days`() =
        runTest {
            val viewModel = viewModel()
            viewModel.uiState.test {
                viewModel.onWeekSelected(PlanningWeek.NEXT)
                assertEquals(LocalDate.of(2026, 12, 21), expectMostRecentItem().days.first().date)
            }
        }

    @Test
    fun `slots use the weekend time on saturday`() =
        runTest {
            viewModel().uiState.test {
                val saturday = expectMostRecentItem().days[5]
                assertEquals(java.time.LocalTime.of(13, 0), saturday.slots.first { it.slot == MealSlot.LUNCH }.time)
            }
        }

    @Test
    fun `saving the editor stores the meal and closes the sheet`() =
        runTest {
            val viewModel = viewModel()
            viewModel.uiState.test {
                viewModel.onSlotClick(wednesday, MealSlot.LUNCH, null)
                viewModel.onMainSuggestionClick(lasagnes)
                viewModel.onDessertTextChange("Yaourt")
                viewModel.onNoteChange(" à deux ")
                viewModel.onEditorSave()
                val state = expectMostRecentItem()
                assertNull(state.editor)
                val meal = checkNotNull(planning.find(wednesday, MealSlot.LUNCH))
                assertEquals("Lasagnes", meal.main?.name)
                assertEquals("Yaourt", meal.dessert?.name)
                assertEquals("à deux", meal.note)
                assertNotNull(
                    dishes.dishes.value.firstOrNull {
                        it.name == "Yaourt" &&
                            it.category == DishCategory.DESSERT
                    },
                )
            }
        }

    @Test
    fun `typing suggests matching dishes of the right kind`() =
        runTest {
            val viewModel = viewModel()
            viewModel.uiState.test {
                viewModel.onSlotClick(wednesday, MealSlot.LUNCH, null)
                viewModel.onMainTextChange("las")
                viewModel.onDessertTextChange("tira")
                val editor = checkNotNull(expectMostRecentItem().editor)
                assertEquals(listOf(lasagnes), editor.mainSuggestions)
                assertEquals(listOf(tiramisu), editor.dessertSuggestions)
            }
        }

    @Test
    fun `editing an existing meal prefills the sheet`() =
        runTest {
            val meal = PlannedMeal(wednesday, MealSlot.DINNER, DishRef(DishId(1), "Lasagnes"), null, "note")
            val viewModel = viewModel()
            viewModel.uiState.test {
                viewModel.onSlotClick(wednesday, MealSlot.DINNER, meal)
                val editor = checkNotNull(expectMostRecentItem().editor)
                assertEquals("Lasagnes", editor.mainText)
                assertEquals("note", editor.note)
            }
        }

    @Test
    fun `clearing the editor empties the slot`() =
        runTest {
            val meal = PlannedMeal(wednesday, MealSlot.LUNCH, DishRef(DishId(1), "Lasagnes"), null, null)
            planning.save(meal)
            val viewModel = viewModel()
            viewModel.uiState.test {
                viewModel.onSlotClick(wednesday, MealSlot.LUNCH, meal)
                viewModel.onEditorClear()
                assertNull(planning.find(wednesday, MealSlot.LUNCH))
                assertNull(expectMostRecentItem().editor)
            }
        }

    @Test
    fun `duplicate asks for confirmation then copies the week and reports it`() =
        runTest {
            planning.save(PlannedMeal(wednesday, MealSlot.LUNCH, DishRef(DishId(1), "Lasagnes"), null, null))
            val viewModel = viewModel()
            viewModel.uiState.test {
                viewModel.onDuplicateClick()
                assertEquals(true, expectMostRecentItem().confirmDuplicate)
                viewModel.effects.test {
                    viewModel.onDuplicateConfirm()
                    assertEquals(PlanningEvent.Duplicated(1), awaitItem())
                }
                assertEquals(false, expectMostRecentItem().confirmDuplicate)
            }
            assertNotNull(planning.find(wednesday.plusWeeks(1), MealSlot.LUNCH))
        }
}
