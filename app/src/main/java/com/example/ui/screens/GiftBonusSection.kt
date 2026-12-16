package com.example.ui.screens

import android.content.ClipData
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.CurrencyExchange
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Outbox
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.auth.InviteGiftCodeEngine
import com.example.data.InviterAppliedOutcome
import com.example.data.UserPreferences
import com.example.data.WalletTransactionEntity
import com.example.domain.BirrTapConfig
import com.example.domain.SupportedCountry
import com.example.localization.LocalStrings
import com.example.ui.components.ReceiptImageUtils
import com.example.ui.components.guideAnchor
import com.example.ui.components.formatWholeNumber
import com.example.ui.theme.LocalBirrTapColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

private tailrec fun Context.findActivity(): android.app.Activity? = when (this) {
    is android.app.Activity -> this
    is android.content.ContextWrapper -> baseContext.findActivity()
    else -> null
}

private fun launchTextShareSheet(
    context: Context,
    subject: String,
    message: String,
): Boolean {
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, subject)
        putExtra(Intent.EXTRA_TEXT, message)
    }
    val activity = context.findActivity()
    val chooser = Intent.createChooser(sendIntent, subject).apply {
        if (activity == null) {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }
    return runCatching {
        (activity ?: context).startActivity(chooser)
        true
    }.getOrDefault(false)
}

/**
 * Copies the installed GOAT APK into a cleanly named cached file (`GOAT.apk`) exposed through
 * FileProvider so Telegram, WhatsApp, Bluetooth, and other apps can send & download the APK
 * directly inside the chat without exposing any external GitHub link.
 */
private suspend fun prepareShareableGoatApkUri(context: Context): Uri? = withContext(Dispatchers.IO) {
    runCatching {
        val sourceApkPath = context.applicationInfo.sourceDir
        if (sourceApkPath.isNullOrBlank()) return@runCatching null
        val sourceFile = File(sourceApkPath)
        if (!sourceFile.exists() || !sourceFile.canRead() || sourceFile.length() <= 0L) {
            return@runCatching null
        }

        val shareDir = File(context.cacheDir, "apk_share").apply { mkdirs() }
        val targetApk = File(shareDir, "GOAT.apk")
        val needsCopy = !targetApk.exists() ||
            targetApk.length() != sourceFile.length() ||
            targetApk.lastModified() < sourceFile.lastModified()

        if (needsCopy) {
            val tempFile = File(shareDir, "GOAT.apk.tmp")
            sourceFile.inputStream().use { input ->
                tempFile.outputStream().use { output ->
                    input.copyTo(output, bufferSize = 64 * 1024)
                }
            }
            if (targetApk.exists()) targetApk.delete()
            if (!tempFile.renameTo(targetApk)) {
                tempFile.copyTo(targetApk, overwrite = true)
                tempFile.delete()
            }
            targetApk.setLastModified(sourceFile.lastModified())
        }

        FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            targetApk,
        )
    }.getOrNull()
}

