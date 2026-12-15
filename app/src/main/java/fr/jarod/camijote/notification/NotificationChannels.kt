package fr.jarod.camijote.notification

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import fr.jarod.camijote.R

object NotificationChannels {
    const val MENU = "menu"
    const val FUN = "fun"

    fun createAll(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(
                MENU,
                context.getString(R.string.channel_menu_name),
                NotificationManager.IMPORTANCE_HIGH,
            ).apply { description = context.getString(R.string.channel_menu_description) },
        )
        manager.createNotificationChannel(
            NotificationChannel(
                FUN,
                context.getString(R.string.channel_fun_name),
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply { description = context.getString(R.string.channel_fun_description) },
        )
    }
}
