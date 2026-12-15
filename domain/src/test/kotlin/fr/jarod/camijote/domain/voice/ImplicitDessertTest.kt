package fr.jarod.camijote.domain.voice

import fr.jarod.camijote.domain.model.Dish
import fr.jarod.camijote.domain.model.DishCategory
import fr.jarod.camijote.domain.model.DishId
import fr.jarod.camijote.domain.model.MealSlot
import fr.jarod.camijote.domain.model.Settings
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.time.LocalDate
import java.time.LocalTime

class ImplicitDessertTest {
    private val parser = VoiceMealParser()
    private val wednesday = LocalDate.of(2026, 12, 16)

    private fun parse(
        text: String,
        library: List<Dish> = emptyList(),
    ): ParsedMeal = parser.parse(text, wednesday, LocalTime.of(10, 0), Settings.DEFAULT, library).meals.single()

    private fun ParsedMeal.names() = main?.name to dessert?.name

    @Test
    fun `dessert is split on et when it is a known dessert`() {
        val meal = parse("pour ce soir pâtes au poulet et flan au chocolat")
        assertEquals("Pâtes au poulet" to "Flan au chocolat", meal.names())
        assertEquals(MealSlot.DINNER, meal.slot)
    }

    @Test
    fun `second part stays in the main dish when it is not a dessert`() {
        assertEquals("Pâtes au poulet et champignons" to null, parse("ce soir pâtes au poulet et champignons").names())
    }

    @Test
    fun `article before the dessert is dropped`() {
        assertEquals("Steak frites" to "Glace", parse("demain midi steak frites et une glace").names())
    }

    @Test
    fun `puis still gives the dessert`() {
        assertEquals("Saumon riz" to "Compote", parse("mercredi soir saumon riz puis compote").names())
    }

    @Test
    fun `multi word dessert is recognised but a salad is not a dessert`() {
        assertEquals(
            "Salade de riz" to "Salade de fruits",
            parse("jeudi midi salade de riz et salade de fruits").names(),
        )
    }

    @Test
    fun `a single dish without et is never split`() {
        assertEquals("Tarte aux poireaux" to null, parse("lundi soir tarte aux poireaux").names())
    }

    @Test
    fun `dessert of the library is recognised`() {
        val cake = Dish(DishId(7), "Gâteau maison", DishCategory.DESSERT)
        val far = Dish(DishId(8), "Far du chef", DishCategory.DESSERT)
        assertEquals(cake, parse("mardi soir poulet et mon gâteau maison", listOf(cake)).dessert?.match)
        assertEquals("Poulet" to "Far du chef", parse("mardi soir poulet et far du chef", listOf(far)).names())
    }

    @Test
    fun `potatoes are not a dessert`() {
        assertEquals("Poulet et pommes de terre" to null, parse("mardi soir poulet et pommes de terre").names())
    }
}
