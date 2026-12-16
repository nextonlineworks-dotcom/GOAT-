package com.example.ui.components

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.auth.VerificationCodeEngine
import com.example.domain.PaymentProvider
import com.example.localization.AppLanguage
import com.example.localization.LocalStrings
import com.example.ui.theme.LocalBirrTapColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun BankChannelDropdownSelector(
    label: String,
    selectedProvider: PaymentProvider,
    providers: List<PaymentProvider>,
    language: AppLanguage,
    onSelect: (PaymentProvider) -> Unit,
    modifier: Modifier = Modifier,
    testTagName: String = "bank_channel_dropdown",
    isProviderEnabled: (PaymentProvider) -> Boolean = { true },
    disabledBadgeText: String = "Coming Soon",
) {
    var expanded by remember { mutableStateOf(false) }

    Box(modifier = modifier.fillMaxWidth()) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 56.dp)
                .clip(RoundedCornerShape(14.dp))
                .clickable { expanded = true }
                .testTag(testTagName),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    ProviderMonogramBadge(
                        shortCode = selectedProvider.shortCode,
                        brandColor = selectedProvider.brandColor,
                        size = 38.dp,
                        providerId = selectedProvider.id,
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = selectedProvider.localizedName(language),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Icon(
                    imageVector = Icons.Rounded.ExpandMore,
                    contentDescription = label,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier
                .fillMaxWidth(0.86f)
                .heightIn(max = 320.dp),
        ) {
            providers.forEach { provider ->
                val enabled = isProviderEnabled(provider)
                DropdownMenuItem(
                    enabled = enabled,
                    text = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f),
                            ) {
                                ProviderMonogramBadge(
                                    shortCode = provider.shortCode,
                                    brandColor = if (enabled) provider.brandColor else provider.brandColor.copy(alpha = 0.45f),
                                    size = 32.dp,
                                    providerId = provider.id,
                                    dimmed = !enabled,
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = provider.localizedName(language),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (provider.id == selectedProvider.id) FontWeight.Bold else FontWeight.Medium,
                                    color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            if (!enabled) {
                                Spacer(modifier = Modifier.width(8.dp))
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                ) {
                                    Text(
                                        text = disabledBadgeText,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                    )
                                }
                            }
                        }
                    },
                    onClick = {
                        if (enabled) {
                            onSelect(provider)
                            expanded = false
                        }
                    },
                )
            }
        }
    }
}

/**
 * Displays selected bank name & logo WITHOUT exposing the bank account number directly.
 * Prompts the user to contact Customer Service via Telegram to obtain the active deposit account number.
 */
