package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CallReceived
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.auth.VipTransferCodeEngine
import com.example.data.VipMoneyTransferEntity
import com.example.data.VipTransferSettleOutcome
import com.example.domain.CountryRegistry
import com.example.domain.SupportedCountry
import com.example.localization.AppStrings
import com.example.localization.LocalStrings
import com.example.ui.BirrTapUiState
import com.example.ui.theme.LocalBirrTapColors
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class TransferSubTab {
    SEND,
    RECEIVE,
    HISTORY,
}

private enum class TransferHistoryFilter {
    ALL,
    SENT,
    RECEIVED,
}

@Composable
fun WalletVipTransferPanel(
    uiState: BirrTapUiState,
    onGenerateTransfer: (
        recipientPhone: String,
        coinsAmount: Int,
        onSuccess: (VipMoneyTransferEntity) -> Unit,
        onError: (String) -> Unit,
    ) -> Unit,
    onRedeemOrRefundTransfer: (
        rawCode: String,
        onSuccess: (VipTransferSettleOutcome) -> Unit,
        onError: (String) -> Unit,
    ) -> Unit,
    onSyncExpiredTransfers: () -> Unit,
    onNavigateToLevels: () -> Unit,
    onShowToast: (String, Boolean) -> Unit,
) {
    val strings = LocalStrings.current
    val extended = LocalBirrTapColors.current
    val context = LocalContext.current
    val country = uiState.activeCountry
    val isVip = uiState.profile.currentLevel >= 1

    var activeSubTab by remember { mutableStateOf(TransferSubTab.SEND) }
    var historyFilter by remember { mutableStateOf(TransferHistoryFilter.ALL) }

    // Send Money state
    var recipientPhone by remember { mutableStateOf("") }
    var amountInput by remember { mutableStateOf("") }
    var isSending by remember { mutableStateOf(false) }
    var sendError by remember { mutableStateOf<String?>(null) }
    var highlightedSentId by remember { mutableStateOf<Int?>(null) }

    // Receive Money state
    var receiveCodeInput by remember { mutableStateOf("") }
    var isReceiving by remember { mutableStateOf(false) }
    var receiveError by remember { mutableStateOf<String?>(null) }
    var latestSettleOutcome by remember { mutableStateOf<VipTransferSettleOutcome?>(null) }

    // Live 1-second clock for accurate 24-hour expiration countdowns
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        onSyncExpiredTransfers()
        while (true) {
            delay(1_000L)
            nowMs = System.currentTimeMillis()
        }
    }

    // Automatically trigger backend expiry sync if any pending transfer crosses its 24h deadline while open
    val hasNewlyExpiredPending = remember(uiState.vipTransfers, nowMs) {
        uiState.vipTransfers.any { it.direction == "SENT" && it.status == "PENDING" && nowMs >= it.expiresAtMs }
    }
    LaunchedEffect(hasNewlyExpiredPending) {
        if (hasNewlyExpiredPending) {
            onSyncExpiredTransfers()
        }
    }

    val latestGeneratedTransfer = remember(uiState.vipTransfers, highlightedSentId) {
        highlightedSentId?.let { id -> uiState.vipTransfers.firstOrNull { it.id == id } }
            ?: uiState.vipTransfers.firstOrNull { it.direction == "SENT" && it.status == "PENDING" }
            ?: uiState.vipTransfers.firstOrNull { it.direction == "SENT" }
    }

    val copyCodeOnly: (String) -> Unit = { code ->
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText("GOAT Transfer Code", code))
        onShowToast(strings.transferCodeCopiedToast, true)
    }

    val shareTransferCode: (VipMoneyTransferEntity) -> Unit = { transfer ->
        val formattedAmt = formatTransferAmount(transfer.amountLocal, transfer.currencyCode)
        val shareText = VipTransferCodeEngine.buildTransferShareMessage(
            senderName = uiState.profile.displayName,
            recipientPhone = transfer.recipientPhone,
            formattedAmount = formattedAmt,
            transferCode = transfer.transferCode,
            transactionId = transfer.transactionId,
        )
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, strings.transferMoneyTitle)
            putExtra(Intent.EXTRA_TEXT, shareText)
        }
        runCatching {
            context.startActivity(Intent.createChooser(shareIntent, strings.transferShareCodeCta))
        }
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("vip_transfer_panel"),
    ) {
        // VIP Transfer Header & Sub-Tab Switcher
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            ),
            border = BorderStroke(1.dp, extended.gold.copy(alpha = 0.45f)),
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
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.transferMoneyTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = strings.transferMoneySubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (isVip) extended.gold.copy(alpha = 0.18f) else extended.crimson.copy(alpha = 0.14f),
                        border = BorderStroke(
                            1.dp,
                            if (isVip) extended.gold else extended.crimson.copy(alpha = 0.65f),
                        ),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        ) {
                            Icon(
                                imageVector = if (isVip) Icons.Rounded.Verified else Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = if (isVip) extended.goldText else extended.crimsonText,
                                modifier = Modifier.size(14.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (isVip) {
                                    "VIP LV.${uiState.profile.currentLevel}"
                                } else {
                                    strings.transferNonVipBadge
                                },
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (isVip) extended.goldText else extended.crimsonText,
                            )
                        }
                    }
                }

                // 3 Sub-Tabs: Send Money | Receive Money | History
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        TransferSubTabButton(
                            label = strings.transferSendMoneyTab,
                            icon = Icons.AutoMirrored.Rounded.Send,
                            selected = activeSubTab == TransferSubTab.SEND,
                            onClick = { activeSubTab = TransferSubTab.SEND },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("transfer_subtab_send"),
                        )
                        TransferSubTabButton(
                            label = strings.transferReceiveMoneyTab,
                            icon = Icons.Rounded.CallReceived,
                            selected = activeSubTab == TransferSubTab.RECEIVE,
                            onClick = { activeSubTab = TransferSubTab.RECEIVE },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("transfer_subtab_receive"),
                        )
                        TransferSubTabButton(
                            label = "${strings.transferHistoryTab} (${uiState.vipTransfers.size})",
                            icon = Icons.Rounded.History,
                            selected = activeSubTab == TransferSubTab.HISTORY,
                            onClick = { activeSubTab = TransferSubTab.HISTORY },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("transfer_subtab_history"),
                        )
                    }
                }
            }
        }

        when (activeSubTab) {
            TransferSubTab.SEND -> {
                SendMoneyCard(
                    uiState = uiState,
                    country = country,
                    isVip = isVip,
                    recipientPhone = recipientPhone,
                    amountInput = amountInput,
                    isSending = isSending,
                    errorText = sendError,
                    onRecipientPhoneChange = {
                        recipientPhone = it
                        sendError = null
                    },
                    onAmountChange = {
                        amountInput = it
                        sendError = null
                    },
                    onNavigateToLevels = onNavigateToLevels,
                    onGenerateClick = {
                        val parsedCoins = amountInput.trim().replace(",", "").toIntOrNull() ?: 0
                        sendError = null
                        isSending = true
                        onGenerateTransfer(
                            recipientPhone.trim(),
                            parsedCoins,
                            { created ->
                                isSending = false
                                highlightedSentId = created.id
                                recipientPhone = ""
                                amountInput = ""
                                onShowToast(strings.transferCodeGeneratedToast, true)
                            },
                            { errCode ->
                                isSending = false
                                sendError = mapTransferErrorMessage(errCode, strings)
                            },
                        )
                    },
                )

                if (latestGeneratedTransfer != null) {
                    ActiveTransferCodeCard(
                        transfer = latestGeneratedTransfer,
                        nowMs = nowMs,
                        onCopyCode = { copyCodeOnly(latestGeneratedTransfer.transferCode) },
                        onShareCode = { shareTransferCode(latestGeneratedTransfer) },
                        onRecoverExpired = {
                            receiveCodeInput = latestGeneratedTransfer.transferCode
                            receiveError = null
                            latestSettleOutcome = null
                            activeSubTab = TransferSubTab.RECEIVE
                        },
                    )
                }
            }

            TransferSubTab.RECEIVE -> {
                ReceiveMoneyCard(
                    registeredPhone = uiState.preferences.registeredPhone,
                    codeInput = receiveCodeInput,
                    isLoading = isReceiving,
                    errorText = receiveError,
                    latestOutcome = latestSettleOutcome,
                    onCodeChange = { raw ->
                        receiveCodeInput = VipTransferCodeEngine.extractTransferCode(raw)
                        receiveError = null
                    },
                    onPasteFromClipboard = {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        val pasted = clipboard?.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString().orEmpty()
                        if (pasted.isNotBlank()) {
                            receiveCodeInput = VipTransferCodeEngine.extractTransferCode(pasted)
                            receiveError = null
                        }
                    },
                    onRedeemClick = {
                        receiveError = null
                        latestSettleOutcome = null
                        isReceiving = true
                        onRedeemOrRefundTransfer(
                            receiveCodeInput.trim(),
                            { outcome ->
                                isReceiving = false
                                latestSettleOutcome = outcome
                                receiveCodeInput = ""
                                val formattedAmt = formatTransferAmount(
                                    outcome.transfer.amountLocal,
                                    outcome.transfer.currencyCode,
                                )
                                onShowToast(
                                    if (outcome.isRefund) {
                                        strings.transferRefundSuccessToast(formattedAmt)
                                    } else {
                                        strings.transferReceiveSuccessToast(formattedAmt)
                                    },
                                    true,
                                )
                            },
                            { errCode ->
                                isReceiving = false
                                receiveError = mapTransferErrorMessage(errCode, strings)
                            },
                        )
                    },
                )
            }

            TransferSubTab.HISTORY -> {
                TransferHistorySection(
                    transfers = uiState.vipTransfers,
                    filter = historyFilter,
                    nowMs = nowMs,
                    onSelectFilter = { historyFilter = it },
                    onCopyCode = copyCodeOnly,
                    onShareCode = shareTransferCode,
                    onRecoverExpired = { expired ->
                        receiveCodeInput = expired.transferCode
                        receiveError = null
                        latestSettleOutcome = null
                        activeSubTab = TransferSubTab.RECEIVE
                    },
                )
            }
        }
    }
}

