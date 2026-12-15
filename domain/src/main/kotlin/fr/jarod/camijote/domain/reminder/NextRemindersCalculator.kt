package fr.jarod.camijote.domain.reminder

import fr.jarod.camijote.domain.model.FunTiming
import fr.jarod.camijote.domain.model.PlannedMeal
import fr.jarod.camijote.domain.model.Settings
import java.time.LocalDateTime

/** Computes the reminders still to send; a pure function of settings, planning and current time. */
object NextRemindersCalculator {
    private const val FUN_BEFORE_MEAL_MINUTES = 5L
    private const val FUN_AFTER_MENU_MINUTES = 1L

    /** Reminders strictly after [now], sorted by time (menu first when two share the same instant). */
    fun calculate(
        settings: Settings,
        meals: List<PlannedMeal>,
        now: LocalDateTime,
    ): List<ReminderEvent> =
        meals
            .filter { it.hasMenu }
            .flatMap { eventsOf(it, settings) }
            .filter { it.triggerAt > now }
            .sortedWith(compareBy({ it.triggerAt }, { it.kind }, { it.slot }))

    private fun eventsOf(
        meal: PlannedMeal,
        settings: Settings,
    ): List<ReminderEvent> {
        val schedule = settings.scheduleOf(meal.slot)?.takeIf { it.enabled } ?: return emptyList()
        val mealAt = LocalDateTime.of(meal.date, schedule.timeOn(meal.date))
        val menuAt = mealAt.minusMinutes(settings.reminderLeadMinutes.toLong())
        val menu = ReminderEvent(menuAt, ReminderKind.MENU, meal.date, meal.slot)
        if (!settings.funNotificationEnabled) return listOf(menu)
        val funAt =
            when (settings.funTiming) {
                FunTiming.FIVE_MINUTES_BEFORE_MEAL -> mealAt.minusMinutes(FUN_BEFORE_MEAL_MINUTES)
                FunTiming.RIGHT_AFTER_MENU -> menuAt.plusMinutes(FUN_AFTER_MENU_MINUTES)
            }
        return listOf(menu, ReminderEvent(funAt, ReminderKind.FUN, meal.date, meal.slot))
    }
}
