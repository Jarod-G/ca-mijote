package fr.jarod.camijote.ui.planning

import fr.jarod.camijote.domain.model.Dish
import fr.jarod.camijote.domain.model.DishRef
import fr.jarod.camijote.domain.model.MealSlot
import fr.jarod.camijote.domain.model.PlannedMeal
import fr.jarod.camijote.domain.planning.PlanningWeek
import java.time.LocalDate
import java.time.LocalTime

data class SlotUi(
    val slot: MealSlot,
    val time: LocalTime,
    val meal: PlannedMeal?,
)

data class DayUi(
    val date: LocalDate,
    val slots: List<SlotUi>,
)

/** Meal sheet content; the texts hold what the user typed, the refs the dish picked from the library. */
data class MealEditor(
    val date: LocalDate,
    val slot: MealSlot,
    val mainText: String,
    val mainRef: DishRef?,
    val dessertText: String,
    val dessertRef: DishRef?,
    val note: String,
    val mainSuggestions: List<Dish> = emptyList(),
    val dessertSuggestions: List<Dish> = emptyList(),
)

/** The meal coming up first, with the time left before it starts. */
data class NextMealUi(
    val meal: PlannedMeal,
    val time: LocalTime,
    val minutesUntil: Long,
)

data class PlanningUiState(
    val week: PlanningWeek = PlanningWeek.CURRENT,
    val days: List<DayUi> = emptyList(),
    val hasEnabledSlots: Boolean = true,
    val today: LocalDate = LocalDate.MIN,
    val nextMeal: NextMealUi? = null,
    val editor: MealEditor? = null,
    val confirmDuplicate: Boolean = false,
)