@Composable
private fun TransferSubTabButton(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val extended = LocalBirrTapColors.current
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (selected) extended.gold else Color.Transparent,
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) Color(0xFF1A1200) else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                color = if (selected) Color(0xFF1A1200) else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun SendMoneyCard(
    uiState: BirrTapUiState,
    country: SupportedCountry,
    isVip: Boolean,
    recipientPhone: String,
    amountInput: String,
    isSending: Boolean,
    errorText: String?,
    onRecipientPhoneChange: (String) -> Unit,
    onAmountChange: (String) -> Unit,
    onNavigateToLevels: () -> Unit,
    onGenerateClick: () -> Unit,
) {
    val strings = LocalStrings.current
    val extended = LocalBirrTapColors.current
    val availableCoins = uiState.profile.coinBalance
    val parsedCoins = amountInput.trim().replace(",", "").toIntOrNull() ?: 0
    val remainingAfterSendCoins = (availableCoins - parsedCoins).coerceAtLeast(0)
    var showConfirmWarningDialog by remember { mutableStateOf(false) }

    val trimmedPhone = recipientPhone.trim()
    val senderPhoneKey = VipTransferCodeEngine.normalizePhoneKey(uiState.preferences.registeredPhone)
    val recipientPhoneKey = VipTransferCodeEngine.normalizePhoneKey(trimmedPhone)
    val isSelfPhone = trimmedPhone.isNotBlank() && senderPhoneKey.isNotBlank() && recipientPhoneKey == senderPhoneKey
    val isPhoneFormatInvalid = trimmedPhone.isNotBlank() && !VipTransferCodeEngine.isValidRecipientPhone(trimmedPhone)
    val phoneWarningText = when {
        isSelfPhone -> strings.transferFieldSelfPhoneWarning
        isPhoneFormatInvalid -> strings.transferFieldPhoneWarning
        else -> null
    }
    val isAmountExceedingBalance = parsedCoins > availableCoins

    if (showConfirmWarningDialog) {
        val formattedConfirmAmount = VipTransferCodeEngine.formatCoinsAmount(parsedCoins)
        AlertDialog(
            onDismissRequest = { showConfirmWarningDialog = false },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.WarningAmber,
                    contentDescription = strings.transferConfirmDialogTitle,
                    tint = extended.crimsonText,
                    modifier = Modifier.size(30.dp),
                )
            },
            title = {
                Text(
                    text = strings.transferConfirmDialogTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                )
            },
            text = {
                Text(
                    text = strings.transferConfirmDialogBody(trimmedPhone, formattedConfirmAmount),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showConfirmWarningDialog = false
                        onGenerateClick()
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = extended.gold,
                        contentColor = Color(0xFF1A1200),
                    ),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("transfer_confirm_generate_button"),
                ) {
                    Text(
                        text = strings.transferConfirmGenerateCta,
                        fontWeight = FontWeight.ExtraBold,
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showConfirmWarningDialog = false },
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("transfer_confirm_cancel_button"),
                ) {
                    Text(text = strings.cancelCta)
                }
            },
            modifier = Modifier.testTag("transfer_confirm_warning_dialog"),
        )
    }

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        ),
        border = BorderStroke(
            1.dp,
            if (isVip) extended.gold.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant,
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Balance Accounting Summary Strip (Available GOAT Coins + Reserved GOAT Coins)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = extended.emerald.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, extended.emerald.copy(alpha = 0.4f)),
                    modifier = Modifier.weight(1f),
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = strings.transferAvailableBalanceLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "${formatWholeNumber(availableCoins.toLong())} ${strings.coinsUnit}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = extended.emeraldText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("transfer_available_balance_text"),
                        )
                        Text(
                            text = "≈ ${country.formatAmount(availableCoins * country.currencyPerCoin)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = extended.gold.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, extended.gold.copy(alpha = 0.4f)),
                    modifier = Modifier.weight(1f),
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = strings.transferReservedBalanceLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "${formatWholeNumber(uiState.reservedTransferCoins.toLong())} ${strings.coinsUnit}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = extended.goldText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("transfer_reserved_balance_text"),
                        )
                        Text(
                            text = "≈ ${country.formatAmount(uiState.reservedTransferCoins * country.currencyPerCoin)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            if (!isVip) {
                // Non-VIP Eligibility Lock Banner
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = extended.crimson.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, extended.crimson.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("transfer_vip_locked_banner"),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = strings.transferVipRequiredTitle,
                                tint = extended.crimsonText,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = strings.transferVipRequiredTitle,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = extended.crimsonText,
                            )
                        }
                        Text(
                            text = strings.transferVipRequiredDesc,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Button(
                            onClick = onNavigateToLevels,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = extended.gold,
                                contentColor = Color(0xFF1A1200),
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("transfer_upgrade_vip_button"),
                        ) {
                            Text(
                                text = strings.transferUpgradeVipCta,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold,
                            )
                        }
                    }
                }
            }

            // Prominent Transfer Warning Banner (Wrong Phone / Amount / 24-Hour Expiry)
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = extended.crimson.copy(alpha = 0.12f),
                border = BorderStroke(1.dp, extended.crimson.copy(alpha = 0.55f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("transfer_send_warning_banner"),
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WarningAmber,
                        contentDescription = strings.transferImportantWarningTitle,
                        tint = extended.crimsonText,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = strings.transferImportantWarningTitle,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = extended.crimsonText,
                        )
                        Text(
                            text = strings.transferImportantWarningBody,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }

            // Recipient Registered Phone Input
            OutlinedTextField(
                value = recipientPhone,
                onValueChange = { raw ->
                    val cleaned = raw.filter { it.isDigit() || it == '+' || it == ' ' || it == '-' }.take(18)
                    onRecipientPhoneChange(cleaned)
                },
                enabled = isVip && !isSending,
                isError = phoneWarningText != null,
                label = { Text(strings.transferRecipientPhoneLabel) },
                placeholder = { Text("+251 9XX XXX XXX") },
                supportingText = phoneWarningText?.let { warning ->
                    {
                        Text(
                            text = warning,
                            color = extended.crimsonText,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.testTag("transfer_phone_inline_warning"),
                        )
                    }
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("transfer_recipient_phone_input"),
            )

            // Transfer Amount Input (GOAT Coins only)
            OutlinedTextField(
                value = amountInput,
                onValueChange = { value ->
                    if (isValidTransferAmountInput(value, allowDecimals = false)) {
                        onAmountChange(value)
                    }
                },
                enabled = isVip && !isSending,
                isError = isAmountExceedingBalance,
                label = { Text("${strings.transferAmountLabel} (${strings.coinsUnit})") },
                placeholder = { Text("100") },
                supportingText = if (isAmountExceedingBalance) {
                    {
                        Text(
                            text = strings.transferFieldAmountExceedsWarning,
                            color = extended.crimsonText,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.testTag("transfer_amount_inline_warning"),
                        )
                    }
                } else {
                    null
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("transfer_amount_input"),
            )

            // Quick Amount Preset Chips (GOAT Coins)
            if (isVip && availableCoins > 0) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val presets = listOf(
                        0.25 to "25%",
                        0.50 to "50%",
                        1.0 to strings.maxButton,
                    )
                    presets.forEachIndexed { idx, (fraction, label) ->
                        val presetCoins = (availableCoins * fraction).toInt().coerceIn(1, availableCoins)
                        OutlinedButton(
                            onClick = {
                                onAmountChange(presetCoins.toString())
                            },
                            enabled = !isSending,
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("transfer_amount_preset_$idx"),
                        ) {
                            Text(label, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }

            // Live Reservation Preview (GOAT Coins)
            if (isVip && parsedCoins > 0) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = strings.transferReservedPreviewLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = "${formatWholeNumber(parsedCoins.toLong())} ${strings.coinsUnit} (≈ ${country.formatAmount(parsedCoins * country.currencyPerCoin)})",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = extended.goldText,
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = strings.transferRemainingAfterSendLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = "${formatWholeNumber(remainingAfterSendCoins.toLong())} ${strings.coinsUnit}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (parsedCoins > availableCoins) {
                                    extended.crimsonText
                                } else {
                                    extended.emeraldText
                                },
                            )
                        }
                    }
                }
            }

            if (errorText != null) {
                TransferInlineMessage(message = errorText, isError = true)
            }

            Button(
                onClick = {
                    if (phoneWarningText != null || isAmountExceedingBalance) {
                        onGenerateClick()
                    } else {
                        showConfirmWarningDialog = true
                    }
                },
                enabled = isVip && !isSending && recipientPhone.isNotBlank() && parsedCoins > 0,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = extended.gold,
                    contentColor = Color(0xFF1A1200),
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 52.dp)
                    .testTag("generate_transfer_code_button"),
            ) {
                if (isSending) {
                    CircularProgressIndicator(
                        color = Color(0xFF1A1200),
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                } else {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(
                    text = strings.transferGenerateCodeCta,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                )
            }
        }
    }
}

