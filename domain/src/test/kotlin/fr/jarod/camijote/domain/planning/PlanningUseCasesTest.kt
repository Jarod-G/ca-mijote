package fr.jarod.camijote.domain.planning

import fr.jarod.camijote.domain.fake.FakePlanningRepository
import fr.jarod.camijote.domain.fake.fixedClock
import fr.jarod.camijote.domain.fake.meal
import fr.jarod.camijote.domain.model.MealSlot
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import java.time.LocalDate
import java.time.LocalDateTime

class PlanningUseCasesTest {
    private val clock = fixedClock(LocalDateTime.of(2026, 12, 16, 10, 0))
    private val monday = LocalDate.of(2026, 12, 14)
    private val nextMonday = LocalDate.of(2026, 12, 21)

    @Test
    fun `save stores a meal inside the window`() =
        runTest {
            val repo = FakePlanningRepository()
            val result = SavePlannedMeal(repo, clock)(meal(monday))
            assertEquals(SaveMealResult.Saved, result)
            assertEquals(1, repo.meals.value.size)
        }

    @Test
    fun `save refuses a date outside the window`() =
        runTest {
            val repo = FakePlanningRepository()
            val far = LocalDate.of(2026, 12, 28)
            assertEquals(SaveMealResult.OutsideWindow(far), SavePlannedMeal(repo, clock)(meal(far)))
            assertEquals(emptyList<Any>(), repo.meals.value)
        }

    @Test
    fun `save of a blank meal empties the slot`() =
        runTest {
            val repo = FakePlanningRepository(listOf(meal(monday)))
            val result = SavePlannedMeal(repo, clock)(meal(monday, main = null))
            assertEquals(SaveMealResult.Cleared, result)
            assertNull(repo.find(monday, MealSlot.LUNCH))
        }

    @Test
    fun `save keeps a meal that only has a note`() =
        runTest {
            val repo = FakePlanningRepository()
            SavePlannedMeal(repo, clock)(meal(monday, main = null, note = "Resto"))
            assertEquals("Resto", repo.find(monday, MealSlot.LUNCH)?.note)
        }

    @Test
    fun `duplicate copies the current week onto the next and replaces its content`() =
        runTest {
            val repo =
                FakePlanningRepository(
                    listOf(
                        meal(monday, MealSlot.LUNCH, "Pâtes"),
                        meal(monday.plusDays(2), MealSlot.DINNER, "Pizza", dessert = "Glace"),
                        meal(nextMonday, MealSlot.LUNCH, "Ancien"),
                    ),
                )
            val copied = DuplicateCurrentWeek(repo, clock)()
            assertEquals(2, copied)
            assertEquals("Pâtes", repo.find(nextMonday, MealSlot.LUNCH)?.main?.name)
            assertEquals("Glace", repo.find(nextMonday.plusDays(2), MealSlot.DINNER)?.dessert?.name)
            assertEquals("Pâtes", repo.find(monday, MealSlot.LUNCH)?.main?.name)
        }

    @Test
    fun `purge removes past weeks and keeps the window`() =
        runTest {
            val repo =
                FakePlanningRepository(listOf(meal(monday.minusDays(1)), meal(monday), meal(nextMonday)))
            PurgePastWeeks(repo, clock)()
            assertEquals(
                listOf(monday, nextMonday),
                repo.meals.value
                    .map { it.date }
                    .sorted(),
            )
        }
}
