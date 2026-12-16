package com.example.notifications

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.auth.PasswordSecurity
import com.example.data.UserPreferencesRepository
import kotlinx.coroutines.flow.first

/**
 * WorkManager CoroutineWorker that reminds newly registered users every 20 minutes
 * to add a Device Passkey to secure their GOAT account until passkey recovery is enabled.
 */
class PasskeyReminderWorker(
    appContext: Context,
    workerParams: WorkerParameters,
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val prefs = UserPreferencesRepository(applicationContext).preferencesFlow.first()
        val isAdmin = PasswordSecurity.isReservedAdminPhone(prefs.registeredPhone)

        if (!prefs.hasRegisteredAccount || prefs.passkeyRecoveryEnabled || isAdmin) {
            GoatWorkScheduler.syncPasskeySecurityReminder(
                context = applicationContext,
                shouldRemind = false,
            )
            return Result.success()
        }

        GoatNotificationHelper.showPasskeySecurityReminder(
            context = applicationContext,
            language = prefs.language,
        )
        return Result.success()
    }
}
