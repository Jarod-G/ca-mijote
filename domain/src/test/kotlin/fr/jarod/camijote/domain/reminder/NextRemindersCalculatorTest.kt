package fr.jarod.camijote.domain.reminder

import fr.jarod.camijote.domain.fake.meal
import fr.jarod.camijote.domain.model.FunTiming
import fr.jarod.camijote.domain.model.MealSlot
import fr.jarod.camijote.domain.model.Settings
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

class NextRemindersCalculatorTest {
    private val wednesday = LocalDate.of(2026, 12, 16)
    private val saturday = LocalDate.of(2026, 12, 19)
    private val morning = LocalDateTime.of(2026, 12, 16, 8, 0)
    private val settings = Settings.DEFAULT

    private fun calculate(
        meals: List<fr.jarod.camijote.domain.model.PlannedMeal>,
        now: LocalDateTime = morning,
        settings: Settings = this.settings,
    ) = NextRemindersCalculator.calculate(settings, meals, now)

    @Test
    fun `lunch yields a menu reminder one hour before and a fun one five minutes before`() {
        val events = calculate(listOf(meal(wednesday, MealSlot.LUNCH)))
        assertEquals(
            listOf(
                ReminderEvent(LocalDateTime.of(2026, 12, 16, 11, 30), ReminderKind.MENU, wednesday, MealSlot.LUNCH),
                ReminderEvent(LocalDateTime.of(2026, 12, 16, 12, 25), ReminderKind.FUN, wednesday, MealSlot.LUNCH),
            ),
            events,
        )
    }

    @Test
    fun `weekend uses the weekend time`() {
        val events = calculate(listOf(meal(saturday, MealSlot.LUNCH)))
        assertEquals(LocalDateTime.of(2026, 12, 19, 12, 0), events.first().triggerAt)
    }

    @Test
    fun `custom lead time moves the menu reminder`() {
        val events = calculate(listOf(meal(wednesday)), settings = settings.copy(reminderLeadMinutes = 30))
        assertEquals(LocalDateTime.of(2026, 12, 16, 12, 0), events.first().triggerAt)
    }

    @Test
    fun `fun reminder can follow the menu reminder`() {
        val events =
            calculate(listOf(meal(wednesday)), settings = settings.copy(funTiming = FunTiming.RIGHT_AFTER_MENU))
        assertEquals(LocalDateTime.of(2026, 12, 16, 11, 31), events.last().triggerAt)
        assertEquals(ReminderKind.FUN, events.last().kind)
    }

    @Test
    fun `disabled fun notification yields only the menu reminder`() {
        val events = calculate(listOf(meal(wednesday)), settings = settings.copy(funNotificationEnabled = false))
        assertEquals(listOf(ReminderKind.MENU), events.map { it.kind })
    }

    @Test
    fun `disabled slot yields nothing`() {
        assertTrue(calculate(listOf(meal(wednesday, MealSlot.SNACK))).isEmpty())
    }

    @Test
    fun `empty slot yields nothing even with a note`() {
        assertTrue(calculate(listOf(meal(wednesday, main = null, note = "Resto"))).isEmpty())
    }

    @Test
    fun `dessert alone is enough to remind`() {
        assertEquals(2, calculate(listOf(meal(wednesday, main = null, dessert = "Flan"))).size)
    }

    @Test
    fun `past reminders are dropped and a reminder at now is dropped`() {
        val lunch = listOf(meal(wednesday, MealSlot.LUNCH))
        val afterMenu = calculate(lunch, now = LocalDateTime.of(2026, 12, 16, 11, 45))
        assertEquals(listOf(ReminderKind.FUN), afterMenu.map { it.kind })
        val exactlyMenu = calculate(lunch, now = LocalDateTime.of(2026, 12, 16, 11, 30))
        assertEquals(listOf(ReminderKind.FUN), exactlyMenu.map { it.kind })
    }

    @Test
    fun `events are sorted across days and slots`() {
        val events =
            calculate(
                listOf(
                    meal(wednesday.plusDays(1), MealSlot.BREAKFAST),
                    meal(wednesday, MealSlot.DINNER),
                    meal(wednesday, MealSlot.LUNCH),
                ),
            )
        assertEquals(events.sortedBy { it.triggerAt }, events)
        assertEquals(MealSlot.LUNCH, events.first().slot)
        assertEquals(MealSlot.BREAKFAST, events.last().slot)
    }

    @Test
    fun `reminder time can fall on the previous day`() {
        val early = settings.copy(schedules = settings.schedules.map { it.copy(weekdayTime = LocalTime.of(0, 30)) })
        val events = calculate(listOf(meal(wednesday.plusDays(1), MealSlot.BREAKFAST)), settings = early)
        assertEquals(LocalDateTime.of(2026, 12, 16, 23, 30), events.first().triggerAt)
    }
}
