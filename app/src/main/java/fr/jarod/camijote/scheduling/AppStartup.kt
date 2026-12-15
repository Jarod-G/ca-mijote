package fr.jarod.camijote.scheduling

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import dagger.hilt.android.qualifiers.ApplicationContext
import fr.jarod.camijote.domain.planning.PlanningWindow
import fr.jarod.camijote.domain.planning.PurgePastWeeks
import fr.jarod.camijote.domain.repository.PlanningRepository
import fr.jarod.camijote.domain.repository.SettingsRepository
import fr.jarod.camijote.notification.NotificationChannels
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.LocalDate
import java.util.concurrent.TimeUnit
import javax.inject.Inject

/** Work done once per process start: channels, purge, daily worker and alarm kept in sync with the data. */
class AppStartup
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
        private val purgePastWeeks: PurgePastWeeks,
        private val scheduler: ReminderScheduler,
        private val settings: SettingsRepository,
        private val planning: PlanningRepository,
        private val clock: Clock,
    ) {
        @OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
        fun start(scope: CoroutineScope) {
            NotificationChannels.createAll(context)
            enqueueDailyPurge()
            scope.launch {
                purgePastWeeks()
                val window = PlanningWindow.of(LocalDate.now(clock))
                combine(settings.settings, planning.observe(window.currentWeekStart, window.end)) { _, _ -> }
                    .debounce(RESCHEDULE_DEBOUNCE_MILLIS)
                    .collect { scheduler.scheduleNext() }
            }
        }

        private fun enqueueDailyPurge() {
            val request = PeriodicWorkRequestBuilder<PurgeWorker>(1, TimeUnit.DAYS).build()
            WorkManager
                .getInstance(context)
                .enqueueUniquePeriodicWork(PurgeWorker.UNIQUE_NAME, ExistingPeriodicWorkPolicy.KEEP, request)
        }

        private companion object {
            const val RESCHEDULE_DEBOUNCE_MILLIS = 300L
        }
    }
