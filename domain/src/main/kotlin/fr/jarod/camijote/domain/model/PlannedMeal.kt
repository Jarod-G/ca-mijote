package fr.jarod.camijote.domain.model

import java.time.LocalDate

/** What is planned for one [slot] of one [date]. */
data class PlannedMeal(
    val date: LocalDate,
    val slot: MealSlot,
    val main: DishRef?,
    val dessert: DishRef?,
    val note: String?,
) {
    /** True when there is a dish to announce; a note alone does not trigger a reminder. */
    val hasMenu: Boolean get() = main != null || dessert != null

    /** True when the meal holds no information at all. */
    val isBlank: Boolean get() = !hasMenu && note.isNullOrBlank()
}