private fun launchApkWithMessageShareSheet(
    context: Context,
    apkUri: Uri,
    subject: String,
    message: String,
): Boolean {
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = "application/vnd.android.package-archive"
        putExtra(Intent.EXTRA_STREAM, apkUri)
        putExtra(Intent.EXTRA_SUBJECT, subject)
        putExtra(Intent.EXTRA_TEXT, message)
        clipData = ClipData.newRawUri("GOAT.apk", apkUri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    val activity = context.findActivity()
    val chooser = Intent.createChooser(sendIntent, subject).apply {
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        if (activity == null) {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }
    return runCatching {
        (activity ?: context).startActivity(chooser)
        true
    }.getOrDefault(false)
}

/**
 * Copies the installed GOAT.apk directly into the phone's Downloads/GOAT.apk folder
 * without requiring any storage permission (MediaStore.Downloads on Android 10+,
 * app-scoped external Downloads on Android 7-9).
 */
private suspend fun copyGoatApkToDownloads(context: Context): Boolean = withContext(Dispatchers.IO) {
    runCatching {
        val sourceApkPath = context.applicationInfo.sourceDir
        if (sourceApkPath.isNullOrBlank()) return@runCatching false
        val sourceFile = File(sourceApkPath)
        if (!sourceFile.exists() || !sourceFile.canRead() || sourceFile.length() <= 0L) {
            return@runCatching false
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val resolver = context.contentResolver
            val downloadsUri = MediaStore.Downloads.EXTERNAL_CONTENT_URI
            // Replace any previous GOAT.apk owned by this app so Downloads stays clean
            runCatching {
                resolver.delete(
                    downloadsUri,
                    "${MediaStore.Downloads.DISPLAY_NAME} = ?",
                    arrayOf("GOAT.apk"),
                )
            }
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, "GOAT.apk")
                put(MediaStore.Downloads.MIME_TYPE, "application/vnd.android.package-archive")
                put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val itemUri = resolver.insert(downloadsUri, values) ?: return@runCatching false
            try {
                resolver.openOutputStream(itemUri)?.use { output ->
                    sourceFile.inputStream().use { input ->
                        input.copyTo(output, bufferSize = 64 * 1024)
                    }
                } ?: return@runCatching false
                val doneValues = ContentValues().apply {
                    put(MediaStore.Downloads.IS_PENDING, 0)
                }
                resolver.update(itemUri, doneValues, null, null)
                true
            } catch (_: Throwable) {
                runCatching { resolver.delete(itemUri, null, null) }
                false
            }
        } else {
            val dir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
                ?: File(context.cacheDir, "apk_share")
            dir.mkdirs()
            val target = File(dir, "GOAT.apk")
            sourceFile.inputStream().use { input ->
                target.outputStream().use { output ->
                    input.copyTo(output, bufferSize = 64 * 1024)
                }
            }
            target.exists() && target.length() == sourceFile.length()
        }
    }.getOrDefault(false)
}

@Composable
private fun SingleTopicRuleCard(
    headerTitle: String,
    ruleIcon: ImageVector,
    accentColor: Color,
    ruleTitle: String,
    ruleDetail: String,
    testTagName: String,
    modifier: Modifier = Modifier,
    footerContent: (@Composable () -> Unit)? = null,
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        ),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag(testTagName),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Gavel,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = headerTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
            ) {
                Icon(
                    imageVector = ruleIcon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier
                        .padding(top = 2.dp)
                        .size(20.dp),
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = ruleTitle,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = ruleDetail,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (footerContent != null) {
                footerContent()
            }
        }
    }
}

/**
 * Recharge tab ONLY: Official Minimum Recharge Rule + Copyable Customer Service Link.
 */
@Composable
fun RechargeRuleCard(
    country: SupportedCountry,
    modifier: Modifier = Modifier,
) {
    val strings = LocalStrings.current
    val extended = LocalBirrTapColors.current
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var copiedSupportLink by remember { mutableStateOf(false) }

    LaunchedEffect(copiedSupportLink) {
        if (copiedSupportLink) {
            delay(2200)
            copiedSupportLink = false
        }
    }

    val minRechargeFormatted = country.formatAmount(country.minRechargeLocal)
    SingleTopicRuleCard(
        headerTitle = strings.rechargeRuleHeader,
        ruleIcon = Icons.Rounded.AccountBalanceWallet,
        accentColor = extended.emeraldText,
        ruleTitle = strings.rechargeRuleTitle(minRechargeFormatted),
        ruleDetail = strings.rechargeRuleDetail(minRechargeFormatted, BirrTapConfig.MIN_RECHARGE_COINS_EQUIV),
        testTagName = "wallet_recharge_rule_card",
        modifier = modifier,
        footerContent = {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, Color(0xFF229ED9).copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .guideAnchor("recharge_cs_link"),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 10.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .weight(1f)
                            .clickable { ReceiptImageUtils.openSupportTelegram(context) }
                            .padding(vertical = 8.dp),
                    ) {
                        Icon(
                            painter = androidx.compose.ui.res.painterResource(id = com.example.R.drawable.ic_telegram_support),
                            contentDescription = null,
                            tint = Color(0xFF229ED9),
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = ReceiptImageUtils.SUPPORT_TELEGRAM_URL,
                            style = MaterialTheme.typography.labelMedium,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF229ED9),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("recharge_tab_cs_link_text"),
                        )
                    }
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
                            .testTag("copy_recharge_tab_cs_link_button"),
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
        },
    )
}

