package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForwardIos
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AddCard
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CurrencyExchange
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Outbox
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import com.example.R
import com.example.data.InviterAppliedOutcome
import com.example.data.SavedPayoutAccountEntity
import com.example.data.VipMoneyTransferEntity
import com.example.data.VipTransferSettleOutcome
import com.example.data.WalletTransactionEntity
import com.example.domain.BirrTapConfig
import com.example.domain.PaymentCatalog
import com.example.domain.PaymentCategory
import com.example.domain.PaymentProvider
import com.example.domain.SupportedCountry
import com.example.localization.AppLanguage
import com.example.localization.LocalStrings
import com.example.notifications.GoatNotificationHelper
import com.example.ui.BirrTapRoutes
import com.example.ui.BirrTapUiState
import com.example.ui.components.InlineVerificationCodeBar
import com.example.ui.components.ProviderMonogramBadge
import com.example.ui.components.ReceiptImagePreviewDialog
import com.example.ui.components.UniversalOfflineCodeVerifyCard
import com.example.ui.components.formatUsd
import com.example.ui.components.formatWholeNumber
import com.example.ui.components.guideAnchor
import com.example.ui.theme.LocalBirrTapColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

private enum class WalletMode {
    RECHARGE,
    TRANSFER,
    EXCHANGE,
    WITHDRAW,
    GIFT_BONUS,
}

private enum class RechargeWithdrawSubTab {
    NOW,
    PENDING,
    HISTORY,
}