@Composable
private fun ActiveTransferCodeCard(
    transfer: VipMoneyTransferEntity,
    nowMs: Long,
    onCopyCode: () -> Unit,
    onShareCode: () -> Unit,
    onRecoverExpired: () -> Unit,
) {
    val strings = LocalStrings.current
    val extended = LocalBirrTapColors.current
    val remainingMs = (transfer.expiresAtMs - nowMs).coerceAtLeast(0L)
    val effectiveStatus = if (transfer.status == "PENDING" && remainingMs <= 0L) "EXPIRED" else transfer.status
    val (statusLabel, statusColor) = resolveTransferStatusBadge(effectiveStatus, strings, extended)
    val formattedAmount = formatTransferAmount(transfer.amountLocal, transfer.currencyCode)
    val createdDate = remember(transfer.createdAtMs) { formatTransferDateTime(transfer.createdAtMs) }

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        ),
        border = BorderStroke(1.5.dp, statusColor.copy(alpha = 0.65f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("active_transfer_code_card"),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = strings.transferActiveCodeTitle,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = statusColor.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, statusColor.copy(alpha = 0.55f)),
                ) {
                    Text(
                        text = statusLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = statusColor,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }

            // Code Display Box
            if (transfer.transferCode.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = extended.gold.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, extended.gold.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = strings.transferCodeLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = transfer.transferCode,
                            style = MaterialTheme.typography.bodyMedium,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.ExtraBold,
                            color = extended.goldText,
                            modifier = Modifier.testTag("generated_transfer_code_text"),
                        )
                    }
                }
            }

            // Metadata Grid
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                TransferMetaRow(label = strings.transferTxIdLabel, value = transfer.transactionId, monospace = true)
                TransferMetaRow(label = strings.transferRecipientLabel, value = transfer.recipientPhone)
                TransferMetaRow(label = strings.transferAmountShortLabel, value = formattedAmount, highlightColor = extended.emeraldText)
                TransferMetaRow(label = strings.transferCreatedDateLabel, value = createdDate)
                TransferMetaRow(
                    label = strings.transferCountdownLabel,
                    value = when (effectiveStatus) {
                        "PENDING" -> VipTransferCodeEngine.formatCountdown(remainingMs)
                        "RECEIVED" -> strings.transferStatusReceived
                        "REFUNDED" -> strings.transferStatusRefunded
                        else -> strings.transferStatusExpired
                    },
                    monospace = effectiveStatus == "PENDING",
                    highlightColor = statusColor,
                )
            }

            if (effectiveStatus == "PENDING" && transfer.transferCode.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = extended.crimson.copy(alpha = 0.10f),
                    border = BorderStroke(1.dp, extended.crimson.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("transfer_active_expiry_warning"),
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WarningAmber,
                            contentDescription = strings.transferImportantWarningTitle,
                            tint = extended.crimsonText,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = strings.transferActiveExpiryWarning,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = onCopyCode,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.5.dp, extended.gold),
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("copy_transfer_code_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = strings.transferCopyCodeCta,
                            tint = extended.goldText,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = strings.transferCopyCodeCta,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = extended.goldText,
                            maxLines = 1,
                        )
                    }
                    Button(
                        onClick = onShareCode,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = extended.emerald,
                            contentColor = Color(0xFF002114),
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("share_transfer_code_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = strings.transferShareCodeCta,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = strings.transferShareCodeCta,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                        )
                    }
                }
            } else if (effectiveStatus == "EXPIRED" && transfer.transferCode.isNotBlank()) {
                Button(
                    onClick = onRecoverExpired,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFFFB74D),
                        contentColor = Color(0xFF1A1200),
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("recover_active_expired_transfer_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = strings.transferRecoverFundsCta,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold,
                    )
                }
            }
        }
    }
}

