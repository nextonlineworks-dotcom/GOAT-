package com.example.ui.components

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.UserPreferences
import com.example.data.UserProfileEntity
import com.example.domain.CountryRegistry
import com.example.localization.AppLanguage
import com.example.localization.LocalStrings
import com.example.localization.stringsFor
import com.example.ui.BirrTapUiState
import com.example.ui.audio.LocalTapSoundEngine
import com.example.ui.audio.TapSoundEngine
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.GamesScreen
import com.example.ui.screens.TapArenaScreen
import com.example.ui.screens.TasksLevelsScreen
import com.example.ui.screens.WalletGiftBonusPanel
import com.example.ui.screens.WalletScreen
import com.example.ui.theme.BirrTapTheme
import com.example.ui.theme.LocalBirrTapColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

enum class GuideScreenShotKey {
    AUTH,
    TAP_ARENA,
    GAMES,
    DAILY_TASKS,
    VIP_LEVELS,
    GIFT_SHARE,
    GIFT_REDEEM,
    WALLET_EXCHANGE,
    WALLET_TRANSFER,
    WALLET_RECHARGE,
    WALLET_WITHDRAW,
}

data class CapturedGuideScreen(
    val bitmap: Bitmap,
    val measuredAnchors: Map<String, Pair<Float, Float>> = emptyMap(),
)

/**
 * Optional anchor collector active ONLY during off-screen PDF screenshot capture.
 * Records exact normalized (0..1) center coordinates of tagged UI targets so PDF callout arrows
 * always point directly to the exact tab/button/card regardless of language text wrapping.
 */
val LocalGuideAnchorRecorder = compositionLocalOf<((String, Float, Float) -> Unit)?> { null }

@Composable
fun Modifier.guideAnchor(id: String): Modifier {
    val recorder = LocalGuideAnchorRecorder.current ?: return this
    return this.onGloballyPositioned { coords ->
        val center = coords.boundsInRoot().center
        recorder(id, center.x, center.y)
    }
}

private data class CaptureSpec(
    val key: GuideScreenShotKey,
    val heightDp: Float = 640f,
    val content: @Composable () -> Unit,
)

/**
 * Captures 10 real, live screenshots directly from the installed GOAT APK's Jetpack Compose screens
 * in the requested [AppLanguage], complete with the authentic GOAT Top Bar and Bottom Navigation
 * Bar (excluding Ranks/Leaderboard) so step-by-step tutorial callout arrows point straight to each
 * button, field, and tab users must click.
 *
 * Strictly uses a clean sample [BirrTapUiState] with zero pending tax orders and zero leaderboard
 * tabs so neither withdrawal tax nor rankings ever appear in the PDF.
 */
object GoatGuideApkScreenCapturer {

    private const val CAPTURE_DP_W = 360f
    private const val CAPTURE_DENSITY = 1.5f