/**
 * Exchange tab ONLY: Official Coin-to-Currency & Tap-Tap Exchange Rule.
 */
@Composable
fun ExchangeRuleCard(
    country: SupportedCountry,
    modifier: Modifier = Modifier,
) {
    val strings = LocalStrings.current
    val extended = LocalBirrTapColors.current
    SingleTopicRuleCard(
        headerTitle = strings.exchangeRuleHeader,
        ruleIcon = Icons.Rounded.CurrencyExchange,
        accentColor = extended.goldText,
        ruleTitle = strings.exchangeRuleTitle(country.formatRatePerCoin(), BirrTapConfig.TAPS_PER_COIN),
        ruleDetail = strings.exchangeRuleDetail(
            country.currencyCode,
            country.formatAmount(country.minTapPurchaseLocal),
            country.formatAmount(country.maxTapPurchaseLocal),
        ),
        testTagName = "wallet_exchange_rule_card",
        modifier = modifier,
    )
}

/**
 * Withdraw tab ONLY: Official Minimum Withdrawal Rule.
 */
@Composable
fun WithdrawalRuleCard(
    country: SupportedCountry,
    modifier: Modifier = Modifier,
) {
    val strings = LocalStrings.current
    val extended = LocalBirrTapColors.current
    val minWithdrawFormatted = country.formatAmount(country.minWithdrawalLocal)
    SingleTopicRuleCard(
        headerTitle = strings.withdrawalRuleHeader,
        ruleIcon = Icons.Rounded.Outbox,
        accentColor = extended.goldText,
        ruleTitle = strings.withdrawalRuleTitle(minWithdrawFormatted),
        ruleDetail = strings.withdrawalRuleDetail(
            minWithdrawFormatted,
            formatWholeNumber(BirrTapConfig.MIN_WITHDRAWAL_COINS.toLong()),
            formatWholeNumber(BirrTapConfig.MIN_WITHDRAWAL_TAPS),
            country.currencyCode,
        ),
        testTagName = "wallet_withdrawal_rule_card",
        modifier = modifier,
    )
}

/**
 * Gift tab ONLY: Official Invitation & 5-Coin Gift Bonus Rule.
 */
@Composable
fun GiftInvitationRuleCard(
    modifier: Modifier = Modifier,
) {
    val strings = LocalStrings.current
    val extended = LocalBirrTapColors.current
    SingleTopicRuleCard(
        headerTitle = strings.giftRuleHeader,
        ruleIcon = Icons.Rounded.CardGiftcard,
        accentColor = extended.goldText,
        ruleTitle = strings.giftRuleTitle(InviteGiftCodeEngine.INVITE_BONUS_COINS),
        ruleDetail = strings.giftRuleDetail(InviteGiftCodeEngine.INVITE_BONUS_COINS),
        testTagName = "wallet_gift_rule_card",
        modifier = modifier,
    )
}

/**
 * Full Gift & Bonus / Invitation Panel inside Wallet:
 * 1. Official GOAT Rules (Min Recharge, Min Withdrawal, Invitation Bonus Rule)
 * 2. Share Your APK Download Link + Personal Inviter Code (encodes your Name & Phone)
 * 3. Enter Inviter Code (Invited Friend) -> reveals Inviter Name & Phone + generates Gift Code to send back
 * 4. Redeem Gift / Bonus Box (Inviter) -> enter received Gift Code from Telegram/Social Media -> +5 GOAT Coins (1 time)
 */
