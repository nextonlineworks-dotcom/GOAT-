package com.example.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.localization.AppLanguage
import com.example.ui.BirrTapRoutes

object GoatNotificationHelper {
    // Versioned channel IDs ensure all devices get IMPORTANCE_HIGH + device default notification sound
    const val CHANNEL_DAILY_TASKS = "goat_daily_tasks_channel_v2"
    const val CHANNEL_TRANSACTIONS = "goat_transactions_channel_v2"
    const val CHANNEL_APP_UPDATES = "goat_app_updates_channel_v2"
    const val CHANNEL_WELCOME = "goat_welcome_alerts_channel_v2"
    const val CHANNEL_ALERTS = "goat_instant_alerts_channel_v2"
    const val EXTRA_NAV_ROUTE = "goat_nav_route"

    private const val LEGACY_CHANNEL_DAILY_TASKS = "goat_daily_tasks_channel"
    private const val LEGACY_CHANNEL_TRANSACTIONS = "goat_transactions_channel"
    private const val LEGACY_CHANNEL_APP_UPDATES = "goat_app_updates_channel"
    private const val LEGACY_CHANNEL_WELCOME = "goat_welcome_alerts_channel"

    private const val DAILY_REMINDER_NOTIFICATION_ID = 1001
    private const val APP_UPDATE_NOTIFICATION_ID = 1002
    private const val WELCOME_NOTIFICATION_ID = 1003
    private const val RECOVERY_PASSWORD_NOTIFICATION_ID = 1004
    private const val PASSKEY_REMINDER_NOTIFICATION_ID = 1005

    private fun defaultNotificationSoundUri(): Uri =
        RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return

        // Clean up legacy v1 channels so system notification settings stay tidy
        runCatching {
            manager.deleteNotificationChannel(LEGACY_CHANNEL_DAILY_TASKS)
            manager.deleteNotificationChannel(LEGACY_CHANNEL_TRANSACTIONS)
            manager.deleteNotificationChannel(LEGACY_CHANNEL_APP_UPDATES)
            manager.deleteNotificationChannel(LEGACY_CHANNEL_WELCOME)
        }

        val soundUri = defaultNotificationSoundUri()
        val soundAttributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        fun buildHighPriorityChannel(
            id: String,
            name: String,
            desc: String,
        ): NotificationChannel = NotificationChannel(
            id,
            name,
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = desc
            setSound(soundUri, soundAttributes)
            enableVibration(true)
            enableLights(true)
        }

        val tasksChannel = buildHighPriorityChannel(
            id = CHANNEL_DAILY_TASKS,
            name = "Daily Task Reminders",
            desc = "Daily reminders to claim your GOAT check-in streak and daily coin tasks.",
        )

        val transactionsChannel = buildHighPriorityChannel(
            id = CHANNEL_TRANSACTIONS,
            name = "Exchange & Transfer Alerts",
            desc = "Instant updates when your GOAT Coin exchanges, recharges, or bank transfers are processed.",
        )

        val updatesChannel = buildHighPriorityChannel(
            id = CHANNEL_APP_UPDATES,
            name = "App Updates",
            desc = "Alerts when a new version of GOAT is ready to install.",
        )

        val welcomeChannel = buildHighPriorityChannel(
            id = CHANNEL_WELCOME,
            name = "GOAT Welcome & Status Alerts",
            desc = "Instant confirmation alerts and recovery notifications from GOAT.",
        )

        val alertsChannel = buildHighPriorityChannel(
            id = CHANNEL_ALERTS,
            name = "Wallet & VIP Alerts",
            desc = "Instant push alerts for Purchase Wallet balance, VIP level upgrades, and rewards.",
        )

