package fr.jarod.camijote.scheduling

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import fr.jarod.camijote.domain.reminder.PrepareReminder
import fr.jarod.camijote.domain.reminder.ReminderEvent
import fr.jarod.camijote.notification.ReminderNotifier
import fr.jarod.camijote.notification.ReminderTexts
import javax.inject.Inject

/** Shows the notification of a fired reminder, then programs the next one. */
class ReminderDispatcher
    @Inject
    constructor(
        @ApplicationContext context: Context,
        private val prepareReminder: PrepareReminder,
        private val notifier: ReminderNotifier,
        private val scheduler: ReminderScheduler,
    ) {
        private val texts = ReminderTexts(context)

        suspend fun dispatch(event: ReminderEvent) {
            try {
                prepareReminder(event, texts.mealLabel(event.slot))?.let { notifier.post(it) }
            } finally {
                scheduler.scheduleNext()
            }
        }
    }
