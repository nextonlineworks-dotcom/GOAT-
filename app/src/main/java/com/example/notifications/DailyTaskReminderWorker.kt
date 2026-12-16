package com.example.notifications

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.data.BirrTapDatabase
import com.example.data.UserPreferencesRepository
import com.example.domain.LevelCatalog
import kotlinx.coroutines.flow.first
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * WorkManager CoroutineWorker that checks unclaimed daily GOAT tasks & check-in streak
 * and posts a localized notification reminder.
 */
class DailyTaskReminderWorker(
    appContext: Context,
    workerParams: WorkerParameters,
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val forceNotify = inputData.getBoolean(KEY_FORCE_NOTIFY, false)
        val prefs = UserPreferencesRepository(applicationContext).preferencesFlow.first()
        if (!prefs.dailyRemindersEnabled && !forceNotify) {
            return Result.success()
        }

        val dao = BirrTapDatabase.getInstance(applicationContext).birrTapDao()
        val todayKey = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val claimedToday = dao.getClaimedTaskKeysForDayOnce(todayKey).toSet()
        val profile = dao.getProfileOnce()

        val totalDailyClaimables = LevelCatalog.dailyTasks.size + 1 // +1 for daily check-in
        val claimedDailyCount = LevelCatalog.dailyTasks.count { it.id in claimedToday } +
            (if ("daily_checkin" in claimedToday) 1 else 0)
        val unclaimedCount = (totalDailyClaimables - claimedDailyCount).coerceAtLeast(0)

        if (unclaimedCount > 0 || forceNotify) {
            GoatNotificationHelper.showDailyTaskReminder(
                context = applicationContext,
                language = prefs.language,
                unclaimedCount = unclaimedCount,
                streakDays = profile?.checkInStreak ?: 0,
            )
        }
        return Result.success()
    }

    companion object {
        const val KEY_FORCE_NOTIFY = "force_notify"
    }
}