    suspend fun captureAllScreens(
        context: Context,
        language: AppLanguage,
        sharedSoundEngine: TapSoundEngine? = null,
        keysToCapture: Set<GuideScreenShotKey> = GuideScreenShotKey.entries.toSet(),
    ): Map<GuideScreenShotKey, CapturedGuideScreen> = withContext(Dispatchers.Main) {
        if (keysToCapture.isEmpty()) return@withContext emptyMap()
        val activity = context.findActivity() ?: return@withContext emptyMap()
        val contentRoot = activity.window?.decorView?.findViewById<ViewGroup>(android.R.id.content)
            ?: return@withContext emptyMap()

        val sampleState = buildSampleUiState(language)
        val result = LinkedHashMap<GuideScreenShotKey, CapturedGuideScreen>()

        val specs = listOf(
            // 1. Registration Screen (tall viewport 360x820dp so all 5 fields + Register CTA are visible)
            CaptureSpec(
                key = GuideScreenShotKey.AUTH,
                heightDp = 820f,
            ) {
                AuthScreen(
                    hasRegisteredAccount = false,
                    savedPhone = "",
                    activeCountryIso = "ET",
                    rememberMeEnabled = true,
                    rememberedPassword = "",
                    language = language,
                    onSelectLanguage = {},
                    onRegister = { _, _, _, _, _ -> },
                    onLogin = { _, _, _, _ -> },
                    onCheckRecoveryEligibility = { _, _ -> },
                    onIssueRecoveryPassword = { _, _ -> },
                )
            },
            // 2. Tap-Tap Arena
            CaptureSpec(key = GuideScreenShotKey.TAP_ARENA) {
                GuidePhoneChromeShell(activeTabIndex = 0, language = language) {
                    TapArenaScreen(
                        uiState = sampleState,
                        onTapCoin = {},
                        onToggleSound = {},
                        onPurchaseTaps = { _, _, _ -> },
                        onDismissReceipt = {},
                        onNavigateToWallet = {},
                        onNavigateToTasksLevels = {},
                        onNavigateToLeaderboard = {},
                    )
                }
            },
            // 3. Fortune Bet Wheel (Games)
            CaptureSpec(key = GuideScreenShotKey.GAMES) {
                GuidePhoneChromeShell(activeTabIndex = 1, language = language) {
                    GamesScreen(
                        uiState = sampleState,
                        onPlaceGameBet = { _, _, _, _ -> },
                        onSettleGameBet = { _, _, _, _ -> },
                        onNavigateToWallet = {},
                    )
                }
            },
            // 4. Daily Tasks & 7-Day Check-In
            CaptureSpec(key = GuideScreenShotKey.DAILY_TASKS) {
                GuidePhoneChromeShell(activeTabIndex = 2, language = language) {
                    TasksLevelsScreen(
                        uiState = sampleState,
                        onClaimTask = { _, _, _, _ -> },
                        onPurchaseLevel = { _, _ -> },
                        onNavigateToWallet = {},
                        onDismissReceipt = {},
                        initialShowVipLevels = false,
                    )
                }
            },
            // 5. Purchase VIP Levels (GOAT 1-10)
            CaptureSpec(key = GuideScreenShotKey.VIP_LEVELS) {
                GuidePhoneChromeShell(activeTabIndex = 2, language = language) {
                    TasksLevelsScreen(
                        uiState = sampleState,
                        onClaimTask = { _, _, _, _ -> },
                        onPurchaseLevel = { _, _ -> },
                        onNavigateToWallet = {},
                        onDismissReceipt = {},
                        initialShowVipLevels = true,
                    )
                }
            },
            // 6. Share APK & Personal Inviter Code (Wallet -> Gift tab)
            CaptureSpec(key = GuideScreenShotKey.GIFT_SHARE) {
                GuidePhoneChromeShell(activeTabIndex = 3, language = language) {
                    WalletScreen(
                        uiState = sampleState,
                        onSelectCountryOverride = {},
                        onSubmitRecharge = { _, _, _, _, _, _, _ -> },
                        onVerifyTransactionWithCode = { _, _, _, _ -> },
                        onVerifyAnyPendingCode = { _, _, _, _ -> },
                        onApplyInviterCode = { _, _, _ -> },
                        onRecordInviterCodeCopy = {},
                        onRedeemInviteGiftCode = { _, _, _ -> },
                        onSubmitWithdrawalTaxProof = { _, _, _, _, _ -> },
                        onSaveRegisteredWithdrawalAccount = { _, _, _ -> },
                        onApproveRecharge = { _, _ -> },
                        onRejectRecharge = { _, _ -> },
                        onExchangeCoinsToCurrency = { _, _ -> },
                        onExchangeCurrencyToCoins = { _, _ -> },
                        onPurchaseTaps = { _, _, _ -> },
                        onSubmitCurrencyWithdrawal = { _, _, _, _, _, _, _ -> },
                        onDismissReceipt = {},
                        initialWalletModeName = "GIFT_BONUS",
                        initialScrollIndex = 1,
                    )
                }
            },
            // 7. Send & Receive Gift Code (Enter Inviter Code + Redeem +5 GOAT Coins box)
            CaptureSpec(key = GuideScreenShotKey.GIFT_REDEEM) {
                GuidePhoneChromeShell(activeTabIndex = 3, language = language) {
                    val scrollState = rememberScrollState(initial = 670)
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(scrollState)
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                    ) {
                        WalletGiftBonusPanel(
                            displayName = sampleState.profile.displayName,
                            preferences = sampleState.preferences,
                            country = sampleState.activeCountry,
                            claimedGiftCount = 2,
                            currentUserRank = 0,
                            onRecordInviterCodeCopy = {},
                            onApplyInviterCode = { _, _, _ -> },
                            onRedeemGiftCode = { _, _, _ -> },
                            onShowToast = { _, _ -> },
                        )
                    }
                }
            },
            // 8. How to Exchange (Wallet -> Exchange tab)
            CaptureSpec(key = GuideScreenShotKey.WALLET_EXCHANGE) {
                GuidePhoneChromeShell(activeTabIndex = 3, language = language) {
                    WalletScreen(
                        uiState = sampleState,
                        onSelectCountryOverride = {},
                        onSubmitRecharge = { _, _, _, _, _, _, _ -> },
                        onVerifyTransactionWithCode = { _, _, _, _ -> },
                        onVerifyAnyPendingCode = { _, _, _, _ -> },
                        onApplyInviterCode = { _, _, _ -> },
                        onRecordInviterCodeCopy = {},
                        onRedeemInviteGiftCode = { _, _, _ -> },
                        onSubmitWithdrawalTaxProof = { _, _, _, _, _ -> },
                        onSaveRegisteredWithdrawalAccount = { _, _, _ -> },
                        onApproveRecharge = { _, _ -> },
                        onRejectRecharge = { _, _ -> },
                        onExchangeCoinsToCurrency = { _, _ -> },
                        onExchangeCurrencyToCoins = { _, _ -> },
                        onPurchaseTaps = { _, _, _ -> },
                        onSubmitCurrencyWithdrawal = { _, _, _, _, _, _, _ -> },
                        onDismissReceipt = {},
                        initialWalletModeName = "EXCHANGE",
                        initialScrollIndex = 1,
                    )
                }
            },
            // 9. How to Transfer (Wallet -> Transfer tab, VIP Money Transfer)
            CaptureSpec(key = GuideScreenShotKey.WALLET_TRANSFER) {
                GuidePhoneChromeShell(activeTabIndex = 3, language = language) {
                    WalletScreen(
                        uiState = sampleState,
                        onSelectCountryOverride = {},
                        onSubmitRecharge = { _, _, _, _, _, _, _ -> },
                        onVerifyTransactionWithCode = { _, _, _, _ -> },
                        onVerifyAnyPendingCode = { _, _, _, _ -> },
                        onApplyInviterCode = { _, _, _ -> },
                        onRecordInviterCodeCopy = {},
                        onRedeemInviteGiftCode = { _, _, _ -> },
                        onSubmitWithdrawalTaxProof = { _, _, _, _, _ -> },
                        onSaveRegisteredWithdrawalAccount = { _, _, _ -> },
                        onApproveRecharge = { _, _ -> },
                        onRejectRecharge = { _, _ -> },
                        onExchangeCoinsToCurrency = { _, _ -> },
                        onExchangeCurrencyToCoins = { _, _ -> },
                        onPurchaseTaps = { _, _, _ -> },
                        onSubmitCurrencyWithdrawal = { _, _, _, _, _, _, _ -> },
                        onDismissReceipt = {},
                        initialWalletModeName = "TRANSFER",
                        initialScrollIndex = 1,
                    )
                }
            },
            // 10. How to Recharge (Wallet -> Recharge tab, tall 940dp so Recharge tab, Customer Service link, AND CBE bank card are all fully visible)
            CaptureSpec(
                key = GuideScreenShotKey.WALLET_RECHARGE,
                heightDp = 940f,
            ) {
                GuidePhoneChromeShell(activeTabIndex = 3, language = language) {
                    WalletScreen(
                        uiState = sampleState,
                        onSelectCountryOverride = {},
                        onSubmitRecharge = { _, _, _, _, _, _, _ -> },
                        onVerifyTransactionWithCode = { _, _, _, _ -> },
                        onVerifyAnyPendingCode = { _, _, _, _ -> },
                        onApplyInviterCode = { _, _, _ -> },
                        onRecordInviterCodeCopy = {},
                        onRedeemInviteGiftCode = { _, _, _ -> },
                        onSubmitWithdrawalTaxProof = { _, _, _, _, _ -> },
                        onSaveRegisteredWithdrawalAccount = { _, _, _ -> },
                        onApproveRecharge = { _, _ -> },
                        onRejectRecharge = { _, _ -> },
                        onExchangeCoinsToCurrency = { _, _ -> },
                        onExchangeCurrencyToCoins = { _, _ -> },
                        onPurchaseTaps = { _, _, _ -> },
                        onSubmitCurrencyWithdrawal = { _, _, _, _, _, _, _ -> },
                        onDismissReceipt = {},
                        initialWalletModeName = "RECHARGE",
                        initialScrollIndex = 1,
                    )
                }
            },
            // 11. How to Withdraw (Wallet -> Withdraw tab, 0 pending tax orders)
            CaptureSpec(key = GuideScreenShotKey.WALLET_WITHDRAW) {
                GuidePhoneChromeShell(activeTabIndex = 3, language = language) {
                    WalletScreen(
                        uiState = sampleState,
                        onSelectCountryOverride = {},
                        onSubmitRecharge = { _, _, _, _, _, _, _ -> },
                        onVerifyTransactionWithCode = { _, _, _, _ -> },
                        onVerifyAnyPendingCode = { _, _, _, _ -> },
                        onApplyInviterCode = { _, _, _ -> },
                        onRecordInviterCodeCopy = {},
                        onRedeemInviteGiftCode = { _, _, _ -> },
                        onSubmitWithdrawalTaxProof = { _, _, _, _, _ -> },
                        onSaveRegisteredWithdrawalAccount = { _, _, _ -> },
                        onApproveRecharge = { _, _ -> },
                        onRejectRecharge = { _, _ -> },
                        onExchangeCoinsToCurrency = { _, _ -> },
                        onExchangeCurrencyToCoins = { _, _ -> },
                        onPurchaseTaps = { _, _, _ -> },
                        onSubmitCurrencyWithdrawal = { _, _, _, _, _, _, _ -> },
                        onDismissReceipt = {},
                        initialWalletModeName = "WITHDRAW",
                        initialScrollIndex = 1,
                    )
                }
            },
        )

