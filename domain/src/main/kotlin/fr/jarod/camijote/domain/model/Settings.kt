package fr.jarod.camijote.domain.model

import java.time.LocalTime

/** User preferences driving the reminders. */
data class Settings(
    val schedules: List<MealSchedule>,
    val reminderLeadMinutes: Int,
    val funTone: FunTone,
    val funNotificationEnabled: Boolean,
    val funTiming: FunTiming,
    val dynamicColors: Boolean = false,
) {
    /** Schedule of [slot], or `null` when it is not configured. */
    fun scheduleOf(slot: MealSlot): MealSchedule? = schedules.firstOrNull { it.slot == slot }

    /** Copy where the schedule of [updated]'s slot is replaced by [updated]. */
    fun withSchedule(updated: MealSchedule): Settings =
        copy(schedules = schedules.map { if (it.slot == updated.slot) updated else it })

    companion object {
        const val DEFAULT_LEAD_MINUTES = 60

        /** Lead time choices offered to the user, in minutes. */
        val LEAD_MINUTES_CHOICES = listOf(15, 30, 60, 90, 120)

        val DEFAULT =
            Settings(
                schedules =
                    listOf(
                        MealSchedule(MealSlot.BREAKFAST, true, LocalTime.of(7, 30), LocalTime.of(9, 30)),
                        MealSchedule(MealSlot.LUNCH, true, LocalTime.of(12, 30), LocalTime.of(13, 0)),
                        MealSchedule(MealSlot.SNACK, false, LocalTime.of(16, 30), LocalTime.of(16, 30)),
                        MealSchedule(MealSlot.DINNER, true, LocalTime.of(19, 30), LocalTime.of(20, 0)),
                    ),
                reminderLeadMinutes = DEFAULT_LEAD_MINUTES,
                funTone = FunTone.DROLE,
                funNotificationEnabled = true,
                funTiming = FunTiming.FIVE_MINUTES_BEFORE_MEAL,
            )
    }
}
