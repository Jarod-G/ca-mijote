package fr.jarod.camijote.scheduling

import android.content.Context
import android.content.Intent
import fr.jarod.camijote.domain.model.MealSlot
import fr.jarod.camijote.domain.reminder.ReminderEvent
import fr.jarod.camijote.domain.reminder.ReminderKind
import java.time.LocalDate
import java.time.LocalDateTime

/** Converts a [ReminderEvent] to and from the extras of the alarm intent. */
object ReminderIntents {
    const val ACTION_FIRE = "fr.jarod.camijote.action.FIRE_REMINDER"
    private const val EXTRA_TRIGGER_AT = "triggerAt"
    private const val EXTRA_KIND = "kind"
    private const val EXTRA_DATE = "date"
    private const val EXTRA_SLOT = "slot"

    fun fireIntent(
        context: Context,
        event: ReminderEvent,
    ): Intent =
        Intent(context, ReminderReceiver::class.java)
            .setAction(ACTION_FIRE)
            .putExtra(EXTRA_TRIGGER_AT, event.triggerAt.toString())
            .putExtra(EXTRA_KIND, event.kind.name)
            .putExtra(EXTRA_DATE, event.date.toString())
            .putExtra(EXTRA_SLOT, event.slot.name)

    /** Returns the event carried by [intent], or `null` when an extra is missing or unreadable. */
    fun eventOf(intent: Intent): ReminderEvent? =
        runCatching {
            ReminderEvent(
                LocalDateTime.parse(intent.requireExtra(EXTRA_TRIGGER_AT)),
                ReminderKind.valueOf(intent.requireExtra(EXTRA_KIND)),
                LocalDate.parse(intent.requireExtra(EXTRA_DATE)),
                MealSlot.valueOf(intent.requireExtra(EXTRA_SLOT)),
            )
        }.getOrNull()

    private fun Intent.requireExtra(name: String): String =
        requireNotNull(getStringExtra(name)) { "Missing extra $name" }
}
