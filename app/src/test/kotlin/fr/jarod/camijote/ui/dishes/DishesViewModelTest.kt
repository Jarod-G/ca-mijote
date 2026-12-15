package fr.jarod.camijote.ui.dishes

import app.cash.turbine.test
import fr.jarod.camijote.domain.model.Dish
import fr.jarod.camijote.domain.model.DishCategory
import fr.jarod.camijote.domain.model.DishId
import fr.jarod.camijote.testing.FakeDishRepository
import fr.jarod.camijote.testing.MainDispatcherRule
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class DishesViewModelTest {
    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    private val lasagnes = Dish(DishId(1), "Lasagnes", DishCategory.PASTA)
    private val tiramisu = Dish(DishId(2), "Tiramisu", DishCategory.DESSERT)
    private val repository = FakeDishRepository(listOf(lasagnes, tiramisu))
    private val viewModel by lazy { DishesViewModel(repository) }

    @Test
    fun `all dishes are listed at first`() =
        runTest {
            viewModel.uiState.test {
                assertEquals(listOf(lasagnes, tiramisu), expectMostRecentItem().dishes)
            }
        }

    @Test
    fun `search ignores case and accents`() =
        runTest {
            repository.save(Dish(DishId.UNSAVED, "Pâtes carbo", DishCategory.PASTA))
            viewModel.uiState.test {
                viewModel.onQueryChange("PATES")
                assertEquals(listOf("Pâtes carbo"), expectMostRecentItem().dishes.map { it.name })
            }
        }

    @Test
    fun `category filter keeps matching dishes only`() =
        runTest {
            viewModel.uiState.test {
                viewModel.onCategoryFilterChange(DishCategory.DESSERT)
                assertEquals(listOf(tiramisu), expectMostRecentItem().dishes)
            }
        }

    @Test
    fun `adding a dish saves it and closes the dialog`() =
        runTest {
            viewModel.uiState.test {
                viewModel.onAddClick()
                viewModel.onDraftNameChange("  Curry ")
                viewModel.onDraftCategoryChange(DishCategory.MEAT)
                viewModel.onDraftSave()
                val state = expectMostRecentItem()
                assertNull(state.draft)
                assertTrue(state.dishes.any { it.name == "Curry" && it.category == DishCategory.MEAT })
            }
        }

    @Test
    fun `new dish category follows the name until the user chooses one`() =
        runTest {
            viewModel.uiState.test {
                viewModel.onAddClick()
                viewModel.onDraftNameChange("Cabillaud")
                assertEquals(
                    DishCategory.FISH,
                    viewModel.uiState.value.draft
                        ?.category,
                )
                viewModel.onDraftCategoryChange(DishCategory.VEGGIE)
                viewModel.onDraftNameChange("Cabillaud pané")
                assertEquals(
                    DishCategory.VEGGIE,
                    viewModel.uiState.value.draft
                        ?.category,
                )
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `a blank name is not saved`() =
        runTest {
            viewModel.uiState.test {
                viewModel.onAddClick()
                viewModel.onDraftNameChange("   ")
                viewModel.onDraftSave()
                assertEquals(2, expectMostRecentItem().dishes.size)
                assertTrue(viewModel.uiState.value.draft != null)
            }
        }

    @Test
    fun `editing a dish updates it`() =
        runTest {
            viewModel.uiState.test {
                viewModel.onDishClick(lasagnes)
                viewModel.onDraftNameChange("Lasagnes maison")
                viewModel.onDraftSave()
                assertEquals("Lasagnes maison", expectMostRecentItem().dishes.first { it.id == lasagnes.id }.name)
            }
        }

    @Test
    fun `deleting asks for confirmation then removes the dish`() =
        runTest {
            viewModel.uiState.test {
                viewModel.onDishClick(lasagnes)
                viewModel.onDeleteClick()
                assertEquals(lasagnes, expectMostRecentItem().deleteTarget)
                viewModel.onDeleteConfirm()
                val state = expectMostRecentItem()
                assertNull(state.deleteTarget)
                assertEquals(listOf(tiramisu), state.dishes)
            }
        }

    @Test
    fun `cancelling the confirmation keeps the dish`() =
        runTest {
            viewModel.uiState.test {
                viewModel.onDishClick(lasagnes)
                viewModel.onDeleteClick()
                viewModel.onDeleteDismiss()
                assertEquals(2, expectMostRecentItem().dishes.size)
            }
        }
}
