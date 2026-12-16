package com.example.domain

import androidx.compose.ui.graphics.Color
import com.example.localization.AppLanguage

/**
 * GOAT Account Levels:
 * - Level 0 (Starter) is free and active by default (50 Taps = 1 Coin).
 * - Levels 1..10 (GOAT 1 .. GOAT 10) are pure account upgrades purchased using Local Currency
 *   (ETB base: 1,000 .. 200,000 ETB) that multiply Tap-Tap coin yield from 2x up to 100x per 50 taps.
 * - Levels do NOT contain tasks; tasks live strictly on the Tasks page.
 */
data class VipLevelSpec(
    val level: Int,
    val nameEn: String,
    val nameAm: String,
    val badgeColor: Color,
    val priceEtbBase: Double,
    val coinsPer50Taps: Int,
    val rewardMultiplier: Double,
    val dailySpinsAllowance: Int,
    val perkEn: String,
    val perkAm: String,
) {
    val tapMultiplierLabel: String
        get() = "${coinsPer50Taps}x"

    val accountTitle: String
        get() = if (level == 0) "Starter" else "GOAT $level"

    fun priceLocal(country: SupportedCountry): Double =
        (priceEtbBase / 10.0) * country.currencyPerCoin

    fun localizedName(lang: AppLanguage): String = if (lang == AppLanguage.AMHARIC) nameAm else nameEn
    fun localizedPerk(lang: AppLanguage): String = if (lang == AppLanguage.AMHARIC) perkAm else perkEn
}

enum class DailyMissionType {
    DAILY_TAPS,
    PLAY_GAME,
    EXCHANGE_COINS,
}

data class DailyTaskSpec(
    val id: String,
    val type: DailyMissionType,
    val titleEn: String,
    val titleAm: String,
    val descEn: String,
    val descAm: String,
    val baseCoins: Int,
    val targetValue: Int,
) {
    fun title(lang: AppLanguage): String = if (lang == AppLanguage.AMHARIC) titleAm else titleEn
    fun description(lang: AppLanguage): String = if (lang == AppLanguage.AMHARIC) descAm else descEn
}

