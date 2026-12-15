package fr.jarod.camijote.domain.planning

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

/** The two weeks that can be edited: the current ISO week and the next one. */
data class PlanningWindow(
    val currentWeekStart: LocalDate,
) {
    val nextWeekStart: LocalDate get() = currentWeekStart.plusWeeks(1)

    /** Last day of the window, included. */
    val end: LocalDate get() = currentWeekStart.plusDays(DAYS_IN_WINDOW - 1L)

    operator fun contains(date: LocalDate): Boolean = date >= currentWeekStart && date <= end

    fun startOf(week: PlanningWeek): LocalDate =
        when (week) {
            PlanningWeek.CURRENT -> currentWeekStart
            PlanningWeek.NEXT -> nextWeekStart
        }

    fun daysOf(week: PlanningWeek): List<LocalDate> {
        val start = startOf(week)
        return List(DAYS_IN_WEEK) { start.plusDays(it.toLong()) }
    }

    companion object {
        private const val DAYS_IN_WEEK = 7
        private const val DAYS_IN_WINDOW = 14

        fun of(today: LocalDate): PlanningWindow =
            PlanningWindow(today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)))
    }
}

enum class PlanningWeek { CURRENT, NEXT }
