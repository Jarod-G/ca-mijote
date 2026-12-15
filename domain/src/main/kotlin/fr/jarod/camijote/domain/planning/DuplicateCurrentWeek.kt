package fr.jarod.camijote.domain.planning

import fr.jarod.camijote.domain.repository.PlanningRepository
import java.time.Clock
import java.time.LocalDate

/** Copies the current week onto the next one, replacing whatever the next week held. */
class DuplicateCurrentWeek(
    private val planning: PlanningRepository,
    private val clock: Clock,
) {
    /** Returns the number of meals copied. */
    suspend operator fun invoke(): Int {
        val window = PlanningWindow.of(LocalDate.now(clock))
        val current = planning.get(window.currentWeekStart, window.nextWeekStart.minusDays(1))
        val copies =
            current
                .filterNot { it.isBlank }
                .map { it.copy(date = it.date.plusWeeks(1)) }
        planning.replaceRange(window.nextWeekStart, window.end, copies)
        return copies.size
    }
}
