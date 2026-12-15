package fr.jarod.camijote.data.mapper

import fr.jarod.camijote.data.db.DishEntity
import fr.jarod.camijote.data.db.PlannedMealEntity
import fr.jarod.camijote.domain.model.Dish
import fr.jarod.camijote.domain.model.DishCategory
import fr.jarod.camijote.domain.model.DishId
import fr.jarod.camijote.domain.model.DishRef
import fr.jarod.camijote.domain.model.MealSlot
import fr.jarod.camijote.domain.model.PlannedMeal
import java.time.LocalDate

internal fun DishEntity.toDomain(): Dish =
    Dish(
        id = DishId(id),
        name = name,
        category = DishCategory.entries.firstOrNull { it.name == category } ?: DishCategory.OTHER,
    )

internal fun Dish.toEntity(): DishEntity = DishEntity(id = id.value, name = name, category = category.name)

internal fun PlannedMealEntity.toDomain(): PlannedMeal =
    PlannedMeal(
        date = LocalDate.parse(date),
        slot = MealSlot.valueOf(slot),
        main = dishRef(mainId, mainName),
        dessert = dishRef(dessertId, dessertName),
        note = note,
    )

internal fun PlannedMeal.toEntity(): PlannedMealEntity =
    PlannedMealEntity(
        date = date.toString(),
        slot = slot.name,
        mainId = main?.id?.value,
        mainName = main?.name,
        dessertId = dessert?.id?.value,
        dessertName = dessert?.name,
        note = note,
    )

private fun dishRef(
    id: Long?,
    name: String?,
): DishRef? = if (id != null && name != null) DishRef(DishId(id), name) else null
