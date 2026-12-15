package fr.jarod.camijote.scheduling

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import fr.jarod.camijote.domain.planning.PurgePastWeeks

/** Daily job deleting past weeks and refreshing the alarm. */
@HiltWorker
class PurgeWorker
    @AssistedInject
    constructor(
        @Assisted context: Context,
        @Assisted params: WorkerParameters,
        private val purgePastWeeks: PurgePastWeeks,
        private val scheduler: ReminderScheduler,
    ) : CoroutineWorker(context, params) {
        override suspend fun doWork(): Result {
            purgePastWeeks()
            scheduler.scheduleNext()
            return Result.success()
        }

        companion object {
            const val UNIQUE_NAME = "purge-past-weeks"
        }
    }
