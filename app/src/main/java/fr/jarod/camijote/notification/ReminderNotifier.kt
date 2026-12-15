package fr.jarod.camijote.notification

import android.annotation.SuppressLint
import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import fr.jarod.camijote.MainActivity
import fr.jarod.camijote.R
import fr.jarod.camijote.domain.model.MealSlot
import fr.jarod.camijote.domain.model.PlannedMeal
import fr.jarod.camijote.domain.reminder.ReminderKind
import fr.jarod.camijote.domain.reminder.ReminderPayload
import fr.jarod.camijote.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.first
import java.time.LocalDate
import javax.inject.Inject

/** Posts the reminder notifications; does nothing when the notification permission is missing. */
class ReminderNotifier
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
        private val settings: SettingsRepository,
    ) {
        private val texts = ReminderTexts(context)

        suspend fun post(payload: ReminderPayload) {
            val event = payload.event
            val notification =
                when (event.kind) {
                    ReminderKind.MENU -> menuNotification(payload.meal, settings.settings.first().reminderLeadMinutes)
                    ReminderKind.FUN -> funNotification(payload.meal.slot, payload.funText.orEmpty())
                }
            notify(notificationId(event.date, event.slot, event.kind), notification)
        }

        /** Sends a sample menu notification so the user can check that reminders reach them. */
        suspend fun postTest() {
            val leadMinutes = settings.settings.first().reminderLeadMinutes
            val sample =
                texts.menuTitle(MealSlot.LUNCH, leadMinutes) to context.getString(R.string.test_notification_text)
            notify(TEST_NOTIFICATION_ID, builder(NotificationChannels.MENU, sample.first, sample.second).build())
        }

        private fun menuNotification(
            meal: PlannedMeal,
            leadMinutes: Int,
        ) = builder(NotificationChannels.MENU, texts.menuTitle(meal.slot, leadMinutes), texts.menuText(meal))
            .setStyle(NotificationCompat.BigTextStyle().bigText(bigText(meal)))
            .build()

        private fun bigText(meal: PlannedMeal): String =
            listOfNotNull(texts.menuText(meal), meal.note?.takeIf { it.isNotBlank() }).joinToString("\n")

        private fun funNotification(
            slot: MealSlot,
            text: String,
        ) = builder(NotificationChannels.FUN, texts.funTitle(slot), text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .build()

        private fun builder(
            channel: String,
            title: String,
            text: String,
        ) = NotificationCompat
            .Builder(context, channel)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(text)
            .setAutoCancel(true)
            .setContentIntent(openAppIntent())

        private fun openAppIntent(): PendingIntent =
            PendingIntent.getActivity(
                context,
                0,
                Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )

        @SuppressLint("MissingPermission")
        private fun notify(
            id: Int,
            notification: Notification,
        ) {
            val manager = NotificationManagerCompat.from(context)
            if (manager.areNotificationsEnabled()) manager.notify(id, notification)
        }

        private fun notificationId(
            date: LocalDate,
            slot: MealSlot,
            kind: ReminderKind,
        ): Int = listOf(date, slot, kind).hashCode()

        private companion object {
            const val TEST_NOTIFICATION_ID = 1
        }
    }
