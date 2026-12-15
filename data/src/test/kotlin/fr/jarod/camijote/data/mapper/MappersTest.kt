package fr.jarod.camijote.data.mapper

import fr.jarod.camijote.data.db.DishEntity
import fr.jarod.camijote.data.db.PlannedMealEntity
import fr.jarod.camijote.domain.model.Dish
import fr.jarod.camijote.domain.model.DishCategory
import fr.jarod.camijote.domain.model.DishId
import fr.jarod.camijote.domain.model.DishRef
import fr.jarod.camijote.domain.model.MealSlot
import fr.jarod.camijote.domain.model.PlannedMeal
import fr.jarod.camijote.domain.model.Settings
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class MappersTest {
    @Test
    fun `dish round trips through its entity`() {
        val dish = Dish(DishId(7), "Curry", DishCategory.MEAT)
        assertEquals(dish, dish.toEntity().toDomain())
    }

    @Test
    fun `unknown dish category falls back to other`() {
        assertEquals(DishCategory.OTHER, DishEntity(1, "X", "UNKNOWN").toDomain().category)
    }

    @Test
    fun `planned meal round trips through its entity`() {
        val meal =
            PlannedMeal(
                LocalDate.of(2026, 12, 16),
                MealSlot.DINNER,
                DishRef(DishId(1), "Pizza"),
                DishRef(DishId(2), "Glace"),
                "à deux",
            )
        assertEquals(meal, meal.toEntity().toDomain())
    }

    @Test
    fun `entity with a missing name has no dish reference`() {
        val entity = PlannedMealEntity("2026-12-16", "LUNCH", mainId = 1, mainName = null, null, null, null)
        assertNull(entity.toDomain().main)
    }

    @Test
    fun `settings round trip through their dto`() {
        assertEquals(Settings.DEFAULT, Settings.DEFAULT.toDto().toDomain())
    }

    @Test
    fun `unknown tone in a stored dto falls back to the default tone`() {
        val dto = Settings.DEFAULT.toDto().copy(funTone = "FUTUR")
        assertEquals(Settings.DEFAULT.funTone, dto.toDomain().funTone)
    }

    @Test
    fun `dto missing a slot gets its default schedule`() {
        val dto = Settings.DEFAULT.toDto().let { it.copy(schedules = it.schedules.drop(1)) }
        assertEquals(Settings.DEFAULT.schedules, dto.toDomain().schedules)
    }

    @Test
    fun `settings dto survives json encoding`() {
        val json = Json.encodeToString(SettingsDto.serializer(), Settings.DEFAULT.toDto())
        assertEquals(Settings.DEFAULT, Json.decodeFromString(SettingsDto.serializer(), json).toDomain())
    }
}
