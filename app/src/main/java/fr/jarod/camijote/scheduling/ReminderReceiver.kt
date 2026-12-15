package fr.jarod.camijote.scheduling

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Receives the alarm of a reminder and delegates to [ReminderDispatcher]. */
@AndroidEntryPoint
class ReminderReceiver : BroadcastReceiver() {
    @Inject
    lateinit var dispatcher: ReminderDispatcher

    override fun onReceive(
        context: Context,
        intent: Intent,
    ) {
        val event = ReminderIntents.eventOf(intent) ?: return
        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.Default).launch {
            try {
                dispatcher.dispatch(event)
            } finally {
                pending.finish()
            }
        }
    }
}