object LevelCatalog {
    val levels: List<VipLevelSpec> = listOf(
        VipLevelSpec(
            level = 0,
            nameEn = "Starter",
            nameAm = "ጀማሪ",
            badgeColor = Color(0xFF78909C),
            priceEtbBase = 0.0,
            coinsPer50Taps = 1,
            rewardMultiplier = 1.0,
            dailySpinsAllowance = 5,
            perkEn = "1x Tap-Tap • 200 Taps = 1 Coin • Free Starter Account",
            perkAm = "1x ታፕ-ታፕ • 200 ንክኪ = 1 ሳንቲም • ነፃ ጀማሪ አካውንት",
        ),
        VipLevelSpec(
            level = 1,
            nameEn = "GOAT 1",
            nameAm = "GOAT 1",
            badgeColor = Color(0xFFCD7F32),
            priceEtbBase = 1_000.0,
            coinsPer50Taps = 2,
            rewardMultiplier = 1.25,
            dailySpinsAllowance = 7,
            perkEn = "2x Tap-Tap • 200 Taps = 2 Coins",
            perkAm = "2x ታፕ-ታፕ • 200 ንክኪ = 2 ሳንቲም",
        ),
        VipLevelSpec(
            level = 2,
            nameEn = "GOAT 2",
            nameAm = "GOAT 2",
            badgeColor = Color(0xFFB0BEC5),
            priceEtbBase = 3_500.0,
            coinsPer50Taps = 4,
            rewardMultiplier = 1.5,
            dailySpinsAllowance = 9,
            perkEn = "4x Tap-Tap • 200 Taps = 4 Coins",
            perkAm = "4x ታፕ-ታፕ • 200 ንክኪ = 4 ሳንቲም",
        ),
        VipLevelSpec(
            level = 3,
            nameEn = "GOAT 3",
            nameAm = "GOAT 3",
            badgeColor = Color(0xFFF5B700),
            priceEtbBase = 7_000.0,
            coinsPer50Taps = 6,
            rewardMultiplier = 1.75,
            dailySpinsAllowance = 11,
            perkEn = "6x Tap-Tap • 200 Taps = 6 Coins",
            perkAm = "6x ታፕ-ታፕ • 200 ንክኪ = 6 ሳንቲም",
        ),
        VipLevelSpec(
            level = 4,
            nameEn = "GOAT 4",
            nameAm = "GOAT 4",
            badgeColor = Color(0xFF00B876),
            priceEtbBase = 15_000.0,
            coinsPer50Taps = 10,
            rewardMultiplier = 2.0,
            dailySpinsAllowance = 13,
            perkEn = "10x Tap-Tap • 200 Taps = 10 Coins",
            perkAm = "10x ታፕ-ታፕ • 200 ንክኪ = 10 ሳንቲም",
        ),
        VipLevelSpec(
            level = 5,
            nameEn = "GOAT 5",
            nameAm = "GOAT 5",
            badgeColor = Color(0xFF009FE3),
            priceEtbBase = 25_000.0,
            coinsPer50Taps = 15,
            rewardMultiplier = 2.25,
            dailySpinsAllowance = 15,
            perkEn = "15x Tap-Tap • 200 Taps = 15 Coins",
            perkAm = "15x ታፕ-ታፕ • 200 ንክኪ = 15 ሳንቲም",
        ),
        VipLevelSpec(
            level = 6,
            nameEn = "GOAT 6",
            nameAm = "GOAT 6",
            badgeColor = Color(0xFFE0484A),
            priceEtbBase = 50_000.0,
            coinsPer50Taps = 25,
            rewardMultiplier = 2.5,
            dailySpinsAllowance = 18,
            perkEn = "25x Tap-Tap • 200 Taps = 25 Coins",
            perkAm = "25x ታፕ-ታፕ • 200 ንክኪ = 25 ሳንቲም",
        ),
        VipLevelSpec(
            level = 7,
            nameEn = "GOAT 7",
            nameAm = "GOAT 7",
            badgeColor = Color(0xFF9C27B0),
            priceEtbBase = 75_000.0,
            coinsPer50Taps = 35,
            rewardMultiplier = 2.75,
            dailySpinsAllowance = 20,
            perkEn = "35x Tap-Tap • 200 Taps = 35 Coins",
            perkAm = "35x ታፕ-ታፕ • 200 ንክኪ = 35 ሳንቲም",
        ),
        VipLevelSpec(
            level = 8,
            nameEn = "GOAT 8",
            nameAm = "GOAT 8",
            badgeColor = Color(0xFF26A69A),
            priceEtbBase = 100_000.0,
            coinsPer50Taps = 50,
            rewardMultiplier = 3.0,
            dailySpinsAllowance = 24,
            perkEn = "50x Tap-Tap • 200 Taps = 50 Coins",
            perkAm = "50x ታፕ-ታፕ • 200 ንክኪ = 50 ሳንቲም",
        ),
        VipLevelSpec(
            level = 9,
            nameEn = "GOAT 9",
            nameAm = "GOAT 9",
            badgeColor = Color(0xFF42A5F5),
            priceEtbBase = 150_000.0,
            coinsPer50Taps = 70,
            rewardMultiplier = 3.5,
            dailySpinsAllowance = 28,
            perkEn = "70x Tap-Tap • 200 Taps = 70 Coins",
            perkAm = "70x ታፕ-ታፕ • 200 ንክኪ = 70 ሳንቲም",
        ),
        VipLevelSpec(
            level = 10,
            nameEn = "GOAT 10",
            nameAm = "GOAT 10",
            badgeColor = Color(0xFFFFB300),
            priceEtbBase = 200_000.0,
            coinsPer50Taps = 100,
            rewardMultiplier = 4.0,
            dailySpinsAllowance = 35,
            perkEn = "100x Tap-Tap • 200 Taps = 100 Coins",
            perkAm = "100x ታፕ-ታፕ • 200 ንክኪ = 100 ሳንቲም",
        ),
    )

    fun forLevel(level: Int): VipLevelSpec =
        levels.firstOrNull { it.level == level } ?: levels.first()

    // Balanced 7-day check-in streak rewards (Coins)
    val dailyCheckInRewards: List<Int> = listOf(1, 1, 2, 2, 3, 4, 5)

