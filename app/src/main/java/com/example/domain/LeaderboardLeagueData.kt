package com.example.domain

import com.example.data.LeaderboardPeerEntity
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * Top 1,000 Realistic Leaderboard roster with daily increasing income.
 *
 * Rules:
 * - 1,000 users smoothly span from 2,000,000 ETB (200,000 GOAT Coins) at #1 down to
 *   1,000 ETB (100 GOAT Coins) at #1,000 on Day 0 with a realistic exponential progression.
 * - Every ranking user's income increases daily (plus smooth intraday progress every 15 minutes),
 *   allowing natural rank movement over time while ensuring strict day-over-day growth.
 * - UI displays only the Top 10 earners (Top 3 podium + #4..#10) while tracking the full 1,000+ rank table.
 * - Any user earning strictly above the #1,000 peer enters the Top 1,000 list at their real earnings rank.
 * - Users at or below #1,000 rank after #1,000 (#1,001+, factoring in silent inviter rank + copy count).
 */
object LeaderboardLeagueData {

    const val ELITE_TOP_COUNT = 1_000

    /** Top earner starting target on Day 0: 2,000,000 ETB = 200,000 GOAT Coins (at 10 ETB per coin). */
    const val TOP_1000_CEILING_COINS = 200_000
    const val TOP_200_CEILING_COINS = TOP_1000_CEILING_COINS

    /** Top 1,000 Day 0 entry threshold: 1,000 ETB = 100 GOAT Coins (at 10 ETB per coin). */
    const val TOP_1000_FLOOR_COINS = 100
    const val TOP_200_FLOOR_COINS = TOP_1000_FLOOR_COINS

    /** 250,000 ETB / 10 ETB per coin = 25,000 GOAT Coins (elite high-earner benchmark). */
    const val MIN_ELITE_COINS_EXCLUSIVE = 25_000

    const val MILLIS_PER_DAY: Long = 86_400_000L
    const val LIVE_BUCKET_MILLIS: Long = 15L * 60L * 1000L

    // 40 distinct first names
    private val firstNames: List<String> = listOf(
        "Dawit",
        "Selamawit",
        "Bereket",
        "Tigist",
        "Yohannes",
        "Hanna",
        "Natnael",
        "Meron",
        "Rediet",
        "Abebe",
        "Rahel",
        "Elias",
        "Bethlehem",
        "Samuel",
        "Kidist",
        "Henok",
        "Mekdes",
        "Biniam",
        "Tsion",
        "Abel",
        "Hiwot",
        "Mikias",
        "Kalkidan",
        "Nahom",
        "Mahlet",
        "Eyob",
        "Saron",
        "Yonas",
        "Eyerusalem",
        "Daniel",
        "Helen",
        "Mulugeta",
        "Fikirte",
        "Robel",
        "Liya",
        "Teshome",
        "Betelhem",
        "Girma",
        "Genet",
        "Kaleb",
    )

    // 29 distinct last names (prime, 40 * 29 = 1,160 >= 1,000, gcd(3, 29) == 1 -> 1,000 unique full names)
    private val lastNames: List<String> = listOf(
        "Mekonnen",
        "Tadesse",
        "Tesfaye",
        "Hailu",
        "Alemu",
        "Girma",
        "Bekele",
        "Kebede",
        "Solomon",
        "Desta",
        "Worku",
        "Assefa",
        "Mengistu",
        "Fikadu",
        "Abera",
        "Tefera",
        "Getachew",
        "Mulatu",
        "Kassahun",
        "Negash",
        "Yilma",
        "Belay",
        "Tsegaye",
        "Hagos",
        "Gebre",
        "Sisay",
        "Demissie",
        "Tilahun",
        "Alemayehu",
    )

    private val eliteNames: List<String> = List(ELITE_TOP_COUNT) { idx ->
        val firstIdx = idx % firstNames.size // 40 distinct first names
        val batch = idx / firstNames.size    // 0..24 (< 29)
        // gcd(3, 29) == 1 ensures all 1,000 (firstName, lastName) pairs are 100% unique
        val lastIdx = (batch * 3 + firstIdx * 7) % lastNames.size
        "${firstNames[firstIdx]} ${lastNames[lastIdx]}"
    }

    private val avatarPalette: List<Long> = listOf(
        0xFF00B876L,
        0xFFE0484AL,
        0xFF009FE3L,
        0xFF8E44ADL,
        0xFFD95B16L,
        0xFF00897BL,
        0xFF1F3C88L,
        0xFFB88100L,
        0xFFC2185BL,
        0xFF2E7D32L,
        0xFF6A1B9AL,
        0xFF0277BDL,
    )

    /**
     * Smooth exponential progression from [ceilingCoins] at index 0 (#1) down to [floorCoins]
     * at index 999 (#1,000), ensuring realistic step sizes across the entire Top 1,000.
     */
    fun realisticCurveCoins(
        rankIndex: Int,
        ceilingCoins: Int,
        floorCoins: Int,
        exponent: Double,
    ): Int {
        if (rankIndex <= 0) return ceilingCoins
        if (rankIndex >= ELITE_TOP_COUNT - 1) return floorCoins
        val progress = rankIndex.toDouble() / (ELITE_TOP_COUNT - 1).toDouble()
        val decay = (1.0 - progress).pow(exponent)
        val ratio = ceilingCoins.toDouble() / floorCoins.toDouble()
        val raw = floorCoins.toDouble() * ratio.pow(decay)
        return raw.roundToInt().coerceIn(floorCoins + 1, ceilingCoins - 1)
    }

    /**
     * Generates 1,000 realistic leaderboard users spanning on Day 0:
     * - All-Time: 2,000,000 ETB (200,000 coins) down to 1,000 ETB (100 coins)
     * - Weekly: 1,200,000 ETB (120,000 coins) down to 1,000 ETB (100 coins)
     * - Today: 500,000 ETB (50,000 coins) down to 1,000 ETB (100 coins)
     */
    fun defaultElitePeers(): List<LeaderboardPeerEntity> {
        require(eliteNames.size == ELITE_TOP_COUNT)
        return eliteNames.mapIndexed { idx, name ->
            val allTimeCoins = realisticCurveCoins(
                rankIndex = idx,
                ceilingCoins = TOP_1000_CEILING_COINS,
                floorCoins = TOP_1000_FLOOR_COINS,
                exponent = 0.96,
            )
            // Distinct bijective orderings for Weekly and Today (gcd(37, 1000) == 1, gcd(61, 1000) == 1)
            val weeklyRankIdx = (idx * 37 + 19) % ELITE_TOP_COUNT
            val weeklyCoins = realisticCurveCoins(
                rankIndex = weeklyRankIdx,
                ceilingCoins = 120_000,
                floorCoins = TOP_1000_FLOOR_COINS,
                exponent = 0.98,
            )
            val todayRankIdx = (idx * 61 + 13) % ELITE_TOP_COUNT
            val todayCoins = realisticCurveCoins(
                rankIndex = todayRankIdx,
                ceilingCoins = 50_000,
                floorCoins = TOP_1000_FLOOR_COINS,
                exponent = 1.0,
            )

            LeaderboardPeerEntity(
                displayName = name,
                avatarColorLong = avatarPalette[idx % avatarPalette.size],
                allTimeCoins = allTimeCoins,
                weeklyCoins = weeklyCoins,
                todayCoins = todayCoins,
                totalTaps = allTimeCoins.toLong() * BirrTapConfig.TAPS_PER_COIN.toLong(),
            )
        }
    }

    /**
     * Deterministic per-user daily coin earning increment.
     * Every user in the 1,000-user ranking earns a realistic daily income boost proportional
     * to their tier, guaranteeing strictly increasing income day over day.
     */
    fun dailyCoinStep(
        baseCoins: Int,
        peerSeed: Int,
        filterSalt: Int,
    ): Int {
        val safeBase = baseCoins.coerceAtLeast(TOP_1000_FLOOR_COINS)
        val rateSeed = abs((peerSeed.toLong() * 1_103_515_245L) xor (filterSalt.toLong() * 1_234_567L) xor 0x5A3C9E1BL)
        val (minBps, spanBps, minDailyCoins) = when (filterSalt) {
            1 -> Triple(120, 141, 10)  // All-Time: 1.20% .. 2.60% daily growth (min +10 coins / 100 ETB/day)
            2 -> Triple(90, 111, 8)    // Weekly:   0.90% .. 2.00% daily growth (min +8 coins / 80 ETB/day)
            else -> Triple(60, 81, 6)  // Today:    0.60% .. 1.40% daily growth (min +6 coins / 60 ETB/day)
        }
        val bps = minBps + (rateSeed % spanBps).toInt()
        return maxOf(minDailyCoins, ((safeBase.toLong() * bps) / 10_000L).toInt())
    }

    /**
     * Computes live ranking coins for an elite peer combining:
     * 1. Cumulative daily income growth for every elapsed calendar day since [anchorEpochDay]
     *    (guaranteed strictly positive day-over-day for all 1,000 users).
     * 2. Progressive intraday earnings across the 96 fifteen-minute intervals of the current day.
     * 3. Subtle 15-minute live variation (bounded strictly below 1/4 of a daily step) so nearby
     *    ranks shift naturally while NEVER causing a peer's income to decrease from one day to the next.
     */
    fun liveAdjustedEliteCoins(
        baseCoins: Int,
        peerSeed: Int,
        filterSalt: Int,
        nowMillis: Long,
        anchorEpochDay: Long = (nowMillis / MILLIS_PER_DAY),
    ): Int {
        val currentEpochDay = nowMillis / MILLIS_PER_DAY
        val effectiveAnchor = if (anchorEpochDay > 0L) anchorEpochDay else currentEpochDay
        val daysElapsed = (currentEpochDay - effectiveAnchor).coerceAtLeast(0L)

        val stepPerDay = dailyCoinStep(
            baseCoins = baseCoins,
            peerSeed = peerSeed,
            filterSalt = filterSalt,
        )
        val cumulativeDailyGrowth = (stepPerDay.toLong() * daysElapsed)
            .coerceAtMost(Int.MAX_VALUE.toLong() / 2L)

        // Smooth intraday accumulation across 96 x 15-minute buckets of the current day
        val millisIntoDay = ((nowMillis % MILLIS_PER_DAY) + MILLIS_PER_DAY) % MILLIS_PER_DAY
        val bucketOfDay = (millisIntoDay / LIVE_BUCKET_MILLIS).coerceIn(0L, 95L)
        val intradayProgress = (stepPerDay.toLong() * bucketOfDay) / 96L

        // Small live variation (< stepPerDay / 4) so nearby ranks shift naturally every 15 minutes
        // without ever reversing the daily upward trend.
        val timeBucket = nowMillis / LIVE_BUCKET_MILLIS
        val hash = abs(
            (peerSeed.toLong() * 2654435761L) xor
                (timeBucket * 2246822519L) xor
                (filterSalt.toLong() * 3266489917L)
        )
        val maxJitter = (stepPerDay / 4).coerceAtLeast(1)
        val signedJitter = if (daysElapsed == 0L && baseCoins <= TOP_1000_FLOOR_COINS && bucketOfDay == 0L) {
            0L
        } else {
            ((hash % (maxJitter.toLong() * 2L + 1L)) - maxJitter.toLong())
        }

        val total = baseCoins.toLong() + cumulativeDailyGrowth + intradayProgress + signedJitter
        return total.coerceIn(TOP_1000_FLOOR_COINS.toLong(), Int.MAX_VALUE.toLong()).toInt()
    }
}