@Composable
fun CustomerServiceBankDetailsCard(
    provider: PaymentProvider,
    language: AppLanguage,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val strings = LocalStrings.current
    val extended = LocalBirrTapColors.current
    var copiedSupportLink by remember { mutableStateOf(false) }

    LaunchedEffect(copiedSupportLink) {
        if (copiedSupportLink) {
            delay(2200)
            copiedSupportLink = false
        }
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = extended.gold.copy(alpha = 0.12f),
        border = BorderStroke(1.5.dp, extended.gold.copy(alpha = 0.55f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("recharge_bank_details_cs_card"),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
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
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = if (language == AppLanguage.AMHARIC) {
                            "የተመረጠ የማስገቢያ ባንክ"
                        } else {
                            "Selected Deposit Channel"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = extended.goldText,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SupportAgent,
                        contentDescription = null,
                        tint = extended.goldText,
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = if (language == AppLanguage.AMHARIC) {
                            "የባንክ ሂሳብ ቁጥሩን ለማግኘት እባክዎ የደንበኛ አገልግሎትን ያግኙ።"
                        } else {
                            "Please contact customer service to get the account number."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, Color(0xFF229ED9).copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = ReceiptImageUtils.SUPPORT_TELEGRAM_URL,
                        style = MaterialTheme.typography.labelMedium,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF229ED9),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("customer_service_link_text"),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    OutlinedButton(
                        onClick = {
                            clipboard.setText(AnnotatedString(ReceiptImageUtils.SUPPORT_TELEGRAM_URL))
                            copiedSupportLink = true
                        },
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(
                            1.dp,
                            if (copiedSupportLink) extended.emerald else Color(0xFF229ED9).copy(alpha = 0.7f),
                        ),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("copy_customer_service_link_button"),
                    ) {
                        Icon(
                            imageVector = if (copiedSupportLink) Icons.Rounded.CheckCircle else Icons.Rounded.ContentCopy,
                            contentDescription = null,
                            tint = if (copiedSupportLink) extended.emerald else Color(0xFF229ED9),
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = if (copiedSupportLink) strings.copiedAccountToast else strings.copyAccountCta,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (copiedSupportLink) extended.emeraldText else Color(0xFF229ED9),
                        )
                    }
                }
            }

            Button(
                onClick = { ReceiptImageUtils.openSupportTelegram(context) },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF229ED9),
                    contentColor = Color.White,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("customer_service_telegram_button"),
            ) {
                Icon(
                    painter = androidx.compose.ui.res.painterResource(id = com.example.R.drawable.ic_telegram_support),
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (language == AppLanguage.AMHARIC) {
                        "የደንበኛ አገልግሎት (Telegram)"
                    } else {
                        "Customer Service (Telegram)"
                    },
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

/**
 * Zero-permission Android Photo Picker receipt uploader with automatic 800x800 JPEG @ 70% compression.
 */
@Composable
fun ReceiptScreenshotPickerBox(
    title: String,
    screenshotBase64: String,
    onScreenshotChanged: (String) -> Unit,
    modifier: Modifier = Modifier,
    testTagName: String = "receipt_upload_button",
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val extended = LocalBirrTapColors.current

    var isCompressing by remember { mutableStateOf(false) }
    var pickerError by remember { mutableStateOf<String?>(null) }

    val previewBitmap = remember(screenshotBase64) {
        ReceiptImageUtils.decodeBase64ToBitmap(screenshotBase64)
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            isCompressing = true
            pickerError = null
            scope.launch {
                val compressed = ReceiptImageUtils.compressUriToBase64Jpeg(context, uri)
                isCompressing = false
                if (compressed != null) {
                    onScreenshotChanged(compressed)
                } else {
                    pickerError = "Could not process selected image. Try another photo."
                }
            }
        }
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(
            width = 1.dp,
            color = if (screenshotBase64.isNotBlank()) extended.emerald else MaterialTheme.colorScheme.outlineVariant,
        ),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Image,
                        contentDescription = null,
                        tint = if (screenshotBase64.isNotBlank()) extended.emeraldText else extended.goldText,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                if (screenshotBase64.isNotBlank()) {
                    val approxKb = ((screenshotBase64.length * 3) / 4 / 1024).coerceAtLeast(1)
                    Text(
                        text = "${approxKb} KB JPEG",
                        style = MaterialTheme.typography.labelSmall,
                        color = extended.emeraldText,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }

            if (previewBitmap != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surface),
                ) {
                    Image(
                        bitmap = previewBitmap.asImageBitmap(),
                        contentDescription = title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxWidth().height(140.dp),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("${testTagName}_change"),
                    ) {
                        Icon(Icons.Rounded.CloudUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Change Photo")
                    }
                    OutlinedButton(
                        onClick = { onScreenshotChanged("") },
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, extended.crimsonText.copy(alpha = 0.6f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = extended.crimsonText),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("${testTagName}_remove"),
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove screenshot", modifier = Modifier.size(18.dp))
                    }
                }
            } else {
                OutlinedButton(
                    onClick = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    enabled = !isCompressing,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, extended.gold.copy(alpha = 0.65f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 52.dp)
                        .testTag(testTagName),
                ) {
                    if (isCompressing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = extended.gold,
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Compressing Receipt...")
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.CloudUpload,
                            contentDescription = null,
                            tint = extended.goldText,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Upload Receipt Screenshot (Auto-Compressed)",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = extended.goldText,
                        )
                    }
                }
            }

            if (pickerError != null) {
                Text(
                    text = pickerError.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}

/**
 * Inline offline cryptographic Verification Code bar (`XXXXX-XXXXX` + Verify CTA).
 */
@Composable
fun InlineVerificationCodeBar(
    txId: Int,
    onVerifyCode: (
        txId: Int,
        enteredCode: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit,
    ) -> Unit,
    modifier: Modifier = Modifier,
    title: String = "System Verification Code",
) {
    val extended = LocalBirrTapColors.current
    var codeInput by remember(txId) { mutableStateOf("") }
    var isVerifying by remember(txId) { mutableStateOf(false) }
    var statusError by remember(txId) { mutableStateOf<String?>(null) }
    var verifiedSuccess by remember(txId) { mutableStateOf(false) }

    fun mapCodeError(code: String): String = when (code) {
        "CODE_INVALID_FORMAT" -> "Enter a 10-character code (format XXXXX-XXXXX)."
        "CODE_ALREADY_USED" -> "This verification code has already been used."
        "CODE_EXPIRED" -> "This verification code has expired. Request a new code."
        "TAX_NOT_SUBMITTED" -> "Pay the 12% withdrawal tax and submit your FT Code first."
        "CODE_MISMATCH" -> "Invalid verification code for this transaction."
        else -> code
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (verifiedSuccess) extended.emerald else extended.gold.copy(alpha = 0.5f),
        ),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (verifiedSuccess) Icons.Rounded.CheckCircle else Icons.Rounded.Key,
                    contentDescription = null,
                    tint = if (verifiedSuccess) extended.emeraldText else extended.goldText,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }

            if (verifiedSuccess) {
                Text(
                    text = "Verified & approved!",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                    color = extended.emeraldText,
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedTextField(
                        value = codeInput,
                        onValueChange = { raw ->
                            codeInput = VerificationCodeEngine.formatCodeInput(raw)
                            statusError = null
                        },
                        placeholder = {
                            Text(
                                text = "EXP36-SIG36",
                                fontFamily = FontFamily.Monospace,
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                        ),
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Characters,
                            keyboardType = KeyboardType.Ascii,
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("verify_code_input_$txId"),
                    )
                    Button(
                        onClick = {
                            if (isVerifying) return@Button
                            statusError = null
                            isVerifying = true
                            onVerifyCode(
                                txId,
                                codeInput,
                                {
                                    isVerifying = false
                                    verifiedSuccess = true
                                },
                                { err ->
                                    isVerifying = false
                                    statusError = mapCodeError(err)
                                },
                            )
                        },
                        enabled = !isVerifying && codeInput.replace("-", "").length == 10,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = extended.emerald,
                            contentColor = Color(0xFF002114),
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 52.dp)
                            .testTag("verify_code_button_$txId"),
                    ) {
                        if (isVerifying) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = Color(0xFF002114),
                            )
                        } else {
                            Text(
                                text = "Verify",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold,
                            )
                        }
                    }
                }

                if (statusError != null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.ErrorOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(15.dp),
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = statusError.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.testTag("verify_code_error_$txId"),
                        )
                    }
                }
            }
        }
    }
}