    // Reasonable Tap Milestone & Activity Tasks anchored at 10,000 Taps = +5 Bonus Coins
    val dailyTasks: List<DailyTaskSpec> = listOf(
        DailyTaskSpec(
            id = "daily_taps_2000",
            type = DailyMissionType.DAILY_TAPS,
            titleEn = "Reach 2,000 Taps",
            titleAm = "2,000 ንክኪ ይድረሱ",
            descEn = "Reach 2,000 taps today to claim 1 bonus coin",
            descAm = "1 ተጨማሪ ሳንቲም ለማግኘት ዛሬ 2,000 ንክኪ ይድረሱ",
            baseCoins = 1,
            targetValue = 2_000,
        ),
        DailyTaskSpec(
            id = "daily_taps_5000",
            type = DailyMissionType.DAILY_TAPS,
            titleEn = "Reach 5,000 Taps",
            titleAm = "5,000 ንክኪ ይድረሱ",
            descEn = "Reach 5,000 taps today to claim 2 bonus coins",
            descAm = "2 ተጨማሪ ሳንቲም ለማግኘት ዛሬ 5,000 ንክኪ ይድረሱ",
            baseCoins = 2,
            targetValue = 5_000,
        ),
        DailyTaskSpec(
            id = "daily_taps_10000",
            type = DailyMissionType.DAILY_TAPS,
            titleEn = "Reach 10,000 Taps",
            titleAm = "10,000 ንክኪ ይድረሱ",
            descEn = "Reach 10,000 taps today to claim 5 bonus coins",
            descAm = "5 ተጨማሪ ሳንቲም ለማግኘት ዛሬ 10,000 ንክኪ ይድረሱ",
            baseCoins = 5,
            targetValue = 10_000,
        ),
        DailyTaskSpec(
            id = "daily_taps_25000",
            type = DailyMissionType.DAILY_TAPS,
            titleEn = "Reach 25,000 Taps",
            titleAm = "25,000 ንክኪ ይድረሱ",
            descEn = "Reach 25,000 taps today to claim 12 bonus coins",
            descAm = "12 ተጨማሪ ሳንቲም ለማግኘት ዛሬ 25,000 ንክኪ ይድረሱ",
            baseCoins = 12,
            targetValue = 25_000,
        ),
        DailyTaskSpec(
            id = "daily_taps_50000",
            type = DailyMissionType.DAILY_TAPS,
            titleEn = "Reach 50,000 Taps",
            titleAm = "50,000 ንክኪ ይድረሱ",
            descEn = "Reach 50,000 taps today to claim 25 bonus coins",
            descAm = "25 ተጨማሪ ሳንቲም ለማግኘት ዛሬ 50,000 ንክኪ ይድረሱ",
            baseCoins = 25,
            targetValue = 50_000,
        ),
        DailyTaskSpec(
            id = "daily_taps_100000",
            type = DailyMissionType.DAILY_TAPS,
            titleEn = "Reach 100,000 Taps",
            titleAm = "100,000 ንክኪ ይድረሱ",
            descEn = "Reach 100,000 taps today to claim 50 bonus coins",
            descAm = "50 ተጨማሪ ሳንቲም ለማግኘት ዛሬ 100,000 ንክኪ ይድረሱ",
            baseCoins = 50,
            targetValue = 100_000,
        ),
        DailyTaskSpec(
            id = "daily_play_games_5",
            type = DailyMissionType.PLAY_GAME,
            titleEn = "Play 5 Mini-Game Rounds",
            titleAm = "5 ዙር ጨዋታ ይጫወቱ",
            descEn = "Complete 5 rounds of Fortune Bet Wheel today",
            descAm = "ዛሬ የዕድል ውርርድ መንኮራኩር 5 ዙር ይጫወቱ",
            baseCoins = 2,
            targetValue = 5,
        ),
        DailyTaskSpec(
            id = "daily_exchange_1",
            type = DailyMissionType.EXCHANGE_COINS,
            titleEn = "Complete 1 Wallet Exchange",
            titleAm = "1 የቦርሳ ምንዛሪ ያጠናቅቁ",
            descEn = "Exchange GOAT Coins with local currency in Wallet today",
            descAm = "ዛሬ በቦርሳ ውስጥ የGOAT ሳንቲም ከአገርዎ ገንዘብ ጋር ይቀይሩ",
            baseCoins = 2,
            targetValue = 1,
        ),
    )
}
