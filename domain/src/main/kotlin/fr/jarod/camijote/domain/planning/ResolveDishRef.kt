package fr.jarod.camijote.domain.planning

import fr.jarod.camijote.domain.model.Dish
import fr.jarod.camijote.domain.model.DishCategory
import fr.jarod.camijote.domain.model.DishId
import fr.jarod.camijote.domain.model.DishRef
import fr.jarod.camijote.domain.repository.DishRepository
import fr.jarod.camijote.domain.text.normalizedForSearch
import kotlinx.coroutines.flow.first

/** Turns the text typed in a meal field into a dish reference, creating the dish when it is new. */
class ResolveDishRef(
    private val dishes: DishRepository,
) {
    /**
     * Returns `null` for a blank [text]. Otherwise keeps [selected] when it still matches the text,
     * reuses a library dish with the same name, or saves a new dish of [newDishCategory].
     */
    suspend operator fun invoke(
        text: String,
        selected: DishRef?,
        newDishCategory: DishCategory,
    ): DishRef? {
        val name = text.trim()
        if (name.isEmpty()) return null
        val key = name.normalizedForSearch()
        val known =
            selected?.takeIf { it.name.normalizedForSearch() == key }
                ?: dishes
                    .observeAll()
                    .first()
                    .firstOrNull { it.name.normalizedForSearch() == key }
                    ?.toRef()
        return known ?: DishRef(dishes.save(Dish(DishId.UNSAVED, name, newDishCategory)), name)
    }
}
