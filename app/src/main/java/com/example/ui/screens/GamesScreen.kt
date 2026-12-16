package com.example.ui.screens

import android.graphics.Paint
import android.graphics.Typeface
import android.os.SystemClock
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Dangerous
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.LevelCatalog
import com.example.localization.AppLanguage
import com.example.localization.LocalStrings
import com.example.ui.BirrTapUiState
import com.example.ui.audio.rememberSharedTapSoundEngine
import com.example.ui.components.formatWholeNumber
import com.example.ui.theme.LocalBirrTapColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

private data class WheelBetSlice(
    val label: String,
    val baseMultiplier: Double,
    val color: Color,
    val isLoss: Boolean,
)

private data class SpinBetOutcome(
    val stake: Int,
    val payout: Int,
    val landedLabel: String,
)

private val StakePresets = listOf(1, 5, 10, 25, 50)

internal fun applyStakePresetClick(
    currentStake: Int,
    lastSelectedPreset: Int?,
    clickedPreset: Int,
    maxAllowed: Int = 999_999,
): Pair<Int, Int> {
    val nextStake = if (lastSelectedPreset == clickedPreset) {
        (currentStake.coerceAtLeast(0) + clickedPreset).coerceAtMost(maxAllowed)
    } else {
        clickedPreset.coerceAtMost(maxAllowed)
    }
    return nextStake to clickedPreset
}