@Composable
private fun ReceiveMoneyCard(
    registeredPhone: String,
    codeInput: String,
    isLoading: Boolean,
    errorText: String?,
    latestOutcome: VipTransferSettleOutcome?,
    onCodeChange: (String) -> Unit,
    onPasteFromClipboard: () -> Unit,
    onRedeemClick: () -> Unit,
) {
    val strings = LocalStrings.current
    val extended = LocalBirrTapColors.current

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        ),
        border = BorderStroke(1.dp, extended.emerald.copy(alpha = 0.45f)),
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
                        text = strings.transferReceiveMoneyTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = strings.transferReceiveMoneySubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.AccountBalanceWallet,
                    contentDescription = null,
                    tint = extended.emerald,
                    modifier = Modifier.size(28.dp),
                )
            }

            // Authenticated Phone Info Pill
            if (registeredPhone.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = strings.transferYourPhoneLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = registeredPhone,
                            style = MaterialTheme.typography.labelMedium,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            color = extended.emeraldText,
                        )
                    }
                }
            }

            // Warning Banner (Exact Phone Match, 24-Hour Expiry & Sender Recovery)
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = extended.crimson.copy(alpha = 0.10f),
                border = BorderStroke(1.dp, extended.crimson.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("transfer_receive_warning_banner"),
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WarningAmber,
                        contentDescription = strings.transferReceiveWarningTitle,
                        tint = extended.crimsonText,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = strings.transferReceiveWarningTitle,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = extended.crimsonText,
                        )
                        Text(
                            text = strings.transferReceiveWarningBody,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }

            // Code Input Field + Paste Button
            OutlinedTextField(
                value = codeInput,
                onValueChange = onCodeChange,
                enabled = !isLoading,
                label = { Text(strings.transferEnterCodeLabel) },
                placeholder = { Text("GOAT-TX-...") },
                singleLine = true,
                trailingIcon = {
                    IconButton(
                        onClick = onPasteFromClipboard,
                        modifier = Modifier
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .testTag("paste_transfer_code_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentPaste,
                            contentDescription = strings.transferPasteCodeCta,
                            tint = extended.goldText,
                        )
                    }
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("receive_transfer_code_input"),
            )

            if (errorText != null) {
                TransferInlineMessage(message = errorText, isError = true)
            }

            Button(
                onClick = onRedeemClick,
                enabled = !isLoading && codeInput.trim().isNotBlank(),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = extended.emerald,
                    contentColor = Color(0xFF002114),
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 52.dp)
                    .testTag("redeem_transfer_code_button"),
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        color = Color(0xFF002114),
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                } else {
                    Icon(
                        imageVector = Icons.Rounded.CallReceived,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(
                    text = strings.transferReceiveMoneyCta,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                )
            }

            // Transaction Confirmation Receipt Card
            if (latestOutcome != null) {
                val tx = latestOutcome.transfer
                val formattedAmt = formatTransferAmount(tx.amountLocal, tx.currencyCode)
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = extended.emerald.copy(alpha = 0.14f),
                    border = BorderStroke(1.5.dp, extended.emerald.copy(alpha = 0.65f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("transfer_receive_confirmation_card"),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = extended.emeraldText,
                                modifier = Modifier.size(22.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (latestOutcome.isRefund) {
                                    strings.transferRefundConfirmedTitle
                                } else {
                                    strings.transferReceiveConfirmedTitle
                                },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = extended.emeraldText,
                            )
                        }
                        HorizontalDivider(color = extended.emerald.copy(alpha = 0.3f))
                        TransferMetaRow(label = strings.transferTxIdLabel, value = tx.transactionId, monospace = true)
                        TransferMetaRow(label = strings.transferAmountShortLabel, value = "+$formattedAmt", highlightColor = extended.emeraldText)
                        TransferMetaRow(label = strings.transferSenderLabel, value = tx.senderPhone)
                        TransferMetaRow(label = strings.transferRecipientLabel, value = tx.recipientPhone)
                        TransferMetaRow(
                            label = strings.transferStatusLabel,
                            value = if (latestOutcome.isRefund) strings.transferStatusRefunded else strings.transferStatusReceived,
                            highlightColor = extended.emeraldText,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TransferHistorySection(
    transfers: List<VipMoneyTransferEntity>,
    filter: TransferHistoryFilter,
    nowMs: Long,
    onSelectFilter: (TransferHistoryFilter) -> Unit,
    onCopyCode: (String) -> Unit,
    onShareCode: (VipMoneyTransferEntity) -> Unit,
    onRecoverExpired: (VipMoneyTransferEntity) -> Unit,
) {
    val strings = LocalStrings.current
    val extended = LocalBirrTapColors.current

    val sentCount = remember(transfers) { transfers.count { it.direction == "SENT" } }
    val receivedCount = remember(transfers) { transfers.count { it.direction == "RECEIVED" } }
    val filtered = remember(transfers, filter) {
        when (filter) {
            TransferHistoryFilter.ALL -> transfers
            TransferHistoryFilter.SENT -> transfers.filter { it.direction == "SENT" }
            TransferHistoryFilter.RECEIVED -> transfers.filter { it.direction == "RECEIVED" }
        }
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("transfer_history_section"),
    ) {
        // Separated Sent & Received Filter Chips
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            TransferFilterChip(
                label = "${strings.transferFilterAll} (${transfers.size})",
                selected = filter == TransferHistoryFilter.ALL,
                onClick = { onSelectFilter(TransferHistoryFilter.ALL) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("transfer_history_filter_all"),
            )
            TransferFilterChip(
                label = "${strings.transferFilterSent} ($sentCount)",
                selected = filter == TransferHistoryFilter.SENT,
                onClick = { onSelectFilter(TransferHistoryFilter.SENT) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("transfer_history_filter_sent"),
            )
            TransferFilterChip(
                label = "${strings.transferFilterReceived} ($receivedCount)",
                selected = filter == TransferHistoryFilter.RECEIVED,
                onClick = { onSelectFilter(TransferHistoryFilter.RECEIVED) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("transfer_history_filter_received"),
            )
        }

        if (filtered.isEmpty()) {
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
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.History,
                        contentDescription = null,
                        tint = extended.gold,
                        modifier = Modifier.size(38.dp),
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = strings.transferNoHistoryTitle,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = strings.transferNoHistorySub,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        } else {
            filtered.forEach { transfer ->
                TransferHistoryItemCard(
                    transfer = transfer,
                    nowMs = nowMs,
                    onCopyCode = { onCopyCode(transfer.transferCode) },
                    onShareCode = { onShareCode(transfer) },
                    onRecoverExpired = { onRecoverExpired(transfer) },
                )
            }
        }
    }
}

@Composable
private fun TransferFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val extended = LocalBirrTapColors.current
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (selected) extended.gold else MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(
            1.dp,
            if (selected) extended.gold else MaterialTheme.colorScheme.outlineVariant,
        ),
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                color = if (selected) Color(0xFF1A1200) else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun TransferHistoryItemCard(
    transfer: VipMoneyTransferEntity,
    nowMs: Long,
    onCopyCode: () -> Unit,
    onShareCode: () -> Unit,
    onRecoverExpired: () -> Unit,
) {
    val strings = LocalStrings.current
    val extended = LocalBirrTapColors.current
    val isSent = transfer.direction == "SENT"
    val remainingMs = (transfer.expiresAtMs - nowMs).coerceAtLeast(0L)
    val effectiveStatus = if (transfer.status == "PENDING" && remainingMs <= 0L) "EXPIRED" else transfer.status
    val (statusLabel, statusColor) = resolveTransferStatusBadge(effectiveStatus, strings, extended)
    val formattedAmt = formatTransferAmount(transfer.amountLocal, transfer.currencyCode)
    val createdDate = remember(transfer.createdAtMs) { formatTransferDateTime(transfer.createdAtMs) }
    val expiryDate = remember(transfer.expiresAtMs) { formatTransferDateTime(transfer.expiresAtMs) }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        ),
        border = BorderStroke(1.dp, statusColor.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("transfer_history_item_${transfer.transactionId}"),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (isSent) extended.gold.copy(alpha = 0.16f) else extended.emerald.copy(alpha = 0.16f),
                    ) {
                        Text(
                            text = if (isSent) strings.transferFilterSent else strings.transferFilterReceived,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (isSent) extended.goldText else extended.emeraldText,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = statusColor.copy(alpha = 0.16f),
                    ) {
                        Text(
                            text = statusLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = statusColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                }
                Text(
                    text = (if (isSent && effectiveStatus != "REFUNDED") "-" else "+") + formattedAmt,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (!isSent || effectiveStatus == "REFUNDED") extended.emeraldText else extended.goldText,
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            TransferMetaRow(label = strings.transferTxIdLabel, value = transfer.transactionId, monospace = true)
            TransferMetaRow(label = strings.transferSenderLabel, value = transfer.senderPhone)
            TransferMetaRow(label = strings.transferRecipientLabel, value = transfer.recipientPhone)
            TransferMetaRow(label = strings.transferCreatedDateLabel, value = createdDate)
            TransferMetaRow(label = strings.transferExpiryDateLabel, value = expiryDate)

            if (isSent && effectiveStatus == "PENDING" && transfer.transferCode.isNotBlank()) {
                TransferMetaRow(
                    label = strings.transferCountdownLabel,
                    value = VipTransferCodeEngine.formatCountdown(remainingMs),
                    monospace = true,
                    highlightColor = extended.goldText,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = onCopyCode,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, extended.gold),
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = strings.transferCopyCodeCta,
                            tint = extended.goldText,
                            modifier = Modifier.size(15.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(strings.transferCopyCodeCta, color = extended.goldText, maxLines = 1)
                    }
                    Button(
                        onClick = onShareCode,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = extended.emerald,
                            contentColor = Color(0xFF002114),
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = strings.transferShareCodeCta,
                            modifier = Modifier.size(15.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(strings.transferShareCodeCta, fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                }
            } else if (isSent && effectiveStatus == "EXPIRED" && transfer.transferCode.isNotBlank()) {
                Button(
                    onClick = onRecoverExpired,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFFFB74D),
                        contentColor = Color(0xFF1A1200),
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("recover_expired_transfer_${transfer.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = strings.transferRecoverFundsCta,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold,
                    )
                }
            }
        }
    }
}

@Composable
private fun TransferMetaRow(
    label: String,
    value: String,
    monospace: Boolean = false,
    highlightColor: Color? = null,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium,
            fontFamily = if (monospace) FontFamily.Monospace else FontFamily.Default,
            fontWeight = FontWeight.Bold,
            color = highlightColor ?: MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun TransferInlineMessage(
    message: String,
    isError: Boolean,
) {
    val extended = LocalBirrTapColors.current
    val accent = if (isError) extended.crimsonText else extended.emeraldText
    val container = if (isError) MaterialTheme.colorScheme.errorContainer else extended.emeraldContainer
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = container,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.5f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(if (isError) "transfer_error_banner" else "transfer_success_banner"),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = if (isError) Icons.Rounded.ErrorOutline else Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

private fun resolveTransferStatusBadge(
    status: String,
    strings: AppStrings,
    extended: com.example.ui.theme.BirrTapExtendedColors,
): Pair<String, Color> = when (status) {
    "PENDING" -> strings.transferStatusPending to extended.goldText
    "RECEIVED" -> strings.transferStatusReceived to extended.emeraldText
    "EXPIRED" -> strings.transferStatusExpired to Color(0xFFFFB74D)
    "REFUNDED" -> strings.transferStatusRefunded to Color(0xFF4FC3F7)
    else -> status to extended.goldText
}

private fun mapTransferErrorMessage(
    errCode: String,
    strings: AppStrings,
): String {
    if (errCode.startsWith("REFUND_TOO_EARLY:")) {
        val remainingMs = errCode.substringAfter(":").toLongOrNull() ?: 0L
        return strings.transferErrRefundTooEarly(VipTransferCodeEngine.formatCountdown(remainingMs))
    }
    return when (errCode) {
        "VIP_REQUIRED" -> strings.transferErrVipRequired
        "INVALID_RECIPIENT_PHONE", "INVALID_RECIPIENT" -> strings.transferErrInvalidRecipient
        "SELF_TRANSFER_NOT_ALLOWED" -> strings.transferErrSelfTransfer
        "INVALID_AMOUNT" -> strings.transferErrInvalidAmount
        "INSUFFICIENT_BALANCE" -> strings.transferErrInsufficientBalance
        "TRANSFER_CODE_INVALID" -> strings.transferErrInvalidCode
        "WRONG_PHONE_NUMBER" -> strings.transferErrWrongPhone
        "CODE_EXPIRED" -> strings.transferErrCodeExpired
        "ALREADY_REDEEMED" -> strings.transferErrAlreadyRedeemed
        "ALREADY_REFUNDED" -> strings.transferErrAlreadyRefunded
        "UNAUTHORIZED_REFUND" -> strings.transferErrUnauthorizedRefund
        "NO_ACCOUNT_PHONE" -> strings.transferErrNoAccountPhone
        else -> errCode
    }
}

private fun formatTransferAmount(amountLocal: Double, currencyCode: String): String {
    if (currencyCode.equals(VipTransferCodeEngine.TRANSFER_CURRENCY_COINS, ignoreCase = true)) {
        return VipTransferCodeEngine.formatCoinsAmount(kotlin.math.round(amountLocal).toInt())
    }
    val country = CountryRegistry.countries.firstOrNull { it.currencyCode == currencyCode }
    return country?.formatAmount(amountLocal)
        ?: String.format(Locale.US, "%,.2f %s", amountLocal, currencyCode)
}

private fun formatWholeNumber(value: Long): String =
    String.format(Locale.US, "%,d", value)

private fun formatTransferDateTime(epochMs: Long): String {
    if (epochMs <= 0L) return "-"
    return SimpleDateFormat("MMM d, yyyy HH:mm", Locale.US).format(Date(epochMs))
}

private fun isValidTransferAmountInput(value: String, allowDecimals: Boolean): Boolean {
    if (value.isEmpty()) return true
    if (value.length > 12) return false
    return if (allowDecimals) {
        value.matches(Regex("^\\d*(\\.\\d{0,2})?$"))
    } else {
        value.all { it.isDigit() }
    }
}

private fun formatTransferNumericInput(value: Double, decimals: Int): String =
    if (decimals == 0) {
        value.toLong().coerceAtLeast(1L).toString()
    } else {
        String.format(Locale.US, "%.${decimals}f", value)
    }
