package fr.jarod.camijote.screenshots

import fr.jarod.camijote.domain.model.Dish
import fr.jarod.camijote.domain.model.DishCategory
import fr.jarod.camijote.domain.model.DishId
import fr.jarod.camijote.ui.dishes.DishesActions
import fr.jarod.camijote.ui.dishes.DishesScreen
import fr.jarod.camijote.ui.dishes.DishesUiState
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class DishesScreenshotTest : ScreenshotTest() {
    private val actions = DishesActions({}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {})

    private val dishes =
        listOf(
            "Lasagnes" to DishCategory.PASTA,
            "Poulet curry" to DishCategory.MEAT,
            "Saumon riz" to DishCategory.FISH,
            "Ratatouille" to DishCategory.VEGGIE,
            "Velouté de potiron" to DishCategory.SOUP,
            "Salade de riz" to DishCategory.SALAD,
            "Pizza margherita" to DishCategory.PIZZA,
            "Omelette" to DishCategory.EGG,
            "Tiramisu" to DishCategory.DESSERT,
            "Truc bizarre" to DishCategory.OTHER,
        ).mapIndexed { index, (name, category) -> Dish(DishId(index + 1L), name, category) }

    @Test
    fun dishes() =
        capture("dishes") {
            DishesScreen(DishesUiState(dishes = dishes, libraryIsEmpty = false), actions)
        }

    @Test
    fun dishesEmpty() = capture("dishes_empty") { DishesScreen(DishesUiState(), actions) }

    @Test
    fun dishesFiltered() =
        capture("dishes_no_match") {
            DishesScreen(
                DishesUiState(query = "xyz", libraryIsEmpty = false, categoryFilter = DishCategory.FISH),
                actions,
            )
        }
}
