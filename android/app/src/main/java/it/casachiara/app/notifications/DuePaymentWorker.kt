package it.casachiara.app.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import it.casachiara.app.MainActivity
import it.casachiara.app.R
import it.casachiara.app.data.AppDatabase
import it.casachiara.app.data.PaymentRepository
import it.casachiara.app.data.SettingsManager
import it.casachiara.app.util.Formatters
import java.time.LocalDate
import kotlinx.coroutines.flow.first

class DuePaymentWorker(
    context: Context,
    workerParameters: WorkerParameters
) : CoroutineWorker(context, workerParameters) {

    override suspend fun doWork(): Result = try {
        val settings = SettingsManager(applicationContext).settings.first()
        if (!settings.notificationsEnabled) return Result.success()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) return Result.success()

        val notificationManager = NotificationManagerCompat.from(applicationContext)
        if (!notificationManager.areNotificationsEnabled()) return Result.success()

        val repository = PaymentRepository(
            AppDatabase.getInstance(applicationContext),
            applicationContext
        )
        repository.ensureOccurrences()
        val reminders = repository.dueReminders()
        if (reminders.isEmpty()) return Result.success()

        createNotificationChannel()
        val channel = applicationContext.getSystemService(NotificationManager::class.java)
            .getNotificationChannel(CHANNEL_ID)
        if (channel?.importance == NotificationManager.IMPORTANCE_NONE) return Result.success()

        val today = LocalDate.now()

        reminders.forEach { reminder ->
            val title = when {
                reminder.dueDate.isBefore(today) -> applicationContext.getString(
                    R.string.data_notification_payment_overdue
                )
                reminder.dueDate.isEqual(today) -> applicationContext.getString(
                    R.string.data_notification_payment_due_today
                )
                else -> applicationContext.getString(R.string.data_notification_payment_upcoming)
            }
            val text = applicationContext.getString(
                R.string.data_notification_payment_body,
                reminder.paymentName,
                Formatters.currency(reminder.amountCents),
                Formatters.shortDate(reminder.dueDate)
            )
            val intent = Intent(applicationContext, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
            val pendingIntent = PendingIntent.getActivity(
                applicationContext,
                0,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(title)
                .setContentText(text)
                .setStyle(NotificationCompat.BigTextStyle().bigText(text))
                .setContentIntent(pendingIntent)
                .setAutoCancel(true)
                .setOnlyAlertOnce(true)
                .setCategory(NotificationCompat.CATEGORY_REMINDER)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .build()

            try {
                notificationManager.notify((reminder.occurrenceId % Int.MAX_VALUE).toInt(), notification)
                repository.markReminderSent(reminder.occurrenceId)
            } catch (_: SecurityException) {
                return@forEach
            }
        }

        Result.success()
    } catch (_: Exception) {
        Result.retry()
    }

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            applicationContext.getString(
                R.string.data_notification_channel_name,
                applicationContext.getString(R.string.app_name)
            ),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = applicationContext.getString(R.string.data_notification_channel_description)
        }
        val manager = applicationContext.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(channel)
    }

    private companion object {
        const val CHANNEL_ID = "casachiara_due_payments"
    }
}
