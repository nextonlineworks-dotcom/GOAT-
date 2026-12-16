package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.BirrTapConfig
import com.example.domain.LevelCatalog
import com.example.localization.LocalStrings
import com.example.ui.BirrTapUiState
import com.example.ui.audio.rememberSharedTapSoundEngine
import com.example.ui.components.formatWholeNumber
import com.example.ui.theme.LocalBirrTapColors
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

private data class FloatingTapParticle(
    val id: Long,
    val xPx: Float,
    val yPx: Float,
    val label: String,
    val isCoinCelebration: Boolean = false,
)

@Composable
fun TapArenaScreen(
    uiState: BirrTapUiState,
    onTapCoin: () -> Unit,
    onToggleSound: (Boolean) -> Unit = {},
    onPurchaseTaps: (
        localAmount: Double,
        onSuccess: () -> Unit,
        onError: (String) -> Unit,
    ) -> Unit,
    onDismissReceipt: () -> Unit,
    onNavigateToWallet: () -> Unit,
    onNavigateToTasksLevels: () -> Unit,
    onNavigateToLeaderboard: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalStrings.current
    val extended = LocalBirrTapColors.current
    var showTapPurchaseModal by remember { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val soundEngine = rememberSharedTapSoundEngine()

    val profile = uiState.profile
    val levelSpec = LevelCatalog.forLevel(profile.currentLevel)
    val currentProgress = profile.currentTapProgress.coerceIn(0, BirrTapConfig.TAPS_PER_COIN - 1)
    val remainingTaps = BirrTapConfig.TAPS_PER_COIN - currentProgress
    val progressFraction by animateFloatAsState(
        targetValue = currentProgress.toFloat() / BirrTapConfig.TAPS_PER_COIN.toFloat(),
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "tap_progress_ring",
    )

    var isPressed by remember { mutableStateOf(false) }
    val coinScale by animateFloatAsState(
        targetValue = if (isPressed) 0.92f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessHigh,
        ),
        label = "coin_bounce_scale",
    )

    var showCoinEarnedToast by remember { mutableStateOf(false) }
    LaunchedEffect(uiState.coinEarnedEventCount) {
        if (uiState.coinEarnedEventCount > 0) {
            showCoinEarnedToast = true
            if (uiState.preferences.hapticsEnabled) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            }
            delay(1800)
            showCoinEarnedToast = false
        }
    }

    val particles = remember { mutableStateListOf<FloatingTapParticle>() }
    var nextParticleId by remember { mutableLongStateOf(0L) }

    val triggerTap: (Offset?) -> Unit = { tapOffset ->
        onTapCoin()
        val willMintCoin = currentProgress + 1 >= BirrTapConfig.TAPS_PER_COIN
        if (uiState.preferences.soundEnabled) {
            if (willMintCoin) {
                soundEngine.playCoinMint()
            } else {
                soundEngine.playShieldTap(
                    progressFraction = currentProgress.toFloat() / BirrTapConfig.TAPS_PER_COIN.toFloat()
                )
            }
        }
        if (uiState.preferences.hapticsEnabled) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
        val fallbackPx = with(density) { 120.dp.toPx() }
        val px = tapOffset?.x ?: fallbackPx
        val py = tapOffset?.y ?: fallbackPx
        val id = ++nextParticleId
        particles.add(
            FloatingTapParticle(
                id = id,
                xPx = px,
                yPx = py,
                label = if (willMintCoin) "+${levelSpec.coinsPer50Taps} ★" else "+1",
                isCoinCelebration = willMintCoin,
            )
        )
        if (particles.size > 16) {
            particles.removeAt(0)
        }
    }

    val country = uiState.activeCountry
    val coinLocalValue = profile.coinBalance * country.currencyPerCoin
    val dailyGoalFraction = (profile.dailyTaps.toFloat() / BirrTapConfig.DAILY_TAP_GOAL.toFloat())
        .coerceIn(0f, 1f)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.surface,
                        MaterialTheme.colorScheme.background,
                    )
                )
            ),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Top Balance Summary Card with Wallet Button
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                ),
                border = BorderStroke(1.dp, extended.gold.copy(alpha = 0.28f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.coinBalance,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Row(verticalAlignment = Alignment.Bottom) {
                            Icon(
                                imageVector = Icons.Rounded.MonetizationOn,
                                contentDescription = null,
                                tint = extended.gold,
                                modifier = Modifier
                                    .size(30.dp)
                                    .padding(bottom = 3.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = formatWholeNumber(profile.coinBalance.toLong()),
                                style = MaterialTheme.typography.displayMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.testTag("coin_balance_text"),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = strings.coinsUnit,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = extended.goldText,
                                modifier = Modifier.padding(bottom = 5.dp),
                            )
                        }
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = "${country.flagEmoji} ${strings.currencyWalletLabel}: ${country.formatAmount(uiState.walletLocalBalance)}  •  ≈ ${country.formatAmount(coinLocalValue)}",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = extended.emeraldText,
                        )
                    }

                    // Quick Wallet CTA (Replaces Withdraw button)
                    Button(
                        onClick = onNavigateToWallet,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = extended.gold,
                            contentColor = Color(0xFF1A1200),
                        ),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("quick_wallet_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AccountBalanceWallet,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = strings.navWallet,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // 50 Taps = X Coins Rule Chip + VIP Level Upgrade Pill + Coin Celebration Slot
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(42.dp),
            ) {
                androidx.compose.animation.AnimatedVisibility(
                    visible = !showCoinEarnedToast,
                    enter = fadeIn(),
                    exit = fadeOut(),
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = extended.emeraldContainer,
                            border = BorderStroke(1.dp, extended.emerald.copy(alpha = 0.4f)),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Bolt,
                                    contentDescription = null,
                                    tint = extended.emerald,
                                    modifier = Modifier.size(15.dp),
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = strings.tapsRuleBadge(levelSpec.coinsPer50Taps),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = levelSpec.badgeColor.copy(alpha = 0.18f),
                            border = BorderStroke(1.dp, levelSpec.badgeColor),
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable(onClick = onNavigateToTasksLevels)
                                .testTag("arena_level_chip"),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.WorkspacePremium,
                                    contentDescription = null,
                                    tint = levelSpec.badgeColor,
                                    modifier = Modifier.size(15.dp),
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "${strings.levelBadgeShort(profile.currentLevel)} • ${levelSpec.tapMultiplierLabel}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                }

                androidx.compose.animation.AnimatedVisibility(
                    visible = showCoinEarnedToast,
                    enter = scaleIn(spring(dampingRatio = Spring.DampingRatioMediumBouncy)) + fadeIn(),
                    exit = scaleOut() + fadeOut(),
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = extended.gold,
                        shadowElevation = 6.dp,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 7.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = Color(0xFF1A1200),
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = strings.coinEarnedBanner(uiState.lastCoinsMintedBatch),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFF1A1200),
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Central Interactive Tap-to-Earn Medallion + Quick Sound Toggle
            val ringSize = 266.dp
            val coinSize = 216.dp
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    shape = CircleShape,
                    color = if (uiState.preferences.soundEnabled) {
                        extended.gold.copy(alpha = 0.16f)
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                    border = BorderStroke(
                        1.dp,
                        if (uiState.preferences.soundEnabled) {
                            extended.gold.copy(alpha = 0.55f)
                        } else {
                            MaterialTheme.colorScheme.outlineVariant
                        },
                    ),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(48.dp),
                ) {
                    IconButton(
                        onClick = {
                            val nextEnabled = !uiState.preferences.soundEnabled
                            onToggleSound(nextEnabled)
                            if (nextEnabled) {
                                soundEngine.playShieldTap(0.5f)
                            }
                        },
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("tap_sound_toggle_button"),
                    ) {
                        Icon(
                            imageVector = if (uiState.preferences.soundEnabled) {
                                Icons.Rounded.VolumeUp
                            } else {
                                Icons.Rounded.VolumeOff
                            },
                            contentDescription = strings.tapSoundToggleDesc(uiState.preferences.soundEnabled),
                            tint = if (uiState.preferences.soundEnabled) {
                                extended.gold
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(ringSize)
                        .testTag("tap_coin_button")
                        .semantics {
                            contentDescription = strings.tapCoinContentDesc
                            role = Role.Button
                            onClick {
                                triggerTap(null)
                                true
                            }
                        }
                        .pointerInput(
                            uiState.preferences.hapticsEnabled,
                            uiState.preferences.soundEnabled,
                            currentProgress,
                            levelSpec.coinsPer50Taps,
                        ) {
                            detectTapGestures(
                                onPress = { offset ->
                                    isPressed = true
                                    triggerTap(offset)
                                    tryAwaitRelease()
                                    isPressed = false
                                }
                            )
                        },
                ) {
                val goldColor = extended.gold
                val emeraldColor = extended.emerald
                val trackColor = MaterialTheme.colorScheme.outlineVariant
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                goldColor.copy(alpha = if (isPressed) 0.34f else 0.20f),
                                Color.Transparent,
                            ),
                            radius = size.minDimension * 0.52f,
                        ),
                        radius = size.minDimension * 0.52f,
                    )

                    val strokeWidth = 12.dp.toPx()
                    val inset = strokeWidth / 2f + 6.dp.toPx()
                    val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
                    val topLeft = Offset(inset, inset)

                    drawArc(
                        color = trackColor,
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                    )

                    val sweep = (progressFraction * 360f).coerceAtLeast(if (currentProgress > 0) 6f else 0f)
                    if (sweep > 0f) {
                        drawArc(
                            brush = Brush.sweepGradient(
                                colors = listOf(goldColor, emeraldColor, goldColor)
                            ),
                            startAngle = -90f,
                            sweepAngle = sweep,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                        )
                    }
                }

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(coinSize)
                        .scale(coinScale)
                        .clip(CircleShape)
                        .border(
                            width = 3.dp,
                            brush = Brush.linearGradient(
                                listOf(extended.goldGlow, extended.gold, extended.emerald)
                            ),
                            shape = CircleShape,
                        ),
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_tap_coin),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    if (levelSpec.level >= 1) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = extended.gold,
                            border = BorderStroke(1.5.dp, Color(0xFF1A1200)),
                            shadowElevation = 6.dp,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 14.dp)
                                .testTag("tap_multiplier_badge"),
                        ) {
                            Text(
                                text = levelSpec.tapMultiplierLabel,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Black,
                                color = Color(0xFF1A1200),
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 3.dp),
                            )
                        }
                    }
                }

                particles.forEach { particle ->
                    FloatingParticleItem(
                        particle = particle,
                        onFinished = { particles.remove(particle) },
                    )
                }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Exact X / 50 Progress Readout
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.TouchApp,
                                contentDescription = null,
                                tint = extended.goldText,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = strings.tapsToNextCoin(remainingTaps),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        Text(
                            text = "$currentProgress / ${BirrTapConfig.TAPS_PER_COIN}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = extended.goldText,
                            modifier = Modifier.testTag("tap_progress_text"),
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    LinearProgressIndicator(
                        progress = { progressFraction },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(50)),
                        color = extended.gold,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = strings.conversionRateNote(country.formatRatePerCoin()),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Buy Tap-Tap Speed Booster Card (Local Currency Only: 500 Birr = 5,000 Tap-Taps)
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(
                    containerColor = extended.gold.copy(alpha = 0.14f),
                ),
                border = BorderStroke(1.25.dp, extended.gold.copy(alpha = 0.55f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("arena_buy_taptap_card"),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = extended.gold.copy(alpha = 0.24f),
                            modifier = Modifier.size(40.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Bolt,
                                contentDescription = null,
                                tint = extended.goldText,
                                modifier = Modifier.padding(8.dp),
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = strings.buyTapTapTitle,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = strings.buyTapTapSubtitle(country.formatAmount(country.minTapPurchaseLocal)),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Button(
                        onClick = { showTapPurchaseModal = true },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = extended.gold,
                            contentColor = Color(0xFF1A1200),
                        ),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("arena_buy_taptap_button"),
                    ) {
                        Text(
                            text = strings.buyTapTapCta,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.ExtraBold,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Metrics Grid Row: Today's Taps, Lifetime Coins, Live Rank
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                StatMiniCard(
                    label = strings.todayTapsLabel,
                    value = formatWholeNumber(profile.dailyTaps.toLong()),
                    subtext = "${(dailyGoalFraction * 100).roundToInt()}% ${strings.dailyGoalLabel}",
                    accentColor = extended.emeraldText,
                    modifier = Modifier.weight(1f),
                )
                StatMiniCard(
                    label = strings.lifetimeCoinsLabel,
                    value = formatWholeNumber(profile.lifetimeCoinsEarned.toLong()),
                    subtext = "${formatWholeNumber(profile.totalTaps)} ${strings.navTap}",
                    accentColor = extended.goldText,
                    modifier = Modifier.weight(1f),
                )
                Card(
                    onClick = onNavigateToLeaderboard,
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("arena_rank_card"),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        horizontalAlignment = Alignment.Start,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.EmojiEvents,
                                contentDescription = null,
                                tint = extended.medalGold,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = strings.navLeaderboard,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        val rankText = uiState.userLeaderboardEntry?.let { "#${it.rank}" } ?: "#—"
                        Text(
                            text = rankText,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = extended.medalGold,
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = strings.leaderboardTitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(12.dp),
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    if (showTapPurchaseModal) {
        val purchasedPackageKeys = remember(uiState.walletTransactions) {
            uiState.walletTransactions
                .filter { it.type == "PURCHASE_TAPS" }
                .map { it.providerId }
                .toSet()
        }
        TapPurchaseModalSheet(
            country = country,
            purchaseWalletLocalBalance = uiState.purchaseWalletLocalBalance,
            currentLevel = profile.currentLevel,
            currentTapProgress = currentProgress,
            purchasedPackageKeys = purchasedPackageKeys,
            onDismiss = { showTapPurchaseModal = false },
            onNavigateToRecharge = onNavigateToWallet,
            onNavigateToLevels = onNavigateToTasksLevels,
            onConfirmPurchase = onPurchaseTaps,
        )
    }

    val tapReceipt = uiState.latestTransactionReceipt
    if (tapReceipt != null && tapReceipt.type == "PURCHASE_TAPS") {
        WalletReceiptDialog(
            receipt = tapReceipt,
            language = uiState.preferences.language,
            onDismiss = onDismissReceipt,
        )
    }
}

@Composable
private fun StatMiniCard(
    label: String,
    value: String,
    subtext: String,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.Start,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = accentColor,
                maxLines = 1,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtext,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun FloatingParticleItem(
    particle: FloatingTapParticle,
    onFinished: () -> Unit,
) {
    val extended = LocalBirrTapColors.current
    val progress = remember(particle.id) { Animatable(0f) }

    LaunchedEffect(particle.id) {
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
        )
        onFinished()
    }

    val risePx = 120f * progress.value
    val alpha = (1f - progress.value).coerceIn(0f, 1f)
    val scale = 0.9f + (0.45f * progress.value)

    Box(modifier = Modifier.fillMaxSize()) {
        Text(
            text = particle.label,
            fontSize = if (particle.isCoinCelebration) 24.sp else 20.sp,
            fontWeight = FontWeight.ExtraBold,
            color = (if (particle.isCoinCelebration) extended.emerald else extended.goldGlow)
                .copy(alpha = alpha),
            textAlign = TextAlign.Center,
            modifier = Modifier
                .offset {
                    IntOffset(
                        x = (particle.xPx - 28f).roundToInt(),
                        y = (particle.yPx - 48f - risePx).roundToInt(),
                    )
                }
                .scale(scale),
        )
    }
}
