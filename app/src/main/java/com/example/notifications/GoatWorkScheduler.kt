package com.example.notifications

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import java.util.Calendar
import java.util.concurrent.TimeUnit

object GoatWorkScheduler {
    private const val UNIQUE_DAILY_REMINDER_WORK = "goat_daily_task_reminder_periodic"
    private const val UNIQUE_TEST_REMINDER_WORK = "goat_daily_task_reminder_test"
    private const val UNIQUE_APP_UPDATE_CHECK_WORK = "goat_app_update_check_periodic"
    private const val UNIQUE_PASSKEY_REMINDER_WORK = "goat_passkey_security_reminder_periodic"
    const val PASSKEY_REMINDER_INTERVAL_MINUTES: Long = 20L

    /**
     * Schedules or cancels the daily WorkManager periodic reminder at the user's preferred hour.
     */
    fun syncDailyTaskReminder(
        context: Context,
        enabled: Boolean,
        reminderHour: Int,
    ) {
        runCatching {
            val workManager = WorkManager.getInstance(context.applicationContext)
            if (!enabled) {
                workManager.cancelUniqueWork(UNIQUE_DAILY_REMINDER_WORK)
                return
            }

            val initialDelayMs = computeInitialDelayMillis(reminderHour.coerceIn(0, 23))
            val request = PeriodicWorkRequestBuilder<DailyTaskReminderWorker>(24, TimeUnit.HOURS)
                .setInitialDelay(initialDelayMs, TimeUnit.MILLISECONDS)
                .addTag("goat_daily_reminders")
                .build()

            workManager.enqueueUniquePeriodicWork(
                UNIQUE_DAILY_REMINDER_WORK,
                ExistingPeriodicWorkPolicy.UPDATE,
                request,
            )
        }
    }

    /**
     * Triggers a one-time WorkManager daily task reminder immediately so users can test alerts.
     */
    fun triggerTestDailyReminder(context: Context) {
        runCatching {
            val workManager = WorkManager.getInstance(context.applicationContext)
            val request = OneTimeWorkRequestBuilder<DailyTaskReminderWorker>()
                .setInputData(workDataOf(DailyTaskReminderWorker.KEY_FORCE_NOTIFY to true))
                .addTag("goat_daily_reminders_test")
                .build()

            workManager.enqueueUniqueWork(
                UNIQUE_TEST_REMINDER_WORK,
                ExistingWorkPolicy.REPLACE,
                request,
            )
        }
    }

    /**
     * Schedules or cancels periodic background checks (every 6 hours when online)
     * to notify the user whenever a newer GOAT update APK is ready to install.
     */
    fun syncPeriodicUpdateCheck(
        context: Context,
        enabled: Boolean,
    ) {
        runCatching {
            val workManager = WorkManager.getInstance(context.applicationContext)
            if (!enabled) {
                workManager.cancelUniqueWork(UNIQUE_APP_UPDATE_CHECK_WORK)
                return
            }

            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()

            val request = PeriodicWorkRequestBuilder<AppUpdateCheckWorker>(6, TimeUnit.HOURS)
                .setConstraints(constraints)
                .addTag("goat_app_update_check")
                .build()

            workManager.enqueueUniquePeriodicWork(
                UNIQUE_APP_UPDATE_CHECK_WORK,
                ExistingPeriodicWorkPolicy.KEEP,
                request,
            )
        }
    }

    /**
     * Schedules a periodic push notification every 20 minutes reminding registered users
     * to add a passkey to secure their GOAT account. Cancels immediately once passkey is enabled.
     */
    fun syncPasskeySecurityReminder(
        context: Context,
        shouldRemind: Boolean,
        resetSchedule: Boolean = false,
    ) {
        runCatching {
            val workManager = WorkManager.getInstance(context.applicationContext)
            if (!shouldRemind) {
                workManager.cancelUniqueWork(UNIQUE_PASSKEY_REMINDER_WORK)
                return
            }

            val request = PeriodicWorkRequestBuilder<PasskeyReminderWorker>(
                PASSKEY_REMINDER_INTERVAL_MINUTES,
                TimeUnit.MINUTES,
            )
                .setInitialDelay(PASSKEY_REMINDER_INTERVAL_MINUTES, TimeUnit.MINUTES)
                .addTag("goat_passkey_security_reminder")
                .build()

            workManager.enqueueUniquePeriodicWork(
                UNIQUE_PASSKEY_REMINDER_WORK,
                if (resetSchedule) ExistingPeriodicWorkPolicy.UPDATE else ExistingPeriodicWorkPolicy.KEEP,
                request,
            )
        }
    }

    /**
     * Enqueues a WorkManager OneTimeWorkRequest to process & notify the user about a
     * Coin Exchange, Wallet Recharge, or Bank/Universal Transfer request.
     */
    fun enqueueTransactionNotification(
        context: Context,
        txId: Int,
        txType: String,
        referenceCode: String,
        methodLabel: String,
        amountSummary: String,
        delaySeconds: Long,
        markCompleted: Boolean,
    ) {
        runCatching {
            val workManager = WorkManager.getInstance(context.applicationContext)
            val request = OneTimeWorkRequestBuilder<TransactionNotificationWorker>()
                .setInitialDelay(delaySeconds.coerceAtLeast(0L), TimeUnit.SECONDS)
                .setInputData(
                    workDataOf(
                        TransactionNotificationWorker.KEY_TX_ID to txId,
                        TransactionNotificationWorker.KEY_TX_TYPE to txType,
                        TransactionNotificationWorker.KEY_REFERENCE_CODE to referenceCode,
                        TransactionNotificationWorker.KEY_METHOD_LABEL to methodLabel,
                        TransactionNotificationWorker.KEY_AMOUNT_SUMMARY to amountSummary,
                        TransactionNotificationWorker.KEY_MARK_COMPLETED to markCompleted,
                    )
                )
                .addTag("goat_tx_notification")
                .build()

            workManager.enqueueUniqueWork(
                "goat_tx_notify_$txId",
                ExistingWorkPolicy.REPLACE,
                request,
            )
        }
    }

    private fun computeInitialDelayMillis(targetHour: Int): Long {
        val now = Calendar.getInstance()
        val nextRun = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, targetHour)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= now.timeInMillis) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }
        return (nextRun.timeInMillis - now.timeInMillis).coerceAtLeast(60_000L)
    }
}
