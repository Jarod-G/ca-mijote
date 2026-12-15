package fr.jarod.camijote.domain.voice

import fr.jarod.camijote.domain.model.DishCategory
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class FoodLexiconTest {
    @Test
    fun `desserts are recognised ignoring accents, case and plural`() {
        listOf("Flan au chocolat", "gateaux", "Île flottante", "riz au lait", "salade de fruits", "crêpes", "Tiramisu")
            .forEach { assertTrue(FoodLexicon.isDessert(it), it) }
    }

    @Test
    fun `main dishes and exceptions are not desserts`() {
        listOf("Salade de riz", "Pâtes", "pommes de terre", "fruits de mer", "champignons")
            .forEach { assertFalse(FoodLexicon.isDessert(it), it) }
    }

    @Test
    fun `category is guessed from the first known food word`() {
        assertEquals(DishCategory.PASTA, FoodLexicon.categoryOf("lasagnes"))
        assertEquals(DishCategory.PASTA, FoodLexicon.categoryOf("Pâtes au poulet"))
        assertEquals(DishCategory.FISH, FoodLexicon.categoryOf("cabillaud"))
        assertEquals(DishCategory.MEAT, FoodLexicon.categoryOf("bœuf bourguignon"))
        assertEquals(DishCategory.SOUP, FoodLexicon.categoryOf("velouté de potiron"))
        assertEquals(DishCategory.SALAD, FoodLexicon.categoryOf("salade de fruits de mer"))
        assertEquals(DishCategory.PIZZA, FoodLexicon.categoryOf("pizza"))
        assertEquals(DishCategory.EGG, FoodLexicon.categoryOf("omelette"))
        assertEquals(DishCategory.VEGGIE, FoodLexicon.categoryOf("tarte aux poireaux"))
    }

    @Test
    fun `unknown names are other and desserts fall back to dessert`() {
        assertEquals(DishCategory.OTHER, FoodLexicon.categoryOf("truc bizarre"))
        assertEquals(DishCategory.DESSERT, FoodLexicon.categoryOf("flan"))
    }
}
