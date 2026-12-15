package fr.jarod.camijote.domain.planning

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.LocalDate

class PlanningWindowTest {
    private val wednesday = LocalDate.of(2026, 12, 16)
    private val window = PlanningWindow.of(wednesday)

    @Test
    fun `window starts on the Monday of the current ISO week`() {
        assertEquals(LocalDate.of(2026, 12, 14), window.currentWeekStart)
        assertEquals(LocalDate.of(2026, 12, 21), window.nextWeekStart)
        assertEquals(LocalDate.of(2026, 12, 27), window.end)
    }

    @Test
    fun `a Monday is its own week start`() {
        assertEquals(LocalDate.of(2026, 12, 14), PlanningWindow.of(LocalDate.of(2026, 12, 14)).currentWeekStart)
    }

    @Test
    fun `a Sunday belongs to the week that started six days before`() {
        assertEquals(LocalDate.of(2026, 12, 14), PlanningWindow.of(LocalDate.of(2026, 12, 20)).currentWeekStart)
    }

    @Test
    fun `window follows ISO weeks across a year change`() {
        assertEquals(LocalDate.of(2026, 12, 28), PlanningWindow.of(LocalDate.of(2027, 1, 1)).currentWeekStart)
    }

    @Test
    fun `dates of the two weeks are inside, others are outside`() {
        assertTrue(LocalDate.of(2026, 12, 14) in window)
        assertTrue(LocalDate.of(2026, 12, 27) in window)
        assertFalse(LocalDate.of(2026, 12, 13) in window)
        assertFalse(LocalDate.of(2026, 12, 28) in window)
    }

    @Test
    fun `days of a week are seven consecutive days from its Monday`() {
        val days = window.daysOf(PlanningWeek.NEXT)
        assertEquals(7, days.size)
        assertEquals(LocalDate.of(2026, 12, 21), days.first())
        assertEquals(LocalDate.of(2026, 12, 27), days.last())
    }
}
