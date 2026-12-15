package fr.jarod.camijote.domain.planning

import fr.jarod.camijote.domain.model.PlannedMeal
import fr.jarod.camijote.domain.repository.PlanningRepository
import java.time.Clock
import java.time.LocalDate

sealed interface SaveMealResult {
    data object Saved : SaveMealResult

    /** The meal held no information, so the slot was emptied. */
    data object Cleared : SaveMealResult

    data class OutsideWindow(
        val date: LocalDate,
    ) : SaveMealResult
}

/** Stores a meal if its date is inside the [PlanningWindow]; a blank meal empties the slot. */
class SavePlannedMeal(
    private val planning: PlanningRepository,
    private val clock: Clock,
) {
    suspend operator fun invoke(meal: PlannedMeal): SaveMealResult {
        if (meal.date !in PlanningWindow.of(LocalDate.now(clock))) return SaveMealResult.OutsideWindow(meal.date)
        if (meal.isBlank) {
            planning.delete(meal.date, meal.slot)
            return SaveMealResult.Cleared
        }
        planning.save(meal)
        return SaveMealResult.Saved
    }
}