@Composable
fun WalletScreen(
    uiState: BirrTapUiState,
    onSelectCountryOverride: (String?) -> Unit,
    onSubmitRecharge: (
        provider: PaymentProvider,
        localAmount: Double,
        transactionRef: String,
        senderName: String,
        screenshotBase64: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit,
    ) -> Unit,
    onVerifyTransactionWithCode: (
        txId: Int,
        enteredCode: String,
        onSuccess: (WalletTransactionEntity) -> Unit,
        onError: (String) -> Unit,
    ) -> Unit,
    onVerifyAnyPendingCode: (
        enteredCode: String,
        allowedType: String?,
        onSuccess: (WalletTransactionEntity) -> Unit,
        onError: (String) -> Unit,
    ) -> Unit,
    onApplyInviterCode: (
        rawInviterCode: String,
        onSuccess: (InviterAppliedOutcome) -> Unit,
        onError: (String) -> Unit,
    ) -> Unit,
    onRecordInviterCodeCopy: (minFloor: Int) -> Unit = {},
    onRedeemInviteGiftCode: (
        rawGiftCode: String,
        onSuccess: (WalletTransactionEntity) -> Unit,
        onError: (String) -> Unit,
    ) -> Unit,
    onSubmitWithdrawalTaxProof: (
        txId: Int,
        taxRef: String,
        taxScreenshotBase64: String,
        onSuccess: (WalletTransactionEntity) -> Unit,
        onError: (String) -> Unit,
    ) -> Unit,
    onSaveRegisteredWithdrawalAccount: (
        providerId: String,
        accountNumber: String,
        accountHolderName: String,
    ) -> Unit,
    onApproveRecharge: (txId: Int, onCompleted: (WalletTransactionEntity?) -> Unit) -> Unit,
    onRejectRecharge: (txId: Int, onCompleted: (WalletTransactionEntity?) -> Unit) -> Unit,
    onExchangeCoinsToCurrency: (coins: Int, onError: (String) -> Unit) -> Unit,
    onExchangeCurrencyToCoins: (localAmount: Double, onError: (String) -> Unit) -> Unit,
    onPurchaseTaps: (
        localAmount: Double,
        onSuccess: () -> Unit,
        onError: (String) -> Unit,
    ) -> Unit,
    onSubmitCurrencyWithdrawal: (
        provider: PaymentProvider,
        holderName: String,
        identifier: String,
        localAmount: Double,
        saveAccount: Boolean,
        onSuccess: () -> Unit,
        onError: (String) -> Unit,
    ) -> Unit,
    onGenerateVipTransfer: (
        recipientPhone: String,
        coinsAmount: Int,
        onSuccess: (VipMoneyTransferEntity) -> Unit,
        onError: (String) -> Unit,
    ) -> Unit = { _, _, _, _ -> },
    onRedeemOrRefundVipTransfer: (
        rawCode: String,
        onSuccess: (VipTransferSettleOutcome) -> Unit,
        onError: (String) -> Unit,
    ) -> Unit = { _, _, _ -> },
    onSyncExpiredVipTransfers: () -> Unit = {},
    onNavigateToLevels: () -> Unit = {},
    onDismissReceipt: () -> Unit,
    modifier: Modifier = Modifier,
    initialWalletModeName: String = "RECHARGE",
    initialScrollIndex: Int = 0,
) {
    val context = LocalContext.current
    val strings = LocalStrings.current
    val extended = LocalBirrTapColors.current
    val language = uiState.preferences.language
    val country = uiState.activeCountry
    val isAutoCountry = uiState.preferences.isAutoDetectedCountry

    var walletMode by remember(initialWalletModeName) {
        mutableStateOf(
            WalletMode.entries.firstOrNull { it.name == initialWalletModeName } ?: WalletMode.RECHARGE,
        )
    }
    var rechargeSubTab by remember { mutableStateOf(RechargeWithdrawSubTab.NOW) }
    var withdrawSubTab by remember { mutableStateOf(RechargeWithdrawSubTab.NOW) }
    var selectedCategory by remember { mutableStateOf(PaymentCategory.LOCAL_COUNTRY) }
    var showHistoryView by remember { mutableStateOf(false) }
    var showRegisterWithdrawalModal by remember { mutableStateOf(false) }
    var showTapPurchaseModal by remember { mutableStateOf(false) }
    var taxModalTx by remember { mutableStateOf<WalletTransactionEntity?>(null) }
    var previewImagePair by remember { mutableStateOf<Pair<String, String>?>(null) }

    var activeWithdrawProvider by remember { mutableStateOf<PaymentProvider?>(null) }
    var prefillAccount by remember { mutableStateOf<SavedPayoutAccountEntity?>(null) }
    var activeRechargeProvider by remember { mutableStateOf<PaymentProvider?>(null) }
    var operatorFeedbackBanner by remember { mutableStateOf<Pair<String, Boolean>?>(null) }

    LaunchedEffect(operatorFeedbackBanner) {
        val currentBanner = operatorFeedbackBanner
        if (currentBanner != null) {
            val (msg, _) = currentBanner
            val title = if (language == AppLanguage.AMHARIC) "GOAT • የቦርሳ ማሳወቂያ" else "GOAT • Wallet Alert"
            GoatNotificationHelper.showInstantAlertNotification(
                context = context,
                title = title,
                message = msg,
                targetRoute = BirrTapRoutes.WALLET,
            )
            delay(3_500L)
            operatorFeedbackBanner = null
        }
    }

    val rechargeProviders = remember(selectedCategory, country.isoCode) {
        when (selectedCategory) {
            PaymentCategory.LOCAL_COUNTRY -> PaymentCatalog.rechargeLocalProvidersForCountry(country.isoCode)
            PaymentCategory.UNIVERSAL_GLOBAL -> PaymentCatalog.universalProviders
        }
    }

    val allRechargeProviders = remember(country.isoCode) {
        PaymentCatalog.rechargeLocalProvidersForCountry(country.isoCode) + PaymentCatalog.universalProviders
    }

    val allowedWithdrawalProviders = remember { PaymentCatalog.withdrawalProviders }

    val allowedSavedWithdrawalAccounts = remember(uiState.savedAccounts) {
        uiState.savedAccounts.filter { PaymentCatalog.isWithdrawalProviderAllowed(it.providerId) }
    }

    val rechargeTransactions = remember(uiState.walletTransactions) {
        uiState.walletTransactions.filter { it.type == "RECHARGE" }
    }

    val withdrawalTransactions = remember(uiState.walletTransactions) {
        uiState.walletTransactions.filter { it.type == "WITHDRAWAL" }
    }

    val generalWalletTransactions = remember(uiState.walletTransactions) {
        uiState.walletTransactions.filter { it.type != "RECHARGE" && it.type != "WITHDRAWAL" }
    }

    val pendingRecharges = remember(rechargeTransactions) {
        rechargeTransactions.filter { it.status == "PENDING_APPROVAL" }
    }

    val pendingWithdrawals = remember(withdrawalTransactions) {
        withdrawalTransactions.filter { it.status in listOf("PENDING", "TAX_SUBMITTED") }
    }

    val handleVerifyCode: (Int, String, () -> Unit, (String) -> Unit) -> Unit = { txId, code, onOk, onErr ->
        onVerifyTransactionWithCode(
            txId,
            code,
            { approved ->
                val amtStr = formatRecordedCurrency(abs(approved.localAmountDelta), approved.currencyCode)
                operatorFeedbackBanner = if (approved.type == "RECHARGE") {
                    "Verified! +$amtStr credited to your wallet!" to true
                } else {
                    "Withdrawal verified & approved ($amtStr)!" to true
                }
                onOk()
            },
            onErr,
        )
    }

    val handleVerifyAnyRechargeCode: (String, (WalletTransactionEntity) -> Unit, (String) -> Unit) -> Unit = { code, onOk, onErr ->
        onVerifyAnyPendingCode(
            code,
            "RECHARGE",
            { approved ->
                val amtStr = formatRecordedCurrency(abs(approved.localAmountDelta), approved.currencyCode)
                operatorFeedbackBanner = "Recharge verified & approved! +$amtStr credited to your wallet." to true
                onOk(approved)
            },
            onErr,
        )
    }

    val handleVerifyAnyWithdrawalCode: (String, (WalletTransactionEntity) -> Unit, (String) -> Unit) -> Unit = { code, onOk, onErr ->
        onVerifyAnyPendingCode(
            code,
            "WITHDRAWAL",
            { approved ->
                val amtStr = formatRecordedCurrency(abs(approved.localAmountDelta), approved.currencyCode)
                operatorFeedbackBanner = "Withdrawal verified & approved ($amtStr • ${approved.referenceCode})!" to true
                onOk(approved)
            },
            onErr,
        )
    }

    val handleApprove: (Int) -> Unit = { txId ->
        onApproveRecharge(txId) { approved ->
            if (approved != null) {
                val amtStr = formatRecordedCurrency(abs(approved.localAmountDelta), approved.currencyCode)
                operatorFeedbackBanner = strings.depositApprovedToast(amtStr) to true
            }
        }
    }
    val handleReject: (Int) -> Unit = { txId ->
        onRejectRecharge(txId) { rejected ->
            if (rejected != null) {
                operatorFeedbackBanner = strings.depositRejectedToast to false
            }
        }
    }

    val coinBalance = uiState.profile.coinBalance
    val walletLocalCash = uiState.walletLocalBalance
    val purchaseWalletLocalCash = uiState.purchaseWalletLocalBalance

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter,
    ) {
        val listState = rememberLazyListState(initialFirstVisibleItemIndex = initialScrollIndex)
        LazyColumn(
            state = listState,
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Dual-Balance GOAT Wallet Hero Banner + Active Country Tracker Pill
            item(key = "wallet_hero") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp)),
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_ethiopia_banner),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.matchParentSize(),
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        Color(0xF00A1014),
                                        Color(0xCC0A1014),
                                        Color(0x880A1014),
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        // Top Row: Wallet Title + History Toggle
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.AccountBalanceWallet,
                                    contentDescription = null,
                                    tint = extended.gold,
                                    modifier = Modifier.size(20.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = strings.walletTitle,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color(0x33FFFFFF),
                                border = BorderStroke(1.dp, extended.gold.copy(alpha = 0.65f)),
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 40.dp)
                                    .clip(RoundedCornerShape(50))
                                    .clickable { showHistoryView = !showHistoryView }
                                    .testTag("toggle_history_button"),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                ) {
                                    Icon(
                                        imageVector = if (showHistoryView) Icons.Rounded.AccountBalanceWallet else Icons.Rounded.History,
                                        contentDescription = null,
                                        tint = extended.gold,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (showHistoryView) {
                                            strings.backToWalletCta
                                        } else {
                                            "${strings.viewHistoryCta} (${generalWalletTransactions.size})"
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                    )
                                }
                            }
                        }

                        // Active Tracked Country & Currency Badge (Auto-Detected, Read-Only)
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color(0x40000000),
                            border = BorderStroke(1.dp, extended.emerald.copy(alpha = 0.6f)),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 36.dp)
                                .clip(RoundedCornerShape(50))
                                .testTag("wallet_country_selector"),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                            ) {
                                Text(
                                    text = "${country.flagEmoji} ${country.localizedName(language)} • ${country.currencyCode}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = extended.emerald.copy(alpha = 0.25f),
                                ) {
                                    Text(
                                        text = strings.countryAutoDetectedTag,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFF7AF2C0),
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                    )
                                }
                            }
                        }

                        // Dual Balances: Local Currency Cash Wallet + GOAT Coin Balance
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = Color(0x45000000),
                                border = BorderStroke(1.dp, extended.emerald.copy(alpha = 0.5f)),
                                modifier = Modifier.weight(1f),
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = strings.availableCashLabel(country.currencyCode),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFFB7D6C9),
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = country.formatAmount(walletLocalCash),
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color(0xFF7AF2C0),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.testTag("wallet_local_balance_text"),
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = Color(0x45000000),
                                border = BorderStroke(1.dp, extended.gold.copy(alpha = 0.5f)),
                                modifier = Modifier.weight(1f),
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = strings.availableCoinsLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFFF3E2B3),
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "${formatWholeNumber(coinBalance.toLong())} ${strings.coinsUnit}",
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = extended.gold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.testTag("wallet_coin_balance_text"),
                                    )
                                }
                            }
                        }

                        // Purchase Wallet (Recharge-only balance for Tap-Tap & VIP Levels)
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = Color(0x45000000),
                            border = BorderStroke(1.dp, Color(0xFF64B5F6).copy(alpha = 0.65f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("wallet_purchase_card"),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = strings.purchaseWalletLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFFBBDEFB),
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = country.formatAmount(purchaseWalletLocalCash),
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color(0xFF90CAF9),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.testTag("wallet_purchase_balance_text"),
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = Color(0xFF64B5F6).copy(alpha = 0.2f),
                                    border = BorderStroke(1.dp, Color(0xFF90CAF9).copy(alpha = 0.7f)),
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 40.dp)
                                        .clip(RoundedCornerShape(50))
                                        .clickable {
                                            showHistoryView = false
                                            walletMode = WalletMode.RECHARGE
                                            rechargeSubTab = RechargeWithdrawSubTab.NOW
                                        }
                                        .testTag("wallet_purchase_recharge_pill"),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.AddCard,
                                            contentDescription = null,
                                            tint = Color(0xFF90CAF9),
                                            modifier = Modifier.size(15.dp),
                                        )
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text(
                                            text = strings.walletTabRecharge,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White,
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (showHistoryView) {
                item(key = "history_header") {
                    Text(
                        text = strings.walletHistoryTitle,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                }

                if (operatorFeedbackBanner != null) {
                    val (msg, isApproved) = operatorFeedbackBanner!!
                    item(key = "history_operator_feedback") {
                        OperatorFeedbackBanner(message = msg, isApproved = isApproved)
                    }
                }

                if (generalWalletTransactions.isEmpty()) {
                    item(key = "empty_history") {
                        Card(
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(28.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ReceiptLong,
                                    contentDescription = null,
                                    tint = extended.gold,
                                    modifier = Modifier.size(44.dp),
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = strings.noHistoryYet,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = strings.noHistorySub,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                } else {
                    items(generalWalletTransactions, key = { "tx_${it.id}" }) { tx ->
                        WalletTransactionRowCard(
                            tx = tx,
                            language = language,
                            isAdmin = uiState.isAdmin,
                            onVerifyCode = handleVerifyCode,
                            onOpenTaxModal = { taxModalTx = tx },
                            onViewScreenshot = { title, b64 -> previewImagePair = title to b64 },
                            onApproveRecharge = handleApprove,
                            onRejectRecharge = handleReject,
                        )
                    }
                }
            } else {
                // 5-Mode Primary Wallet Bar: Recharge | Transfer | Exchange | Withdraw | Gift
                item(key = "wallet_mode_tabs") {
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
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            WalletModeTab(
                                label = strings.walletTabRecharge,
                                icon = Icons.Rounded.AddCard,
                                selected = walletMode == WalletMode.RECHARGE,
                                onClick = { walletMode = WalletMode.RECHARGE },
                                modifier = Modifier
                                    .weight(1f)
                                    .guideAnchor("wallet_mode_recharge")
                                    .testTag("wallet_mode_recharge"),
                            )
                            WalletModeTab(
                                label = strings.walletTabTransfer,
                                icon = Icons.AutoMirrored.Rounded.Send,
                                selected = walletMode == WalletMode.TRANSFER,
                                onClick = { walletMode = WalletMode.TRANSFER },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("wallet_mode_transfer"),
                            )
                            WalletModeTab(
                                label = strings.walletTabExchange,
                                icon = Icons.Rounded.CurrencyExchange,
                                selected = walletMode == WalletMode.EXCHANGE,
                                onClick = { walletMode = WalletMode.EXCHANGE },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("wallet_mode_exchange"),
                            )
                            WalletModeTab(
                                label = strings.walletTabWithdraw,
                                icon = Icons.Rounded.Outbox,
                                selected = walletMode == WalletMode.WITHDRAW,
                                onClick = { walletMode = WalletMode.WITHDRAW },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("wallet_mode_withdraw"),
                            )
                            WalletModeTab(
                                label = strings.walletTabGift,
                                icon = Icons.Rounded.CardGiftcard,
                                selected = walletMode == WalletMode.GIFT_BONUS,
                                onClick = { walletMode = WalletMode.GIFT_BONUS },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("wallet_mode_gift_bonus"),
                            )
                        }
                    }
                }

                when (walletMode) {
                    WalletMode.TRANSFER -> {
                        if (operatorFeedbackBanner != null) {
                            val (msg, isApproved) = operatorFeedbackBanner!!
                            item(key = "transfer_operator_feedback") {
                                OperatorFeedbackBanner(message = msg, isApproved = isApproved)
                            }
                        }
                        item(key = "vip_transfer_panel_item") {
                            WalletVipTransferPanel(
                                uiState = uiState,
                                onGenerateTransfer = onGenerateVipTransfer,
                                onRedeemOrRefundTransfer = onRedeemOrRefundVipTransfer,
                                onSyncExpiredTransfers = onSyncExpiredVipTransfers,
                                onNavigateToLevels = onNavigateToLevels,
                                onShowToast = { msg, ok -> operatorFeedbackBanner = msg to ok },
                            )
                        }
                    }

                    WalletMode.GIFT_BONUS -> {
                        if (operatorFeedbackBanner != null) {
                            val (msg, isApproved) = operatorFeedbackBanner!!
                            item(key = "gift_operator_feedback") {
                                OperatorFeedbackBanner(message = msg, isApproved = isApproved)
                            }
                        }
                        item(key = "gift_bonus_panel") {
                            val claimedGiftCount = remember(uiState.walletTransactions) {
                                uiState.walletTransactions.count { it.type == "GIFT_BONUS" }
                            }
                            WalletGiftBonusPanel(
                                displayName = uiState.profile.displayName,
                                preferences = uiState.preferences,
                                country = country,
                                claimedGiftCount = claimedGiftCount,
                                currentUserRank = uiState.userLeaderboardEntry?.rank
                                    ?: (com.example.domain.LeaderboardLeagueData.ELITE_TOP_COUNT + 1),
                                onRecordInviterCodeCopy = { onRecordInviterCodeCopy(claimedGiftCount) },
                                onApplyInviterCode = onApplyInviterCode,
                                onRedeemGiftCode = onRedeemInviteGiftCode,
                                onShowToast = { msg, ok -> operatorFeedbackBanner = msg to ok },
                            )
                        }
                    }

                    WalletMode.EXCHANGE -> {
                        item(key = "exchange_rule_card") {
                            ExchangeRuleCard(country = country)
                        }
                        item(key = "exchange_panel") {
                            PlatformCoinExchangePanel(
                                country = country,
                                coinBalance = coinBalance,
                                walletLocalBalance = walletLocalCash,
                                onSellCoins = onExchangeCoinsToCurrency,
                                onBuyCoins = onExchangeCurrencyToCoins,
                            )
                        }
                        item(key = "exchange_buy_taptap_card") {
                            WalletBuyTapTapCard(
                                country = country,
                                onBuyClick = { showTapPurchaseModal = true },
                            )
                        }
                    }

                    WalletMode.RECHARGE, WalletMode.WITHDRAW -> {
                        val isWithdraw = walletMode == WalletMode.WITHDRAW
                        val activeSubTab = if (isWithdraw) withdrawSubTab else rechargeSubTab
                        val pendingCount = if (isWithdraw) pendingWithdrawals.size else pendingRecharges.size
                        val historyCount = if (isWithdraw) withdrawalTransactions.size else rechargeTransactions.size

                        // 3-Button Sub-Navigation inside Recharge / Withdraw: [Now | Pending | History]
                        item(key = "${walletMode.name}_subtab_bar") {
                            RechargeWithdrawSubTabBar(
                                isWithdraw = isWithdraw,
                                selectedSubTab = activeSubTab,
                                pendingCount = pendingCount,
                                historyCount = historyCount,
                                onSelectSubTab = { chosen ->
                                    if (isWithdraw) {
                                        withdrawSubTab = chosen
                                    } else {
                                        rechargeSubTab = chosen
                                    }
                                },
                            )
                        }

                        // Operator / Verification Feedback Banner
                        if (operatorFeedbackBanner != null) {
                            val (msg, isApproved) = operatorFeedbackBanner!!
                            item(key = "${walletMode.name}_operator_feedback") {
                                OperatorFeedbackBanner(message = msg, isApproved = isApproved)
                            }
                        }

                        when (activeSubTab) {
                            RechargeWithdrawSubTab.NOW -> {
                                // Wallet Policy Info Banner (Recharge -> Purchase Wallet; Withdraw -> ETB Wallet + Exchange CTA)
                                item(key = "exchange_policy_banner") {
                                    val bannerTint = if (isWithdraw) extended.gold else Color(0xFF64B5F6)
                                    val bannerAccent = if (isWithdraw) extended.goldText else Color(0xFF90CAF9)
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = bannerTint.copy(alpha = 0.12f),
                                        border = BorderStroke(1.dp, bannerTint.copy(alpha = 0.45f)),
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
                                                    imageVector = if (isWithdraw) Icons.Rounded.SwapHoriz else Icons.Rounded.AddCard,
                                                    contentDescription = null,
                                                    tint = bannerAccent,
                                                    modifier = Modifier.size(20.dp),
                                                )
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text(
                                                    text = if (isWithdraw) {
                                                        strings.withdrawMustExchangeBanner(country.currencyCode)
                                                    } else {
                                                        strings.rechargeMustExchangeBanner(country.currencyCode)
                                                    },
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                )
                                            }
                                            if (isWithdraw) {
                                                Spacer(modifier = Modifier.width(8.dp))
                                                OutlinedButton(
                                                    onClick = { walletMode = WalletMode.EXCHANGE },
                                                    shape = RoundedCornerShape(10.dp),
                                                    border = BorderStroke(1.5.dp, extended.goldText),
                                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                                    modifier = Modifier
                                                        .defaultMinSize(minHeight = 44.dp)
                                                        .testTag("banner_go_exchange_button"),
                                                ) {
                                                    Text(
                                                        text = strings.goToExchangeCta,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = extended.goldText,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                // Recharge Now ONLY: Official Recharge Rule + Quick Buy Tap-Tap Booster Card
                                if (!isWithdraw) {
                                    item(key = "recharge_rule_card") {
                                        RechargeRuleCard(country = country)
                                    }
                                    item(key = "recharge_buy_taptap_card") {
                                        WalletBuyTapTapCard(
                                            country = country,
                                            onBuyClick = { showTapPurchaseModal = true },
                                        )
                                    }
                                }

                                // Withdraw Now ONLY: Official Withdrawal Rule + Minimum Withdrawal Progress Card
                                if (isWithdraw) {
                                    item(key = "withdrawal_rule_card") {
                                        WithdrawalRuleCard(country = country)
                                    }
                                    item(key = "withdraw_minimum_card") {
                                        WithdrawalMinimumProgressCard(
                                            totalTaps = uiState.profile.totalTaps,
                                            walletLocalBalance = walletLocalCash,
                                            country = country,
                                        )
                                    }
                                }

                                // Registered Payout Account Card (masked account number) in Withdraw Now Mode
                                if (isWithdraw) {
                                    item(key = "registered_withdrawal_account") {
                                        RegisteredWithdrawalAccountCard(
                                            preferences = uiState.preferences,
                                            language = language,
                                            onEditClick = { showRegisterWithdrawalModal = true },
                                            onQuickWithdrawClick = { regProvider ->
                                                prefillAccount = SavedPayoutAccountEntity(
                                                    providerId = regProvider.id,
                                                    accountHolderName = uiState.preferences.withdrawalAccName,
                                                    accountIdentifier = uiState.preferences.withdrawalAccNo,
                                                )
                                                activeWithdrawProvider = regProvider
                                            },
                                        )
                                    }
                                }

                                // Saved Accounts Strip in Withdraw Now Mode
                                if (isWithdraw && allowedSavedWithdrawalAccounts.isNotEmpty()) {
                                    item(key = "saved_accounts_section") {
                                        SavedAccountsCarousel(
                                            savedAccounts = allowedSavedWithdrawalAccounts,
                                            language = language,
                                            onSelect = { saved, provider ->
                                                prefillAccount = saved
                                                activeWithdrawProvider = provider
                                            },
                                        )
                                    }
                                }

                                // Sub-selector: Local Banks | Universal Global Methods (Recharge Now only)
                                if (!isWithdraw) {
                                    item(key = "provider_category_selector") {
                                        Surface(
                                            shape = RoundedCornerShape(16.dp),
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
                                                CategoryPillButton(
                                                    label = "${country.flagEmoji} ${strings.localCountryMethodsTab(country.localizedName(language))}",
                                                    icon = Icons.Rounded.AccountBalance,
                                                    selected = selectedCategory == PaymentCategory.LOCAL_COUNTRY,
                                                    onClick = { selectedCategory = PaymentCategory.LOCAL_COUNTRY },
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .testTag("tab_local_country_banks"),
                                                )
                                                CategoryPillButton(
                                                    label = strings.universalMethodsTab,
                                                    icon = Icons.Rounded.Public,
                                                    selected = selectedCategory == PaymentCategory.UNIVERSAL_GLOBAL,
                                                    onClick = { selectedCategory = PaymentCategory.UNIVERSAL_GLOBAL },
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .testTag("tab_universal_global"),
                                                )
                                            }
                                        }
                                    }
                                }

                                item(key = "provider_section_title") {
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = if (isWithdraw) {
                                                strings.selectWithdrawMethodTitle(country.currencyCode)
                                            } else {
                                                strings.selectRechargeMethodTitle(country.currencyCode)
                                            },
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onBackground,
                                        )
                                        if (isWithdraw) {
                                            Text(
                                                text = strings.withdrawSupportedBanksNote,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                }

                                val displayedProviders = if (isWithdraw) allowedWithdrawalProviders else rechargeProviders
                                items(displayedProviders, key = { "${walletMode.name}_${country.isoCode}_${it.id}" }) { provider ->
                                    val isAvailable = if (isWithdraw) {
                                        true
                                    } else {
                                        PaymentCatalog.isRechargeProviderAvailable(provider.id)
                                    }
                                    WalletProviderCard(
                                        provider = provider,
                                        country = country,
                                        isRecharge = !isWithdraw,
                                        isAvailable = isAvailable,
                                        language = language,
                                        onClick = {
                                            if (isWithdraw) {
                                                prefillAccount = allowedSavedWithdrawalAccounts.firstOrNull { it.providerId == provider.id }
                                                activeWithdrawProvider = provider
                                            } else if (isAvailable) {
                                                activeRechargeProvider = provider
                                            } else {
                                                operatorFeedbackBanner = strings.rechargeOnlyCbeNotice to false
                                            }
                                        },
                                    )
                                }
                            }

                            RechargeWithdrawSubTab.PENDING -> {
                                if (!isWithdraw) {
                                    if (pendingRecharges.isNotEmpty()) {
                                        item(key = "recharge_universal_code_card") {
                                            UniversalOfflineCodeVerifyCard(
                                                pendingRechargeCount = pendingRecharges.size,
                                                pendingWithdrawalCount = 0,
                                                onVerifyAnyCode = handleVerifyAnyRechargeCode,
                                            )
                                        }
                                        item(key = "pending_recharges_review_section") {
                                            PendingRechargesReviewSection(
                                                pendingRecharges = pendingRecharges,
                                                language = language,
                                                isAdmin = uiState.isAdmin,
                                                onVerifyCode = handleVerifyCode,
                                                onApprove = handleApprove,
                                                onReject = handleReject,
                                            )
                                        }
                                    } else {
                                        item(key = "empty_pending_recharges") {
                                            SectionEmptyStateCard(
                                                icon = Icons.Rounded.HourglassTop,
                                                title = strings.noPendingRechargesTitle,
                                                subtitle = strings.noPendingRechargesSub,
                                                actionLabel = strings.rechargeNowTab,
                                                onActionClick = { rechargeSubTab = RechargeWithdrawSubTab.NOW },
                                            )
                                        }
                                    }
                                } else {
                                    if (pendingWithdrawals.isNotEmpty()) {
                                        val taxSubmittedCount = pendingWithdrawals.count {
                                            it.status == "TAX_SUBMITTED" && it.taxRef.isNotBlank()
                                        }
                                        if (taxSubmittedCount > 0) {
                                            item(key = "withdraw_universal_code_card") {
                                                UniversalOfflineCodeVerifyCard(
                                                    pendingRechargeCount = 0,
                                                    pendingWithdrawalCount = taxSubmittedCount,
                                                    onVerifyAnyCode = handleVerifyAnyWithdrawalCode,
                                                )
                                            }
                                        }
                                        item(key = "pending_withdrawals_review_section") {
                                            PendingWithdrawalsReviewSection(
                                                pendingWithdrawals = pendingWithdrawals,
                                                language = language,
                                                onOpenTaxModal = { tx -> taxModalTx = tx },
                                                onVerifyCode = handleVerifyCode,
                                            )
                                        }
                                    } else {
                                        item(key = "empty_pending_withdrawals") {
                                            SectionEmptyStateCard(
                                                icon = Icons.Rounded.HourglassTop,
                                                title = strings.noPendingWithdrawalsTitle,
                                                subtitle = strings.noPendingWithdrawalsSub,
                                                actionLabel = strings.withdrawNowTab,
                                                onActionClick = { withdrawSubTab = RechargeWithdrawSubTab.NOW },
                                            )
                                        }
                                    }
                                }
                            }

                            RechargeWithdrawSubTab.HISTORY -> {
                                val scopedHistory = if (isWithdraw) withdrawalTransactions else rechargeTransactions
                                if (scopedHistory.isEmpty()) {
                                    item(key = "${walletMode.name}_empty_history") {
                                        SectionEmptyStateCard(
                                            icon = Icons.Rounded.History,
                                            title = if (isWithdraw) strings.noWithdrawalHistoryTitle else strings.noRechargeHistoryTitle,
                                            subtitle = if (isWithdraw) strings.noWithdrawalHistorySub else strings.noRechargeHistorySub,
                                            actionLabel = if (isWithdraw) strings.withdrawNowTab else strings.rechargeNowTab,
                                            onActionClick = {
                                                if (isWithdraw) {
                                                    withdrawSubTab = RechargeWithdrawSubTab.NOW
                                                } else {
                                                    rechargeSubTab = RechargeWithdrawSubTab.NOW
                                                }
                                            },
                                        )
                                    }
                                } else {
                                    items(scopedHistory, key = { "${walletMode.name}_hist_${it.id}" }) { tx ->
                                        WalletTransactionRowCard(
                                            tx = tx,
                                            language = language,
                                            isAdmin = uiState.isAdmin,
                                            onVerifyCode = handleVerifyCode,
                                            onOpenTaxModal = { taxModalTx = tx },
                                            onViewScreenshot = { title, b64 -> previewImagePair = title to b64 },
                                            onApproveRecharge = handleApprove,
                                            onRejectRecharge = handleReject,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item(key = "wallet_bottom_spacer") {
                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }

    activeRechargeProvider?.let { provider ->
        RechargeModalSheet(
            provider = provider,
            availableProviders = allRechargeProviders,
            country = country,
            language = language,
            onDismiss = { activeRechargeProvider = null },
            onConfirm = { selectedProvider, localAmount, transactionRef, senderName, screenshotBase64, onError ->
                onSubmitRecharge(
                    selectedProvider,
                    localAmount,
                    transactionRef,
                    senderName,
                    screenshotBase64,
                    {
                        activeRechargeProvider = null
                        rechargeSubTab = RechargeWithdrawSubTab.PENDING
                    },
                    onError,
                )
            },
        )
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
            purchaseWalletLocalBalance = purchaseWalletLocalCash,
            currentLevel = uiState.profile.currentLevel,
            currentTapProgress = uiState.profile.currentTapProgress,
            purchasedPackageKeys = purchasedPackageKeys,
            onDismiss = { showTapPurchaseModal = false },
            onNavigateToRecharge = {
                walletMode = WalletMode.RECHARGE
                rechargeSubTab = RechargeWithdrawSubTab.NOW
                activeRechargeProvider = PaymentCatalog.defaultRechargeProvider()
            },
            onNavigateToLevels = onNavigateToLevels,
            onConfirmPurchase = onPurchaseTaps,
        )
    }

    activeWithdrawProvider?.let { provider ->
        val fallbackRegistered = remember(provider.id, prefillAccount, uiState.preferences) {
            prefillAccount ?: if (
                uiState.preferences.hasRegisteredWithdrawalAccount &&
                uiState.preferences.withdrawalProviderId == provider.id
            ) {
                SavedPayoutAccountEntity(
                    providerId = provider.id,
                    accountHolderName = uiState.preferences.withdrawalAccName,
                    accountIdentifier = uiState.preferences.withdrawalAccNo,
                )
            } else {
                null
            }
        }
        WithdrawModalSheet(
            provider = provider,
            availableProviders = allowedWithdrawalProviders,
            country = country,
            language = language,
            walletLocalBalance = walletLocalCash,
            prefillAccount = fallbackRegistered,
            requireTaskForWithdraw = uiState.preferences.requireTaskForWithdraw,
            hasCompletedTaskToday = uiState.claimedTaskKeysToday.isNotEmpty(),
            onDismiss = {
                activeWithdrawProvider = null
                prefillAccount = null
            },
            onGoToExchange = {
                activeWithdrawProvider = null
                prefillAccount = null
                walletMode = WalletMode.EXCHANGE
            },
            onConfirm = { selectedProvider, holderName, identifier, localAmount, saveAccount, onError ->
                onSubmitCurrencyWithdrawal(
                    selectedProvider,
                    holderName,
                    identifier,
                    localAmount,
                    saveAccount,
                    {
                        activeWithdrawProvider = null
                        prefillAccount = null
                        withdrawSubTab = RechargeWithdrawSubTab.PENDING
                    },
                    onError,
                )
            },
        )
    }

    if (showRegisterWithdrawalModal) {
        RegisterWithdrawalAccountModal(
            providers = allowedWithdrawalProviders,
            initialProviderId = uiState.preferences.withdrawalProviderId,
            initialAccNo = uiState.preferences.withdrawalAccNo,
            initialAccName = uiState.preferences.withdrawalAccName,
            language = language,
            onDismiss = { showRegisterWithdrawalModal = false },
            onSave = onSaveRegisteredWithdrawalAccount,
        )
    }

    taxModalTx?.let { tx ->
        WithdrawalTaxSubmissionModal(
            tx = tx,
            country = country,
            availableTaxProviders = allRechargeProviders,
            language = language,
            onDismiss = { taxModalTx = null },
            onSubmitTax = { txId, taxRef, taxScreenshot, onOk, onErr ->
                onSubmitWithdrawalTaxProof(
                    txId,
                    taxRef,
                    taxScreenshot,
                    {
                        operatorFeedbackBanner = "12% tax FT Code submitted! Your withdrawal is now in Verification Step — enter the Admin Verification Code." to true
                        onOk()
                    },
                    onErr,
                )
            },
        )
    }

    previewImagePair?.let { (title, base64) ->
        ReceiptImagePreviewDialog(
            title = title,
            base64Image = base64,
            onDismiss = { previewImagePair = null },
        )
    }

    uiState.latestTransactionReceipt?.let { receipt ->
        WalletReceiptDialog(
            receipt = receipt,
            language = language,
            onVerifyCode = handleVerifyCode,
            onDismiss = onDismissReceipt,
        )
    }
}

@Composable
private fun PlatformCoinExchangePanel(
    country: SupportedCountry,
    coinBalance: Int,
    walletLocalBalance: Double,
    onSellCoins: (Int, (String) -> Unit) -> Unit,
    onBuyCoins: (Double, (String) -> Unit) -> Unit,
) {
    val strings = LocalStrings.current
    val extended = LocalBirrTapColors.current

    var sellingCoins by remember { mutableStateOf(true) }
    var amountInput by remember(country.isoCode) { mutableStateOf("") }
    var errorMsg by remember(country.isoCode) { mutableStateOf<String?>(null) }

    val allowDecimals = !sellingCoins && country.decimalPlaces > 0
    val numericDouble = amountInput.toDoubleOrNull() ?: 0.0
    val numericInt = amountInput.toIntOrNull() ?: 0

    val previewOutputText = if (sellingCoins) {
        val localOut = numericInt * country.currencyPerCoin
        country.formatAmount(localOut)
    } else {
        val coinsOut = ((numericDouble + 1e-6) / country.currencyPerCoin).toInt()
        "$coinsOut ${strings.coinsUnit}"
    }

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        ),
        border = BorderStroke(1.dp, extended.gold.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.exchangeTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = strings.exchangeSubtitle(country.currencyCode),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.CurrencyExchange,
                    contentDescription = null,
                    tint = extended.gold,
                    modifier = Modifier.size(30.dp),
                )
            }

            // Direction Toggle Pills: Coins -> Currency | Currency -> Coins
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (sellingCoins) extended.gold else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, if (sellingCoins) extended.gold else MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            sellingCoins = true
                            amountInput = ""
                            errorMsg = null
                        }
                        .testTag("exchange_sell_coins_tab"),
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = strings.sellCoinsMode(country.currencyCode),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (sellingCoins) Color(0xFF1A1200) else MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (!sellingCoins) extended.emerald else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, if (!sellingCoins) extended.emerald else MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            sellingCoins = false
                            amountInput = ""
                            errorMsg = null
                        }
                        .testTag("exchange_buy_coins_tab"),
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = strings.buyCoinsMode(country.currencyCode),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (!sellingCoins) Color(0xFF002114) else MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }

            // Live Rate Pill
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SwapHoriz,
                        contentDescription = null,
                        tint = extended.emerald,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = strings.exchangeRateLabel(country.formatRatePerCoin()),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // Amount Field
            val availableHint = if (sellingCoins) {
                "$coinBalance ${strings.coinsUnit}"
            } else {
                country.formatAmount(walletLocalBalance)
            }
            OutlinedTextField(
                value = amountInput,
                onValueChange = { value ->
                    if (isValidAmountInput(value, allowDecimals)) {
                        amountInput = value
                        errorMsg = null
                    }
                },
                label = { Text("${strings.amountToConvertLabel} ($availableHint)") },
                placeholder = {
                    Text(
                        if (sellingCoins) "10"
                        else formatNumericInput(country.currencyPerCoin * 10, country.decimalPlaces)
                    )
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = if (allowDecimals) KeyboardType.Decimal else KeyboardType.Number,
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("exchange_amount_input"),
            )

            // Quick Percentage Chips
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val presets: List<Pair<String, String>> = if (sellingCoins) {
                    listOf(
                        (coinBalance / 4).coerceAtLeast(1).toString() to "25%",
                        (coinBalance / 2).coerceAtLeast(1).toString() to "50%",
                        coinBalance.coerceAtLeast(1).toString() to strings.maxButton,
                    )
                } else {
                    val maxBuyableCoins = ((walletLocalBalance + 1e-6) / country.currencyPerCoin).toInt()
                    val qCoins = (maxBuyableCoins / 4).coerceAtLeast(1)
                    val hCoins = (maxBuyableCoins / 2).coerceAtLeast(1)
                    val mCoins = maxBuyableCoins.coerceAtLeast(1)
                    listOf(
                        formatNumericInput(qCoins * country.currencyPerCoin, country.decimalPlaces) to "25%",
                        formatNumericInput(hCoins * country.currencyPerCoin, country.decimalPlaces) to "50%",
                        formatNumericInput(mCoins * country.currencyPerCoin, country.decimalPlaces) to strings.maxButton,
                    )
                }
                presets.forEachIndexed { idx, (amtStr, label) ->
                    OutlinedButton(
                        onClick = {
                            amountInput = amtStr
                            errorMsg = null
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("exchange_preset_$idx"),
                    ) {
                        Text(label, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }

            // Receive Preview Card
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = extended.emeraldContainer,
                border = BorderStroke(1.dp, extended.emerald.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = strings.youReceivePreviewLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                    Text(
                        text = previewOutputText,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = extended.emerald,
                    )
                }
            }

            if (errorMsg != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = errorMsg.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                        )
                    }
                }
            }

            Button(
                onClick = {
                    if (sellingCoins) {
                        when {
                            numericInt <= 0 -> errorMsg = strings.invalidCoinsAmountError(1)
                            numericInt > coinBalance -> errorMsg = strings.insufficientCoinsError(coinBalance)
                            else -> {
                                onSellCoins(numericInt) { err -> errorMsg = err }
                                amountInput = ""
                            }
                        }
                    } else {
                        when {
                            numericDouble < country.currencyPerCoin - 0.0001 -> {
                                errorMsg = strings.minOneCoinError(country.formatRatePerCoin())
                            }
                            numericDouble > walletLocalBalance + 0.001 -> {
                                errorMsg = strings.insufficientCurrencyError(country.formatAmount(walletLocalBalance))
                            }
                            else -> {
                                onBuyCoins(numericDouble) { err -> errorMsg = err }
                                amountInput = ""
                            }
                        }
                    }
                },
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = extended.gold,
                    contentColor = Color(0xFF1A1200),
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 52.dp)
                    .testTag("execute_exchange_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.CurrencyExchange,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = strings.executeExchangeCta,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
private fun SavedAccountsCarousel(
    savedAccounts: List<SavedPayoutAccountEntity>,
    language: AppLanguage,
    onSelect: (SavedPayoutAccountEntity, PaymentProvider) -> Unit,
) {
    val strings = LocalStrings.current
    val extended = LocalBirrTapColors.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Rounded.Bookmark,
                contentDescription = null,
                tint = extended.gold,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = strings.savedAccountsTitle,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onBackground,
            )
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(savedAccounts, key = { "saved_${it.id}" }) { saved ->
                val provider = PaymentCatalog.findById(saved.providerId)
                if (provider != null) {
                    Card(
                        onClick = { onSelect(saved, provider) },
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        ),
                        border = BorderStroke(1.dp, extended.gold.copy(alpha = 0.35f)),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            ProviderMonogramBadge(
                                shortCode = provider.shortCode,
                                brandColor = provider.brandColor,
                                size = 36.dp,
                                providerId = provider.id,
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = provider.localizedName(language),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = saved.accountIdentifier,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WalletModeTab(
    label: String,
    icon: ImageVector,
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
        Column(
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 7.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) Color(0xFF1A1200) else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) Color(0xFF1A1200) else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun CategoryPillButton(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val extended = LocalBirrTapColors.current
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (selected) extended.emerald else Color.Transparent,
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(12.dp))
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
                tint = if (selected) Color(0xFF002114) else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(17.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) Color(0xFF002114) else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun RechargeWithdrawSubTabBar(
    isWithdraw: Boolean,
    selectedSubTab: RechargeWithdrawSubTab,
    pendingCount: Int,
    historyCount: Int,
    onSelectSubTab: (RechargeWithdrawSubTab) -> Unit,
) {
    val strings = LocalStrings.current
    val extended = LocalBirrTapColors.current
    val prefix = if (isWithdraw) "withdraw" else "recharge"
    val nowLabel = if (isWithdraw) strings.withdrawNowTab else strings.rechargeNowTab
    val nowIcon = if (isWithdraw) Icons.Rounded.Outbox else Icons.Rounded.AddCard

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, extended.gold.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            SubTabButton(
                label = nowLabel,
                icon = nowIcon,
                badgeCount = 0,
                selected = selectedSubTab == RechargeWithdrawSubTab.NOW,
                activeContainer = extended.emerald,
                activeContent = Color(0xFF002114),
                onClick = { onSelectSubTab(RechargeWithdrawSubTab.NOW) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("${prefix}_subtab_now"),
            )
            SubTabButton(
                label = strings.walletSubTabPending,
                icon = Icons.Rounded.HourglassTop,
                badgeCount = pendingCount,
                selected = selectedSubTab == RechargeWithdrawSubTab.PENDING,
                activeContainer = extended.gold,
                activeContent = Color(0xFF1A1200),
                onClick = { onSelectSubTab(RechargeWithdrawSubTab.PENDING) },
                modifier = Modifier
                    .weight(1f)
                    .guideAnchor("${prefix}_subtab_pending")
                    .testTag("${prefix}_subtab_pending"),
            )
            SubTabButton(
                label = strings.walletSubTabHistory,
                icon = Icons.Rounded.History,
                badgeCount = historyCount,
                selected = selectedSubTab == RechargeWithdrawSubTab.HISTORY,
                activeContainer = extended.gold,
                activeContent = Color(0xFF1A1200),
                onClick = { onSelectSubTab(RechargeWithdrawSubTab.HISTORY) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("${prefix}_subtab_history"),
            )
        }
    }
}

@Composable
private fun SubTabButton(
    label: String,
    icon: ImageVector,
    badgeCount: Int,
    selected: Boolean,
    activeContainer: Color,
    activeContent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val extended = LocalBirrTapColors.current
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (selected) activeContainer else Color.Transparent,
        modifier = modifier
            .defaultMinSize(minHeight = 52.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (selected) activeContent else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
                if (badgeCount > 0) {
                    Spacer(modifier = Modifier.width(4.dp))
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (selected) activeContent.copy(alpha = 0.18f) else extended.gold.copy(alpha = 0.22f),
                    ) {
                        Text(
                            text = "$badgeCount",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (selected) activeContent else extended.goldText,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                color = if (selected) activeContent else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun SectionEmptyStateCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    actionLabel: String,
    onActionClick: () -> Unit,
) {
    val extended = LocalBirrTapColors.current
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = extended.gold,
                modifier = Modifier.size(40.dp),
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Button(
                onClick = onActionClick,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = extended.emerald,
                    contentColor = Color(0xFF002114),
                ),
                modifier = Modifier.defaultMinSize(minHeight = 48.dp),
            ) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
private fun OperatorFeedbackBanner(
    message: String,
    isApproved: Boolean,
) {
    val extended = LocalBirrTapColors.current
    val accent = if (isApproved) extended.emeraldText else extended.crimsonText
    val bg = if (isApproved) extended.emeraldContainer else MaterialTheme.colorScheme.errorContainer
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = bg,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.5f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("operator_feedback_banner"),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = if (isApproved) Icons.Rounded.CheckCircle else Icons.Rounded.Close,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
private fun PendingRechargesReviewSection(
    pendingRecharges: List<WalletTransactionEntity>,
    language: AppLanguage,
    isAdmin: Boolean,
    onVerifyCode: (Int, String, () -> Unit, (String) -> Unit) -> Unit,
    onApprove: (Int) -> Unit,
    onReject: (Int) -> Unit,
) {
    val strings = LocalStrings.current
    val extended = LocalBirrTapColors.current

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        ),
        border = BorderStroke(1.5.dp, extended.gold.copy(alpha = 0.65f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("operator_pending_recharges_card"),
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.VerifiedUser,
                        contentDescription = null,
                        tint = extended.goldText,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = strings.operatorReviewTitle,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = extended.gold.copy(alpha = 0.18f),
                    border = BorderStroke(1.dp, extended.gold.copy(alpha = 0.55f)),
                ) {
                    Text(
                        text = strings.pendingCountBadge(pendingRecharges.size),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = extended.goldText,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }

            Text(
                text = strings.operatorReviewSub,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            pendingRecharges.forEachIndexed { index, tx ->
                if (index > 0) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }
                val provider = PaymentCatalog.findById(tx.providerId)
                val formattedDate = remember(tx.createdAt) {
                    SimpleDateFormat("MMM d, HH:mm", Locale.US).format(Date(tx.createdAt))
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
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
                                ProviderMonogramBadge(
                                    shortCode = provider?.shortCode ?: "RCH",
                                    brandColor = provider?.brandColor ?: extended.gold,
                                    size = 38.dp,
                                    providerId = provider?.id ?: tx.providerId,
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = provider?.localizedName(language) ?: tx.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "${tx.accountHolderName} • $formattedDate",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "+${formatRecordedCurrency(abs(tx.localAmountDelta), tx.currencyCode)}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = extended.goldText,
                            )
                        }

                        // Submitted Bank Reference / Transaction ID Pill
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = extended.gold.copy(alpha = 0.12f),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 7.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = strings.txIdPrefix,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = tx.accountIdentifier,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }

                        // Inline System Verification Code bar (works completely offline!)
                        InlineVerificationCodeBar(
                            txId = tx.id,
                            onVerifyCode = onVerifyCode,
                            title = "System Verification Code (Instant Credit)",
                        )

                        // Admin-only Direct Manual Override Buttons
                        if (isAdmin) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                OutlinedButton(
                                    onClick = { onReject(tx.id) },
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.5.dp, extended.crimsonText),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        contentColor = extended.crimsonText,
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("reject_recharge_${tx.id}"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = strings.rejectDepositCta,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                                Button(
                                    onClick = { onApprove(tx.id) },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = extended.emerald,
                                        contentColor = Color(0xFF002114),
                                    ),
                                    modifier = Modifier
                                        .weight(1.25f)
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("approve_recharge_${tx.id}"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = strings.approveDepositCta,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PendingWithdrawalsReviewSection(
    pendingWithdrawals: List<WalletTransactionEntity>,
    language: AppLanguage,
    onOpenTaxModal: (WalletTransactionEntity) -> Unit,
    onVerifyCode: (Int, String, () -> Unit, (String) -> Unit) -> Unit,
) {
    val extended = LocalBirrTapColors.current
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        ),
        border = BorderStroke(1.5.dp, extended.gold.copy(alpha = 0.6f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("pending_withdrawals_review_card"),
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.HourglassTop,
                        contentDescription = null,
                        tint = extended.goldText,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Pending Withdrawals",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = extended.gold.copy(alpha = 0.18f),
                    border = BorderStroke(1.dp, extended.gold.copy(alpha = 0.55f)),
                ) {
                    Text(
                        text = "${pendingWithdrawals.size} Pending",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = extended.goldText,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }

            Text(
                text = if (language == AppLanguage.AMHARIC) {
                    "ደረጃ 1፡ የ12% ታክስ ክፍያ ዘዴ ለማየት እና FT ኮድ ለማስገባት ያዘዙትን ወጪ ይንኩ። ደረጃ 2፡ FT ኮድ ከላኩ በኋላ የአድሚን ማረጋገጫ ኮድ ያስገቡ።"
                } else {
                    "Step 1: Tap your pending withdrawal order to view the 12% tax payment method and submit your FT Code / Transaction ID. Step 2: Once submitted, enter the Admin Verification Code to approve."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            pendingWithdrawals.forEachIndexed { index, tx ->
                if (index > 0) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }
                val provider = PaymentCatalog.findById(tx.providerId)
                val formattedDate = remember(tx.createdAt) {
                    SimpleDateFormat("MMM d, HH:mm", Locale.US).format(Date(tx.createdAt))
                }
                val orderAmount = abs(tx.localAmountDelta)
                val taxAmount = BirrTapConfig.calculateWithdrawalTax(orderAmount)
                val isAwaitingTax = tx.status == "PENDING"
                val isVerificationStep = tx.status == "TAX_SUBMITTED" && tx.taxRef.isNotBlank()

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        width = if (isVerificationStep) 1.5.dp else 1.25.dp,
                        color = if (isVerificationStep) extended.emerald.copy(alpha = 0.7f) else extended.gold.copy(alpha = 0.65f),
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .then(
                            if (isAwaitingTax) {
                                Modifier.clickable { onOpenTaxModal(tx) }
                            } else {
                                Modifier
                            }
                        )
                        .testTag("pending_withdrawal_order_card_${tx.id}"),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        // Step Badge Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (isVerificationStep) {
                                    extended.emeraldContainer
                                } else {
                                    extended.gold.copy(alpha = 0.18f)
                                },
                                border = BorderStroke(
                                    1.dp,
                                    if (isVerificationStep) extended.emerald else extended.gold,
                                ),
                            ) {
                                Text(
                                    text = if (isVerificationStep) {
                                        if (language == AppLanguage.AMHARIC) "ደረጃ 2 • ማረጋገጫ" else "STEP 2 • VERIFICATION"
                                    } else {
                                        if (language == AppLanguage.AMHARIC) "ደረጃ 1 • 12% ታክስ ይክፈሉ" else "STEP 1 • PAY 12% TAX"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (isVerificationStep) extended.emeraldText else extended.goldText,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                                )
                            }
                            Text(
                                text = formattedDate,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f),
                            ) {
                                ProviderMonogramBadge(
                                    shortCode = provider?.shortCode ?: "WD",
                                    brandColor = provider?.brandColor ?: extended.gold,
                                    size = 38.dp,
                                    providerId = provider?.id ?: tx.providerId,
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = provider?.localizedName(language) ?: tx.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = tx.accountHolderName,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "-${formatRecordedCurrency(orderAmount, tx.currencyCode)}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = extended.goldText,
                            )
                        }

                        // Order Details + 12% Tax Amount + Submitted Tax FT Code
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = extended.gold.copy(alpha = 0.12f),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "Order No.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Text(
                                        text = tx.referenceCode,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = if (isVerificationStep) "12% Tax Paid" else "12% Tax Required",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Text(
                                        text = formatRecordedCurrency(taxAmount, tx.currencyCode),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (isVerificationStep) extended.emeraldText else extended.goldText,
                                    )
                                }
                                if (tx.taxRef.isNotBlank()) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = "Tax FT Code",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        Text(
                                            text = tx.taxRef,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = extended.emeraldText,
                                        )
                                    }
                                }
                            }
                        }

                        if (isAwaitingTax) {
                            Button(
                                onClick = { onOpenTaxModal(tx) },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = extended.gold,
                                    contentColor = extended.onGold,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("withdraw_tab_submit_tax_${tx.id}"),
                            ) {
                                Text(
                                    text = if (language == AppLanguage.AMHARIC) {
                                        "12% ታክስ ይክፈሉ እና FT ኮድ ያስገቡ"
                                    } else {
                                        "Pay 12% Tax & Submit FT Code"
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                )
                            }
                        } else if (isVerificationStep) {
                            InlineVerificationCodeBar(
                                txId = tx.id,
                                onVerifyCode = onVerifyCode,
                                title = if (language == AppLanguage.AMHARIC) {
                                    "ደረጃ 2 • የአድሚን ማረጋገጫ ኮድ ያስገቡ"
                                } else {
                                    "Step 2 • Enter Admin Verification Code"
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WalletBuyTapTapCard(
    country: SupportedCountry,
    onBuyClick: () -> Unit,
) {
    val strings = LocalStrings.current
    val extended = LocalBirrTapColors.current
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = extended.gold.copy(alpha = 0.14f),
        ),
        border = BorderStroke(1.25.dp, extended.gold.copy(alpha = 0.55f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("wallet_buy_taptap_card"),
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
            Spacer(modifier = Modifier.width(8.dp))
            Button(
                onClick = onBuyClick,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = extended.gold,
                    contentColor = Color(0xFF1A1200),
                ),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("wallet_buy_taptap_button"),
            ) {
                Text(
                    text = strings.buyTapTapCta,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.ExtraBold,
                )
            }
        }
    }
}

@Composable
private fun WithdrawalMinimumProgressCard(
    totalTaps: Long,
    walletLocalBalance: Double,
    country: SupportedCountry,
) {
    val strings = LocalStrings.current
    val extended = LocalBirrTapColors.current
    val minLocal = country.minWithdrawalLocal
    val tapProgress = (totalTaps.toFloat() / BirrTapConfig.MIN_WITHDRAWAL_TAPS.toFloat()).coerceIn(0f, 1f)
    val cashProgress = (walletLocalBalance / minLocal.coerceAtLeast(1.0)).toFloat().coerceIn(0f, 1f)
    val isEligible = walletLocalBalance + 0.001 >= minLocal

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isEligible) extended.emeraldContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
        ),
        border = BorderStroke(
            1.dp,
            if (isEligible) extended.emerald else extended.gold.copy(alpha = 0.5f),
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("withdraw_minimum_requirement_card"),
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
                Text(
                    text = strings.withdrawMinRequirementTitle,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = country.formatAmount(minLocal),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (isEligible) extended.emeraldText else extended.goldText,
                )
            }
            Text(
                text = strings.withdrawMinRequirementBody(country.formatAmount(minLocal)),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            LinearProgressIndicator(
                progress = { maxOf(tapProgress, cashProgress) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(50)),
                color = if (isEligible) extended.emerald else extended.gold,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "${formatWholeNumber(totalTaps)} / ${formatWholeNumber(BirrTapConfig.MIN_WITHDRAWAL_TAPS)} Taps",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = "${country.formatAmount(walletLocalBalance)} / ${country.formatAmount(minLocal)}",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isEligible) extended.emeraldText else extended.goldText,
                )
            }
        }
    }
}

@Composable
private fun WalletProviderCard(
    provider: PaymentProvider,
    country: SupportedCountry,
    isRecharge: Boolean,
    isAvailable: Boolean,
    language: AppLanguage,
    onClick: () -> Unit,
) {
    val strings = LocalStrings.current
    val extended = LocalBirrTapColors.current
    val minLocalAmount = if (isRecharge) {
        country.minRechargeLocal
    } else {
        country.minWithdrawalLocal
    }

    Card(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isAvailable) {
                MaterialTheme.colorScheme.surfaceContainerHigh
            } else {
                MaterialTheme.colorScheme.surfaceContainer
            },
        ),
        border = BorderStroke(
            width = if (isRecharge && isAvailable) 1.5.dp else 1.dp,
            color = if (isRecharge && isAvailable) extended.emerald.copy(alpha = 0.7f) else MaterialTheme.colorScheme.outlineVariant,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (isRecharge && provider.id == "cbe") {
                    Modifier.guideAnchor("provider_recharge_cbe")
                } else {
                    Modifier
                },
            )
            .testTag("provider_${if (isRecharge) "recharge" else "withdraw"}_${provider.id}"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ProviderMonogramBadge(
                shortCode = provider.shortCode,
                brandColor = if (isAvailable) provider.brandColor else provider.brandColor.copy(alpha = 0.42f),
                size = 46.dp,
                providerId = provider.id,
                dimmed = !isAvailable,
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = provider.localizedName(language),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isAvailable) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (isRecharge) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (isAvailable) extended.emerald.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceContainerHighest,
                            border = BorderStroke(
                                1.dp,
                                if (isAvailable) extended.emerald.copy(alpha = 0.6f) else MaterialTheme.colorScheme.outlineVariant,
                            ),
                        ) {
                            Text(
                                text = if (isAvailable) strings.availableNowBadge else strings.comingSoonBadge,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (isAvailable) extended.emeraldText else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                                    .testTag(if (isAvailable) "provider_available_badge_${provider.id}" else "provider_coming_soon_${provider.id}"),
                            )
                        }
                    }
                }
                if (isRecharge) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (isAvailable) {
                            "Contact Customer Service for account number"
                        } else {
                            strings.comingSoonBadge
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isAvailable) extended.goldText else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (isAvailable) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Schedule,
                                contentDescription = null,
                                tint = extended.emeraldText,
                                modifier = Modifier.size(13.dp),
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = provider.processingLabel(strings),
                                style = MaterialTheme.typography.bodySmall,
                                color = extended.emeraldText,
                            )
                        }
                        Text(
                            text = "•  ${strings.minLocalTag(country.formatAmount(minLocalAmount))}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        Text(
                            text = strings.rechargeOnlyCbeNotice,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            if (isAvailable) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForwardIos,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(15.dp),
                )
            }
        }
    }
}

@Composable
private fun WalletTransactionRowCard(
    tx: WalletTransactionEntity,
    language: AppLanguage,
    isAdmin: Boolean,
    onVerifyCode: (Int, String, () -> Unit, (String) -> Unit) -> Unit,
    onOpenTaxModal: () -> Unit,
    onViewScreenshot: (title: String, base64: String) -> Unit,
    onApproveRecharge: (Int) -> Unit,
    onRejectRecharge: (Int) -> Unit,
) {
    val strings = LocalStrings.current
    val extended = LocalBirrTapColors.current
    val provider = PaymentCatalog.findById(tx.providerId)
    val isPendingRecharge = tx.type == "RECHARGE" && tx.status == "PENDING_APPROVAL"
    val isPendingWithdrawal = tx.type == "WITHDRAWAL" && tx.status in listOf("PENDING", "TAX_SUBMITTED")
    val isRejected = tx.status == "REJECTED"

    val typeLabel = when (tx.type) {
        "RECHARGE" -> strings.txTypeRecharge
        "EXCHANGE_SELL" -> strings.txTypeExchangeSell
        "EXCHANGE_BUY" -> strings.txTypeExchangeBuy
        "PURCHASE_TAPS" -> strings.txTypePurchaseTaps
        "WITHDRAWAL" -> strings.txTypeWithdrawal
        "LEVEL_PURCHASE" -> strings.txTypeLevelPurchase
        "GAME_REWARD" -> strings.txTypeGameReward
        "GAME_LOSS" -> strings.txTypeGameLoss
        "GAME_BET" -> strings.txTypeGameBet
        "TASK_REWARD" -> strings.txTypeTaskReward
        "GIFT_BONUS" -> strings.txTypeGiftBonus
        "TRANSFER_SENT" -> strings.txTypeTransferSent
        "TRANSFER_RECEIVED" -> strings.txTypeTransferReceived
        "TRANSFER_REFUNDED" -> strings.txTypeTransferRefunded
        else -> tx.type
    }
    val badgeColor = when {
        isPendingRecharge || isPendingWithdrawal -> extended.gold
        isRejected -> extended.crimson
        tx.type in listOf("RECHARGE", "GAME_REWARD", "TASK_REWARD", "GIFT_BONUS", "TRANSFER_RECEIVED", "TRANSFER_REFUNDED") -> extended.emerald
        tx.type in listOf("EXCHANGE_SELL", "EXCHANGE_BUY", "GAME_BET", "PURCHASE_TAPS", "TRANSFER_SENT") -> extended.gold
        tx.type == "LEVEL_PURCHASE" -> Color(0xFF9C27B0)
        tx.type == "GAME_LOSS" -> extended.crimson
        else -> provider?.brandColor ?: extended.crimson
    }
    val shortCode = provider?.shortCode ?: when (tx.type) {
        "EXCHANGE_SELL", "EXCHANGE_BUY" -> "FX"
        "PURCHASE_TAPS" -> "TAP"
        "LEVEL_PURCHASE" -> "VIP"
        "GAME_REWARD" -> "WIN"
        "GAME_LOSS" -> "LS"
        "GAME_BET" -> "BET"
        "TASK_REWARD" -> "TSK"
        "GIFT_BONUS" -> "GFT"
        "TRANSFER_SENT" -> "SND"
        "TRANSFER_RECEIVED" -> "RCV"
        "TRANSFER_REFUNDED" -> "REF"
        else -> "PAY"
    }
    val formattedDate = remember(tx.createdAt) {
        SimpleDateFormat("MMM d, HH:mm", Locale.US).format(Date(tx.createdAt))
    }

    val statusChipInfo: Pair<String, Color>? = when (tx.status) {
        "PENDING_APPROVAL" -> strings.statusPendingApproval to extended.goldText
        "TAX_SUBMITTED" -> "Tax Submitted" to extended.goldText
        "APPROVED" -> strings.statusApproved to extended.emeraldText
        "REJECTED" -> strings.statusRejected to extended.crimsonText
        "PROCESSING" -> strings.statusProcessing to extended.goldText
        "PENDING" -> strings.statusPending to extended.goldText
        "EXPIRED" -> strings.transferStatusExpired to Color(0xFFFFB74D)
        "REFUNDED" -> strings.transferStatusRefunded to Color(0xFF4FC3F7)
        else -> if (tx.type == "RECHARGE") strings.statusCompleted to extended.emeraldText else null
    }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        ),
        border = BorderStroke(
            width = if (isPendingRecharge || isPendingWithdrawal) 1.5.dp else 1.dp,
            color = if (isPendingRecharge || isPendingWithdrawal) extended.gold.copy(alpha = 0.6f) else MaterialTheme.colorScheme.outlineVariant,
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ProviderMonogramBadge(
                    shortCode = shortCode,
                    brandColor = badgeColor,
                    size = 42.dp,
                    providerId = provider?.id,
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = typeLabel,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        if (statusChipInfo != null) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = statusChipInfo.second.copy(alpha = 0.14f),
                            ) {
                                Text(
                                    text = statusChipInfo.first,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = statusChipInfo.second,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }
                    Text(
                        text = if (tx.type == "RECHARGE") {
                            "${provider?.localizedName(language) ?: tx.title} • ${strings.txIdPrefix}: ${tx.accountIdentifier}"
                        } else {
                            "${provider?.localizedName(language) ?: tx.title} • ${tx.accountIdentifier}"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${tx.referenceCode} • $formattedDate",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Column(horizontalAlignment = Alignment.End) {
                    if (tx.localAmountDelta != 0.0) {
                        val sign = if (tx.localAmountDelta > 0) "+" else "-"
                        Text(
                            text = "$sign${formatRecordedCurrency(abs(tx.localAmountDelta), tx.currencyCode)}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            textDecoration = if (isRejected) TextDecoration.LineThrough else TextDecoration.None,
                            color = when {
                                isRejected -> extended.crimsonText
                                isPendingRecharge -> extended.goldText
                                tx.localAmountDelta > 0 -> extended.emeraldText
                                else -> extended.crimsonText
                            },
                        )
                    }
                    if (tx.coinsDelta != 0) {
                        val sign = if (tx.coinsDelta > 0) "+" else "-"
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.MonetizationOn,
                                contentDescription = null,
                                tint = extended.goldText,
                                modifier = Modifier.size(13.dp),
                            )
                            Spacer(modifier = Modifier.width(2.dp))
                            Text(
                                text = "$sign${abs(tx.coinsDelta)}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (tx.coinsDelta > 0) extended.goldText else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            // View attached Receipt or Tax Screenshot buttons
            if (tx.screenshotBase64.isNotBlank() || tx.taxScreenshotBase64.isNotBlank()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (tx.screenshotBase64.isNotBlank()) {
                        OutlinedButton(
                            onClick = { onViewScreenshot("Payment Receipt", tx.screenshotBase64) },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.defaultMinSize(minHeight = 40.dp),
                        ) {
                            Text("View Receipt", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    if (tx.taxScreenshotBase64.isNotBlank()) {
                        OutlinedButton(
                            onClick = { onViewScreenshot("Tax Receipt (${tx.taxRef})", tx.taxScreenshotBase64) },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.defaultMinSize(minHeight = 40.dp),
                        ) {
                            Text("View Tax Proof", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }

            if (isPendingRecharge) {
                InlineVerificationCodeBar(
                    txId = tx.id,
                    onVerifyCode = onVerifyCode,
                    title = "System Verification Code (Instant Credit)",
                )
                if (isAdmin) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = { onRejectRecharge(tx.id) },
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.5.dp, extended.crimsonText),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = extended.crimsonText,
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("history_reject_recharge_${tx.id}"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(strings.rejectDepositCta, fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = { onApproveRecharge(tx.id) },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = extended.emerald,
                                contentColor = Color(0xFF002114),
                            ),
                            modifier = Modifier
                                .weight(1.2f)
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("history_approve_recharge_${tx.id}"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(strings.approveDepositCta, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Withdrawal 12% Tax Submission (Step 1) -> Offline Admin Verification Code Flow (Step 2)
            if (isPendingWithdrawal) {
                val taxAmount = BirrTapConfig.calculateWithdrawalTax(abs(tx.localAmountDelta))
                Text(
                    text = "12% Withdrawal Tax: ${formatRecordedCurrency(taxAmount, tx.currencyCode)}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = extended.goldText,
                )
                if (tx.taxRef.isNotBlank()) {
                    Text(
                        text = "Tax FT Code: ${tx.taxRef}",
                        style = MaterialTheme.typography.labelMedium,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        color = extended.emeraldText,
                    )
                }
                if (tx.status == "PENDING") {
                    Button(
                        onClick = onOpenTaxModal,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = extended.gold,
                            contentColor = extended.onGold,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("submit_tax_for_withdrawal_${tx.id}"),
                    ) {
                        Text(
                            text = "Pay 12% Tax & Submit FT Code",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold,
                        )
                    }
                } else if (tx.status == "TAX_SUBMITTED" && tx.taxRef.isNotBlank()) {
                    InlineVerificationCodeBar(
                        txId = tx.id,
                        onVerifyCode = onVerifyCode,
                        title = "Step 2 • Verify Withdrawal Code",
                    )
                }
            }
        }
    }
}
