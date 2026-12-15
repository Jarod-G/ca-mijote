package fr.jarod.camijote.domain.planning

import fr.jarod.camijote.domain.fake.FakeDishRepository
import fr.jarod.camijote.domain.model.Dish
import fr.jarod.camijote.domain.model.DishCategory
import fr.jarod.camijote.domain.model.DishId
import fr.jarod.camijote.domain.model.DishRef
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class ResolveDishRefTest {
    private val lasagnes = Dish(DishId(1), "Lasagnes", DishCategory.PASTA)

    @Test
    fun `blank text gives no dish`() =
        runTest {
            assertNull(ResolveDishRef(FakeDishRepository())("  ", null, DishCategory.OTHER))
        }

    @Test
    fun `selected dish is kept while the text still matches`() =
        runTest {
            val selected = DishRef(DishId(9), "Pâtes")
            assertEquals(selected, ResolveDishRef(FakeDishRepository())("pates", selected, DishCategory.OTHER))
        }

    @Test
    fun `library dish with the same name is reused ignoring case and accents`() =
        runTest {
            val ref = ResolveDishRef(FakeDishRepository(listOf(lasagnes)))("LASAGNES", null, DishCategory.OTHER)
            assertEquals(DishRef(DishId(1), "Lasagnes"), ref)
        }

    @Test
    fun `unknown text creates a dish of the given category`() =
        runTest {
            val repository = FakeDishRepository()
            val ref = ResolveDishRef(repository)(" Tiramisu ", null, DishCategory.DESSERT)
            assertEquals("Tiramisu", ref?.name)
            val saved = repository.observeAll().first().single()
            assertEquals(DishCategory.DESSERT, saved.category)
            assertEquals(saved.id, ref?.id)
        }

    @Test
    fun `edited text no longer matches the selection and creates a new dish`() =
        runTest {
            val selected = DishRef(DishId(9), "Pâtes")
            val ref = ResolveDishRef(FakeDishRepository())("Pâtes carbo", selected, DishCategory.OTHER)
            assertEquals("Pâtes carbo", ref?.name)
        }
}
