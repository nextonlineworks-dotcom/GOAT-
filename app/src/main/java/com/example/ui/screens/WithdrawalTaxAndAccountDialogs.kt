package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import com.example.auth.VerificationCodeEngine
import com.example.data.UserPreferences
import com.example.data.WalletTransactionEntity
import com.example.domain.BirrTapConfig
import com.example.domain.CountryRegistry
import com.example.domain.PaymentCatalog
import com.example.domain.PaymentProvider
import com.example.domain.PayoutInputType
import com.example.domain.SupportedCountry
import com.example.localization.AppLanguage
import com.example.localization.LocalStrings
import com.example.ui.components.BankChannelDropdownSelector
import com.example.ui.components.CustomerServiceBankDetailsCard
import com.example.ui.components.ProviderMonogramBadge
import com.example.ui.components.ReceiptScreenshotPickerBox
import com.example.ui.theme.LocalBirrTapColors
import kotlin.math.abs

/**
 * Displays the user's registered withdrawal bank account with masked account number (e.g. `1000 *********`).
 */
@Composable
fun RegisteredWithdrawalAccountCard(
    preferences: UserPreferences,
    language: AppLanguage,
    onEditClick: () -> Unit,
    onQuickWithdrawClick: (PaymentProvider) -> Unit,
    modifier: Modifier = Modifier,
) {
    val extended = LocalBirrTapColors.current
    val provider = remember(preferences.withdrawalProviderId) {
        PaymentCatalog.findById(preferences.withdrawalProviderId)
    }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        ),
        border = BorderStroke(1.dp, extended.emerald.copy(alpha = 0.45f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("registered_withdrawal_account_card"),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.VerifiedUser,
                        contentDescription = null,
                        tint = extended.emeraldText,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (language == AppLanguage.AMHARIC) {
                            "የተመዘገበ የማውጫ ሂሳብ"
                        } else {
                            "Registered Payout Account"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                OutlinedButton(
                    onClick = onEditClick,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 44.dp)
                        .testTag("edit_registered_withdrawal_account_button"),
                ) {
                    Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (preferences.hasRegisteredWithdrawalAccount) "Update" else "Register",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }

            val isAllowedRegisteredProvider = provider != null && PaymentCatalog.isWithdrawalProviderAllowed(provider.id)
            if (preferences.hasRegisteredWithdrawalAccount && isAllowedRegisteredProvider && provider != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ProviderMonogramBadge(
                        shortCode = provider.shortCode,
                        brandColor = provider.brandColor,
                        size = 44.dp,
                        providerId = provider.id,
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = provider.localizedName(language),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = VerificationCodeEngine.maskAccountNumber(preferences.withdrawalAccNo),
                            style = MaterialTheme.typography.bodyMedium,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.ExtraBold,
                            color = extended.goldText,
                            modifier = Modifier.testTag("masked_withdrawal_account_text"),
                        )
                        Text(
                            text = preferences.withdrawalAccName,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Button(
                    onClick = { onQuickWithdrawClick(provider) },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = extended.gold,
                        contentColor = extended.onGold,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("withdraw_to_registered_account_button"),
                ) {
                    Text(
                        text = "Withdraw to Registered Account",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold,
                    )
                }
            } else {
                Text(
                    text = "Register your Telebirr, CBE, Dashen Bank, or Coop payout account for instant pre-filled withdrawals.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RegisterWithdrawalAccountModal(
    providers: List<PaymentProvider>,
    initialProviderId: String,
    initialAccNo: String,
    initialAccName: String,
    language: AppLanguage,
    onDismiss: () -> Unit,
    onSave: (providerId: String, accountNumber: String, accountHolderName: String) -> Unit,
) {
    val strings = LocalStrings.current
    val extended = LocalBirrTapColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val initialProvider = remember(initialProviderId, providers) {
        providers.firstOrNull { it.id == initialProviderId } ?: providers.first()
    }
    var selectedProvider by remember(initialProvider) { mutableStateOf(initialProvider) }
    var accNumber by remember(initialAccNo) { mutableStateOf(initialAccNo) }
    var accHolder by remember(initialAccName) { mutableStateOf(initialAccName) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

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
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.AccountBalance,
                    contentDescription = null,
                    tint = extended.goldText,
                    modifier = Modifier.size(24.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Register Withdrawal Account",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                )
            }

            BankChannelDropdownSelector(
                label = "Payout Bank / Channel",
                selectedProvider = selectedProvider,
                providers = providers,
                language = language,
                onSelect = {
                    selectedProvider = it
                    errorMsg = null
                },
                testTagName = "register_withdrawal_bank_dropdown",
            )

            OutlinedTextField(
                value = accHolder,
                onValueChange = {
                    accHolder = it.take(48)
                    errorMsg = null
                },
                label = { Text(strings.accountHolderLabel) },
                placeholder = { Text(strings.accountHolderPlaceholder) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("register_withdrawal_name_input"),
            )

            OutlinedTextField(
                value = accNumber,
                onValueChange = {
                    accNumber = it.take(36)
                    errorMsg = null
                },
                label = { Text("Account Number / ID") },
                placeholder = { Text(selectedProvider.placeholder) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = when (selectedProvider.inputType) {
                        PayoutInputType.BANK_ACCOUNT, PayoutInputType.CARD_NUMBER -> KeyboardType.Number
                        PayoutInputType.MOBILE_PHONE -> KeyboardType.Phone
                        PayoutInputType.EMAIL -> KeyboardType.Email
                        else -> KeyboardType.Ascii
                    },
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("register_withdrawal_accno_input"),
            )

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
                    modifier = Modifier.weight(1f).defaultMinSize(minHeight = 50.dp),
                ) {
                    Text(strings.cancelCta)
                }
                Button(
                    onClick = {
                        when {
                            accHolder.trim().length < 2 -> errorMsg = strings.emptyNameError
                            !PaymentCatalog.validateIdentifier(selectedProvider, accNumber) -> {
                                errorMsg = "Enter a valid ${selectedProvider.nameEn} account identifier."
                            }
                            else -> {
                                onSave(selectedProvider.id, accNumber.trim(), accHolder.trim())
                                onDismiss()
                            }
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = extended.gold,
                        contentColor = extended.onGold,
                    ),
                    modifier = Modifier
                        .weight(1.4f)
                        .defaultMinSize(minHeight = 50.dp)
                        .testTag("save_withdrawal_account_button"),
                ) {
                    Text("Save Account", fontWeight = FontWeight.ExtraBold)
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WithdrawalTaxSubmissionModal(
    tx: WalletTransactionEntity,
    country: SupportedCountry = CountryRegistry.byIso("ET"),
    availableTaxProviders: List<PaymentProvider> = PaymentCatalog.rechargeLocalProvidersForCountry(country.isoCode),
    language: AppLanguage = AppLanguage.ENGLISH,
    onDismiss: () -> Unit,
    onSubmitTax: (
        txId: Int,
        taxRef: String,
        taxScreenshotBase64: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit,
    ) -> Unit,
) {
    val strings = LocalStrings.current
    val extended = LocalBirrTapColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val withdrawalAmount = abs(tx.localAmountDelta)
    val taxAmount = BirrTapConfig.calculateWithdrawalTax(withdrawalAmount)
    val taxProviderOptions = remember(availableTaxProviders) {
        availableTaxProviders.ifEmpty { listOf(PaymentCatalog.defaultRechargeProvider()) }
    }
    var selectedTaxProvider by remember(tx.id) {
        mutableStateOf(
            taxProviderOptions.firstOrNull { PaymentCatalog.isRechargeProviderAvailable(it.id) }
                ?: PaymentCatalog.defaultRechargeProvider()
        )
    }

    var taxRef by remember(tx.id) { mutableStateOf("") }
    var taxScreenshot by remember(tx.id) { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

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
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Gavel,
                    contentDescription = null,
                    tint = extended.goldText,
                    modifier = Modifier.size(24.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = if (language == AppLanguage.AMHARIC) {
                            "ደረጃ 1 • የ12% የወጪ ታክስ ክፍያ"
                        } else {
                            "Step 1 • Pay 12% Withdrawal Tax"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    Text(
                        text = "${tx.referenceCode} • ${formatRecordedCurrency(withdrawalAmount, tx.currencyCode)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // 12% Tax Breakdown Summary Card
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = extended.gold.copy(alpha = 0.14f),
                border = BorderStroke(1.25.dp, extended.gold.copy(alpha = 0.55f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("withdrawal_tax_summary_card"),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = if (language == AppLanguage.AMHARIC) "የወጪ ትዕዛዝ መጠን" else "Withdrawal Order Amount",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = formatRecordedCurrency(withdrawalAmount, tx.currencyCode),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    HorizontalDivider(color = extended.gold.copy(alpha = 0.25f))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = if (language == AppLanguage.AMHARIC) "የሚከፈል 12% ታክስ" else "12% Tax Amount to Pay",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = extended.goldText,
                        )
                        Text(
                            text = formatRecordedCurrency(taxAmount, tx.currencyCode),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = extended.emeraldText,
                            modifier = Modifier.testTag("withdrawal_tax_amount_value"),
                        )
                    }
                    Text(
                        text = if (language == AppLanguage.AMHARIC) {
                            "12% ታክሱን ከከፈሉ በኋላ የFT ኮድ / Transaction ID ያስገቡ — ከዚያ ወደ ማረጋገጫ ደረጃ ይሸጋገራል።"
                        } else {
                            "Pay the 12% tax using the method below and submit your FT Code / Transaction ID to move your withdrawal to the verification step."
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // Tax Payment Method Selector + Customer Service Deposit Details
            BankChannelDropdownSelector(
                label = if (language == AppLanguage.AMHARIC) "የታክስ ክፍያ ዘዴ" else "Tax Payment Method",
                selectedProvider = selectedTaxProvider,
                providers = taxProviderOptions,
                language = language,
                onSelect = { chosen ->
                    if (PaymentCatalog.isRechargeProviderAvailable(chosen.id)) {
                        selectedTaxProvider = chosen
                        errorMsg = null
                    } else {
                        errorMsg = strings.rechargeOnlyCbeNotice
                    }
                },
                testTagName = "withdrawal_tax_bank_dropdown",
                isProviderEnabled = { PaymentCatalog.isRechargeProviderAvailable(it.id) },
                disabledBadgeText = strings.comingSoonBadge,
            )

            CustomerServiceBankDetailsCard(
                provider = selectedTaxProvider,
                language = language,
            )

            OutlinedTextField(
                value = taxRef,
                onValueChange = {
                    taxRef = it.take(42)
                    errorMsg = null
                },
                label = {
                    Text(
                        if (language == AppLanguage.AMHARIC) {
                            "የታክስ FT ኮድ / Transaction ID *"
                        } else {
                            "Tax FT Code / Transaction ID *"
                        },
                    )
                },
                placeholder = { Text("e.g., FT2633189241 or TXID") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Characters,
                    keyboardType = KeyboardType.Ascii,
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("withdrawal_tax_ref_input"),
            )

            ReceiptScreenshotPickerBox(
                title = if (language == AppLanguage.AMHARIC) {
                    "የታክስ ክፍያ ደረሰኝ ፎቶ (አማራጭ)"
                } else {
                    "Tax Payment Receipt Screenshot (Optional)"
                },
                screenshotBase64 = taxScreenshot,
                onScreenshotChanged = {
                    taxScreenshot = it
                    errorMsg = null
                },
                testTagName = "withdrawal_tax_screenshot_upload",
            )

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
                    modifier = Modifier.weight(1f).defaultMinSize(minHeight = 50.dp),
                ) {
                    Text(strings.cancelCta)
                }
                Button(
                    onClick = {
                        if (!PaymentCatalog.validateTransactionReference(taxRef)) {
                            errorMsg = strings.invalidTransactionRefError
                        } else {
                            onSubmitTax(
                                tx.id,
                                taxRef.trim(),
                                taxScreenshot,
                                { onDismiss() },
                                { err ->
                                    errorMsg = when (err) {
                                        "INVALID_TX_REF" -> strings.invalidTransactionRefError
                                        "DUPLICATE_TX_REF" -> strings.duplicateTransactionRefError
                                        else -> err
                                    }
                                },
                            )
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = extended.emerald,
                        contentColor = Color(0xFF002114),
                    ),
                    modifier = Modifier
                        .weight(1.6f)
                        .defaultMinSize(minHeight = 50.dp)
                        .testTag("submit_withdrawal_tax_button"),
                ) {
                    Text(
                        text = if (language == AppLanguage.AMHARIC) {
                            "FT ኮድ ላክ እና ወደ ማረጋገጫ ቀጥል"
                        } else {
                            "Submit FT & Go to Verification"
                        },
                        fontWeight = FontWeight.ExtraBold,
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}
