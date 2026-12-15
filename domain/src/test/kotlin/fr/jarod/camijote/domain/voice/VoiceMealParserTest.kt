package fr.jarod.camijote.domain.voice

import fr.jarod.camijote.domain.model.Dish
import fr.jarod.camijote.domain.model.DishCategory
import fr.jarod.camijote.domain.model.DishId
import fr.jarod.camijote.domain.model.MealSchedule
import fr.jarod.camijote.domain.model.MealSlot
import fr.jarod.camijote.domain.model.Settings
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.LocalDate
import java.time.LocalTime

class VoiceMealParserTest {
    private val parser = VoiceMealParser()
    private val wednesday = LocalDate.of(2026, 12, 16)

    private fun parse(
        text: String,
        now: LocalTime = LocalTime.of(10, 0),
        settings: Settings = Settings.DEFAULT,
        library: List<Dish> = emptyList(),
        today: LocalDate = wednesday,
    ) = parser.parse(text, today, now, settings, library)

    private fun single(
        text: String,
        now: LocalTime = LocalTime.of(10, 0),
        library: List<Dish> = emptyList(),
    ): ParsedMeal = parse(text, now, library = library).meals.single()

    @Test
    fun `day, meal, main and dessert are understood`() {
        val meal = single("mercredi midi poulet curry dessert yaourt")
        assertEquals(wednesday, meal.date)
        assertEquals(MealSlot.LUNCH, meal.slot)
        assertEquals("Poulet curry", meal.main?.name)
        assertEquals("Yaourt", meal.dessert?.name)
        assertFalse(meal.dateAssumed)
        assertFalse(meal.slotAssumed)
    }

    @Test
    fun `ce soir means today at dinner without dessert`() {
        val meal = single("ce soir pâtes carbo")
        assertEquals(wednesday, meal.date)
        assertEquals(MealSlot.DINNER, meal.slot)
        assertEquals("Pâtes carbo", meal.main?.name)
        assertNull(meal.dessert)
    }

    @Test
    fun `demain matin is tomorrow breakfast`() {
        val meal = single("demain matin pancakes")
        assertEquals(wednesday.plusDays(1), meal.date)
        assertEquals(MealSlot.BREAKFAST, meal.slot)
        assertEquals("Pancakes", meal.main?.name)
    }

    @Test
    fun `en dessert marker gives the dessert`() {
        val meal = single("lundi soir pizza et en dessert une glace")
        assertEquals(LocalDate.of(2026, 12, 21), meal.date)
        assertEquals(MealSlot.DINNER, meal.slot)
        assertEquals("Pizza", meal.main?.name)
        assertEquals("Glace", meal.dessert?.name)
    }

    @Test
    fun `several meals can be dictated at once`() {
        val meals = parse("lundi soir pizza mardi midi salade").meals
        assertEquals(2, meals.size)
        assertEquals(LocalDate.of(2026, 12, 21) to MealSlot.DINNER, meals[0].date to meals[0].slot)
        assertEquals(LocalDate.of(2026, 12, 22) to MealSlot.LUNCH, meals[1].date to meals[1].slot)
        assertEquals("Salade", meals[1].main?.name)
    }

    @Test
    fun `a close library dish is matched`() {
        val curry = Dish(DishId(4), "Poulet curry", DishCategory.MEAT)
        val meal = single("poulet cari", library = listOf(curry))
        assertEquals(curry, meal.main?.match)
        assertEquals("Poulet curry", meal.main?.name)
    }

    @Test
    fun `an unrelated library dish is not matched`() {
        val meal = single("pizza", library = listOf(Dish(DishId(4), "Poulet curry", DishCategory.MEAT)))
        assertNull(meal.main?.match)
    }

    @Test
    fun `fillers are dropped and the dish can come before the day`() {
        val meal = single("je pense qu'on mange genre des lasagnes jeudi soir")
        assertEquals(LocalDate.of(2026, 12, 17), meal.date)
        assertEquals(MealSlot.DINNER, meal.slot)
        assertEquals("Lasagnes", meal.main?.name)
    }

    @Test
    fun `without a meal the next enabled slot is used`() {
        val settings =
            Settings.DEFAULT.withSchedule(
                MealSchedule(MealSlot.SNACK, false, LocalTime.of(16, 30), LocalTime.of(16, 30)),
            )
        val meal = parse("salade", now = LocalTime.of(15, 0), settings = settings).meals.single()
        assertEquals(wednesday, meal.date)
        assertEquals(MealSlot.DINNER, meal.slot)
        assertTrue(meal.dateAssumed)
        assertTrue(meal.slotAssumed)
    }

    @Test
    fun `after the last meal of the day the last slot is kept`() {
        assertEquals(MealSlot.DINNER, single("salade", now = LocalTime.of(23, 0)).slot)
    }

    @Test
    fun `without a meal on another day the first slot is used`() {
        assertEquals(MealSlot.BREAKFAST, single("demain pancakes").slot)
    }

    @Test
    fun `accented and compound markers are understood`() {
        assertEquals(wednesday.plusDays(2), single("après-demain goûter gâteau").date)
        assertEquals(MealSlot.SNACK, single("après-demain goûter gâteau").slot)
        assertEquals(MealSlot.BREAKFAST, single("aujourd'hui petit-déj céréales").slot)
    }

    @Test
    fun `puis starts the dessert`() {
        assertEquals("Compote", single("ce midi soupe puis compote").dessert?.name)
    }

    @Test
    fun `empty text or noise is not understood`() {
        listOf("", "   ", "euh", "euh, on mange").forEach {
            val result = parse(it)
            assertTrue(result.meals.isEmpty())
            assertEquals(listOf(VoiceParseError.NothingUnderstood), result.errors)
        }
    }

    @Test
    fun `a date outside the planning window is reported`() {
        val monday = LocalDate.of(2026, 12, 14)
        val result = parse("hier soir pizza ce soir salade", today = monday)
        assertEquals(1, result.meals.size)
        assertEquals(listOf(VoiceParseError.OutsideWindow(monday.minusDays(1))), result.errors)
    }
}
