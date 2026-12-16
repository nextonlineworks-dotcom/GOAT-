package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AddCard
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.BirrTapConfig
import com.example.domain.LevelCatalog
import com.example.domain.SupportedCountry
import com.example.localization.LocalStrings
import com.example.notifications.GoatNotificationHelper
import com.example.ui.BirrTapRoutes
import com.example.ui.components.formatWholeNumber
import com.example.ui.theme.LocalBirrTapColors

private data class TapPurchasePackageOption(
    val coinUnits: Int,
    val localPrice: Double,
    val tapsAdded: Long,
    val packageKey: String,
    val isPurchased: Boolean,
)

/**
 * Bottom sheet allowing users to purchase listed Tap-Tap Boost packages strictly from their Purchase Wallet.
 * Rate: 500 ETB = 12,500 Tap-Taps (scaled uniformly across all 9 packages).
 * Each listed package can be purchased strictly once per VIP level; upgrading VIP level unlocks a fresh,
 * higher-multiplier set of packages.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TapPurchaseModalSheet(
    country: SupportedCountry,
    purchaseWalletLocalBalance: Double,
    currentLevel: Int,
    currentTapProgress: Int,
    purchasedPackageKeys: Set<String> = emptySet(),
    onDismiss: () -> Unit,
    onNavigateToRecharge: () -> Unit,
    onNavigateToLevels: () -> Unit = {},
    onConfirmPurchase: (
        localAmount: Double,
        onSuccess: () -> Unit,
        onError: (String) -> Unit,
    ) -> Unit,
) {
    val context = LocalContext.current
    val strings = LocalStrings.current
    val extended = LocalBirrTapColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val minLocal = country.minTapPurchaseLocal
    val maxLocal = country.maxTapPurchaseLocal
    val levelSpec = remember(currentLevel) { LevelCatalog.forLevel(currentLevel) }

    val packages = remember(country.isoCode, currentLevel, purchasedPackageKeys) {
        BirrTapConfig.TAP_PURCHASE_PACKAGE_COIN_UNITS.map { units ->
            val localPrice = units * country.currencyPerCoin
            val key = BirrTapConfig.tapPurchasePackageKey(currentLevel, units)
            TapPurchasePackageOption(
                coinUnits = units,
                localPrice = localPrice,
                tapsAdded = country.calculatePurchasedTaps(localPrice),
                packageKey = key,
                isPurchased = key in purchasedPackageKeys,
            )
        }
    }

    val availablePackages = remember(packages) { packages.filterNot { it.isPurchased } }

    var selectedCoinUnits by remember(country.isoCode, currentLevel) {
        mutableStateOf(availablePackages.firstOrNull()?.coinUnits)
    }
    var errorMsg by remember(country.isoCode, currentLevel) { mutableStateOf<String?>(null) }

    LaunchedEffect(packages) {
        val currentStillAvailable = availablePackages.any { it.coinUnits == selectedCoinUnits }
        if (!currentStillAvailable) {
            selectedCoinUnits = availablePackages.firstOrNull()?.coinUnits
        }
    }

    val selectedPackage = remember(packages, selectedCoinUnits) {
        packages.firstOrNull { it.coinUnits == selectedCoinUnits && !it.isPurchased }
    }

    val selectedAmount = selectedPackage?.localPrice ?: 0.0
    val previewTaps = selectedPackage?.tapsAdded ?: 0L
    val previewCoins = if (previewTaps > 0L) {
        (((currentTapProgress.toLong() + previewTaps) / BirrTapConfig.TAPS_PER_COIN).toInt()) * levelSpec.coinsPer50Taps
    } else {
        0
    }
    val needsMoreCash = selectedPackage != null && (purchaseWalletLocalBalance + 0.001 < selectedAmount)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Header
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = extended.gold.copy(alpha = 0.2f),
                    modifier = Modifier.size(42.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Bolt,
                        contentDescription = null,
                        tint = extended.goldText,
                        modifier = Modifier.padding(9.dp),
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.buyTapTapModalTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = strings.buyTapTapLocalOnlyBadge(country.currencyCode),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = extended.emeraldText,
                    )
                }
            }

            // Rate & VIP Upgrade Rule Banner
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = extended.gold.copy(alpha = 0.12f),
                border = BorderStroke(1.dp, extended.gold.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = strings.buyTapTapRateSummary(
                            country.formatAmount(minLocal),
                            country.formatAmount(maxLocal),
                            country.formatAmount(minLocal),
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "Each listed amount can be purchased 1 time at ${strings.levelBadgeShort(currentLevel)}. Upgrade your VIP Level to unlock upgraded packages again!",
                        style = MaterialTheme.typography.labelSmall,
                        color = extended.goldText,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }

            // Purchase Wallet Local Balance Box + Quick Recharge CTA if insufficient
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (needsMoreCash) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(
                    1.dp,
                    if (needsMoreCash) MaterialTheme.colorScheme.error.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant,
                ),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AccountBalanceWallet,
                            contentDescription = null,
                            tint = extended.emeraldText,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = strings.purchaseWalletLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = country.formatAmount(purchaseWalletLocalBalance),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.testTag("tap_purchase_available_cash"),
                            )
                            Text(
                                text = strings.purchaseWalletSubtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    if (needsMoreCash) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                onDismiss()
                                onNavigateToRecharge()
                            },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = extended.emerald,
                                contentColor = Color(0xFF002114),
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("tap_purchase_go_recharge"),
                        ) {
                            Icon(Icons.Rounded.AddCard, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = strings.buyTapTapRechargeNowCta,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }

            // Package List Header + Availability Counter
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Choose Tap-Tap Package",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = extended.emeraldContainer,
                ) {
                    Text(
                        text = "${strings.levelBadgeShort(currentLevel)} • ${availablePackages.size}/${packages.size} Left",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = extended.emeraldText,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                    )
                }
            }

            // 3x3 Listed Tap-Tap Packages Grid (No free-typing allowed — fixed listed packages only)
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                packages.chunked(3).forEachIndexed { rowIdx, rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        rowItems.forEachIndexed { colIdx, pkg ->
                            val idx = rowIdx * 3 + colIdx
                            val isSelected = selectedPackage?.coinUnits == pkg.coinUnits
                            val borderColor = when {
                                pkg.isPurchased -> extended.emerald.copy(alpha = 0.45f)
                                isSelected -> extended.gold
                                else -> MaterialTheme.colorScheme.outlineVariant
                            }
                            val containerColor = when {
                                pkg.isPurchased -> extended.emeraldContainer.copy(alpha = 0.45f)
                                isSelected -> extended.gold.copy(alpha = 0.18f)
                                else -> MaterialTheme.colorScheme.surfaceContainerHigh
                            }

                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = containerColor,
                                border = BorderStroke(if (isSelected) 1.8.dp else 1.dp, borderColor),
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 76.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable(enabled = !pkg.isPurchased) {
                                        selectedCoinUnits = pkg.coinUnits
                                        errorMsg = null
                                    }
                                    .testTag("tap_purchase_preset_$idx"),
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 6.dp, vertical = 10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center,
                                ) {
                                    Text(
                                        text = country.formatAmount(pkg.localPrice),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (pkg.isPurchased) {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        },
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center,
                                    )
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(
                                        text = "+${formatWholeNumber(pkg.tapsAdded)}",
                                        fontSize = 11.sp,
                                        lineHeight = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (pkg.isPurchased) {
                                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                                        } else {
                                            extended.goldText
                                        },
                                        maxLines = 1,
                                        textAlign = TextAlign.Center,
                                    )
                                    Text(
                                        text = "Taps",
                                        fontSize = 10.sp,
                                        lineHeight = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    if (pkg.isPurchased) {
                                        Spacer(modifier = Modifier.height(3.dp))
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.Center,
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.CheckCircle,
                                                contentDescription = null,
                                                tint = extended.emeraldText,
                                                modifier = Modifier.size(12.dp),
                                            )
                                            Spacer(modifier = Modifier.width(3.dp))
                                            Text(
                                                text = "Used",
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = extended.emeraldText,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (availablePackages.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = extended.gold.copy(alpha = 0.14f),
                    border = BorderStroke(1.2.dp, extended.gold),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.WorkspacePremium,
                                contentDescription = null,
                                tint = extended.goldText,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "All packages used for ${strings.levelBadgeShort(currentLevel)}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        Text(
                            text = "Upgrade to the next VIP Level to unlock all Tap-Tap packages again with higher coin rewards!",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Button(
                            onClick = {
                                onDismiss()
                                onNavigateToLevels()
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = extended.gold,
                                contentColor = Color(0xFF1A1200),
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("tap_purchase_upgrade_level_button"),
                        ) {
                            Icon(Icons.Rounded.WorkspacePremium, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Upgrade VIP Level", fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            } else {
                // Instant Reward Breakdown Card
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = extended.emeraldContainer,
                    border = BorderStroke(1.dp, extended.emerald.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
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
                                    tint = extended.emeraldText,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = strings.buyTapTapPreviewTapsLabel,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                )
                            }
                            Text(
                                text = "+${formatWholeNumber(previewTaps)}",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = extended.emerald,
                                modifier = Modifier.testTag("tap_purchase_preview_taps"),
                            )
                        }
                        HorizontalDivider(color = extended.emerald.copy(alpha = 0.25f))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.MonetizationOn,
                                    contentDescription = null,
                                    tint = extended.goldText,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "${strings.buyTapTapPreviewCoinsLabel} (${levelSpec.tapMultiplierLabel})",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                )
                            }
                            Text(
                                text = "+${formatWholeNumber(previewCoins.toLong())} ${strings.coinsUnit}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = extended.goldText,
                                modifier = Modifier.testTag("tap_purchase_preview_coins"),
                            )
                        }
                    }
                }
            }

            if (errorMsg != null) {
                ErrorBanner(errorMsg.orEmpty())
            }

            // Action Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 50.dp),
                ) {
                    Text(strings.cancelCta)
                }
                Button(
                    enabled = selectedPackage != null,
                    onClick = {
                        val chosen = selectedPackage ?: return@Button
                        if (chosen.localPrice > purchaseWalletLocalBalance + 0.001) {
                            val msg = strings.insufficientPurchaseWalletError(country.formatAmount(purchaseWalletLocalBalance))
                            errorMsg = msg
                            GoatNotificationHelper.showInstantAlertNotification(
                                context = context,
                                title = "GOAT • Purchase Wallet Alert",
                                message = msg,
                                targetRoute = BirrTapRoutes.WALLET,
                            )
                            return@Button
                        }
                        onConfirmPurchase(
                            chosen.localPrice,
                            onDismiss,
                        ) { err ->
                            val msg = when {
                                err == "PACKAGE_ALREADY_PURCHASED" ->
                                    "This amount was already purchased at ${strings.levelBadgeShort(currentLevel)}. Choose another package or upgrade your VIP Level."
                                err == "INVALID_TAP_PACKAGE" ->
                                    "Please select one of the listed Tap-Tap packages."
                                err.startsWith("INSUFFICIENT_PURCHASE_WALLET:") || err.startsWith("INSUFFICIENT_LOCAL_BALANCE:") ->
                                    strings.insufficientPurchaseWalletError(country.formatAmount(purchaseWalletLocalBalance))
                                else -> err
                            }
                            errorMsg = msg
                            if (err.startsWith("INSUFFICIENT_PURCHASE_WALLET:") || err.startsWith("INSUFFICIENT_LOCAL_BALANCE:") || err == "PACKAGE_ALREADY_PURCHASED") {
                                GoatNotificationHelper.showInstantAlertNotification(
                                    context = context,
                                    title = "GOAT • Tap-Tap Package Alert",
                                    message = msg,
                                    targetRoute = BirrTapRoutes.WALLET,
                                )
                            }
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = extended.gold,
                        contentColor = Color(0xFF1A1200),
                    ),
                    modifier = Modifier
                        .weight(1.5f)
                        .defaultMinSize(minHeight = 50.dp)
                        .testTag("confirm_tap_purchase_button"),
                ) {
                    Icon(Icons.Rounded.Bolt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.buyTapTapConfirmCta, fontWeight = FontWeight.ExtraBold)
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}
