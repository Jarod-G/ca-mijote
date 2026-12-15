package fr.jarod.camijote.domain.planning

import fr.jarod.camijote.domain.repository.PlanningRepository
import java.time.Clock
import java.time.LocalDate

/** Deletes every meal planned before the current ISO week. */
class PurgePastWeeks(
    private val planning: PlanningRepository,
    private val clock: Clock,
) {
    suspend operator fun invoke() {
        planning.deleteBefore(PlanningWindow.of(LocalDate.now(clock)).currentWeekStart)
    }
}
