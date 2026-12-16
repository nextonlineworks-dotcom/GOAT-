package com.example.notifications

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.BuildConfig
import com.example.data.UserPreferencesRepository
import com.example.update.AppUpdateChecker
import com.example.update.AppUpdateStatus
import kotlinx.coroutines.flow.first

/**
 * Periodically checks in the background if a newer GOAT APK update is ready to install
 * and sends a local Android push notification once per new version.
 */
class AppUpdateCheckWorker(
    appContext: Context,
    workerParams: WorkerParameters,
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val prefsRepo = UserPreferencesRepository(applicationContext)
        val prefs = prefsRepo.preferencesFlow.first()
        if (!prefs.autoCheckUpdates) {
            return Result.success()
        }

        val status = AppUpdateChecker.checkLatestRelease(
            currentVersion = BuildConfig.VERSION_NAME,
        )
        if (status is AppUpdateStatus.UpdateAvailable) {
            if (prefs.lastNotifiedUpdateVersion != status.latestVersion) {
                GoatNotificationHelper.showAppUpdateAvailable(
                    context = applicationContext,
                    language = prefs.language,
                    latestVersion = status.latestVersion,
                )
                prefsRepo.setLastNotifiedUpdateVersion(status.latestVersion)
            }
        }
        return Result.success()
    }
}
