package fr.jarod.camijote.domain.reminder

import fr.jarod.camijote.domain.funmessage.FunMessagePicker
import fr.jarod.camijote.domain.funmessage.FunMessageRequest
import fr.jarod.camijote.domain.model.PlannedMeal
import fr.jarod.camijote.domain.repository.DishRepository
import fr.jarod.camijote.domain.repository.FunMessageRepository
import fr.jarod.camijote.domain.repository.PlanningRepository
import fr.jarod.camijote.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.first

/** What to show for a fired [event]: the current [meal] and, for a fun reminder, the chosen phrase. */
data class ReminderPayload(
    val event: ReminderEvent,
    val meal: PlannedMeal,
    val funText: String?,
)

/** Resolves a fired reminder against the latest data; returns `null` when there is nothing to announce. */
class PrepareReminder(
    private val planning: PlanningRepository,
    private val dishes: DishRepository,
    private val settings: SettingsRepository,
    private val funMessages: FunMessageRepository,
    private val picker: FunMessagePicker,
) {
    suspend operator fun invoke(
        event: ReminderEvent,
        mealLabel: String,
    ): ReminderPayload? {
        val meal = planning.find(event.date, event.slot)?.takeIf { it.hasMenu } ?: return null
        return when (event.kind) {
            ReminderKind.MENU -> ReminderPayload(event, meal, funText = null)
            ReminderKind.FUN -> pickFunText(meal, mealLabel)?.let { ReminderPayload(event, meal, it) }
        }
    }

    private suspend fun pickFunText(
        meal: PlannedMeal,
        mealLabel: String,
    ): String? {
        val request =
            FunMessageRequest(
                tone = settings.settings.first().funTone,
                meal = meal,
                mainCategory = meal.main?.let { dishes.findById(it.id)?.category },
                mealLabel = mealLabel,
            )
        val message = picker.pick(funMessages.catalog(), request, funMessages.recentlySent()) ?: return null
        funMessages.markSent(message.template)
        return message.text
    }
}