/**
 * Universal offline Admin Verification Code card.
 * Works locally on any user's device: takes a 10-character code (`XXXXX-XXXXX`) generated by Admin
 * from (Phone Number + Amount + FT Code / Transaction Number) and automatically finds & approves
 * the matching pending Recharge or Withdrawal.
 */
@Composable
fun UniversalOfflineCodeVerifyCard(
    pendingRechargeCount: Int,
    pendingWithdrawalCount: Int,
    onVerifyAnyCode: (
        enteredCode: String,
        onSuccess: (com.example.data.WalletTransactionEntity) -> Unit,
        onError: (String) -> Unit,
    ) -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalStrings.current
    val extended = LocalBirrTapColors.current
    var codeInput by remember { mutableStateOf("") }
    var isVerifying by remember { mutableStateOf(false) }
    var statusError by remember { mutableStateOf<String?>(null) }

    fun mapUniversalError(code: String): String = when (code) {
        "CODE_INVALID_FORMAT" -> strings.adminCodeErrInvalidFormat
        "CODE_ALREADY_USED" -> strings.adminCodeErrAlreadyUsed
        "CODE_EXPIRED" -> strings.adminCodeErrExpired
        "NO_PENDING_TRANSACTIONS" -> strings.adminCodeErrNoPending
        "TAX_NOT_SUBMITTED" -> "Tap your pending withdrawal order to pay the 12% tax and submit your FT Code first."
        "CODE_MISMATCH" -> strings.adminCodeErrMismatch
        else -> code
    }

    val pendingSummary = buildList {
        if (pendingRechargeCount > 0) add("$pendingRechargeCount ${strings.walletTabRecharge}")
        if (pendingWithdrawalCount > 0) add("$pendingWithdrawalCount ${strings.walletTabWithdraw}")
    }.joinToString(" • ")

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        ),
        border = BorderStroke(1.5.dp, extended.gold.copy(alpha = 0.65f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("universal_offline_code_card"),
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Key,
                        contentDescription = null,
                        tint = extended.goldText,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = strings.approveWithAdminCodeTitle,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = strings.approveWithAdminCodeSub(pendingSummary),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = codeInput,
                    onValueChange = { raw ->
                        codeInput = VerificationCodeEngine.formatCodeInput(raw)
                        statusError = null
                    },
                    placeholder = {
                        Text(
                            text = "XXXXX-XXXXX",
                            fontFamily = FontFamily.Monospace,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                    ),
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Characters,
                        keyboardType = KeyboardType.Ascii,
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("universal_verify_code_input"),
                )
                Button(
                    onClick = {
                        if (isVerifying) return@Button
                        statusError = null
                        isVerifying = true
                        onVerifyAnyCode(
                            codeInput,
                            {
                                isVerifying = false
                                codeInput = ""
                                statusError = null
                            },
                            { err ->
                                isVerifying = false
                                statusError = mapUniversalError(err)
                            },
                        )
                    },
                    enabled = !isVerifying && codeInput.replace("-", "").length == 10,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = extended.emerald,
                        contentColor = Color(0xFF002114),
                    ),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 52.dp)
                        .testTag("universal_verify_code_button"),
                ) {
                    if (isVerifying) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = Color(0xFF002114),
                        )
                    } else {
                        Text(
                            text = strings.approveCodeCta,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold,
                        )
                    }
                }
            }

            if (statusError != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.ErrorOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(15.dp),
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = statusError.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.testTag("universal_verify_code_error"),
                    )
                }
            }
        }
    }
}

