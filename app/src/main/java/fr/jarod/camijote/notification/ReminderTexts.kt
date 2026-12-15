package fr.jarod.camijote.notification

import android.content.Context
import fr.jarod.camijote.R
import fr.jarod.camijote.domain.model.MealSlot
import fr.jarod.camijote.domain.model.PlannedMeal

/** Builds the localized texts of the reminder notifications. */
class ReminderTexts(
    private val context: Context,
) {
    fun menuTitle(
        slot: MealSlot,
        leadMinutes: Int,
    ): String = context.getString(menuTitleRes(slot), formatLead(leadMinutes))

    fun menuText(meal: PlannedMeal): String =
        listOfNotNull(meal.main?.name, meal.dessert?.name).joinToString(context.getString(R.string.menu_separator))

    fun funTitle(slot: MealSlot): String = context.getString(funTitleRes(slot))

    fun mealLabel(slot: MealSlot): String = context.getString(mealLabelRes(slot))

    fun formatLead(minutes: Int): String {
        val hours = minutes / MINUTES_PER_HOUR
        val rest = minutes % MINUTES_PER_HOUR
        return when {
            hours == 0 -> context.getString(R.string.duration_minutes, rest)
            rest == 0 -> context.getString(R.string.duration_hours, hours)
            else -> context.getString(R.string.duration_hours_minutes, hours, rest)
        }
    }

    private fun menuTitleRes(slot: MealSlot): Int =
        when (slot) {
            MealSlot.BREAKFAST -> R.string.menu_title_breakfast
            MealSlot.LUNCH -> R.string.menu_title_lunch
            MealSlot.SNACK -> R.string.menu_title_snack
            MealSlot.DINNER -> R.string.menu_title_dinner
        }

    private fun funTitleRes(slot: MealSlot): Int =
        when (slot) {
            MealSlot.BREAKFAST -> R.string.fun_title_breakfast
            MealSlot.LUNCH -> R.string.fun_title_lunch
            MealSlot.SNACK -> R.string.fun_title_snack
            MealSlot.DINNER -> R.string.fun_title_dinner
        }

    private fun mealLabelRes(slot: MealSlot): Int =
        when (slot) {
            MealSlot.BREAKFAST -> R.string.meal_label_breakfast
            MealSlot.LUNCH -> R.string.meal_label_lunch
            MealSlot.SNACK -> R.string.meal_label_snack
            MealSlot.DINNER -> R.string.meal_label_dinner
        }

    private companion object {
        const val MINUTES_PER_HOUR = 60
    }
}