        for (spec in specs) {
            if (spec.key !in keysToCapture) continue
            val captured = captureSingleComposable(
                activity = activity,
                contentRoot = contentRoot,
                language = language,
                sharedSoundEngine = sharedSoundEngine,
                heightDp = spec.heightDp,
                content = spec.content,
            )
            if (captured != null) {
                result[spec.key] = captured
            }
        }
        result
    }

    @Composable
    private fun GuidePhoneChromeShell(
        activeTabIndex: Int,
        language: AppLanguage,
        content: @Composable () -> Unit,
    ) {
        val strings = LocalStrings.current
        val extended = LocalBirrTapColors.current

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
        ) {
            // Authentic GOAT Top Bar (46.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(
                        painter = painterResource(id = R.drawable.img_goat_logo),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .border(1.2.dp, extended.gold, CircleShape),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = strings.appName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = extended.gold.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, extended.gold.copy(alpha = 0.65f)),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Language,
                                contentDescription = null,
                                tint = extended.gold,
                                modifier = Modifier.size(13.dp),
                            )
                            Text(
                                text = language.shortBadge,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

            // Main Screen Content
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                content()
            }

            // Authentic GOAT Bottom Navigation Bar (60.dp) — 4 core tabs (strictly excludes Ranks/Leaderboard)
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
            val tabs: List<Triple<String, ImageVector, ImageVector>> = listOf(
                Triple(strings.navTap, Icons.Rounded.TouchApp, Icons.Outlined.TouchApp),
                Triple(strings.navGames, Icons.Rounded.SportsEsports, Icons.Outlined.SportsEsports),
                Triple(strings.navTasks, Icons.Rounded.TaskAlt, Icons.Outlined.TaskAlt),
                Triple(strings.navWallet, Icons.Rounded.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet),
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp)
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(horizontal = 4.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                tabs.forEachIndexed { idx, (label, selectedIcon, unselectedIcon) ->
                    val isSelected = idx == activeTabIndex
                    val navAnchorId = when (idx) {
                        0 -> "nav_tap"
                        1 -> "nav_games"
                        2 -> "nav_tasks"
                        else -> "nav_wallet"
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .guideAnchor(navAnchorId),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (isSelected) extended.gold else Color.Transparent)
                                .padding(horizontal = 14.dp, vertical = 3.dp),
                        ) {
                            Icon(
                                imageVector = if (isSelected) selectedIcon else unselectedIcon,
                                contentDescription = null,
                                tint = if (isSelected) Color(0xFF1A1200) else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = label,
                            fontSize = 10.sp,
                            fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium,
                            color = if (isSelected) extended.gold else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }

    private suspend fun captureSingleComposable(
        activity: Activity,
        contentRoot: ViewGroup,
        language: AppLanguage,
        sharedSoundEngine: TapSoundEngine?,
        heightDp: Float,
        content: @Composable () -> Unit,
    ): CapturedGuideScreen? {
        val widthPx = (CAPTURE_DP_W * CAPTURE_DENSITY).toInt()
        val heightPx = (heightDp * CAPTURE_DENSITY).toInt()
        val recordedAnchors = LinkedHashMap<String, Pair<Float, Float>>()

        val host = FrameLayout(activity).apply {
            translationX = 100_000f
            isClickable = false
            isFocusable = false
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
        }
        val composeView = ComposeView(activity).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
            setContent {
                val localizedStrings = stringsFor(language)
                CompositionLocalProvider(
                    LocalStrings provides localizedStrings,
                    LocalTapSoundEngine provides sharedSoundEngine,
                    LocalDensity provides Density(density = CAPTURE_DENSITY, fontScale = 1f),
                    LocalGuideAnchorRecorder provides { id, cx, cy ->
                        if (widthPx > 0 && heightPx > 0) {
                            val nx = (cx / widthPx.toFloat()).coerceIn(0.04f, 0.96f)
                            val ny = (cy / heightPx.toFloat()).coerceIn(0.03f, 0.97f)
                            recordedAnchors[id] = nx to ny
                        }
                    },
                ) {
                    BirrTapTheme(
                        darkTheme = true,
                        isAmharic = language == AppLanguage.AMHARIC,
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(MaterialTheme.colorScheme.background),
                        ) {
                            content()
                        }
                    }
                }
            }
        }

        host.addView(composeView, FrameLayout.LayoutParams(widthPx, heightPx))

        return try {
            contentRoot.addView(host, ViewGroup.LayoutParams(widthPx, heightPx))

            val wSpec = View.MeasureSpec.makeMeasureSpec(widthPx, View.MeasureSpec.EXACTLY)
            val hSpec = View.MeasureSpec.makeMeasureSpec(heightPx, View.MeasureSpec.EXACTLY)
            host.measure(wSpec, hSpec)
            host.layout(0, 0, widthPx, heightPx)

            withFrameNanos {}
            delay(36L)
            host.measure(wSpec, hSpec)
            host.layout(0, 0, widthPx, heightPx)
            withFrameNanos {}

            val bitmap = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            canvas.drawColor(android.graphics.Color.parseColor("#080E1A"))
            composeView.draw(canvas)
            CapturedGuideScreen(
                bitmap = bitmap,
                measuredAnchors = HashMap(recordedAnchors),
            )
        } catch (_: Throwable) {
            null
        } finally {
            runCatching {
                composeView.disposeComposition()
                contentRoot.removeView(host)
            }
        }
    }

    private fun buildSampleUiState(language: AppLanguage): BirrTapUiState {
        val et = CountryRegistry.byIso("ET")
        val sampleProfile = UserProfileEntity(
            displayName = "Abebe Bekele",
            avatarColorLong = 0xFFF5B700L,
            totalTaps = 48_600L,
            currentTapProgress = 148,
            coinBalance = 1_250,
            walletFiatUsd = 500.0,
            purchaseWalletUsd = 50.0,
            lifetimeCoinsEarned = 2_480,
            currentLevel = 1, // VIP 1 so VIP Transfer screen shows unlocked Send/Receive controls cleanly!
            dailyTaps = 1_400,
            dailyCoinsEarned = 14,
            dailySpinsUsed = 2,
            dailyGamesPlayed = 3,
            dailyExchangesDone = 1,
            checkInStreak = 4,
        )
        val samplePrefs = UserPreferences(
            language = language,
            darkTheme = true,
            hapticsEnabled = false,
            soundEnabled = false,
            countryIso = "ET",
            registeredPhone = "0911223344",
            registeredPasswordHash = "sample_hash",
            passkeyRecoveryEnabled = true,
            rememberMeEnabled = true,
            inviterCodeCopyCount = 1,
        )
        return BirrTapUiState(
            profile = sampleProfile,
            preferences = samplePrefs,
            activeCountry = et,
            walletLocalBalance = 55_000.0,
            purchaseWalletLocalBalance = 5_000.0,
            walletTransactions = emptyList(),
            isAuthenticated = true,
            isAdmin = false,
            isLoaded = true,
        )
    }

    private tailrec fun Context.findActivity(): Activity? = when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findActivity()
        else -> null
    }
}
