package fr.jarod.camijote.domain.model

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.time.LocalDate
import java.time.LocalTime

class SettingsTest {
    @Test
    fun `defaults follow the specification`() {
        val lunch = checkNotNull(Settings.DEFAULT.scheduleOf(MealSlot.LUNCH))
        assertEquals(LocalTime.of(12, 30), lunch.weekdayTime)
        assertEquals(LocalTime.of(13, 0), lunch.weekendTime)
        assertEquals(false, Settings.DEFAULT.scheduleOf(MealSlot.SNACK)?.enabled)
        assertEquals(60, Settings.DEFAULT.reminderLeadMinutes)
    }

    @Test
    fun `withSchedule replaces only the matching slot`() {
        val changed = checkNotNull(Settings.DEFAULT.scheduleOf(MealSlot.DINNER)).copy(enabled = false)
        val settings = Settings.DEFAULT.withSchedule(changed)
        assertEquals(false, settings.scheduleOf(MealSlot.DINNER)?.enabled)
        assertEquals(Settings.DEFAULT.scheduleOf(MealSlot.LUNCH), settings.scheduleOf(MealSlot.LUNCH))
    }

    @Test
    fun `weekend dates use the weekend time`() {
        val lunch = checkNotNull(Settings.DEFAULT.scheduleOf(MealSlot.LUNCH))
        assertEquals(LocalTime.of(12, 30), lunch.timeOn(LocalDate.of(2026, 12, 18)))
        assertEquals(LocalTime.of(13, 0), lunch.timeOn(LocalDate.of(2026, 12, 19)))
        assertEquals(LocalTime.of(13, 0), lunch.timeOn(LocalDate.of(2026, 12, 20)))
    }
}
