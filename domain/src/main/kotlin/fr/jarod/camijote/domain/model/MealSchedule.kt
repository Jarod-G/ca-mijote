package fr.jarod.camijote.domain.model

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime

/** Whether a [slot] is used and at which time it happens on weekdays and on weekends. */
data class MealSchedule(
    val slot: MealSlot,
    val enabled: Boolean,
    val weekdayTime: LocalTime,
    val weekendTime: LocalTime,
) {
    /** Time of the meal on [date]: Saturdays and Sundays use [weekendTime]. */
    fun timeOn(date: LocalDate): LocalTime =
        when (date.dayOfWeek) {
            DayOfWeek.SATURDAY, DayOfWeek.SUNDAY -> weekendTime
            else -> weekdayTime
        }
}