@Composable
fun GamesScreen(
    uiState: BirrTapUiState,
    onPlaceGameBet: (gameTitle: String, stakeCoins: Int, isSpinWheel: Boolean, onResult: (Long) -> Unit) -> Unit,
    onSettleGameBet: (txId: Int, stakeCoins: Int, payoutCoins: Int, catcherScore: Int) -> Unit,
    onNavigateToWallet: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalStrings.current
    val extended = LocalBirrTapColors.current
    val soundEngine = rememberSharedTapSoundEngine()
    val coinBalance = uiState.profile.coinBalance
    val levelSpec = LevelCatalog.forLevel(uiState.profile.currentLevel)
    // VIP levels add a small bonus on winning multipliers (0x lose slices ALWAYS remain 0x!)
    val vipWinBoost = uiState.profile.currentLevel * 0.1

    var selectedStake by remember { mutableIntStateOf(5) }
    var stakeInputText by remember { mutableStateOf("5") }
    var lastSelectedPreset by remember { mutableStateOf<Int?>(5) }
    var activeRoundLocked by remember { mutableStateOf(false) }

    val canAffordStake = selectedStake > 0 && coinBalance >= selectedStake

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
            // Header + Live GOAT Coin Balance Pill
            item(key = "games_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.gamesTitle,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            text = strings.gamesSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = extended.gold.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, extended.gold),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MonetizationOn,
                                contentDescription = null,
                                tint = extended.gold,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = formatWholeNumber(coinBalance.toLong()),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = extended.gold,
                                modifier = Modifier.testTag("games_coin_balance"),
                            )
                        }
                    }
                }
            }

            // Bet Stake Selector Card
            item(key = "stake_selector") {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    ),
                    border = BorderStroke(
                        1.dp,
                        if (canAffordStake) extended.gold.copy(alpha = 0.38f) else extended.crimson.copy(alpha = 0.5f),
                    ),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = strings.selectStakeLabel,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            val maxMult = 5.0 + vipWinBoost
                            val maxWin = (selectedStake * maxMult).roundToInt()
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = extended.emeraldContainer,
                            ) {
                                Text(
                                    text = strings.maxWinPreview(maxWin),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                                )
                            }
                        }

                        // Custom bet amount text input (any positive integer amount)
                        val isAmharic = uiState.preferences.language == AppLanguage.AMHARIC
                        OutlinedTextField(
                            value = stakeInputText,
                            onValueChange = { raw ->
                                if (activeRoundLocked) return@OutlinedTextField
                                val digits = raw.filter { it.isDigit() }.take(6)
                                val normalized = digits.trimStart('0')
                                stakeInputText = normalized
                                selectedStake = normalized.toIntOrNull() ?: 0
                                lastSelectedPreset = null
                            },
                            enabled = !activeRoundLocked,
                            singleLine = true,
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.MonetizationOn,
                                    contentDescription = null,
                                    tint = extended.gold,
                                    modifier = Modifier.size(20.dp),
                                )
                            },
                            placeholder = {
                                Text(
                                    text = if (isAmharic) "የውርርድ መጠን ያስገቡ" else "Enter any bet amount",
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                            },
                            trailingIcon = {
                                if (coinBalance > 0) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = extended.gold.copy(alpha = 0.18f),
                                        border = BorderStroke(1.dp, extended.gold.copy(alpha = 0.5f)),
                                        modifier = Modifier
                                            .padding(end = 6.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable(enabled = !activeRoundLocked) {
                                                val maxStake = coinBalance.coerceAtMost(999_999)
                                                selectedStake = maxStake
                                                stakeInputText = maxStake.toString()
                                                lastSelectedPreset = null
                                                if (uiState.preferences.soundEnabled) {
                                                    soundEngine.playWheelTick(speedFraction = 0.9f)
                                                }
                                            }
                                            .testTag("game_stake_max_button"),
                                    ) {
                                        Text(
                                            text = "MAX",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = extended.goldText,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                        )
                                    }
                                }
                            },
                            textStyle = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.ExtraBold,
                            ),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = extended.gold,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                                focusedContainerColor = MaterialTheme.colorScheme.surface,
                                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("game_custom_stake_input"),
                        )

                        // Quick preset buttons: click another to switch amount, click same again to add that amount
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            StakePresets.forEach { preset ->
                                val isActivePreset = lastSelectedPreset == preset
                                val affordable = coinBalance >= preset
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = when {
                                        isActivePreset -> extended.gold
                                        else -> MaterialTheme.colorScheme.surface
                                    },
                                    border = BorderStroke(
                                        width = if (isActivePreset) 1.5.dp else 1.dp,
                                        color = when {
                                            isActivePreset -> extended.gold
                                            affordable -> MaterialTheme.colorScheme.outlineVariant
                                            else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                                        },
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 50.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable(enabled = !activeRoundLocked) {
                                            val (nextStake, nextPreset) = applyStakePresetClick(
                                                currentStake = selectedStake,
                                                lastSelectedPreset = lastSelectedPreset,
                                                clickedPreset = preset,
                                            )
                                            selectedStake = nextStake
                                            stakeInputText = nextStake.toString()
                                            lastSelectedPreset = nextPreset
                                            if (uiState.preferences.soundEnabled) {
                                                soundEngine.playWheelTick(speedFraction = 0.85f)
                                            }
                                        }
                                        .testTag("stake_chip_$preset"),
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(vertical = 4.dp),
                                    ) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text(
                                                text = "$preset",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = when {
                                                    isActivePreset -> Color(0xFF1A1200)
                                                    affordable -> MaterialTheme.colorScheme.onSurface
                                                    else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                                                },
                                            )
                                            if (isActivePreset) {
                                                Text(
                                                    text = "+$preset",
                                                    fontSize = 10.sp,
                                                    lineHeight = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color(0xFF1A1200).copy(alpha = 0.78f),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (selectedStake <= 0) {
                            Text(
                                text = if (isAmharic) {
                                    "ለመጫወት ቢያንስ 1 የGOAT ሳንቲም ያስገቡ።"
                                } else {
                                    "Enter at least 1 GOAT Coin to place a bet."
                                },
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = extended.crimson,
                            )
                        } else if (!canAffordStake) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.tertiaryContainer,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = strings.needCoinsToBetHint,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    OutlinedButton(
                                        onClick = onNavigateToWallet,
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        modifier = Modifier
                                            .defaultMinSize(minHeight = 48.dp)
                                            .testTag("games_go_wallet_button"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.AccountBalanceWallet,
                                            contentDescription = null,
                                            modifier = Modifier.size(15.dp),
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(strings.navWallet, style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        } else {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.WarningAmber,
                                    contentDescription = null,
                                    tint = extended.crimson,
                                    modifier = Modifier.size(15.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = strings.riskWarningNote,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }

            item(key = "active_game_body") {
                FortuneBetWheelCard(
                    uiState = uiState,
                    stakeCoins = selectedStake,
                    canAffordStake = canAffordStake,
                    vipWinBoost = vipWinBoost,
                    levelBadge = "${strings.levelBadgeShort(levelSpec.level)} +${String.format(java.util.Locale.US, "%.1f", vipWinBoost)}x",
                    onRoundActiveChanged = { activeRoundLocked = it },
                    onPlaceBet = { stake, onTxReady ->
                        onPlaceGameBet("GOAT Fortune Bet Wheel", stake, true, onTxReady)
                    },
                    onSettleBet = { txId, stake, payout ->
                        onSettleGameBet(txId, stake, payout, 0)
                    },
                )
            }

            item(key = "games_bottom_spacer") {
                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }
}

@Composable
private fun FortuneBetWheelCard(
    uiState: BirrTapUiState,
    stakeCoins: Int,
    canAffordStake: Boolean,
    vipWinBoost: Double,
    levelBadge: String,
    onRoundActiveChanged: (Boolean) -> Unit,
    onPlaceBet: (stake: Int, onTxReady: (Long) -> Unit) -> Unit,
    onSettleBet: (txId: Int, stake: Int, payout: Int) -> Unit,
) {
    val strings = LocalStrings.current
    val extended = LocalBirrTapColors.current
    val haptic = LocalHapticFeedback.current
    val soundEngine = rememberSharedTapSoundEngine()
    val scope = rememberCoroutineScope()

    // 8 slices: 3 full-loss (0x) slices, 1 partial-loss (0.5x), 4 winning multipliers (1.5x, 2x, 3x, 5x)
    val slices = remember {
        listOf(
            WheelBetSlice("0x LOSE", 0.0, Color(0xFFB71C1C), isLoss = true),
            WheelBetSlice("2x", 2.0, Color(0xFF00895A), isLoss = false),
            WheelBetSlice("0x LOSE", 0.0, Color(0xFF2B343D), isLoss = true),
            WheelBetSlice("1.5x", 1.5, Color(0xFF1F3C88), isLoss = false),
            WheelBetSlice("0x LOSE", 0.0, Color(0xFFC62828), isLoss = true),
            WheelBetSlice("3x", 3.0, Color(0xFFD98B00), isLoss = false),
            WheelBetSlice("0.5x", 0.5, Color(0xFF5E35B1), isLoss = true),
            WheelBetSlice("5x", 5.0, Color(0xFF00B876), isLoss = false),
        )
    }

    val rotation = remember { Animatable(0f) }
    var isSpinning by remember { mutableStateOf(false) }
    var spinRemainingSeconds by remember { mutableIntStateOf(0) }
    var lastOutcome by remember { mutableStateOf<SpinBetOutcome?>(null) }

    val sliceTextPaint = remember {
        Paint().apply {
            color = android.graphics.Color.WHITE
            textAlign = Paint.Align.CENTER
            isAntiAlias = true
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
    }

    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        ),
        border = BorderStroke(1.dp, extended.gold.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = strings.spinWheelTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (vipWinBoost > 0.0) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = extended.emeraldContainer,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = extended.emerald,
                                modifier = Modifier.size(13.dp),
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = levelBadge,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Wheel Canvas + Drawn Multipliers & LOSE Slices + Top Pointer
            Box(
                contentAlignment = Alignment.TopCenter,
                modifier = Modifier.size(282.dp),
            ) {
                Canvas(
                    modifier = Modifier
                        .size(266.dp)
                        .align(Alignment.Center),
                ) {
                    val radius = size.minDimension / 2f - 8.dp.toPx()
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val sweep = 360f / slices.size
                    sliceTextPaint.textSize = 13.dp.toPx()

                    // Outer Gold/Crimson Ring
                    drawCircle(
                        brush = Brush.linearGradient(listOf(extended.goldGlow, extended.gold, extended.crimson)),
                        radius = radius + 6.dp.toPx(),
                        center = center,
                    )

                    rotate(degrees = rotation.value, pivot = center) {
                        slices.forEachIndexed { index, slice ->
                            val startAngle = -90f + index * sweep
                            drawArc(
                                color = slice.color,
                                startAngle = startAngle,
                                sweepAngle = sweep,
                                useCenter = true,
                                topLeft = Offset(center.x - radius, center.y - radius),
                                size = Size(radius * 2, radius * 2),
                            )
                            drawArc(
                                color = Color.White.copy(alpha = 0.25f),
                                startAngle = startAngle,
                                sweepAngle = sweep,
                                useCenter = true,
                                topLeft = Offset(center.x - radius, center.y - radius),
                                size = Size(radius * 2, radius * 2),
                                style = Stroke(width = 2.dp.toPx()),
                            )

                            // Draw Slice Label (0x, 2x, 3x, 5x, etc.) radially inside each wedge
                            val midAngleDeg = startAngle + sweep / 2f
                            val midAngleRad = midAngleDeg * PI / 180.0
                            val textRadius = radius * 0.66f
                            val tx = center.x + textRadius * cos(midAngleRad).toFloat()
                            val ty = center.y + textRadius * sin(midAngleRad).toFloat()

                            drawIntoCanvas { canvas ->
                                canvas.nativeCanvas.save()
                                canvas.nativeCanvas.rotate(midAngleDeg + 90f, tx, ty)
                                canvas.nativeCanvas.drawText(
                                    slice.label,
                                    tx,
                                    ty + 4.dp.toPx(),
                                    sliceTextPaint,
                                )
                                canvas.nativeCanvas.restore()
                            }
                        }
                    }

                    // Center Hub
                    drawCircle(
                        color = Color(0xFF141A20),
                        radius = 30.dp.toPx(),
                        center = center,
                    )
                    drawCircle(
                        color = extended.gold,
                        radius = 30.dp.toPx(),
                        center = center,
                        style = Stroke(width = 4.dp.toPx()),
                    )
                }

                // Top Downward Gold Pointer Triangle
                Canvas(
                    modifier = Modifier
                        .size(28.dp)
                        .align(Alignment.TopCenter),
                ) {
                    val path = Path().apply {
                        moveTo(size.width / 2f, size.height)
                        lineTo(0f, 0f)
                        lineTo(size.width, 0f)
                        close()
                    }
                    drawPath(path = path, color = extended.gold)
                }

                Icon(
                    imageVector = Icons.Rounded.MonetizationOn,
                    contentDescription = null,
                    tint = extended.gold,
                    modifier = Modifier
                        .size(30.dp)
                        .align(Alignment.Center),
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Odds Legend Pills
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                listOf(
                    "0x" to extended.crimsonText,
                    "0.5x" to Color(0xFF7B52E8),
                    "1.5x" to Color(0xFF2B6FE0),
                    "2x" to extended.emeraldText,
                    "3x" to extended.goldText,
                    "5x" to extended.emeraldText,
                ).forEach { (txt, tint) ->
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = tint.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, tint.copy(alpha = 0.55f)),
                    ) {
                        Text(
                            text = txt,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = tint,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Win / Partial Loss / Bust Outcome Banner
            AnimatedVisibility(
                visible = lastOutcome != null,
                enter = fadeIn(),
                exit = fadeOut(),
            ) {
                lastOutcome?.let { outcome ->
                    val isWin = outcome.payout > outcome.stake
                    val isFullLoss = outcome.payout == 0
                    val bg = when {
                        isWin -> extended.emeraldContainer
                        isFullLoss -> extended.crimson.copy(alpha = 0.18f)
                        else -> extended.gold.copy(alpha = 0.18f)
                    }
                    val border = when {
                        isWin -> extended.emerald
                        isFullLoss -> extended.crimson
                        else -> extended.gold
                    }
                    val bannerText = when {
                        isWin -> strings.spinWonBanner(outcome.payout, outcome.payout - outcome.stake)
                        isFullLoss -> strings.spinLostBanner(outcome.stake)
                        else -> strings.spinPartialLossBanner(outcome.payout, outcome.stake - outcome.payout)
                    }

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = bg,
                        border = BorderStroke(1.5.dp, border),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp)
                            .testTag("spin_outcome_banner"),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = if (isWin) Icons.Rounded.EmojiEvents else Icons.Rounded.Dangerous,
                                contentDescription = null,
                                tint = border,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = bannerText,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
            }

            Button(
                onClick = {
                    if (!isSpinning && canAffordStake) {
                        val activeStake = stakeCoins
                        isSpinning = true
                        onRoundActiveChanged(true)
                        lastOutcome = null

                        onPlaceBet(activeStake) { txId ->
                            if (txId <= 0L) {
                                isSpinning = false
                                onRoundActiveChanged(false)
                                return@onPlaceBet
                            }
                            if (uiState.preferences.hapticsEnabled) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            }
                            if (uiState.preferences.soundEnabled) {
                                soundEngine.playGameStart()
                            }
                            val winningIndex = Random.nextInt(slices.size)
                            val sliceAngle = 360f / slices.size
                            val targetSliceCenter = winningIndex * sliceAngle + sliceAngle / 2f
                            val desiredMod = (360f - targetSliceCenter) % 360f
                            val currentMod = ((rotation.value % 360f) + 360f) % 360f
                            val deltaToTarget = (desiredMod - currentMod + 360f) % 360f
                            val extraSpins = 360f * Random.nextInt(22, 28)
                            val startDegrees = rotation.value
                            val targetDegrees = startDegrees + extraSpins + deltaToTarget
                            val totalTravel = (targetDegrees - startDegrees).coerceAtLeast(1f)
                            var lastSliceIndex = floor(startDegrees / sliceAngle).toInt()
                            var lastTickAtMs = 0L

                            scope.launch {
                                val countdownJob = launch {
                                    for (sec in 15 downTo 1) {
                                        spinRemainingSeconds = sec
                                        delay(1_000L)
                                    }
                                    spinRemainingSeconds = 0
                                }
                                rotation.animateTo(
                                    targetValue = targetDegrees,
                                    animationSpec = tween(
                                        durationMillis = 15_000,
                                        easing = CubicBezierEasing(0.08f, 0.88f, 0.18f, 1f),
                                    ),
                                ) {
                                    val currentSliceIndex = floor(value / sliceAngle).toInt()
                                    if (currentSliceIndex != lastSliceIndex) {
                                        lastSliceIndex = currentSliceIndex
                                        val nowMs = SystemClock.elapsedRealtime()
                                        if (uiState.preferences.soundEnabled && nowMs - lastTickAtMs >= 42L) {
                                            val remainingFrac = ((targetDegrees - value) / totalTravel).coerceIn(0f, 1f)
                                            soundEngine.playWheelTick(speedFraction = remainingFrac)
                                            lastTickAtMs = nowMs
                                        }
                                    }
                                }
                                countdownJob.cancel()
                                spinRemainingSeconds = 0
                                val landed = slices[winningIndex]
                                val effectiveMultiplier = if (landed.baseMultiplier >= 1.5) {
                                    landed.baseMultiplier + vipWinBoost
                                } else {
                                    landed.baseMultiplier
                                }
                                val payoutCoins = when {
                                    landed.baseMultiplier <= 0.0 -> 0
                                    landed.baseMultiplier < 1.0 -> floor(activeStake * landed.baseMultiplier).toInt()
                                    else -> (activeStake * effectiveMultiplier).roundToInt().coerceAtLeast(activeStake + 1)
                                }
                                onSettleBet(txId.toInt(), activeStake, payoutCoins)
                                if (uiState.preferences.hapticsEnabled) {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                }
                                if (uiState.preferences.soundEnabled) {
                                    when {
                                        payoutCoins > activeStake -> soundEngine.playGameWin(isBigWin = landed.baseMultiplier >= 3.0)
                                        payoutCoins == 0 -> soundEngine.playGameLoss(isPartial = false)
                                        else -> soundEngine.playGameLoss(isPartial = true)
                                    }
                                }
                                lastOutcome = SpinBetOutcome(
                                    stake = activeStake,
                                    payout = payoutCoins,
                                    landedLabel = landed.label,
                                )
                                isSpinning = false
                                onRoundActiveChanged(false)
                            }
                        }
                    }
                },
                enabled = !isSpinning && canAffordStake,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = extended.gold,
                    contentColor = Color(0xFF1A1200),
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 54.dp)
                    .testTag("spin_wheel_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Casino,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isSpinning) {
                        if (spinRemainingSeconds > 0) {
                            "${strings.spinningLabel} (${spinRemainingSeconds}s)"
                        } else {
                            strings.spinningLabel
                        }
                    } else {
                        strings.spinBetCta(stakeCoins)
                    },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                )
            }
        }
    }
}
