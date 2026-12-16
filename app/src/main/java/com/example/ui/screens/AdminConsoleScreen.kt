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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.PendingActions
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.auth.VerificationCodeEngine
import com.example.data.GeneratedCodeEntity
import com.example.data.WalletTransactionEntity
import com.example.domain.BirrTapConfig
import com.example.domain.PaymentCatalog
import com.example.ui.BirrTapUiState
import com.example.ui.components.ProviderMonogramBadge
import com.example.ui.components.ReceiptImagePreviewDialog
import com.example.ui.components.ReceiptImageUtils
import com.example.ui.theme.LocalBirrTapColors
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

private enum class AdminTab {
    CODE_GENERATOR,
    PENDING_QUEUE,
}

private val ExpiryDurationOptions: List<Pair<String, Long>> = listOf(
    "15m" to 15L,
    "1h" to 60L,
    "6h" to 360L,
    "24h" to 1_440L,
    "7d" to 10_080L,
)

@Composable
fun AdminConsoleScreen(
    uiState: BirrTapUiState,
    onGenerateCode: (
        phone: String,
        amount: String,
        reference: String,
        expiryMinutes: Long,
        onSuccess: (GeneratedCodeEntity) -> Unit,
        onError: (String) -> Unit,
    ) -> Unit,
    onApproveRecharge: (Int, (WalletTransactionEntity?) -> Unit) -> Unit,
    onRejectRecharge: (Int, (WalletTransactionEntity?) -> Unit) -> Unit,
    onApproveWithdrawal: (Int, (WalletTransactionEntity?) -> Unit) -> Unit,
    onRejectWithdrawal: (Int, (WalletTransactionEntity?) -> Unit) -> Unit,
    onToggleRequireTaskForWithdraw: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val extended = LocalBirrTapColors.current
    val clipboard = LocalClipboardManager.current

    var activeTab by remember { mutableStateOf(AdminTab.CODE_GENERATOR) }
    var phoneInput by remember { mutableStateOf("") }
    var amountInput by remember { mutableStateOf("") }
    var refInput by remember { mutableStateOf("") }
    var selectedExpiryMinutes by remember { mutableLongStateOf(60L) }
    var latestGenerated by remember { mutableStateOf<GeneratedCodeEntity?>(null) }
    var formError by remember { mutableStateOf<String?>(null) }
    var feedbackToast by remember { mutableStateOf<Pair<String, Boolean>?>(null) }
    var previewReceiptPair by remember { mutableStateOf<Pair<String, String>?>(null) }

    LaunchedEffect(feedbackToast) {
        if (feedbackToast != null) {
            delay(3_200L)
            feedbackToast = null
        }
    }

    val pendingTransactions = remember(uiState.walletTransactions) {
        uiState.walletTransactions.filter { tx ->
            (tx.type == "RECHARGE" && tx.status == "PENDING_APPROVAL") ||
                (tx.type == "WITHDRAWAL" && tx.status in listOf("PENDING", "TAX_SUBMITTED"))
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
                .widthIn(max = 660.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Admin Hero Banner
            item(key = "admin_header") {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    ),
                    border = BorderStroke(1.5.dp, extended.gold.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.AdminPanelSettings,
                                contentDescription = null,
                                tint = extended.goldText,
                                modifier = Modifier.size(28.dp),
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Admin Verification Console",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = "Verification code generator & pending receipt review queue",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        // Optional Task Prerequisite Policy Toggle
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Require Daily Task Before Withdrawal",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = "Enforce at least 1 claimed task today before cashout",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Switch(
                                checked = uiState.preferences.requireTaskForWithdraw,
                                onCheckedChange = onToggleRequireTaskForWithdraw,
                                colors = SwitchDefaults.colors(checkedTrackColor = extended.gold),
                                modifier = Modifier.testTag("admin_require_task_switch"),
                            )
                        }
                    }
                }
            }

            if (feedbackToast != null) {
                val (msg, positive) = feedbackToast!!
                item(key = "admin_feedback") {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (positive) extended.emeraldContainer else MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (positive) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(14.dp),
                        )
                    }
                }
            }

            // Tab Bar: Code Generator | Pending Queue
            item(key = "admin_tabs") {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        AdminTabButton(
                            label = "Code Generator",
                            icon = Icons.Rounded.Key,
                            selected = activeTab == AdminTab.CODE_GENERATOR,
                            onClick = { activeTab = AdminTab.CODE_GENERATOR },
                            modifier = Modifier.weight(1f).testTag("admin_tab_generator"),
                        )
                        AdminTabButton(
                            label = "Pending (${pendingTransactions.size})",
                            icon = Icons.Rounded.PendingActions,
                            selected = activeTab == AdminTab.PENDING_QUEUE,
                            onClick = { activeTab = AdminTab.PENDING_QUEUE },
                            modifier = Modifier.weight(1f).testTag("admin_tab_queue"),
                        )
                    }
                }
            }

            when (activeTab) {
                AdminTab.CODE_GENERATOR -> {
                    item(key = "generator_form") {
                        Card(
                            shape = RoundedCornerShape(22.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            ),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Text(
                                    text = "Generate Approval Code (XXXXX-XXXXX)",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                )
                                Text(
                                    text = "For Recharge, enter Phone + Recharge Amount + FT Code. For Withdrawal (12% Tax), enter Phone + Withdrawal Amount (or 12% Tax Amount) + Tax FT Code.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )

                                OutlinedTextField(
                                    value = phoneInput,
                                    onValueChange = {
                                        phoneInput = it.take(20)
                                        formError = null
                                    },
                                    label = { Text("User Phone Number (or ALL)") },
                                    placeholder = { Text("e.g., 09... / 07... or +251...") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("admin_gen_phone_input"),
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    OutlinedButton(
                                        onClick = { phoneInput = "ALL" },
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.weight(1f).defaultMinSize(minHeight = 44.dp),
                                    ) {
                                        Text("Any User (ALL)", style = MaterialTheme.typography.labelSmall)
                                    }
                                    if (uiState.preferences.registeredPhone.isNotBlank()) {
                                        OutlinedButton(
                                            onClick = { phoneInput = uiState.preferences.registeredPhone },
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.weight(1f).defaultMinSize(minHeight = 44.dp),
                                        ) {
                                            Text("Device Phone", style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                }

                                OutlinedTextField(
                                    value = amountInput,
                                    onValueChange = {
                                        if (isValidAmountInput(it, true)) {
                                            amountInput = it
                                            formError = null
                                        }
                                    },
                                    label = { Text("Exact Amount — Withdrawal / 12% Tax / Recharge (${uiState.activeCountry.currencyCode})") },
                                    placeholder = { Text("e.g., 50000, 6000, or 500") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("admin_gen_amount_input"),
                                )

                                OutlinedTextField(
                                    value = refInput,
                                    onValueChange = {
                                        refInput = it.take(42)
                                        formError = null
                                    },
                                    label = { Text("FT Code / Transaction ID (Recharge or 12% Tax)") },
                                    placeholder = { Text("e.g., FT26119ABC12") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(
                                        capitalization = KeyboardCapitalization.Characters,
                                        keyboardType = KeyboardType.Ascii,
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("admin_gen_ref_input"),
                                )

                                Text(
                                    text = "Expiry Duration",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    ExpiryDurationOptions.forEach { (label, mins) ->
                                        val isSelected = selectedExpiryMinutes == mins
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = if (isSelected) extended.gold else MaterialTheme.colorScheme.surface,
                                            border = BorderStroke(
                                                1.dp,
                                                if (isSelected) extended.gold else MaterialTheme.colorScheme.outlineVariant,
                                            ),
                                            modifier = Modifier
                                                .weight(1f)
                                                .defaultMinSize(minHeight = 44.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .clickable { selectedExpiryMinutes = mins },
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text(
                                                    text = label,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (isSelected) extended.onGold else MaterialTheme.colorScheme.onSurface,
                                                )
                                            }
                                        }
                                    }
                                }

                                if (formError != null) {
                                    ErrorBanner(formError.orEmpty())
                                }

                                Button(
                                    onClick = {
                                        formError = null
                                        onGenerateCode(
                                            phoneInput,
                                            amountInput,
                                            refInput,
                                            selectedExpiryMinutes,
                                            { generated ->
                                                latestGenerated = generated
                                                clipboard.setText(AnnotatedString(generated.code))
                                                feedbackToast = "Code ${generated.code} generated & copied!" to true
                                            },
                                            { err -> formError = err },
                                        )
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = extended.gold,
                                        contentColor = extended.onGold,
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 52.dp)
                                        .testTag("admin_generate_code_button"),
                                ) {
                                    Icon(Icons.Rounded.Key, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Generate Approval Code", fontWeight = FontWeight.ExtraBold)
                                }

                                // Highlighted Latest Code Output
                                latestGenerated?.let { gen ->
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = extended.emeraldContainer,
                                        border = BorderStroke(1.5.dp, extended.emerald),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(14.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "READY TO SEND TO USER",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                )
                                                Text(
                                                    text = gen.code,
                                                    style = MaterialTheme.typography.headlineSmall,
                                                    fontFamily = FontFamily.Monospace,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = extended.emeraldText,
                                                    modifier = Modifier.testTag("admin_generated_code_output"),
                                                )
                                                Text(
                                                    text = "Phone: ${gen.phone} • Amt: ${gen.amount} • FT/TX: ${gen.reference}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                            Button(
                                                onClick = {
                                                    clipboard.setText(AnnotatedString(gen.code))
                                                    feedbackToast = "Copied ${gen.code}" to true
                                                },
                                                shape = RoundedCornerShape(10.dp),
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = extended.emerald,
                                                    contentColor = Color(0xFF002114),
                                                ),
                                                modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                                            ) {
                                                Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy code", modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("Copy", fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Generated Codes Log
                    item(key = "generated_codes_title") {
                        Text(
                            text = "Generated Codes History (${uiState.generatedCodes.size})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }

                    if (uiState.generatedCodes.isEmpty()) {
                        item(key = "empty_codes") {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = "No verification codes generated yet.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(16.dp),
                                )
                            }
                        }
                    } else {
                        items(uiState.generatedCodes, key = { "gen_${it.id}" }) { item ->
                            val nowSec = System.currentTimeMillis() / 1_000L
                            val isUsed = item.code in uiState.usedVerificationCodes
                            val isExpired = nowSec > item.expiryTime
                            val expStr = remember(item.expiryTime) {
                                SimpleDateFormat("MMM d, HH:mm", Locale.US).format(Date(item.expiryTime * 1_000L))
                            }

                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                ),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = item.code,
                                                style = MaterialTheme.typography.titleMedium,
                                                fontFamily = FontFamily.Monospace,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = extended.goldText,
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            val (chipLabel, chipColor) = when {
                                                isUsed -> "USED" to MaterialTheme.colorScheme.onSurfaceVariant
                                                isExpired -> "EXPIRED" to extended.crimsonText
                                                else -> "ACTIVE" to extended.emeraldText
                                            }
                                            Surface(
                                                shape = RoundedCornerShape(50),
                                                color = chipColor.copy(alpha = 0.16f),
                                            ) {
                                                Text(
                                                    text = chipLabel,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = chipColor,
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = "Phone: ${item.phone} • Amt: ${item.amount} • Ref: ${item.reference}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = "Expires: $expStr",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    OutlinedButton(
                                        onClick = {
                                            clipboard.setText(AnnotatedString(item.code))
                                            feedbackToast = "Copied ${item.code}" to true
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                        modifier = Modifier.defaultMinSize(minHeight = 44.dp),
                                    ) {
                                        Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy", modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                }

                AdminTab.PENDING_QUEUE -> {
                    if (pendingTransactions.isEmpty()) {
                        item(key = "empty_queue") {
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
                                        tint = extended.emeraldText,
                                        modifier = Modifier.size(40.dp),
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = "No Pending Transactions",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(
                                        text = "All recharges and withdrawals have been reviewed.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    } else {
                        items(pendingTransactions, key = { "admin_tx_${it.id}" }) { tx ->
                            AdminPendingTxCard(
                                tx = tx,
                                onViewImage = { title, b64 -> previewReceiptPair = title to b64 },
                                onPrefillGenerator = {
                                    phoneInput = tx.userPhone.ifBlank { uiState.preferences.registeredPhone.ifBlank { "ALL" } }
                                    amountInput = VerificationCodeEngine.normalizeAmount(abs(tx.localAmountDelta))
                                    refInput = if (tx.type == "WITHDRAWAL" && tx.taxRef.isNotBlank()) {
                                        tx.taxRef
                                    } else if (tx.type == "WITHDRAWAL") {
                                        tx.referenceCode
                                    } else {
                                        tx.accountIdentifier
                                    }
                                    activeTab = AdminTab.CODE_GENERATOR
                                },
                                onApprove = {
                                    if (tx.type == "RECHARGE") {
                                        onApproveRecharge(tx.id) {
                                            if (it != null) feedbackToast = "Recharge #${tx.id} approved & credited!" to true
                                        }
                                    } else {
                                        onApproveWithdrawal(tx.id) {
                                            if (it != null) feedbackToast = "Withdrawal #${tx.id} approved!" to true
                                        }
                                    }
                                },
                                onReject = {
                                    if (tx.type == "RECHARGE") {
                                        onRejectRecharge(tx.id) {
                                            if (it != null) feedbackToast = "Recharge #${tx.id} rejected." to false
                                        }
                                    } else {
                                        onRejectWithdrawal(tx.id) {
                                            if (it != null) feedbackToast = "Withdrawal #${tx.id} rejected & wallet balance refunded!" to false
                                        }
                                    }
                                },
                            )
                        }
                    }
                }
            }

            item(key = "admin_bottom_spacer") {
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }

    previewReceiptPair?.let { (title, b64) ->
        ReceiptImagePreviewDialog(
            title = title,
            base64Image = b64,
            onDismiss = { previewReceiptPair = null },
        )
    }
}

@Composable
private fun AdminTabButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val extended = LocalBirrTapColors.current
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (selected) extended.gold else Color.Transparent,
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
                tint = if (selected) extended.onGold else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                color = if (selected) extended.onGold else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun AdminPendingTxCard(
    tx: WalletTransactionEntity,
    onViewImage: (title: String, base64: String) -> Unit,
    onPrefillGenerator: () -> Unit,
    onApprove: () -> Unit,
    onReject: () -> Unit,
) {
    val extended = LocalBirrTapColors.current
    val provider = PaymentCatalog.findById(tx.providerId)
    val isRecharge = tx.type == "RECHARGE"
    val formattedDate = remember(tx.createdAt) {
        SimpleDateFormat("MMM d, HH:mm", Locale.US).format(Date(tx.createdAt))
    }
    val receiptThumb = remember(tx.screenshotBase64) {
        ReceiptImageUtils.decodeBase64ToBitmap(tx.screenshotBase64)
    }
    val taxThumb = remember(tx.taxScreenshotBase64) {
        ReceiptImageUtils.decodeBase64ToBitmap(tx.taxScreenshotBase64)
    }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        ),
        border = BorderStroke(1.dp, extended.gold.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ProviderMonogramBadge(
                    shortCode = provider?.shortCode ?: if (isRecharge) "RCH" else "WD",
                    brandColor = provider?.brandColor ?: extended.gold,
                    size = 42.dp,
                    providerId = provider?.id ?: tx.providerId,
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = if (isRecharge) "RECHARGE" else "WITHDRAWAL",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (isRecharge) extended.emeraldText else extended.goldText,
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = extended.gold.copy(alpha = 0.16f),
                        ) {
                            Text(
                                text = tx.status.replace('_', ' '),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = extended.goldText,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                            )
                        }
                    }
                    Text(
                        text = "${tx.title} • ${tx.accountHolderName}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "Phone: ${tx.userPhone.ifBlank { "N/A" }} • $formattedDate",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(
                    text = formatRecordedCurrency(abs(tx.localAmountDelta), tx.currencyCode),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (isRecharge) extended.emeraldText else extended.goldText,
                )
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = if (isRecharge) "Bank TXID: ${tx.accountIdentifier}" else "Payout Acc: ${tx.accountIdentifier} (Order: ${tx.referenceCode})",
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                    )
                    if (!isRecharge) {
                        val taxAmt = BirrTapConfig.calculateWithdrawalTax(abs(tx.localAmountDelta))
                        Text(
                            text = "12% Tax Amount: ${formatRecordedCurrency(taxAmt, tx.currencyCode)}",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            color = extended.goldText,
                        )
                    }
                    if (tx.taxRef.isNotBlank()) {
                        Text(
                            text = "12% Tax FT Code: ${tx.taxRef}",
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            color = extended.emeraldText,
                        )
                    } else if (!isRecharge) {
                        Text(
                            text = "Awaiting user's 12% Tax FT Code submission",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            // Receipt & Tax Screenshot Previews
            if (receiptThumb != null || taxThumb != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (receiptThumb != null) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onViewImage("Payment Receipt", tx.screenshotBase64) },
                        ) {
                            Image(
                                bitmap = receiptThumb.asImageBitmap(),
                                contentDescription = "Payment Receipt",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(92.dp)
                                    .clip(RoundedCornerShape(12.dp)),
                            )
                            Text(
                                text = "Tap to zoom Receipt",
                                style = MaterialTheme.typography.labelSmall,
                                color = extended.goldText,
                                modifier = Modifier.padding(top = 4.dp),
                            )
                        }
                    }
                    if (taxThumb != null) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onViewImage("Tax Proof Receipt", tx.taxScreenshotBase64) },
                        ) {
                            Image(
                                bitmap = taxThumb.asImageBitmap(),
                                contentDescription = "Tax Proof Receipt",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(92.dp)
                                    .clip(RoundedCornerShape(12.dp)),
                            )
                            Text(
                                text = "Tap to zoom Tax Proof",
                                style = MaterialTheme.typography.labelSmall,
                                color = extended.goldText,
                                modifier = Modifier.padding(top = 4.dp),
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Quick Generate Verification Code for this transaction
            OutlinedButton(
                onClick = onPrefillGenerator,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, extended.gold),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 46.dp)
                    .testTag("admin_prefill_code_${tx.id}"),
            ) {
                Icon(Icons.Rounded.Key, contentDescription = null, tint = extended.goldText, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Generate Verification Code for This Tx",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = extended.goldText,
                )
            }

            // Manual Reject (with refund on withdraw) | Approve
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = onReject,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.5.dp, extended.crimsonText),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = extended.crimsonText),
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("admin_reject_tx_${tx.id}"),
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (isRecharge) "Reject" else "Reject & Refund",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Button(
                    onClick = onApprove,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = extended.emerald,
                        contentColor = Color(0xFF002114),
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("admin_approve_tx_${tx.id}"),
                ) {
                    Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Approve", fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}
