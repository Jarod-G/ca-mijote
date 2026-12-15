package fr.jarod.camijote.scheduling

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import dagger.hilt.android.qualifiers.ApplicationContext
import fr.jarod.camijote.domain.reminder.GetNextReminder
import fr.jarod.camijote.domain.reminder.ReminderEvent
import java.time.Clock
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

/** Keeps a single alarm set for the next reminder, replacing the previous one. */
@Singleton
class ReminderScheduler
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
        private val getNextReminder: GetNextReminder,
        private val clock: Clock,
    ) {
        private val alarmManager = context.getSystemService(AlarmManager::class.java)

        /** Programs the next reminder, or cancels the alarm when none remains. */
        suspend fun scheduleNext() {
            val event = getNextReminder()
            if (event == null) {
                alarmManager.cancel(pendingIntent(null))
                return
            }
            val triggerAtMillis =
                event.triggerAt
                    .atZone(clock.zone)
                    .toInstant()
                    .toEpochMilli()
            val pending = pendingIntent(event)
            if (alarmManager.canScheduleExactAlarms()) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pending)
            } else {
                alarmManager.setWindow(AlarmManager.RTC_WAKEUP, triggerAtMillis, WINDOW_MILLIS, pending)
            }
        }

        private fun pendingIntent(event: ReminderEvent?): PendingIntent {
            val intent =
                event?.let { ReminderIntents.fireIntent(context, it) }
                    ?: Intent(context, ReminderReceiver::class.java).setAction(ReminderIntents.ACTION_FIRE)
            return PendingIntent.getBroadcast(
                context,
                REQUEST_CODE,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        }

        private companion object {
            const val REQUEST_CODE = 100
            val WINDOW_MILLIS = TimeUnit.MINUTES.toMillis(5)
        }
    }
