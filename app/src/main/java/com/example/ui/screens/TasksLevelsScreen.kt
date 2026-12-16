package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.DailyMissionType
import com.example.domain.DailyTaskSpec
import com.example.domain.LevelCatalog
import com.example.domain.VipLevelSpec
import com.example.localization.AppLanguage
import com.example.localization.LocalStrings
import com.example.notifications.GoatNotificationHelper
import com.example.ui.BirrTapRoutes
import com.example.ui.BirrTapUiState
import com.example.ui.audio.rememberSharedTapSoundEngine
import com.example.ui.components.formatWholeNumber
import com.example.ui.theme.LocalBirrTapColors

private enum class TasksHubTab {
    DAILY_TASKS,
    VIP_LEVELS,
}

@Composable
fun TasksLevelsScreen(
    uiState: BirrTapUiState,
    onClaimTask: (taskKey: String, coins: Int, isCheckIn: Boolean, title: String) -> Unit,
    onPurchaseLevel: (targetLevel: Int, onError: (String) -> Unit) -> Unit,
    onNavigateToWallet: () -> Unit,
    onDismissReceipt: () -> Unit,
    modifier: Modifier = Modifier,
    initialShowVipLevels: Boolean = false,
) {
    val context = LocalContext.current
    val strings = LocalStrings.current
    val extended = LocalBirrTapColors.current
    val soundEngine = rememberSharedTapSoundEngine()
    val haptic = LocalHapticFeedback.current
    val language = uiState.preferences.language
    val isAmharic = language == AppLanguage.AMHARIC
    val profile = uiState.profile
    val country = uiState.activeCountry
    val currentLevelSpec = LevelCatalog.forLevel(profile.currentLevel)

    var selectedTab by remember(initialShowVipLevels) {
        mutableStateOf(if (initialShowVipLevels) TasksHubTab.VIP_LEVELS else TasksHubTab.DAILY_TASKS)
    }
    var feedbackBanner by remember { mutableStateOf<String?>(null) }
    var pendingPushAlert by remember { mutableStateOf<Triple<String, String, String>?>(null) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        val queued = pendingPushAlert
        pendingPushAlert = null
        if (granted && queued != null) {
            if (GoatNotificationHelper.showInstantAlertNotification(context, queued.first, queued.second, queued.third)) {
                feedbackBanner = null
            }
        }
    }

    fun sendPushOrBanner(title: String, message: String, targetRoute: String) {
        val posted = GoatNotificationHelper.showInstantAlertNotification(
            context = context,
            title = title,
            message = message,
            targetRoute = targetRoute,
        )
        if (posted) {
            feedbackBanner = null
        } else {
            feedbackBanner = message
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pendingPushAlert = Triple(title, message, targetRoute)
                runCatching { notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Header + Account Level Badge
            item(key = "tasks_hub_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = strings.tasksHubTitle,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = currentLevelSpec.badgeColor.copy(alpha = 0.2f),
                        border = BorderStroke(1.dp, currentLevelSpec.badgeColor),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.WorkspacePremium,
                                contentDescription = null,
                                tint = currentLevelSpec.badgeColor,
                                modifier = Modifier.size(15.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "${strings.levelBadgeShort(profile.currentLevel)} • ${currentLevelSpec.tapMultiplierLabel}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }

            // Segmented Tab Switcher: Tasks vs Levels
            item(key = "tasks_tab_switcher") {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        TasksTabButton(
                            label = strings.tabDailyTasks,
                            icon = Icons.Rounded.TaskAlt,
                            selected = selectedTab == TasksHubTab.DAILY_TASKS,
                            onClick = {
                                selectedTab = TasksHubTab.DAILY_TASKS
                                feedbackBanner = null
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("tab_daily_tasks"),
                        )
                        TasksTabButton(
                            label = strings.tabVipLevels,
                            icon = Icons.Rounded.WorkspacePremium,
                            selected = selectedTab == TasksHubTab.VIP_LEVELS,
                            onClick = {
                                selectedTab = TasksHubTab.VIP_LEVELS
                                feedbackBanner = null
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("tab_vip_levels"),
                        )
                    }
                }
            }

            if (feedbackBanner != null) {
                item(key = "feedback_banner") {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = extended.emeraldContainer,
                        border = BorderStroke(1.dp, extended.emerald),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = extended.emerald,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = feedbackBanner.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                        }
                    }
                }
            }

            when (selectedTab) {
                TasksHubTab.DAILY_TASKS -> {
                    // 7-Day Daily Check-In Streak Card
                    item(key = "daily_checkin_card") {
                        DailyCheckInCard(
                            uiState = uiState,
                            onClaimCheckIn = { rewardCoins ->
                                onClaimTask("daily_checkin", rewardCoins, true, "Daily Check-In Streak")
                                if (uiState.preferences.soundEnabled) {
                                    soundEngine.playTaskClaimed()
                                }
                                if (uiState.preferences.hapticsEnabled) {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                }
                                val msg = strings.correctRewardToast(rewardCoins)
                                sendPushOrBanner(
                                    title = if (isAmharic) "GOAT • ሽልማት ተቀብለዋል" else "GOAT • Reward Claimed",
                                    message = msg,
                                    targetRoute = BirrTapRoutes.TASKS,
                                )
                            },
                        )
                    }

                    item(key = "daily_missions_heading") {
                        Text(
                            text = strings.dailyMissionsTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                    }

                    items(LevelCatalog.dailyTasks, key = { it.id }) { task ->
                        DailyMissionCard(
                            task = task,
                            uiState = uiState,
                            onClaim = { rewardCoins ->
                                onClaimTask(task.id, rewardCoins, false, task.titleEn)
                                if (uiState.preferences.soundEnabled) {
                                    soundEngine.playTaskClaimed()
                                }
                                if (uiState.preferences.hapticsEnabled) {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                }
                                val msg = strings.correctRewardToast(rewardCoins)
                                sendPushOrBanner(
                                    title = if (isAmharic) "GOAT • ሽልማት ተቀብለዋል" else "GOAT • Reward Claimed",
                                    message = msg,
                                    targetRoute = BirrTapRoutes.TASKS,
                                )
                            },
                        )
                    }
                }

                TasksHubTab.VIP_LEVELS -> {
                    // Current GOAT Account Tier & Local Currency Wallet Banner
                    item(key = "level_wallet_banner") {
                        Card(
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            ),
                            border = BorderStroke(1.dp, extended.gold.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${strings.currentLevelLabel}: ${currentLevelSpec.localizedName(language)}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = extended.goldText,
                                    )
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(
                                        text = "${strings.purchaseWalletLabel}: ${country.formatAmount(uiState.purchaseWalletLocalBalance)}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = extended.emeraldText,
                                    )
                                    Text(
                                        text = strings.purchaseWalletRechargeOnlyNote,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = extended.goldText,
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                OutlinedButton(
                                    onClick = onNavigateToWallet,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("levels_go_wallet_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AccountBalanceWallet,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(strings.navWallet, style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }

                    // GOAT Account Levels ONLY (Starter, GOAT 1 .. GOAT 10) — no tasks inside levels
                    items(LevelCatalog.levels, key = { "level_${it.level}" }) { levelSpec ->
                        VipLevelCard(
                            levelSpec = levelSpec,
                            uiState = uiState,
                            onBuyLevel = {
                                onPurchaseLevel(levelSpec.level) { err ->
                                    val alertMsg = if (err.startsWith("INSUFFICIENT_PURCHASE_WALLET_LEVEL:")) {
                                        val needed = err.removePrefix("INSUFFICIENT_PURCHASE_WALLET_LEVEL:")
                                        strings.insufficientPurchaseWalletForLevelError(
                                            neededFormatted = needed,
                                            availableFormatted = country.formatAmount(uiState.purchaseWalletLocalBalance),
                                        )
                                    } else {
                                        err
                                    }
                                    sendPushOrBanner(
                                        title = if (isAmharic) "GOAT • የግዢ ቦርሳ ማሳወቂያ" else "GOAT • Purchase Wallet Alert",
                                        message = alertMsg,
                                        targetRoute = BirrTapRoutes.WALLET,
                                    )
                                }
                            },
                        )
                    }
                }
            }

            item(key = "tasks_bottom_spacer") {
                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }

    // Level Upgrade Confirmation Receipt
    uiState.latestTransactionReceipt?.takeIf { it.type == "LEVEL_PURCHASE" }?.let { receipt ->
        LaunchedEffect(receipt.id) {
            if (uiState.preferences.soundEnabled) {
                soundEngine.playGameWin(isBigWin = true)
            }
            GoatNotificationHelper.showInstantAlertNotification(
                context = context,
                title = if (isAmharic) "GOAT • አዲስ VIP ደረጃ ተከፍቷል!" else "GOAT • VIP Level Unlocked!",
                message = strings.levelPurchasedSub,
                targetRoute = BirrTapRoutes.TASKS,
                notificationId = 4100 + (receipt.id % 1000),
            )
        }
        WalletReceiptDialog(
            receipt = receipt,
            language = language,
            onDismiss = onDismissReceipt,
        )
    }
}

@Composable
private fun TasksTabButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val extended = LocalBirrTapColors.current
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (selected) extended.gold else Color.Transparent,
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) Color(0xFF1A1200) else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) Color(0xFF1A1200) else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun DailyCheckInCard(
    uiState: BirrTapUiState,
    onClaimCheckIn: (Int) -> Unit,
) {
    val strings = LocalStrings.current
    val extended = LocalBirrTapColors.current
    val alreadyClaimedToday = "daily_checkin" in uiState.claimedTaskKeysToday
    val streak = uiState.profile.checkInStreak
    val nextDayIndex = if (alreadyClaimedToday) ((streak - 1).coerceAtLeast(0)) % 7 else streak % 7
    val todayReward = LevelCatalog.dailyCheckInRewards[nextDayIndex]

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        ),
        border = BorderStroke(1.dp, extended.gold.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.CalendarMonth,
                        contentDescription = null,
                        tint = extended.gold,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = strings.dailyCheckInTitle,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = extended.emeraldContainer,
                ) {
                    Text(
                        text = strings.streakDaysLabel(streak),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }

            // 7-Day Reward Strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                LevelCatalog.dailyCheckInRewards.forEachIndexed { idx, reward ->
                    val isDone = idx < (streak % 7) || (alreadyClaimedToday && idx == nextDayIndex)
                    val isCurrent = !alreadyClaimedToday && idx == nextDayIndex
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = when {
                            isDone -> extended.emeraldContainer
                            isCurrent -> extended.gold.copy(alpha = 0.22f)
                            else -> MaterialTheme.colorScheme.surface
                        },
                        border = BorderStroke(
                            width = if (isCurrent) 1.5.dp else 1.dp,
                            color = when {
                                isDone -> extended.emerald
                                isCurrent -> extended.gold
                                else -> MaterialTheme.colorScheme.outlineVariant
                            },
                        ),
                        modifier = Modifier.weight(1f),
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(vertical = 8.dp, horizontal = 2.dp),
                        ) {
                            Text(
                                text = strings.dayShort(idx + 1),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            if (isDone) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = extended.emerald,
                                    modifier = Modifier.size(16.dp),
                                )
                            } else {
                                Text(
                                    text = "+$reward",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (isCurrent) extended.goldText else MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                }
            }

            Button(
                onClick = { onClaimCheckIn(todayReward) },
                enabled = !alreadyClaimedToday,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = extended.gold,
                    contentColor = Color(0xFF1A1200),
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("claim_daily_checkin_button"),
            ) {
                Text(
                    text = if (alreadyClaimedToday) {
                        strings.claimedLabel
                    } else {
                        "${strings.claimCta} +$todayReward ${strings.coinsUnit}"
                    },
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
private fun DailyMissionCard(
    task: DailyTaskSpec,
    uiState: BirrTapUiState,
    onClaim: (Int) -> Unit,
) {
    val strings = LocalStrings.current
    val extended = LocalBirrTapColors.current
    val language = uiState.preferences.language
    val profile = uiState.profile
    val isClaimed = task.id in uiState.claimedTaskKeysToday

    val currentProgress = when (task.type) {
        DailyMissionType.DAILY_TAPS -> profile.dailyTaps
        DailyMissionType.PLAY_GAME -> profile.dailyGamesPlayed
        DailyMissionType.EXCHANGE_COINS -> profile.dailyExchangesDone
    }.coerceAtMost(task.targetValue)

    val isReady = currentProgress >= task.targetValue
    val rewardCoins = task.baseCoins

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        ),
        border = BorderStroke(
            width = 1.dp,
            color = if (isReady && !isClaimed) extended.gold else MaterialTheme.colorScheme.outlineVariant,
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = task.title(language),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = task.description(language),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Button(
                    onClick = { onClaim(rewardCoins) },
                    enabled = isReady && !isClaimed,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isClaimed) extended.emeraldContainer else extended.gold,
                        contentColor = Color(0xFF1A1200),
                    ),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("claim_task_${task.id}"),
                ) {
                    Text(
                        text = when {
                            isClaimed -> strings.claimedLabel
                            isReady -> "${strings.claimCta} +$rewardCoins"
                            else -> "+$rewardCoins"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                LinearProgressIndicator(
                    progress = { currentProgress.toFloat() / task.targetValue.toFloat() },
                    modifier = Modifier
                        .weight(1f)
                        .height(7.dp)
                        .clip(RoundedCornerShape(50)),
                    color = if (isClaimed) extended.emerald else extended.gold,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                )
                Text(
                    text = "${formatWholeNumber(currentProgress.toLong())} / ${formatWholeNumber(task.targetValue.toLong())}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun VipLevelCard(
    levelSpec: VipLevelSpec,
    uiState: BirrTapUiState,
    onBuyLevel: () -> Unit,
) {
    val strings = LocalStrings.current
    val extended = LocalBirrTapColors.current
    val language = uiState.preferences.language
    val country = uiState.activeCountry
    val userLevel = uiState.profile.currentLevel
    val isUnlocked = userLevel >= levelSpec.level
    val isCurrent = userLevel == levelSpec.level
    val localPrice = levelSpec.priceLocal(country)

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        ),
        border = BorderStroke(
            width = if (isCurrent) 2.dp else 1.dp,
            color = if (isCurrent) levelSpec.badgeColor else MaterialTheme.colorScheme.outlineVariant,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("vip_level_card_${levelSpec.level}"),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(50.dp)
                            .clip(CircleShape)
                            .background(levelSpec.badgeColor.copy(alpha = 0.2f))
                            .border(1.5.dp, levelSpec.badgeColor, CircleShape),
                    ) {
                        Text(
                            text = levelSpec.tapMultiplierLabel,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = levelSpec.badgeColor,
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = levelSpec.localizedName(language),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = levelSpec.localizedPerk(language),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = extended.emeraldText,
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(50),
                    color = when {
                        isCurrent -> levelSpec.badgeColor
                        isUnlocked -> extended.emeraldContainer
                        else -> MaterialTheme.colorScheme.surface
                    },
                ) {
                    Text(
                        text = when {
                            isCurrent -> strings.activeBadge
                            isUnlocked -> strings.unlockedBadge
                            else -> strings.lockedBadge
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = when {
                            isCurrent -> Color.White
                            isUnlocked -> MaterialTheme.colorScheme.onSecondaryContainer
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }

            // Starter (level 0) is free by default; GOAT 1..GOAT 10 are purchased using Local Currency
            if (!isUnlocked && levelSpec.level > 0) {
                Button(
                    onClick = onBuyLevel,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = extended.gold,
                        contentColor = Color(0xFF1A1200),
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("buy_level_${levelSpec.level}_local"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AccountBalanceWallet,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = strings.buyLevelLocalCta(country.formatAmount(localPrice)),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}
