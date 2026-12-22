package it.casachiara.app.notifications

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

class ReminderManager(context: Context) {
    private val workManager = WorkManager.getInstance(context.applicationContext)

    fun updateSchedule(enabled: Boolean) {
        if (enabled) {
            val periodicRequest = PeriodicWorkRequestBuilder<DuePaymentWorker>(
                repeatInterval = 12,
                repeatIntervalTimeUnit = TimeUnit.HOURS
            ).build()
            val immediateRequest = OneTimeWorkRequestBuilder<DuePaymentWorker>().build()

            workManager.enqueueUniquePeriodicWork(
                PERIODIC_WORK_NAME,
                ExistingPeriodicWorkPolicy.UPDATE,
                periodicRequest
            )
            workManager.enqueueUniqueWork(
                IMMEDIATE_WORK_NAME,
                ExistingWorkPolicy.REPLACE,
                immediateRequest
            )
        } else {
            workManager.cancelUniqueWork(PERIODIC_WORK_NAME)
            workManager.cancelUniqueWork(IMMEDIATE_WORK_NAME)
        }
    }

    private companion object {
        const val PERIODIC_WORK_NAME = "casachiara_due_payments_periodic"
        const val IMMEDIATE_WORK_NAME = "casachiara_due_payments_immediate"
    }
}
