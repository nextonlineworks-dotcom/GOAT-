package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.CurrencyExchange
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.BirrTapRepository
import com.example.data.SavedPayoutAccountEntity
import com.example.data.WalletTransactionEntity
import com.example.domain.BirrTapConfig
import com.example.domain.CountryRegistry
import com.example.domain.PaymentCatalog
import com.example.domain.PaymentProvider
import com.example.domain.PayoutInputType
import com.example.domain.SupportedCountry
import kotlinx.coroutines.delay
import com.example.localization.AppLanguage
import com.example.localization.LocalStrings
import com.example.ui.components.BankChannelDropdownSelector
import com.example.ui.components.CustomerServiceBankDetailsCard
import com.example.ui.components.InlineVerificationCodeBar
import com.example.ui.components.ProviderMonogramBadge
import com.example.ui.components.ReceiptScreenshotPickerBox
import com.example.ui.components.formatUsd
import com.example.ui.theme.LocalBirrTapColors
import java.util.Locale
import kotlin.math.abs

internal fun isValidAmountInput(input: String, allowDecimals: Boolean): Boolean {
    if (input.length > 10) return false
    if (!allowDecimals) return input.all { it.isDigit() }
    var dotCount = 0
    for (ch in input) {
        if (ch == '.') {
            dotCount++
            if (dotCount > 1) return false
        } else if (!ch.isDigit()) {
            return false
        }
    }
    val parts = input.split('.')
    return parts.size <= 2 && (parts.size < 2 || parts[1].length <= 2)
}

internal fun formatNumericInput(value: Double, decimalPlaces: Int): String =
    if (decimalPlaces > 0) String.format(Locale.US, "%.${decimalPlaces}f", value)
    else value.toLong().toString()

