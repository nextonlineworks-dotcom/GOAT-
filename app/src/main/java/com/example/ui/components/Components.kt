package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.annotation.DrawableRes
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.localization.AppLanguage
import com.example.localization.LocalStrings
import com.example.ui.theme.LocalBirrTapColors
import java.text.NumberFormat
import java.util.Locale

@Composable
fun LanguageTogglePill(
    currentLanguage: AppLanguage,
    onSelectLanguage: (AppLanguage) -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalStrings.current
    val extended = LocalBirrTapColors.current
    var expanded by remember { mutableStateOf(false) }

    Box(modifier = modifier) {
        Surface(
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(1.2.dp, extended.goldText.copy(alpha = 0.55f)),
            modifier = Modifier
                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                .clip(RoundedCornerShape(50))
                .clickable { expanded = !expanded }
                .testTag("language_toggle_pill")
                .semantics { contentDescription = strings.switchLanguageDesc },
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Language,
                    contentDescription = null,
                    tint = extended.goldText,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = currentLanguage.shortBadge,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.width(2.dp))
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = strings.languageSection,
                    tint = extended.goldText,
                    modifier = Modifier.size(18.dp),
                )
            }
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.testTag("language_dropdown_menu"),
        ) {
            AppLanguage.entries.forEach { lang ->
                val isSelected = lang == currentLanguage
                DropdownMenuItem(
                    text = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = lang.flagEmoji,
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Column(modifier = Modifier.weight(1f, fill = false)) {
                                Text(
                                    text = lang.nativeLabel,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium,
                                    color = if (isSelected) extended.goldText else MaterialTheme.colorScheme.onSurface,
                                )
                                if (lang.englishName != lang.nativeLabel) {
                                    Text(
                                        text = lang.englishName,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    },
                    trailingIcon = if (isSelected) {
                        {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = extended.goldText,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    } else {
                        null
                    },
                    onClick = {
                        onSelectLanguage(lang)
                        expanded = false
                    },
                    modifier = Modifier.testTag("select_language_${lang.code}"),
                )
            }
        }
    }
}

@Composable
fun ProviderMonogramBadge(
    shortCode: String,
    brandColor: Color,
    size: Dp = 44.dp,
    providerId: String? = null,
    dimmed: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val validId = providerId?.takeIf { BankLogoLoader.isValidProviderId(it) }
    var logoBitmap by remember(validId) {
        mutableStateOf(BankLogoLoader.getCached(validId))
    }

    LaunchedEffect(validId) {
        if (validId == null) return@LaunchedEffect
        val local = BankLogoLoader.loadLocalOrCached(context, validId)
        if (local != null) {
            logoBitmap = local
        }
        val remote = BankLogoLoader.syncFromRemoteIfNeeded(context, validId)
        if (remote != null) {
            logoBitmap = remote
        }
    }

    val shape = RoundedCornerShape(14.dp)
    val loaded = logoBitmap
    val builtInLogoRes = remember(validId) { builtInUniversalLogoRes(validId) }
    if (loaded != null) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = modifier
                .size(size)
                .clip(shape)
                .background(if (dimmed) Color(0xFFF1F1F1) else Color.White)
                .border(
                    width = 1.dp,
                    color = brandColor.copy(alpha = if (dimmed) 0.22f else 0.45f),
                    shape = shape,
                )
                .padding(3.dp),
        ) {
            Image(
                bitmap = loaded,
                contentDescription = shortCode,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(if (dimmed) 0.45f else 1f),
            )
        }
    } else if (builtInLogoRes != null) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = modifier
                .size(size)
                .clip(shape)
                .border(
                    width = 1.dp,
                    color = brandColor.copy(alpha = if (dimmed) 0.35f else 0.6f),
                    shape = shape,
                ),
        ) {
            Image(
                painter = painterResource(id = builtInLogoRes),
                contentDescription = shortCode,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(if (dimmed) 0.8f else 1f),
            )
        }
    } else {
        Box(
            contentAlignment = Alignment.Center,
            modifier = modifier
                .size(size)
                .clip(shape)
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            brandColor,
                            brandColor.copy(alpha = 0.72f),
                        )
                    )
                ),
        ) {
            Text(
                text = shortCode.take(4),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.ExtraBold,
                color = Color.White,
                maxLines = 1,
            )
        }
    }
}

@DrawableRes
private fun builtInUniversalLogoRes(providerId: String?): Int? = when (providerId) {
    "visa_mc" -> R.drawable.ic_payment_visa_mc
    "paypal" -> R.drawable.ic_payment_paypal
    "wise" -> R.drawable.ic_payment_wise
    "payoneer" -> R.drawable.ic_payment_payoneer
    "skrill" -> R.drawable.ic_payment_skrill
    "google_apple_pay" -> R.drawable.ic_payment_google_apple_pay
    "binance_pay" -> R.drawable.ic_payment_binance_pay
    "usdt" -> R.drawable.ic_payment_usdt
    "swift_wire" -> R.drawable.ic_payment_swift_wire
    else -> null
}

@Composable
fun UserAvatarCircle(
    displayName: String,
    colorLong: Long,
    size: Dp = 44.dp,
    modifier: Modifier = Modifier,
) {
    val initials = displayName
        .trim()
        .split(" ")
        .filter { it.isNotBlank() }
        .take(2)
        .joinToString("") { it.first().uppercaseChar().toString() }
        .ifEmpty { "BT" }

    val baseColor = Color(colorLong.toULong().toLong())
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(
                Brush.linearGradient(
                    colors = listOf(baseColor, baseColor.copy(alpha = 0.68f))
                )
            ),
    ) {
        Text(
            text = initials,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = Color.White,
        )
    }
}

fun formatWholeNumber(value: Long): String =
    NumberFormat.getNumberInstance(Locale.US).format(value)

fun formatEtb(amount: Double): String =
    String.format(Locale.US, "%,.0f", amount)

fun formatUsd(amount: Double): String =
    String.format(Locale.US, "$%.2f", amount)
