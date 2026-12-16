package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.domain.SupportedCountry
import com.example.localization.LocalStrings
import com.example.ui.BirrTapUiState
import com.example.ui.LeaderboardEntry
import com.example.ui.LeaderboardFilter
import com.example.ui.components.UserAvatarCircle
import com.example.ui.components.formatWholeNumber
import com.example.ui.theme.LocalBirrTapColors
import kotlinx.coroutines.launch

@Composable
fun LeaderboardScreen(
    uiState: BirrTapUiState,
    onSelectFilter: (LeaderboardFilter) -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalStrings.current
    val extended = LocalBirrTapColors.current
    val country = uiState.activeCountry
    val visibleTopTen = uiState.leaderboard.take(10)
    val topThree = visibleTopTen.take(3)
    val restList = visibleTopTen.drop(3)
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxSize(),
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Header + Local League Badge
                item(key = "lb_header") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = strings.leaderboardTitle,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Verified,
                                    contentDescription = null,
                                    tint = extended.emerald,
                                    modifier = Modifier.size(14.dp),
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = strings.localLeagueBadge,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }

                // Filter Segmented Bar: All-Time / Weekly / Today
                item(key = "lb_filters") {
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
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            FilterPill(
                                label = strings.filterAllTime,
                                selected = uiState.leaderboardFilter == LeaderboardFilter.ALL_TIME,
                                onClick = { onSelectFilter(LeaderboardFilter.ALL_TIME) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("filter_all_time"),
                            )
                            FilterPill(
                                label = strings.filterWeekly,
                                selected = uiState.leaderboardFilter == LeaderboardFilter.WEEKLY,
                                onClick = { onSelectFilter(LeaderboardFilter.WEEKLY) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("filter_weekly"),
                            )
                            FilterPill(
                                label = strings.filterToday,
                                selected = uiState.leaderboardFilter == LeaderboardFilter.TODAY,
                                onClick = { onSelectFilter(LeaderboardFilter.TODAY) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("filter_today"),
                            )
                        }
                    }
                }

                // Top 3 Podium
                if (topThree.isNotEmpty()) {
                    item(key = "lb_podium") {
                        PodiumSection(topThree = topThree, country = country)
                    }
                }

                // Ranks #4+
                items(restList, key = { "rank_${it.rank}_${it.displayName}_${it.isCurrentUser}" }) { entry ->
                    LeaderboardRowCard(entry = entry, country = country)
                }

                item(key = "lb_spacer") {
                    Spacer(modifier = Modifier.height(6.dp))
                }
            }

            // Sticky Bottom "Your Live Rank" Bar (tap to jump directly to your rank row)
            uiState.userLeaderboardEntry?.let { userEntry ->
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    tonalElevation = 4.dp,
                    border = BorderStroke(1.dp, extended.gold.copy(alpha = 0.45f)),
                    shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            val userIdxInRest = restList.indexOfFirst { it.isCurrentUser }
                            if (userIdxInRest >= 0) {
                                // Header + Filters + Podium (if present) precede restList
                                val prefixCount = 2 + if (topThree.isNotEmpty()) 1 else 0
                                coroutineScope.launch {
                                    listState.animateScrollToItem(prefixCount + userIdxInRest)
                                }
                            } else if (topThree.any { it.isCurrentUser }) {
                                coroutineScope.launch {
                                    listState.animateScrollToItem(0)
                                }
                            }
                        }
                        .testTag("your_rank_banner"),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 82.dp, top = 14.dp, bottom = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .defaultMinSize(minWidth = 54.dp, minHeight = 44.dp)
                                .clip(RoundedCornerShape(50))
                                .background(extended.gold.copy(alpha = 0.18f))
                                .border(1.5.dp, extended.gold, RoundedCornerShape(50))
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                        ) {
                            Text(
                                text = "#${userEntry.rank}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = extended.goldText,
                                maxLines = 1,
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${strings.yourRankLabel} • ${userEntry.displayName}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            val nextAhead = uiState.nextRankAboveUser
                            val hintText = if (nextAhead != null) {
                                val diff = (nextAhead.coins - userEntry.coins).coerceAtLeast(1)
                                strings.coinsAheadToPass(diff, nextAhead.displayName)
                            } else {
                                strings.topEarnerCrownNote
                            }
                            Text(
                                text = hintText,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                color = extended.emeraldText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "${formatWholeNumber(userEntry.coins.toLong())} ${strings.coinsUnit}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = extended.goldText,
                            )
                            Text(
                                text = country.formatAmount(userEntry.coins * country.currencyPerCoin),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FilterPill(
    label: String,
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
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) Color(0xFF1A1200) else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun PodiumSection(
    topThree: List<LeaderboardEntry>,
    country: SupportedCountry,
) {
    val extended = LocalBirrTapColors.current
    val first = topThree.getOrNull(0)
    val second = topThree.getOrNull(1)
    val third = topThree.getOrNull(2)

    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        ),
        border = BorderStroke(1.dp, extended.gold.copy(alpha = 0.28f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            extended.gold.copy(alpha = 0.12f),
                            Color.Transparent,
                        )
                    )
                )
                .padding(horizontal = 12.dp, vertical = 18.dp),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (second != null) {
                PodiumColumn(
                    entry = second,
                    country = country,
                    medalColor = extended.medalSilver,
                    pedestalHeight = 56.dp,
                    avatarSize = 50.dp,
                    isFirst = false,
                    modifier = Modifier.weight(1f),
                )
            }
            if (first != null) {
                PodiumColumn(
                    entry = first,
                    country = country,
                    medalColor = extended.medalGold,
                    pedestalHeight = 76.dp,
                    avatarSize = 62.dp,
                    isFirst = true,
                    modifier = Modifier.weight(1.12f),
                )
            }
            if (third != null) {
                PodiumColumn(
                    entry = third,
                    country = country,
                    medalColor = extended.medalBronze,
                    pedestalHeight = 44.dp,
                    avatarSize = 48.dp,
                    isFirst = false,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun PodiumColumn(
    entry: LeaderboardEntry,
    country: SupportedCountry,
    medalColor: Color,
    pedestalHeight: Dp,
    avatarSize: Dp,
    isFirst: Boolean,
    modifier: Modifier = Modifier,
) {
    val strings = LocalStrings.current
    val extended = LocalBirrTapColors.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier,
    ) {
        if (isFirst) {
            Icon(
                imageVector = Icons.Rounded.EmojiEvents,
                contentDescription = null,
                tint = medalColor,
                modifier = Modifier.size(26.dp),
            )
            Spacer(modifier = Modifier.height(4.dp))
        }

        Box(
            modifier = Modifier
                .border(2.5.dp, medalColor, CircleShape)
                .padding(3.dp),
        ) {
            UserAvatarCircle(
                displayName = entry.displayName,
                colorLong = entry.avatarColorLong,
                size = avatarSize,
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = entry.displayName,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )

        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Rounded.MonetizationOn,
                contentDescription = null,
                tint = medalColor,
                modifier = Modifier.size(14.dp),
            )
            Spacer(modifier = Modifier.width(3.dp))
            Text(
                text = formatWholeNumber(entry.coins.toLong()),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.ExtraBold,
                color = medalColor,
                maxLines = 1,
            )
        }

        Text(
            text = country.formatAmount(entry.coins * country.currencyPerCoin),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = extended.emerald,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )

        Spacer(modifier = Modifier.height(6.dp))

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .height(pedestalHeight)
                .clip(RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(
                            medalColor.copy(alpha = 0.28f),
                            medalColor.copy(alpha = 0.08f),
                        )
                    )
                )
                .border(
                    width = 1.dp,
                    color = medalColor.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp),
                ),
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "#${entry.rank}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = medalColor,
                )
                if (entry.isCurrentUser) {
                    Text(
                        text = strings.youBadge,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }
    }
}

