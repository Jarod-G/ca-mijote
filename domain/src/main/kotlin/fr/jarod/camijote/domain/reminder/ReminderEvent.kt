package fr.jarod.camijote.domain.reminder

import fr.jarod.camijote.domain.model.MealSlot
import java.time.LocalDate
import java.time.LocalDateTime

enum class ReminderKind { MENU, FUN }

/** A notification to send at [triggerAt] for the meal of [slot] on [date]. */
data class ReminderEvent(
    val triggerAt: LocalDateTime,
    val kind: ReminderKind,
    val date: LocalDate,
    val slot: MealSlot,
)
