package fr.jarod.camijote.domain.reminder

import fr.jarod.camijote.domain.planning.PlanningWindow
import fr.jarod.camijote.domain.repository.PlanningRepository
import fr.jarod.camijote.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.first
import java.time.Clock
import java.time.LocalDate
import java.time.LocalDateTime

/** Finds the next reminder to schedule, if any. */
class GetNextReminder(
    private val settings: SettingsRepository,
    private val planning: PlanningRepository,
    private val clock: Clock,
) {
    suspend operator fun invoke(): ReminderEvent? {
        val window = PlanningWindow.of(LocalDate.now(clock))
        val meals = planning.get(window.currentWeekStart, window.end)
        return NextRemindersCalculator
            .calculate(settings.settings.first(), meals, LocalDateTime.now(clock))
            .firstOrNull()
    }
}