@Composable
fun ReceiptImagePreviewDialog(
    title: String,
    base64Image: String,
    onDismiss: () -> Unit,
) {
    val bitmap = remember(base64Image) { ReceiptImageUtils.decodeBase64ToBitmap(base64Image) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close preview")
                }
            }
        },
        text = {
            if (bitmap != null) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = title,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 180.dp, max = 420.dp)
                        .clip(RoundedCornerShape(14.dp)),
                )
            } else {
                Text("Receipt image unavailable.")
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) {
                Text("Close")
            }
        },
    )
}

/**
 * Floating circular Telegram Customer Support action button positioned on the right side
 * of the screen. Opens the official GOAT Telegram Customer Support channel.
 */
@Composable
fun TelegramSupportFloatingButton(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    androidx.compose.material3.FloatingActionButton(
        onClick = {
            if (onClick != null) {
                onClick()
            } else {
                ReceiptImageUtils.openSupportTelegram(context)
            }
        },
        shape = androidx.compose.foundation.shape.CircleShape,
        containerColor = Color(0xFF229ED9),
        contentColor = Color.White,
        elevation = androidx.compose.material3.FloatingActionButtonDefaults.elevation(
            defaultElevation = 8.dp,
            pressedElevation = 12.dp,
        ),
        modifier = modifier
            .size(56.dp)
            .testTag("floating_telegram_support_button"),
    ) {
        Icon(
            painter = androidx.compose.ui.res.painterResource(id = com.example.R.drawable.ic_telegram_support),
            contentDescription = "Customer Support on Telegram",
            tint = Color.White,
            modifier = Modifier.size(28.dp),
        )
    }
}