@Composable
private fun LeaderboardRowCard(
    entry: LeaderboardEntry,
    country: SupportedCountry,
) {
    val strings = LocalStrings.current
    val extended = LocalBirrTapColors.current
    val borderColor = if (entry.isCurrentUser) extended.gold else MaterialTheme.colorScheme.outlineVariant
    val bgColor = if (entry.isCurrentUser) {
        extended.gold.copy(alpha = 0.12f)
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
    }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = bgColor),
        border = BorderStroke(if (entry.isCurrentUser) 1.5.dp else 1.dp, borderColor),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "#${entry.rank}",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.ExtraBold,
                color = if (entry.isCurrentUser) extended.goldText else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                modifier = Modifier
                    .widthIn(min = 52.dp)
                    .padding(end = 6.dp),
            )
            UserAvatarCircle(
                displayName = entry.displayName,
                colorLong = entry.avatarColorLong,
                size = 42.dp,
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = entry.displayName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (entry.isCurrentUser) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = extended.gold,
                        ) {
                            Text(
                                text = strings.youBadge,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFF1A1200),
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                            )
                        }
                    }
                }
                Text(
                    text = strings.tapsCountLabel(entry.totalTaps),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.WorkspacePremium,
                        contentDescription = null,
                        tint = extended.gold,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = formatWholeNumber(entry.coins.toLong()),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                Text(
                    text = country.formatAmount(entry.coins * country.currencyPerCoin),
                    style = MaterialTheme.typography.labelSmall,
                    color = extended.emerald,
                )
            }
        }
    }
}