internal fun formatRecordedCurrency(amount: Double, currencyCode: String): String {
    val match = CountryRegistry.countries.firstOrNull { it.currencyCode == currencyCode }
    return match?.formatAmount(amount)
        ?: String.format(Locale.US, "%,.2f %s", amount, currencyCode)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RechargeModalSheet(
    provider: PaymentProvider,
    availableProviders: List<PaymentProvider>,
    country: SupportedCountry,
    language: AppLanguage,
    onDismiss: () -> Unit,
    onConfirm: (
        selectedProvider: PaymentProvider,
        localAmount: Double,
        transactionRef: String,
        senderName: String,
        screenshotBase64: String,
        onError: (String) -> Unit,
    ) -> Unit,
) {
    val strings = LocalStrings.current
    val extended = LocalBirrTapColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val allOptions = remember(availableProviders, provider) {
        if (availableProviders.any { it.id == provider.id }) availableProviders else listOf(provider) + availableProviders
    }
    val initialValidProvider = remember(provider.id) {
        if (PaymentCatalog.isRechargeProviderAvailable(provider.id)) provider else PaymentCatalog.defaultRechargeProvider()
    }
    var selectedProvider by remember(initialValidProvider.id) { mutableStateOf(initialValidProvider) }

    val defaultPreset = country.rechargePresetsLocal.getOrElse(0) { country.minRechargeLocal }
    val minLocal = country.minRechargeLocal

    var amountInput by remember(country.isoCode) {
        mutableStateOf(formatNumericInput(defaultPreset, country.decimalPlaces))
    }
    var transactionRef by remember { mutableStateOf("") }
    var senderName by remember { mutableStateOf("") }
    var screenshotBase64 by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var isSubmitting by remember { mutableStateOf(false) }

    val parsedAmount = amountInput.toDoubleOrNull() ?: 0.0
    val allowDecimals = country.decimalPlaces > 0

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
            Text(
                text = strings.rechargeVia(selectedProvider.localizedName(language)),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface,
            )

            // Deposit Channel Dropdown Selector: CBE active, all other banks marked "Coming Soon"
            BankChannelDropdownSelector(
                label = "Deposit Channel / Bank",
                selectedProvider = selectedProvider,
                providers = allOptions,
                language = language,
                onSelect = {
                    if (PaymentCatalog.isRechargeProviderAvailable(it.id)) {
                        selectedProvider = it
                        errorMsg = null
                    } else {
                        errorMsg = strings.rechargeOnlyCbeNotice
                    }
                },
                testTagName = "recharge_bank_dropdown",
                isProviderEnabled = { PaymentCatalog.isRechargeProviderAvailable(it.id) },
                disabledBadgeText = strings.comingSoonBadge,
            )

            // Bank Details Card: hides raw account number, provides Customer Service Telegram button
            CustomerServiceBankDetailsCard(
                provider = selectedProvider,
                language = language,
            )

            // STEP 2: Enter Amount, Mandatory TXID & Compressed Payment Receipt Screenshot
            Text(
                text = strings.rechargeStep2Title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface,
            )

            OutlinedTextField(
                value = amountInput,
                onValueChange = { v ->
                    if (isValidAmountInput(v, allowDecimals)) {
                        amountInput = v
                        errorMsg = null
                    }
                },
                label = { Text(strings.rechargeAmountLabel(country.currencyCode)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = if (allowDecimals) KeyboardType.Decimal else KeyboardType.Number,
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("recharge_amount_input"),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                country.rechargePresetsLocal.forEachIndexed { idx, amt ->
                    val label = if (country.decimalPlaces > 0) {
                        "${country.currencySymbol}${formatNumericInput(amt, 0)}"
                    } else {
                        formatNumericInput(amt, 0)
                    }
                    OutlinedButton(
                        onClick = {
                            amountInput = formatNumericInput(amt, country.decimalPlaces)
                            errorMsg = null
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("recharge_preset_$idx"),
                    ) {
                        Text(label, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                    }
                }
            }

            OutlinedTextField(
                value = transactionRef,
                onValueChange = {
                    transactionRef = it.take(42)
                    errorMsg = null
                },
                label = { Text(strings.transactionRefLabel) },
                placeholder = { Text(strings.transactionRefPlaceholder) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Characters,
                    keyboardType = KeyboardType.Ascii,
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("recharge_tx_ref_input"),
            )

            OutlinedTextField(
                value = senderName,
                onValueChange = { senderName = it.take(40) },
                label = { Text(strings.senderNameOptionalLabel) },
                placeholder = { Text(strings.senderNameOptionalPlaceholder) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("recharge_sender_name_input"),
            )

            // Payment Receipt Screenshot Upload (800x800 JPEG @ 70% Base64 via Photo Picker)
            ReceiptScreenshotPickerBox(
                title = "Payment Receipt Screenshot",
                screenshotBase64 = screenshotBase64,
                onScreenshotChanged = {
                    screenshotBase64 = it
                    errorMsg = null
                },
                testTagName = "recharge_receipt_upload_button",
            )

            // Pending Approval Summary Box
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, extended.gold.copy(alpha = 0.50f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = strings.statusPendingApproval,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = extended.goldText,
                        )
                        Text(
                            text = "+${country.formatAmount(parsedAmount)}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = extended.emeraldText,
                        )
                    }
                    Text(
                        text = "Each FT Code / Transaction ID can only be used one time. Submit now, then verify with your System Verification Code (XXXXX-XXXXX).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (errorMsg != null) {
                ErrorBanner(errorMsg.orEmpty())
            }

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
                    enabled = !isSubmitting,
                    onClick = {
                        if (isSubmitting) return@Button
                        when {
                            !PaymentCatalog.isRechargeProviderAvailable(selectedProvider.id) -> {
                                errorMsg = strings.rechargeOnlyCbeNotice
                            }
                            parsedAmount < minLocal - 0.001 -> {
                                errorMsg = strings.invalidRechargeAmountError(country.formatAmount(minLocal))
                            }
                            !PaymentCatalog.validateTransactionReference(transactionRef) -> {
                                errorMsg = strings.invalidTransactionRefError
                            }
                            else -> {
                                isSubmitting = true
                                errorMsg = null
                                onConfirm(
                                    selectedProvider,
                                    parsedAmount,
                                    transactionRef.trim(),
                                    senderName.trim(),
                                    screenshotBase64,
                                ) { errCode ->
                                    isSubmitting = false
                                    errorMsg = when (errCode) {
                                        "COMING_SOON" -> strings.rechargeOnlyCbeNotice
                                        "INVALID_TX_REF" -> strings.invalidTransactionRefError
                                        "DUPLICATE_TX_REF" -> strings.duplicateTransactionRefError
                                        else -> errCode
                                    }
                                }
                            }
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = extended.emerald,
                        contentColor = Color(0xFF002114),
                    ),
                    modifier = Modifier
                        .weight(1.5f)
                        .defaultMinSize(minHeight = 50.dp)
                        .testTag("confirm_recharge_button"),
                ) {
                    Text(strings.confirmRechargeCta, fontWeight = FontWeight.Bold)
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

/**
 * Strictly withdraws from the user's tracked country's local currency wallet.
 * Users must exchange GOAT Coins -> Local Currency first before withdrawing.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WithdrawModalSheet(
    provider: PaymentProvider,
    availableProviders: List<PaymentProvider>,
    country: SupportedCountry,
    language: AppLanguage,
    walletLocalBalance: Double,
    prefillAccount: SavedPayoutAccountEntity?,
    requireTaskForWithdraw: Boolean,
    hasCompletedTaskToday: Boolean,
    onDismiss: () -> Unit,
    onGoToExchange: () -> Unit,
    onConfirm: (
        selectedProvider: PaymentProvider,
        holderName: String,
        identifier: String,
        localAmount: Double,
        saveAccount: Boolean,
        onError: (String) -> Unit,
    ) -> Unit,
) {
    val strings = LocalStrings.current
    val extended = LocalBirrTapColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val allowedOptions = remember(availableProviders) {
        val filtered = availableProviders.filter { PaymentCatalog.isWithdrawalProviderAllowed(it.id) }
        if (filtered.isNotEmpty()) filtered else PaymentCatalog.withdrawalProviders
    }
    val initialValidWithdrawProvider = remember(provider.id, allowedOptions) {
        allowedOptions.firstOrNull { it.id == provider.id } ?: allowedOptions.first()
    }
    var selectedProvider by remember(initialValidWithdrawProvider.id) { mutableStateOf(initialValidWithdrawProvider) }

    val minLocal = country.minWithdrawalLocal
    val dailyLimitLocal = country.usdToLocal(BirrTapRepository.DAILY_WITHDRAWAL_LIMIT_USD)
    val allowDecimals = country.decimalPlaces > 0

    var accountHolder by remember(prefillAccount) { mutableStateOf(prefillAccount?.accountHolderName ?: "") }
    var accountIdentifier by remember(prefillAccount) { mutableStateOf(prefillAccount?.accountIdentifier ?: "") }
    var amountInput by remember(country.isoCode, walletLocalBalance) {
        mutableStateOf(
            if (walletLocalBalance >= minLocal) {
                formatNumericInput(walletLocalBalance, country.decimalPlaces)
            } else {
                formatNumericInput(minLocal, country.decimalPlaces)
            }
        )
    }
    var saveAccount by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val parsedAmount = amountInput.toDoubleOrNull() ?: 0.0
    val previewUsd = country.localToUsd(parsedAmount)
    val needsExchangeFirst = walletLocalBalance + 0.001 < minLocal

    val identifierLabel = when (selectedProvider.inputType) {
        PayoutInputType.BANK_ACCOUNT -> strings.bankAccountLabel
        PayoutInputType.MOBILE_PHONE -> strings.phoneNumberLabel
        PayoutInputType.EMAIL -> strings.emailAddressLabel
        PayoutInputType.CRYPTO_TRC20 -> strings.walletAddressLabel
        PayoutInputType.CARD_NUMBER -> strings.cardNumberLabel
        PayoutInputType.IBAN_OR_SWIFT -> strings.ibanSwiftLabel
    }
    val identifierKeyboard = when (selectedProvider.inputType) {
        PayoutInputType.BANK_ACCOUNT, PayoutInputType.CARD_NUMBER -> KeyboardType.Number
        PayoutInputType.MOBILE_PHONE -> KeyboardType.Phone
        PayoutInputType.EMAIL -> KeyboardType.Email
        PayoutInputType.CRYPTO_TRC20, PayoutInputType.IBAN_OR_SWIFT -> KeyboardType.Ascii
    }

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
            Text(
                text = strings.withdrawVia(selectedProvider.localizedName(language)),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
            )

            // Custom Bank Dropdown with Bank Logos (Strictly Telebirr, CBE, Dashen Bank, Coop)
            BankChannelDropdownSelector(
                label = "Payout Bank / Channel",
                selectedProvider = selectedProvider,
                providers = allowedOptions,
                language = language,
                onSelect = {
                    selectedProvider = it
                    errorMessage = null
                },
                testTagName = "withdraw_bank_dropdown",
            )

            Text(
                text = "Min: ${country.formatAmount(minLocal)} (5,000 Coins / 1,000,000 Taps)  •  Daily Limit: ${country.formatAmount(dailyLimitLocal)}  •  Payout: 0–72 hrs",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            if (requireTaskForWithdraw && !hasCompletedTaskToday) {
                ErrorBanner("Daily task prerequisite active: complete at least 1 task today before withdrawing.")
            }

            // Currency Wallet Balance Notice (No direct coin withdrawals)
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (needsExchangeFirst) MaterialTheme.colorScheme.tertiaryContainer else extended.gold.copy(alpha = 0.14f),
                border = BorderStroke(
                    1.dp,
                    if (needsExchangeFirst) MaterialTheme.colorScheme.error.copy(alpha = 0.5f) else extended.gold.copy(alpha = 0.5f),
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
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.withdrawCurrencyNotice(country.currencyCode),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "${strings.availableCashLabel(country.currencyCode)}: ${country.formatAmount(walletLocalBalance)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (needsExchangeFirst) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = onGoToExchange,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = extended.gold,
                                contentColor = Color(0xFF1A1200),
                            ),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("withdraw_sheet_go_exchange"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CurrencyExchange,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(strings.goToExchangeCta, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            OutlinedTextField(
                value = accountHolder,
                onValueChange = {
                    accountHolder = it
                    errorMessage = null
                },
                label = { Text(strings.accountHolderLabel) },
                placeholder = { Text(strings.accountHolderPlaceholder) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("withdrawal_holder_input"),
            )

            OutlinedTextField(
                value = accountIdentifier,
                onValueChange = {
                    accountIdentifier = it
                    errorMessage = null
                },
                label = { Text(identifierLabel) },
                placeholder = { Text(selectedProvider.placeholder) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = identifierKeyboard),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("withdrawal_account_input"),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = amountInput,
                    onValueChange = { v ->
                        if (isValidAmountInput(v, allowDecimals)) {
                            amountInput = v
                            errorMessage = null
                        }
                    },
                    label = { Text(strings.currencyToWithdrawLabel(country.currencyCode)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = if (allowDecimals) KeyboardType.Decimal else KeyboardType.Number,
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("withdrawal_amount_input"),
                )
                OutlinedButton(
                    onClick = {
                        amountInput = formatNumericInput(walletLocalBalance, country.decimalPlaces)
                        errorMessage = null
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 52.dp)
                        .testTag("withdrawal_max_button"),
                ) {
                    Text(strings.maxButton, fontWeight = FontWeight.Bold)
                }
            }

            // Payout Preview + 12% Tax Notice
            val previewTaxLocal = BirrTapConfig.calculateWithdrawalTax(parsedAmount)
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = extended.emeraldContainer,
                border = BorderStroke(1.dp, extended.emerald.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = strings.youWillReceiveLabel,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = country.formatAmount(parsedAmount),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = extended.emerald,
                            )
                            if (country.currencyCode != "USD") {
                                Text(
                                    text = "≈ ${formatUsd(previewUsd)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                )
                            }
                        }
                    }
                    HorizontalDivider(color = extended.emerald.copy(alpha = 0.28f))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = if (language == AppLanguage.AMHARIC) {
                                "የ12% ታክስ"
                            } else {
                                "12% Tax"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                        Text(
                            text = "= ${country.formatAmount(previewTaxLocal)}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = extended.goldText,
                        )
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(
                    checked = saveAccount,
                    onCheckedChange = { saveAccount = it },
                    colors = CheckboxDefaults.colors(checkedColor = extended.gold),
                )
                Text(
                    text = strings.saveAccountToggle,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }

            if (errorMessage != null) {
                ErrorBanner(errorMessage.orEmpty())
            }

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
                    onClick = {
                        when {
                            requireTaskForWithdraw && !hasCompletedTaskToday -> {
                                errorMessage = "Complete at least 1 daily task first to unlock withdrawals."
                            }
                            accountHolder.trim().length < 2 -> {
                                errorMessage = strings.emptyNameError
                            }
                            !PaymentCatalog.validateIdentifier(selectedProvider, accountIdentifier) -> {
                                errorMessage = when (selectedProvider.inputType) {
                                    PayoutInputType.BANK_ACCOUNT -> strings.invalidAccountError
                                    PayoutInputType.MOBILE_PHONE -> strings.invalidPhoneError
                                    PayoutInputType.EMAIL -> strings.invalidEmailError
                                    PayoutInputType.CRYPTO_TRC20 -> strings.invalidWalletError
                                    PayoutInputType.CARD_NUMBER -> strings.invalidCardError
                                    PayoutInputType.IBAN_OR_SWIFT -> strings.invalidIbanError
                                }
                            }
                            parsedAmount < minLocal - 0.001 -> {
                                errorMessage = strings.invalidCashWithdrawError(country.formatAmount(minLocal))
                            }
                            parsedAmount > walletLocalBalance + 0.001 -> {
                                errorMessage = strings.insufficientCurrencyError(country.formatAmount(walletLocalBalance))
                            }
                            else -> {
                                onConfirm(
                                    selectedProvider,
                                    accountHolder.trim(),
                                    accountIdentifier.trim(),
                                    parsedAmount,
                                    saveAccount,
                                ) { err ->
                                    errorMessage = when {
                                        err == "TASK_PREREQ_REQUIRED" -> "Complete at least 1 daily task today before withdrawing."
                                        err == "WITHDRAWAL_CHANNEL_UNSUPPORTED" -> strings.withdrawSupportedBanksNote
                                        err.startsWith("MIN_WITHDRAWAL:") -> strings.withdrawMinRequirementBody(err.removePrefix("MIN_WITHDRAWAL:"))
                                        err.startsWith("DAILY_LIMIT:") -> "Daily withdrawal limit exceeded. Remaining today: ${err.removePrefix("DAILY_LIMIT:")}"
                                        else -> err
                                    }
                                }
                            }
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = extended.gold,
                        contentColor = Color(0xFF1A1200),
                    ),
                    modifier = Modifier
                        .weight(1.4f)
                        .defaultMinSize(minHeight = 50.dp)
                        .testTag("confirm_withdrawal_button"),
                ) {
                    Text(strings.confirmWithdrawalCta, fontWeight = FontWeight.Bold)
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CountryPickerBottomSheet(
    activeCountry: SupportedCountry,
    isAutoDetected: Boolean,
    language: AppLanguage,
    onSelectCountryOverride: (String?) -> Unit,
    onDismiss: () -> Unit,
) {
    val strings = LocalStrings.current
    val extended = LocalBirrTapColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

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
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Public,
                    contentDescription = null,
                    tint = extended.gold,
                    modifier = Modifier.size(24.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = strings.selectCountryTitle,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
            }

            // Auto-Detect Option
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (isAutoDetected) extended.emeraldContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(
                    width = if (isAutoDetected) 1.5.dp else 1.dp,
                    color = if (isAutoDetected) extended.emerald else MaterialTheme.colorScheme.outlineVariant,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 52.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable {
                        onSelectCountryOverride(null)
                        onDismiss()
                    }
                    .testTag("country_auto_detect_option"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.MyLocation,
                            contentDescription = null,
                            tint = extended.emerald,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = strings.useAutoDetectCountry,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    if (isAutoDetected) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = extended.emerald,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            CountryRegistry.countries.forEach { country ->
                val isSelected = !isAutoDetected && activeCountry.isoCode == country.isoCode
                val isCurrentActive = activeCountry.isoCode == country.isoCode
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (isCurrentActive) extended.gold.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(
                        width = if (isCurrentActive) 1.5.dp else 1.dp,
                        color = if (isCurrentActive) extended.gold else MaterialTheme.colorScheme.outlineVariant,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 54.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            onSelectCountryOverride(country.isoCode)
                            onDismiss()
                        }
                        .testTag("country_option_${country.isoCode}"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = country.flagEmoji,
                                style = MaterialTheme.typography.headlineSmall,
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = country.localizedName(language),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = "${country.currencyCode}  •  1 Coin = ${country.formatRatePerCoin()}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        if (isSelected || isCurrentActive) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = extended.gold,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}

@Composable
internal fun ErrorBanner(message: String) {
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
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onTertiaryContainer,
            )
        }
    }
}

@Composable
fun WalletReceiptDialog(
    receipt: WalletTransactionEntity,
    language: AppLanguage,
    onVerifyCode: ((txId: Int, enteredCode: String, onSuccess: () -> Unit, onError: (String) -> Unit) -> Unit)? = null,
    onDismiss: () -> Unit,
) {
    val strings = LocalStrings.current
    val extended = LocalBirrTapColors.current
    val provider = PaymentCatalog.findById(receipt.providerId)

    val isPendingRecharge = receipt.type == "RECHARGE" && receipt.status == "PENDING_APPROVAL"
    val isPendingWithdrawal = receipt.type == "WITHDRAWAL" && receipt.status in listOf("PENDING", "TAX_SUBMITTED")
    val isRejected = receipt.status == "REJECTED"

    val dialogTitle = when {
        isPendingRecharge -> strings.rechargeSubmittedTitle
        isPendingWithdrawal -> "Withdrawal Submitted"
        else -> strings.transactionSuccessTitle
    }
    val subtitle = when (receipt.type) {
        "RECHARGE" -> when (receipt.status) {
            "PENDING_APPROVAL" -> "Deposit submitted! Enter your System Verification Code below to approve and credit your wallet immediately."
            "REJECTED" -> strings.depositRejectedToast
            else -> strings.rechargeSuccessSub
        }
        "WITHDRAWAL" -> when (receipt.status) {
            "PENDING" -> strings.withdrawalSubmittedSub
            "TAX_SUBMITTED" -> "12% tax proof submitted. Enter your System Verification Code to verify and approve payout."
            "APPROVED" -> "Your withdrawal has been verified and approved!"
            "REJECTED" -> "Withdrawal rejected and funds refunded to your wallet."
            else -> strings.withdrawalSubmittedSub
        }
        "EXCHANGE_SELL", "EXCHANGE_BUY" -> strings.exchangeSuccessSub
        "PURCHASE_TAPS" -> strings.tapPurchaseSuccessSub
        "LEVEL_PURCHASE" -> strings.levelPurchasedSub
        else -> strings.withdrawalSubmittedSub
    }
    val statusText = when (receipt.status) {
        "PENDING_APPROVAL" -> strings.statusPendingApproval
        "TAX_SUBMITTED" -> "Tax Submitted"
        "APPROVED" -> strings.statusApproved
        "REJECTED" -> strings.statusRejected
        "COMPLETED" -> strings.statusCompleted
        "PROCESSING" -> strings.statusProcessing
        else -> strings.statusPending
    }

    val amountSummary = buildString {
        if (receipt.localAmountDelta != 0.0) {
            val sign = if (receipt.localAmountDelta > 0) "+" else "-"
            append("$sign${formatRecordedCurrency(abs(receipt.localAmountDelta), receipt.currencyCode)}")
        }
        if (receipt.coinsDelta != 0) {
            if (isNotEmpty()) append("  /  ")
            val sign = if (receipt.coinsDelta > 0) "+" else "-"
            append("$sign${abs(receipt.coinsDelta)} ${strings.coinsUnit}")
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = when {
                    isPendingRecharge || isPendingWithdrawal -> Icons.Rounded.HourglassTop
                    isRejected -> Icons.Rounded.Cancel
                    else -> Icons.Rounded.CheckCircle
                },
                contentDescription = null,
                tint = when {
                    isPendingRecharge || isPendingWithdrawal -> extended.goldText
                    isRejected -> extended.crimsonText
                    else -> extended.emeraldText
                },
                modifier = Modifier.size(44.dp),
            )
        },
        title = {
            Text(
                text = dialogTitle,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                ReceiptLine(strings.referenceNumberLabel, receipt.referenceCode)
                ReceiptLine(strings.methodLabel, provider?.localizedName(language) ?: receipt.title)
                ReceiptLine(
                    label = if (receipt.type == "RECHARGE") strings.bankTxIdLabel else strings.recipientLabel,
                    value = receipt.accountIdentifier,
                )
                if ((isPendingRecharge || isPendingWithdrawal) && receipt.userPhone.isNotBlank()) {
                    ReceiptLine("Account Phone", receipt.userPhone)
                }
                ReceiptLine(strings.amountLabel, amountSummary)
                ReceiptLine(strings.statusLabel, statusText)

                // Inline Verification Code bar on pending Recharge or tax-submitted Withdrawal
                val canShowInlineVerify = isPendingRecharge ||
                    (receipt.type == "WITHDRAWAL" && receipt.status == "TAX_SUBMITTED" && receipt.taxRef.isNotBlank())
                if (canShowInlineVerify && onVerifyCode != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    InlineVerificationCodeBar(
                        txId = receipt.id,
                        onVerifyCode = onVerifyCode,
                        title = if (isPendingRecharge) {
                            "System Verification Code (Instant Credit)"
                        } else {
                            "System Verification Code (Approve Withdrawal)"
                        },
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = strings.localModeNotice,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(
                    containerColor = extended.gold,
                    contentColor = extended.onGold,
                ),
                modifier = Modifier.testTag("receipt_done_button"),
            ) {
                Text(strings.doneCta, fontWeight = FontWeight.Bold)
            }
        },
    )
}

@Composable
private fun ReceiptLine(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}