@Composable
fun WalletGiftBonusPanel(
    displayName: String,
    preferences: UserPreferences,
    country: SupportedCountry,
    claimedGiftCount: Int,
    currentUserRank: Int,
    onRecordInviterCodeCopy: () -> Unit,
    onApplyInviterCode: (
        rawInviterCode: String,
        onSuccess: (InviterAppliedOutcome) -> Unit,
        onError: (String) -> Unit,
    ) -> Unit,
    onRedeemGiftCode: (
        rawGiftCode: String,
        onSuccess: (WalletTransactionEntity) -> Unit,
        onError: (String) -> Unit,
    ) -> Unit,
    onShowToast: (String, Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val strings = LocalStrings.current
    val extended = LocalBirrTapColors.current
    val coroutineScope = rememberCoroutineScope()
    var isPreparingApkShare by remember { mutableStateOf(false) }
    var showShareMethodDialog by remember { mutableStateOf(false) }

    val nextSilentCopySequence = maxOf(preferences.inviterCodeCopyCount, claimedGiftCount) + 1
    val myInviterCode = remember(
        displayName,
        preferences.registeredPhone,
        currentUserRank,
        nextSilentCopySequence,
    ) {
        InviteGiftCodeEngine.generateInviterCode(
            inviterName = displayName,
            inviterPhone = preferences.registeredPhone,
            inviterRank = currentUserRank,
            copyCount = nextSilentCopySequence,
        )
    }

    var inviterCodeInput by remember { mutableStateOf("") }
    var inviterCodeError by remember { mutableStateOf<String?>(null) }
    var isApplyingInviter by remember { mutableStateOf(false) }

    var giftCodeInput by remember { mutableStateOf("") }
    var giftCodeError by remember { mutableStateOf<String?>(null) }
    var giftSuccessMsg by remember { mutableStateOf<String?>(null) }
    var isRedeemingGift by remember { mutableStateOf(false) }

    fun mapInviterError(code: String): String = when (code) {
        "NO_ACCOUNT_PHONE" -> strings.giftErrNoAccountPhone
        "ALREADY_BOUND_INVITER" -> strings.giftErrAlreadyBoundInviter
        "SELF_INVITE_NOT_ALLOWED" -> strings.giftErrSelfInvite
        else -> strings.giftErrInvalidInviterCode
    }

    fun mapGiftError(code: String): String = when (code) {
        "NO_ACCOUNT_PHONE" -> strings.giftErrNoAccountPhone
        "GIFT_CODE_NOT_FOR_YOU" -> strings.giftErrNotForYou
        "GIFT_SELF_REFERRAL" -> strings.giftErrSelfReferral
        "GIFT_ALREADY_CLAIMED" -> strings.giftErrAlreadyClaimed
        else -> strings.giftErrInvalidGiftCode
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // 1. Gift & Invitation Rule Card (Gift tab only)
        GiftInvitationRuleCard()

        // 2. Share Invite Link (Download APK) & Personal Inviter Code Card
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            ),
            border = BorderStroke(1.5.dp, extended.gold.copy(alpha = 0.55f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("invite_share_card"),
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
                            imageVector = Icons.Rounded.Share,
                            contentDescription = null,
                            tint = extended.goldText,
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = strings.inviteShareCardTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = strings.inviteShareCardSubtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = extended.emeraldContainer,
                    ) {
                        Text(
                            text = strings.inviteBonusCoinsBadge(InviteGiftCodeEngine.INVITE_BONUS_COINS),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = extended.emeraldText,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        )
                    }
                }

                if (myInviterCode.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, extended.gold.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = strings.personalInviterCodeLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = extended.goldText,
                            )
                            Text(
                                text = myInviterCode,
                                style = MaterialTheme.typography.bodyMedium,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.testTag("my_inviter_code_text"),
                            )
                            Text(
                                text = strings.officialApkDownloadReadyNote,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = extended.emeraldText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedButton(
                            onClick = {
                                clipboard.setText(AnnotatedString(myInviterCode))
                                onRecordInviterCodeCopy()
                                onShowToast(strings.inviterCodeCopiedToast, true)
                            },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, extended.gold),
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("copy_my_inviter_code_button"),
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.copyCodeCta, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Button(
                            onClick = {
                                if (isPreparingApkShare) return@Button
                                showShareMethodDialog = true
                            },
                            enabled = !isPreparingApkShare,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = extended.gold,
                                contentColor = extended.onGold,
                            ),
                            modifier = Modifier
                                .weight(1.35f)
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("share_invite_apk_link_button"),
                        ) {
                            if (isPreparingApkShare) {
                                CircularProgressIndicator(
                                    strokeWidth = 2.dp,
                                    color = extended.onGold,
                                    modifier = Modifier.size(16.dp),
                                )
                            } else {
                                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.shareApkAndCodeCta, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            val msg = InviteGiftCodeEngine.buildInviteShareMessage(
                                inviterName = displayName,
                                inviterCode = myInviterCode,
                                useWebsiteLinkOnly = true,
                            )
                            clipboard.setText(AnnotatedString(msg))
                            onRecordInviterCodeCopy()
                            onShowToast(strings.inviterCodeCopiedToast, true)
                            launchTextShareSheet(
                                context = context,
                                subject = strings.shareApkAndCodeCta,
                                message = msg,
                            )
                        },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, extended.emerald.copy(alpha = 0.65f)),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("share_website_link_direct_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Language,
                            contentDescription = null,
                            tint = extended.emeraldText,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "${stringResource(R.string.share_website_link_title)} (${InviteGiftCodeEngine.APK_DOWNLOAD_URL})",
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.labelLarge,
                            color = extended.emeraldText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    if (showShareMethodDialog) {
                        AlertDialog(
                            onDismissRequest = { showShareMethodDialog = false },
                            title = {
                                Text(
                                    text = strings.shareApkAndCodeCta,
                                    fontWeight = FontWeight.ExtraBold,
                                )
                            },
                            text = {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text(
                                        text = stringResource(R.string.share_option_dialog_subtitle),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Button(
                                        onClick = {
                                            val msg = InviteGiftCodeEngine.buildInviteShareMessage(
                                                inviterName = displayName,
                                                inviterCode = myInviterCode,
                                                useWebsiteLinkOnly = true,
                                            )
                                            clipboard.setText(AnnotatedString(msg))
                                            onRecordInviterCodeCopy()
                                            onShowToast(strings.inviterCodeCopiedToast, true)
                                            showShareMethodDialog = false
                                            coroutineScope.launch {
                                                delay(60)
                                                launchTextShareSheet(
                                                    context = context,
                                                    subject = strings.shareApkAndCodeCta,
                                                    message = msg,
                                                )
                                            }
                                        },
                                        shape = RoundedCornerShape(14.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = extended.gold,
                                            contentColor = extended.onGold,
                                        ),
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .defaultMinSize(minHeight = 52.dp)
                                            .testTag("share_website_link_option_button"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Language,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = stringResource(R.string.share_website_link_title),
                                                fontWeight = FontWeight.ExtraBold,
                                            )
                                            Text(
                                                text = stringResource(
                                                    R.string.share_website_link_subtitle,
                                                    InviteGiftCodeEngine.APK_DOWNLOAD_URL,
                                                ),
                                                style = MaterialTheme.typography.labelSmall,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            showShareMethodDialog = false
                                            if (isPreparingApkShare) return@OutlinedButton
                                            val msg = InviteGiftCodeEngine.buildInviteShareMessage(
                                                inviterName = displayName,
                                                inviterCode = myInviterCode,
                                                useWebsiteLinkOnly = false,
                                            )
                                            clipboard.setText(AnnotatedString(msg))
                                            isPreparingApkShare = true
                                            coroutineScope.launch {
                                                try {
                                                    val apkUri = prepareShareableGoatApkUri(context)
                                                    onRecordInviterCodeCopy()
                                                    onShowToast(strings.inviterCodeCopiedToast, true)
                                                    if (apkUri != null) {
                                                        launchApkWithMessageShareSheet(
                                                            context = context,
                                                            apkUri = apkUri,
                                                            subject = strings.shareApkAndCodeCta,
                                                            message = msg,
                                                        )
                                                    } else {
                                                        launchTextShareSheet(
                                                            context = context,
                                                            subject = strings.shareApkAndCodeCta,
                                                            message = msg,
                                                        )
                                                    }
                                                } finally {
                                                    isPreparingApkShare = false
                                                }
                                            }
                                        },
                                        shape = RoundedCornerShape(14.dp),
                                        border = BorderStroke(1.dp, extended.gold.copy(alpha = 0.7f)),
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .defaultMinSize(minHeight = 52.dp)
                                            .testTag("share_installed_apk_option_button"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Share,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = stringResource(R.string.share_installed_apk_title),
                                                fontWeight = FontWeight.Bold,
                                            )
                                            Text(
                                                text = stringResource(R.string.share_installed_apk_subtitle),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                }
                            },
                            confirmButton = {},
                            dismissButton = {
                                TextButton(onClick = { showShareMethodDialog = false }) {
                                    Text(stringResource(R.string.share_option_cancel))
                                }
                            },
                        )
                    }
                } else {
                    Text(
                        text = strings.signInToGenerateInviterCodeNote,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        // 3. Invited User Section: Enter Inviter Code -> Show Inviter Name & Phone + Generate Gift Code
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            ),
            border = BorderStroke(1.dp, extended.emerald.copy(alpha = 0.5f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("enter_inviter_code_card"),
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
                            tint = extended.emeraldText,
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = strings.invitedBySomeoneTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = strings.invitedBySomeoneSubtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = extended.gold.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, extended.gold.copy(alpha = 0.55f)),
                        modifier = Modifier.testTag("inviter_one_time_only_badge"),
                    ) {
                        Text(
                            text = strings.giftOneTimeOnlyBadge,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = extended.goldText,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        )
                    }
                }

                if (preferences.hasBoundInviter) {
                    // Show Decoded Inviter Info + Generated Gift Code to share back
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = extended.emeraldContainer.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, extended.emerald),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("bound_inviter_info_box"),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = strings.inviterVerifiedBadge,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = extended.emeraldText,
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Person, contentDescription = null, tint = extended.goldText, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = strings.inviterNameLabel(preferences.boundInviterName),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.testTag("decoded_inviter_name_text"),
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Phone, contentDescription = null, tint = extended.goldText, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = strings.inviterPhoneLabel(preferences.boundInviterPhone),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.testTag("decoded_inviter_phone_text"),
                                )
                            }

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                            Text(
                                text = strings.generatedGiftCodeHeader,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = extended.goldText,
                            )
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surface,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = preferences.generatedGiftCodeForInviter,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = extended.emeraldText,
                                    modifier = Modifier
                                        .padding(10.dp)
                                        .testTag("generated_gift_code_output"),
                                )
                            }
                            Text(
                                text = strings.shareGiftCodeInstruction(
                                    preferences.boundInviterName,
                                    InviteGiftCodeEngine.INVITE_BONUS_COINS,
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        clipboard.setText(AnnotatedString(preferences.generatedGiftCodeForInviter))
                                        onShowToast(strings.giftCodeCopiedToast(preferences.boundInviterName), true)
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("copy_generated_gift_code_button"),
                                ) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(strings.copyCodeCta, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                Button(
                                    onClick = {
                                        val shareText = InviteGiftCodeEngine.buildGiftCodeShareMessage(
                                            inviterName = preferences.boundInviterName,
                                            inviteeName = displayName,
                                            giftCode = preferences.generatedGiftCodeForInviter,
                                        )
                                        launchTextShareSheet(
                                            context = context,
                                            subject = strings.sendToInviterCta,
                                            message = shareText,
                                        )
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = extended.emerald,
                                        contentColor = Color(0xFF002114),
                                    ),
                                    modifier = Modifier
                                        .weight(1.45f)
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("share_generated_gift_code_button"),
                                ) {
                                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(strings.sendToInviterCta, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = extended.gold.copy(alpha = 0.12f),
                                border = BorderStroke(1.dp, extended.gold.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("inviter_gift_one_time_locked_note"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Lock,
                                        contentDescription = strings.giftOneTimeOnlyBadge,
                                        tint = extended.goldText,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = strings.giftOneTimeLockedNote,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }
                    }
                } else if (preferences.hasUsedOneTimeGiftGeneration) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = extended.gold.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, extended.gold.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("inviter_gift_one_time_locked_banner"),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = strings.giftOneTimeOnlyBadge,
                                tint = extended.goldText,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = strings.giftOneTimeLockedNote,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                } else {
                    OutlinedTextField(
                        value = inviterCodeInput,
                        onValueChange = {
                            inviterCodeInput = InviteGiftCodeEngine.extractInviterCode(it).take(120)
                            inviterCodeError = null
                        },
                        label = { Text(strings.pasteInviterCodeLabel) },
                        placeholder = { Text("GOAT-INV-...") },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("inviter_code_input"),
                    )

                    if (inviterCodeError != null) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.ErrorOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = inviterCodeError.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                    }

                    Button(
                        onClick = {
                            if (isApplyingInviter) return@Button
                            inviterCodeError = null
                            isApplyingInviter = true
                            onApplyInviterCode(
                                inviterCodeInput,
                                { outcome ->
                                    isApplyingInviter = false
                                    inviterCodeInput = ""
                                    onShowToast(
                                        strings.inviterVerifiedToast(outcome.inviterName, outcome.inviterPhone),
                                        true,
                                    )
                                },
                                { err ->
                                    isApplyingInviter = false
                                    inviterCodeError = mapInviterError(err)
                                },
                            )
                        },
                        enabled = !isApplyingInviter && inviterCodeInput.trim().length >= 12,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = extended.emerald,
                            contentColor = Color(0xFF002114),
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 50.dp)
                            .testTag("apply_inviter_code_button"),
                    ) {
                        Icon(Icons.Rounded.CardGiftcard, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.verifyInviterGenerateGiftCta, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }

        // 4. Inviter Section: Gift / Bonus Box -> Redeem Received Gift Code for +5 GOAT Coins (One Time)
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            ),
            border = BorderStroke(1.5.dp, extended.gold.copy(alpha = 0.65f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("redeem_gift_bonus_card"),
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
                            imageVector = Icons.Rounded.CardGiftcard,
                            contentDescription = null,
                            tint = extended.goldText,
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = strings.redeemGiftBoxTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = strings.redeemGiftBoxSubtitle(InviteGiftCodeEngine.INVITE_BONUS_COINS),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    if (claimedGiftCount > 0) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = extended.gold.copy(alpha = 0.18f),
                        ) {
                            Text(
                                text = strings.claimedGiftCountBadge(claimedGiftCount),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = extended.goldText,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = giftCodeInput,
                    onValueChange = {
                        giftCodeInput = InviteGiftCodeEngine.extractGiftCode(it).take(140)
                        giftCodeError = null
                        giftSuccessMsg = null
                    },
                    label = { Text(strings.pasteGiftBonusCodeLabel) },
                    placeholder = { Text("GOAT-GIFT-...") },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("redeem_gift_code_input"),
                )

                if (giftSuccessMsg != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = extended.emeraldContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = extended.emerald,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = giftSuccessMsg.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                        }
                    }
                }

                if (giftCodeError != null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.ErrorOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = giftCodeError.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.testTag("redeem_gift_code_error"),
                        )
                    }
                }

                Button(
                    onClick = {
                        if (isRedeemingGift) return@Button
                        giftCodeError = null
                        giftSuccessMsg = null
                        isRedeemingGift = true
                        onRedeemGiftCode(
                            giftCodeInput,
                            { tx ->
                                isRedeemingGift = false
                                giftCodeInput = ""
                                val msg = strings.giftBonusClaimedToast(tx.coinsDelta, tx.accountHolderName)
                                giftSuccessMsg = msg
                                onShowToast(msg, true)
                            },
                            { err ->
                                isRedeemingGift = false
                                giftCodeError = mapGiftError(err)
                            },
                        )
                    },
                    enabled = !isRedeemingGift && giftCodeInput.trim().length >= 12,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = extended.gold,
                        contentColor = extended.onGold,
                    ),
                    contentPadding = PaddingValues(vertical = 12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 52.dp)
                        .testTag("redeem_gift_code_button"),
                ) {
                    Icon(Icons.Rounded.MonetizationOn, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = strings.claimGiftBonusCta(InviteGiftCodeEngine.INVITE_BONUS_COINS),
                        fontWeight = FontWeight.ExtraBold,
                    )
                }
            }
        }
    }
}
