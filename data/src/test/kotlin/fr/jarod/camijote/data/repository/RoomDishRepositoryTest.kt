package fr.jarod.camijote.data.repository

import app.cash.turbine.test
import fr.jarod.camijote.domain.model.Dish
import fr.jarod.camijote.domain.model.DishCategory
import fr.jarod.camijote.domain.model.DishId
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RoomDishRepositoryTest : DatabaseTest() {
    private val repository get() = RoomDishRepository(database.dishDao())

    @Test
    fun `saving a new dish assigns an id`() =
        runTest {
            val id = repository.save(Dish(DishId.UNSAVED, "Lasagnes", DishCategory.PASTA))
            assertNotEquals(DishId.UNSAVED, id)
            assertEquals(Dish(id, "Lasagnes", DishCategory.PASTA), repository.findById(id))
        }

    @Test
    fun `saving an existing dish updates it`() =
        runTest {
            val id = repository.save(Dish(DishId.UNSAVED, "Lasagnes", DishCategory.PASTA))
            repository.save(Dish(id, "Lasagnes maison", DishCategory.MEAT))
            assertEquals("Lasagnes maison", repository.findById(id)?.name)
            assertEquals(DishCategory.MEAT, repository.findById(id)?.category)
        }

    @Test
    fun `dishes are observed sorted by name ignoring case`() =
        runTest {
            repository.save(Dish(DishId.UNSAVED, "tarte", DishCategory.DESSERT))
            repository.save(Dish(DishId.UNSAVED, "Burger", DishCategory.MEAT))
            repository.observeAll().test {
                assertEquals(listOf("Burger", "tarte"), awaitItem().map { it.name })
                repository.save(Dish(DishId.UNSAVED, "Aubergines", DishCategory.VEGGIE))
                assertEquals(listOf("Aubergines", "Burger", "tarte"), awaitItem().map { it.name })
            }
        }

    @Test
    fun `deleting a dish removes it`() =
        runTest {
            val id = repository.save(Dish(DishId.UNSAVED, "Soupe", DishCategory.SOUP))
            repository.delete(id)
            assertNull(repository.findById(id))
        }
}
