package fr.jarod.camijote.data.repository

import app.cash.turbine.test
import fr.jarod.camijote.domain.model.DishId
import fr.jarod.camijote.domain.model.DishRef
import fr.jarod.camijote.domain.model.MealSlot
import fr.jarod.camijote.domain.model.PlannedMeal
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class RoomPlanningRepositoryTest : DatabaseTest() {
    private val repository get() = RoomPlanningRepository(database.planningDao())
    private val monday = LocalDate.of(2026, 12, 14)

    private fun meal(
        date: LocalDate,
        slot: MealSlot = MealSlot.LUNCH,
        main: String? = "Pâtes",
    ) = PlannedMeal(date, slot, main?.let { DishRef(DishId(1), it) }, DishRef(DishId(2), "Flan"), "note")

    @Test
    fun `a saved meal is found with all its fields`() =
        runTest {
            val saved = meal(monday)
            repository.save(saved)
            assertEquals(saved, repository.find(monday, MealSlot.LUNCH))
        }

    @Test
    fun `a meal without main keeps its dessert`() =
        runTest {
            repository.save(meal(monday, main = null))
            assertNull(repository.find(monday, MealSlot.LUNCH)?.main)
            assertEquals("Flan", repository.find(monday, MealSlot.LUNCH)?.dessert?.name)
        }

    @Test
    fun `saving the same slot twice keeps the latest`() =
        runTest {
            repository.save(meal(monday, main = "Pâtes"))
            repository.save(meal(monday, main = "Pizza"))
            assertEquals(listOf("Pizza"), repository.get(monday, monday).map { it.main?.name })
        }

    @Test
    fun `range queries are inclusive`() =
        runTest {
            repository.save(meal(monday.minusDays(1)))
            repository.save(meal(monday))
            repository.save(meal(monday.plusDays(13)))
            repository.save(meal(monday.plusDays(14)))
            assertEquals(2, repository.get(monday, monday.plusDays(13)).size)
        }

    @Test
    fun `observe emits again after a change`() =
        runTest {
            repository.observe(monday, monday.plusDays(13)).test {
                assertEquals(0, awaitItem().size)
                repository.save(meal(monday))
                assertEquals(1, awaitItem().size)
            }
        }

    @Test
    fun `delete removes only the given slot`() =
        runTest {
            repository.save(meal(monday, MealSlot.LUNCH))
            repository.save(meal(monday, MealSlot.DINNER))
            repository.delete(monday, MealSlot.LUNCH)
            assertEquals(listOf(MealSlot.DINNER), repository.get(monday, monday).map { it.slot })
        }

    @Test
    fun `replaceRange swaps the content of the range only`() =
        runTest {
            val nextMonday = monday.plusDays(7)
            repository.save(meal(monday, main = "Garde"))
            repository.save(meal(nextMonday, MealSlot.DINNER, main = "Ancien"))
            repository.replaceRange(
                nextMonday,
                nextMonday.plusDays(6),
                listOf(meal(nextMonday, MealSlot.LUNCH, "Neuf")),
            )
            assertEquals("Garde", repository.find(monday, MealSlot.LUNCH)?.main?.name)
            assertNull(repository.find(nextMonday, MealSlot.DINNER))
            assertEquals("Neuf", repository.find(nextMonday, MealSlot.LUNCH)?.main?.name)
        }

    @Test
    fun `deleteBefore removes strictly older meals`() =
        runTest {
            repository.save(meal(monday.minusDays(1)))
            repository.save(meal(monday))
            repository.deleteBefore(monday)
            assertEquals(listOf(monday), repository.get(monday.minusDays(30), monday.plusDays(30)).map { it.date })
        }
}