        manager.createNotificationChannel(tasksChannel)
        manager.createNotificationChannel(transactionsChannel)
        manager.createNotificationChannel(updatesChannel)
        manager.createNotificationChannel(welcomeChannel)
        manager.createNotificationChannel(alertsChannel)
    }

    fun hasNotificationPermission(context: Context): Boolean {
        val runtimeGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
        return runtimeGranted && NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    /**
     * Fires an immediate heads-up Android push notification using the device's default
     * notification sound (e.g., insufficient Purchase Wallet balance, VIP upgrade alerts, rewards).
     * Returns true if posted, or false if notification permission is not granted.
     */
    fun showInstantAlertNotification(
        context: Context,
        title: String,
        message: String,
        targetRoute: String = BirrTapRoutes.WALLET,
        notificationId: Int = 4000 + ((System.currentTimeMillis() % 50_000L).toInt()),
    ): Boolean {
        if (!hasNotificationPermission(context)) return false
        ensureChannels(context)

        val pendingIntent = buildLaunchPendingIntent(
            context = context,
            route = targetRoute,
            requestCode = notificationId,
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ALERTS)
            .setSmallIcon(R.drawable.ic_notification_coin)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setSound(defaultNotificationSoundUri())
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        return try {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
            true
        } catch (_: SecurityException) {
            false
        }
    }

    /**
     * Reminds registered users who haven't enabled a Device Passkey yet to add one
     * to secure their GOAT account and coins. Uses the device's default notification sound.
     */
    fun showPasskeySecurityReminder(
        context: Context,
        language: AppLanguage,
    ): Boolean {
        val isAmharic = language == AppLanguage.AMHARIC
        val title = if (isAmharic) {
            "GOAT • አካውንትዎን ይጠብቁ"
        } else {
            "GOAT • Secure Your Account"
        }
        val body = if (isAmharic) {
            "የGOAT ሳንቲሞችዎን እና አካውንትዎን ለመጠበቅ እባክዎ Passkey ያክሉ። በቅንብሮች (Settings) ውስጥ ለማንቃት ይንኩ።"
        } else {
            "Please add a passkey to secure your GOATs and protect your account. Tap to set it up in Settings."
        }
        return showInstantAlertNotification(
            context = context,
            title = title,
            message = body,
            targetRoute = BirrTapRoutes.SETTINGS,
            notificationId = PASSKEY_REMINDER_NOTIFICATION_ID,
        )
    }

    fun showNotificationsEnabledWelcome(
        context: Context,
        language: AppLanguage,
    ) {
        if (!hasNotificationPermission(context)) return
        ensureChannels(context)

        val isAmharic = language == AppLanguage.AMHARIC
        val title = if (isAmharic) {
            "እንኳን ደስ አለዎት! የGOAT ማሳወቂያዎች ነቅተዋል"
        } else {
            "Congratulations! GOAT Notifications Enabled"
        }
        val body = if (isAmharic) {
            "እንኳን ደስ አለዎት! ከአሁን ጀምሮ የGOAT መተግበሪያ ስለ ሽልማቶችዎ፣ ተግባራትዎ፣ የቦርሳ ዝውውሮች እና አዲስ ማሻሻያዎች ወዲያውኑ ያሳውቅዎታል።"
        } else {
            "Congratulations! GOAT will now notify you about your rewards, tasks, wallet transfers, and app updates from now on."
        }

        val pendingIntent = buildLaunchPendingIntent(
            context = context,
            route = BirrTapRoutes.TAP,
            requestCode = WELCOME_NOTIFICATION_ID,
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_WELCOME)
            .setSmallIcon(R.drawable.ic_notification_coin)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setSound(defaultNotificationSoundUri())
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(WELCOME_NOTIFICATION_ID, notification)
        } catch (_: SecurityException) {
            // Permission revoked between check and notify
        }
    }

    fun showRecoveryPasswordNotification(
        context: Context,
        language: AppLanguage,
        phoneNumber: String,
        tempPassword: String,
        validMinutes: Int = 10,
    ): Boolean {
        if (!hasNotificationPermission(context)) return false
        ensureChannels(context)

        val isAmharic = language == AppLanguage.AMHARIC
        val title = if (isAmharic) {
            "GOAT • የጊዜያዊ ይለፍ ቃል ($phoneNumber)"
        } else {
            "GOAT • Temporary Recovery Password"
        }
        val body = if (isAmharic) {
            "ለ $phoneNumber የጊዜያዊ ይለፍ ቃልዎ፡ $tempPassword (ለ$validMinutes ደቂቃ ያገለግላል)። በዚህ ይግቡ እና በቅንብሮች (Settings) ውስጥ አዲስ ይለፍ ቃል ይቀይሩ።"
        } else {
            "Temporary password for $phoneNumber: $tempPassword (valid for $validMinutes min). Log in with it and change your password in Settings."
        }

        val pendingIntent = buildLaunchPendingIntent(
            context = context,
            route = BirrTapRoutes.SETTINGS,
            requestCode = RECOVERY_PASSWORD_NOTIFICATION_ID,
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_WELCOME)
            .setSmallIcon(R.drawable.ic_notification_coin)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setSound(defaultNotificationSoundUri())
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        return try {
            NotificationManagerCompat.from(context).notify(RECOVERY_PASSWORD_NOTIFICATION_ID, notification)
            true
        } catch (_: SecurityException) {
            false
        }
    }

    fun showDailyTaskReminder(
        context: Context,
        language: AppLanguage,
        unclaimedCount: Int,
        streakDays: Int,
    ) {
        if (!hasNotificationPermission(context)) return
        ensureChannels(context)

        val isAmharic = language == AppLanguage.AMHARIC
        val title = if (isAmharic) {
            "GOAT • የዕለት ተግባራትዎን ያጠናቅቁ!"
        } else {
            "GOAT • Daily Tasks Ready to Claim!"
        }
        val body = if (isAmharic) {
            if (unclaimedCount > 0) {
                "ዛሬ $unclaimedCount ያልተቀበሏቸው ተግባራት አሉ። የ$streakDays ቀን ተከታታይ ጉርሻዎን እና የGOAT ሳንቲምዎን አሁን ይቀበሉ!"
            } else {
                "የዕለት ተግባራትዎ ተጠናቅቀዋል! ተጨማሪ የGOAT ሳንቲም ለማግኘት ይንኩ ወይም ይጫወቱ።"
            }
        } else {
            if (unclaimedCount > 0) {
                "You have $unclaimedCount daily task${if (unclaimedCount == 1) "" else "s"} waiting! Keep your $streakDays-day streak alive and claim bonus GOAT Coins."
            } else {
                "All daily tasks completed! Jump back into GOAT to tap, spin, or climb the leaderboard."
            }
        }

        val pendingIntent = buildLaunchPendingIntent(
            context = context,
            route = BirrTapRoutes.TASKS,
            requestCode = DAILY_REMINDER_NOTIFICATION_ID,
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_DAILY_TASKS)
            .setSmallIcon(R.drawable.ic_notification_coin)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setSound(defaultNotificationSoundUri())
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(DAILY_REMINDER_NOTIFICATION_ID, notification)
        } catch (_: SecurityException) {
            // Permission revoked between check and notify
        }
    }

    fun showTransactionProcessed(
        context: Context,
        language: AppLanguage,
        txId: Int,
        txType: String,
        referenceCode: String,
        methodLabel: String,
        amountSummary: String,
    ) {
        if (!hasNotificationPermission(context)) return
        ensureChannels(context)

        val isAmharic = language == AppLanguage.AMHARIC
        val (title, body) = when (txType) {
            "EXCHANGE_SELL", "EXCHANGE_BUY" -> {
                if (isAmharic) {
                    "GOAT • የሳንቲም ምንዛሪ ተጠናቋል" to
                        "$amountSummary በተሳካ ሁኔታ ተቀይሯል። ማጣቀሻ፡ $referenceCode"
                } else {
                    "GOAT • Coin Exchange Processed" to
                        "Your exchange ($amountSummary) is complete. Ref: $referenceCode"
                }
            }
            "RECHARGE", "RECHARGE_APPROVED" -> {
                if (isAmharic) {
                    "GOAT • የገንዘብ መጨመር ጥያቄዎ ጸድቋል!" to
                        "በ${methodLabel} የላኩት $amountSummary ጸድቆ ወደ ቦርሳዎ ገብቷል። ማጣቀሻ፡ $referenceCode"
                } else {
                    "GOAT • Recharge Approved!" to
                        "Your deposit of $amountSummary via $methodLabel was approved and credited to your wallet. Ref: $referenceCode"
                }
            }
            "RECHARGE_REJECTED" -> {
                if (isAmharic) {
                    "GOAT • የገንዘብ መጨመር ጥያቄዎ ውድቅ ተደርጓል" to
                        "በ${methodLabel} የላኩት $amountSummary ማጣቀሻ ስላልተረጋገጠ ውድቅ ተደርጓል። ማጣቀሻ፡ $referenceCode"
                } else {
                    "GOAT • Recharge Rejected" to
                        "Your deposit of $amountSummary via $methodLabel could not be verified and was rejected. Ref: $referenceCode"
                }
            }
            "WITHDRAWAL_APPROVED" -> {
                if (isAmharic) {
                    "GOAT • የገንዘብ ማውጣት ጥያቄዎ ጸድቋል!" to
                        "ወደ $methodLabel የተጠየቀው $amountSummary ማውጣት በኮድ ተረጋግጦ ጸድቋል። ማጣቀሻ፡ $referenceCode"
                } else {
                    "GOAT • Withdrawal Approved!" to
                        "Your withdrawal of $amountSummary via $methodLabel was verified and approved. Ref: $referenceCode"
                }
            }
            "TRANSFER_SENT" -> {
                if (isAmharic) {
                    "GOAT • የVIP ዝውውር ኮድ ተፈጥሯል" to
                        "$amountSummary ለ $methodLabel ተይዟል። ኮዱ ለ24 ሰዓታት ያገለግላል። ማጣቀሻ፡ $referenceCode"
                } else {
                    "GOAT • Transfer Code Generated" to
                        "$amountSummary reserved for $methodLabel (valid 24 hours). Ref: $referenceCode"
                }
            }
            "TRANSFER_RECEIVED" -> {
                if (isAmharic) {
                    "GOAT • የVIP ዝውውር ገንዘብ ደርሶዎታል!" to
                        "$amountSummary ከ $methodLabel ወደ ቦርሳዎ በተሳካ ሁኔታ ገብቷል። ማጣቀሻ፡ $referenceCode"
                } else {
                    "GOAT • Money Received!" to
                        "$amountSummary from $methodLabel has been credited to your wallet. Ref: $referenceCode"
                }
            }
            "TRANSFER_EXPIRED" -> {
                if (isAmharic) {
                    "GOAT • የዝውውር ኮድ ጊዜው አልፏል" to
                        "ለ $methodLabel የተላከው $amountSummary በ24 ሰዓት ስላልተወሰደ ተመላሽ ማድረግ ይችላሉ። ማጣቀሻ፡ $referenceCode"
                } else {
                    "GOAT • Transfer Expired (Refund Eligible)" to
                        "Your $amountSummary transfer to $methodLabel expired unclaimed after 24h. Recover it in Wallet -> Transfer -> Receive Money. Ref: $referenceCode"
                }
            }
            "TRANSFER_REFUNDED" -> {
                if (isAmharic) {
                    "GOAT • የዝውውር ገንዘብዎ ተመልሷል!" to
                        "ጊዜው ያለፈበት $amountSummary ወደ ቦርሳዎ ቀሪ ሂሳብ በተሳካ ሁኔታ ተመልሷል። ማጣቀሻ፡ $referenceCode"
                } else {
                    "GOAT • Transfer Refunded!" to
                        "$amountSummary from expired transfer $referenceCode has been returned to your available wallet balance."
                }
            }
            else -> {
                // WITHDRAWAL (Bank / Universal transfer processed)
                if (isAmharic) {
                    "GOAT • የባንክ ዝውውርዎ ተፈጽሟል" to
                        "ወደ $methodLabel የተጠየቀው $amountSummary ዝውውር ተጠናቋል። ማጣቀሻ፡ $referenceCode"
                } else {
                    "GOAT • Bank Transfer Processed" to
                        "Your payout of $amountSummary via $methodLabel is now completed. Ref: $referenceCode"
                }
            }
        }

        val notificationId = 2000 + (txId.coerceAtLeast(1) % 10000)
        val pendingIntent = buildLaunchPendingIntent(
            context = context,
            route = BirrTapRoutes.WALLET,
            requestCode = notificationId,
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_TRANSACTIONS)
            .setSmallIcon(R.drawable.ic_notification_coin)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setSound(defaultNotificationSoundUri())
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
        } catch (_: SecurityException) {
            // Permission revoked between check and notify
        }
    }

    fun showAppUpdateAvailable(
        context: Context,
        language: AppLanguage,
        latestVersion: String,
    ) {
        if (!hasNotificationPermission(context)) return
        ensureChannels(context)

        val isAmharic = language == AppLanguage.AMHARIC
        val title = if (isAmharic) {
            "GOAT • አዲስ ማሻሻያ v$latestVersion ዝግጁ ነው!"
        } else {
            "GOAT • Update v$latestVersion Ready!"
        }
        val body = if (isAmharic) {
            "ነባሩን መተግበሪያ ሳይሰርዙ የሚጫን አዲስ የGOAT ስሪት ዝግጁ ነው። ለመጫን ይንኩ።"
        } else {
            "A new version of GOAT is ready to install without deleting your app or coins. Tap to update."
        }

        val pendingIntent = buildLaunchPendingIntent(
            context = context,
            route = BirrTapRoutes.SETTINGS,
            requestCode = APP_UPDATE_NOTIFICATION_ID,
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_APP_UPDATES)
            .setSmallIcon(R.drawable.ic_notification_coin)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setSound(defaultNotificationSoundUri())
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(APP_UPDATE_NOTIFICATION_ID, notification)
        } catch (_: SecurityException) {
            // Permission revoked between check and notify
        }
    }

    private fun buildLaunchPendingIntent(
        context: Context,
        route: String,
        requestCode: Int,
    ): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_NAV_ROUTE, route)
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}
