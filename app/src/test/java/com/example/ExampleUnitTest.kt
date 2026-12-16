package com.example

import com.example.auth.GiftBonusVerifyResult
import com.example.auth.InviteGiftCodeEngine
import com.example.auth.InviterCodeDecodeResult
import com.example.auth.PasswordSecurity
import com.example.auth.VerificationCodeEngine
import com.example.auth.VerificationResult
import com.example.domain.BirrTapConfig
import com.example.domain.CountryRegistry
import com.example.domain.LeaderboardLeagueData
import com.example.domain.LevelCatalog
import com.example.domain.PaymentCatalog
import com.example.localization.AppLanguage
import com.example.localization.stringsFor
import com.example.ui.components.BankLogoLoader
import com.example.ui.components.GoatGuideScreenshotLoader
import com.example.ui.components.GuideScreenShotKey
import com.example.update.AppUpdateChecker
import com.example.update.InAppUpdateInstaller
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun verificationCodeEngine_roundTripAndReplayProtection() {
        val now = 1_800_000_000L
        val generated = VerificationCodeEngine.generateCode(
            phone = "+251 926 193 920",
            amount = "500.00",
            reference = "TX-998877",
            expiryMinutesFromNow = 60,
            nowSeconds = now,
        )
        assertEquals(11, generated.code.length)
        assertEquals('-', generated.code[5])

        val valid = VerificationCodeEngine.verifyCode(
            enteredCode = generated.code,
            userPhone = "0926193920",
            amount = 500.0,
            reference = "tx-998877",
            usedCodes = emptySet(),
            nowSeconds = now + 60,
        )
        assertTrue(valid is VerificationResult.Valid)

        val replay = VerificationCodeEngine.verifyCode(
            enteredCode = generated.code,
            userPhone = "0926193920",
            amount = 500.0,
            reference = "tx-998877",
            usedCodes = setOf(generated.code),
            nowSeconds = now + 60,
        )
        assertEquals(VerificationResult.AlreadyUsed, replay)

        val expired = VerificationCodeEngine.verifyCode(
            enteredCode = generated.code,
            userPhone = "0926193920",
            amount = 500.0,
            reference = "tx-998877",
            usedCodes = emptySet(),
            nowSeconds = now + 7_200,
        )
        assertEquals(VerificationResult.Expired, expired)
    }

    @Test
    fun verificationCodeEngine_crossDeviceLocalApprovalForRechargeAndWithdraw() {
        val now = 1_800_000_000L

        // 1. Admin on Device A generates code for a user's Recharge using Phone + Amount + FT Code (with dashes/spaces)
        val rechargeCode = VerificationCodeEngine.generateCode(
            phone = "+251 911 223 344",
            amount = "1,500",
            reference = "FT-26119-ABC12",
            expiryMinutesFromNow = 60,
            nowSeconds = now,
        )
        // User on Device B has local phone "0911223344" and FT code "FT26119ABC12"
        val rechargeResult = VerificationCodeEngine.verifyCodeForCandidates(
            enteredCode = rechargeCode.code,
            candidatePhones = listOf("0911223344"),
            amount = 1500.0,
            candidateReferences = listOf("FT26119ABC12", "RCH-CBE-991122"),
            usedCodes = emptySet(),
            nowSeconds = now + 90,
        )
        assertTrue(rechargeResult is VerificationResult.Valid)

        // Wrong user's device phone must NOT approve the code
        val wrongPhoneResult = VerificationCodeEngine.verifyCodeForCandidates(
            enteredCode = rechargeCode.code,
            candidatePhones = listOf("0988776655"),
            amount = 1500.0,
            candidateReferences = listOf("FT26119ABC12"),
            usedCodes = emptySet(),
            nowSeconds = now + 90,
        )
        assertEquals(VerificationResult.Mismatch, wrongPhoneResult)

        // 2. Admin on Device A generates code for a user's Withdrawal using Phone + Amount + Transaction Number
        val withdrawCode = VerificationCodeEngine.generateCode(
            phone = "0911223344",
            amount = "50000",
            reference = "WDCBE847291",
            expiryMinutesFromNow = 60,
            nowSeconds = now,
        )
        // User on Device B has stored Transaction Number "WD-CBE-847291" and phone "+251911223344"
        val withdrawResult = VerificationCodeEngine.verifyCodeForCandidates(
            enteredCode = withdrawCode.code,
            candidatePhones = listOf("+251911223344"),
            amount = 50_000.0,
            candidateReferences = listOf("WD-CBE-847291", "1000123456789"),
            usedCodes = emptySet(),
            nowSeconds = now + 120,
        )
        assertTrue(withdrawResult is VerificationResult.Valid)

        // Wrong amount must NOT approve the withdrawal
        val wrongAmountResult = VerificationCodeEngine.verifyCodeForCandidates(
            enteredCode = withdrawCode.code,
            candidatePhones = listOf("+251911223344"),
            amount = 60_000.0,
            candidateReferences = listOf("WD-CBE-847291"),
            usedCodes = emptySet(),
            nowSeconds = now + 120,
        )
        assertEquals(VerificationResult.Mismatch, wrongAmountResult)
    }

    @Test
    fun adminPhoneRecognition_acceptsFormattedVariantsAndRejectsOthers() {
        assertTrue(PasswordSecurity.isReservedAdminPhone("0926193920"))
        assertTrue(PasswordSecurity.isReservedAdminPhone("+251926193920"))
        assertTrue(PasswordSecurity.isReservedAdminPhone("251926193920"))
        assertFalse(PasswordSecurity.isReservedAdminPhone("0911223344"))
        assertFalse(PasswordSecurity.isReservedAdminPhone("ALL"))
    }

    @Test
    fun tapTapPurchaseAndMinimumWithdrawal_matchExactBirrRules() {
        val et = CountryRegistry.byIso("ET")
        assertEquals(200, BirrTapConfig.TAPS_PER_COIN)
        assertEquals(500.0, et.minTapPurchaseLocal, 0.001)
        assertEquals(50_000.0, et.maxTapPurchaseLocal, 0.001)
        assertEquals(12_500L, et.calculatePurchasedTaps(500.0))
        assertEquals(1_250_000L, et.calculatePurchasedTaps(50_000.0))

        // Minimum recharge = 500 ETB = 50 coins
        assertEquals(50, BirrTapConfig.MIN_RECHARGE_COINS_EQUIV)
        assertEquals(500.0, et.minRechargeLocal, 0.001)
        CountryRegistry.countries.forEach { c ->
            assertTrue(c.rechargePresetsLocal.first() + 0.001 >= c.minRechargeLocal)
        }

        // Minimum withdrawal = 50,000 ETB = 5,000 coins = 1,000,000 taps
        assertEquals(1_000_000L, BirrTapConfig.MIN_WITHDRAWAL_TAPS)
        assertEquals(5_000, BirrTapConfig.MIN_WITHDRAWAL_COINS)
        assertEquals(50_000.0, et.minWithdrawalLocal, 0.001)
    }

    @Test
    fun rechargeAndWithdrawalChannels_enforceCbeOnlyAndFourPayoutBanks() {
        // Recharge: only CBE is available; all other banks are Coming Soon
        assertTrue(PaymentCatalog.isRechargeProviderAvailable("cbe"))
        assertFalse(PaymentCatalog.isRechargeProviderAvailable("telebirr"))
        assertFalse(PaymentCatalog.isRechargeProviderAvailable("dashen"))
        assertFalse(PaymentCatalog.isRechargeProviderAvailable("awash"))
        assertFalse(PaymentCatalog.isRechargeProviderAvailable("coop"))
        assertEquals("cbe", PaymentCatalog.rechargeLocalProvidersForCountry("ET").first().id)

        // Withdraw: strictly Telebirr, CBE, Dashen Bank, and Coop
        assertEquals(
            listOf("telebirr", "cbe", "dashen", "coop"),
            PaymentCatalog.withdrawalProviders.map { it.id },
        )
        assertTrue(PaymentCatalog.isWithdrawalProviderAllowed("telebirr"))
        assertTrue(PaymentCatalog.isWithdrawalProviderAllowed("cbe"))
        assertTrue(PaymentCatalog.isWithdrawalProviderAllowed("dashen"))
        assertTrue(PaymentCatalog.isWithdrawalProviderAllowed("coop"))
        assertFalse(PaymentCatalog.isWithdrawalProviderAllowed("awash"))
        assertFalse(PaymentCatalog.isWithdrawalProviderAllowed("paypal"))
    }

    @Test
    fun catalogsAndLocalization_initializeCleanly() {
        val et = CountryRegistry.byIso("ET")
        assertEquals("ETB", et.currencyCode)
        assertTrue(PaymentCatalog.localProvidersForCountry("ET").isNotEmpty())
        assertNotNull(PaymentCatalog.findById("cbe"))
        assertTrue(LevelCatalog.levels.isNotEmpty())
        assertTrue(LevelCatalog.dailyTasks.isNotEmpty())

        val en = stringsFor(AppLanguage.ENGLISH)
        val am = stringsFor(AppLanguage.AMHARIC)
        assertEquals("GOAT", en.appName)
        assertEquals("GOAT", am.appName)
        assertEquals("Coming Soon", en.comingSoonBadge)
        assertTrue(am.comingSoonBadge.isNotBlank())
        assertTrue(AppUpdateChecker.compareVersions("1.0.5", "1.0") > 0)
        assertEquals(0, AppUpdateChecker.compareVersions("v1.0", "1.0.0"))
    }

    @Test
    fun bankLogoLoader_validatesIdsAndBuildsGithubRawUrls() {
        assertTrue(BankLogoLoader.isValidProviderId("cbe"))
        assertTrue(BankLogoLoader.isValidProviderId("telebirr"))
        assertTrue(BankLogoLoader.isValidProviderId("dashen"))
        assertTrue(BankLogoLoader.isValidProviderId("coop"))
        assertTrue(BankLogoLoader.isValidProviderId("mpesa_et"))

        assertFalse(BankLogoLoader.isValidProviderId(null))
        assertFalse(BankLogoLoader.isValidProviderId(""))
        assertFalse(BankLogoLoader.isValidProviderId("../secret"))
        assertFalse(BankLogoLoader.isValidProviderId("cbe.png"))
        assertFalse(BankLogoLoader.isValidProviderId("CBE"))

        assertEquals(
            "https://raw.githubusercontent.com/medrockonlineworks-cyber/GOAT/main/bank-logos/cbe.png",
            BankLogoLoader.buildRemoteLogoUrl("cbe"),
        )
        assertEquals(
            "https://raw.githubusercontent.com/medrockonlineworks-cyber/GOAT/main/bank-logos/telebirr.webp",
            BankLogoLoader.buildRemoteLogoUrl("telebirr", branch = "main", extension = "webp"),
        )

        // Case-insensitive & human-friendly GitHub filename matching
        assertTrue(BankLogoLoader.fileNameMatchesProvider("cbe.png", "cbe"))
        assertTrue(BankLogoLoader.fileNameMatchesProvider("CBE.PNG", "cbe"))
        assertTrue(BankLogoLoader.fileNameMatchesProvider("CBE_Logo.jpg", "cbe"))
        assertTrue(BankLogoLoader.fileNameMatchesProvider("Telebirr.JPG", "telebirr"))
        assertTrue(BankLogoLoader.fileNameMatchesProvider("Dashen-Bank.png", "dashen"))
        assertTrue(BankLogoLoader.fileNameMatchesProvider("Coop Bank.webp", "coop"))
        assertTrue(BankLogoLoader.fileNameMatchesProvider("cbe_birr.png", "cbebirr"))
        assertFalse(BankLogoLoader.fileNameMatchesProvider("README.md", "cbe"))
        assertFalse(BankLogoLoader.fileNameMatchesProvider("dashen.png", "cbe"))

        // Safe GitHub logo URL validation
        assertTrue(BankLogoLoader.isSafeLogoDownloadUrl("https://raw.githubusercontent.com/medrockonlineworks-cyber/GOAT/main/bank-logos/CBE.png"))
        assertFalse(BankLogoLoader.isSafeLogoDownloadUrl("http://raw.githubusercontent.com/medrockonlineworks-cyber/GOAT/main/bank-logos/cbe.png"))
        assertFalse(BankLogoLoader.isSafeLogoDownloadUrl("https://evil.example.com/cbe.png"))
    }

    @Test
    fun inAppUpdateInstaller_validatesHostsAndFormatsProgress() {
        assertTrue(
            AppUpdateChecker.isSafeUpdateUrl(
                "https://github.com/medrockonlineworks-cyber/GOAT/releases/download/v1.0.12/GOAT-v1.0.12.apk",
            ),
        )
        assertTrue(
            AppUpdateChecker.isSafeUpdateUrl(
                "https://objects.githubusercontent.com/github-production-release-asset-2e65be/asset.apk",
            ),
        )
        assertFalse(
            AppUpdateChecker.isSafeUpdateUrl(
                "http://github.com/medrockonlineworks-cyber/GOAT/releases/download/v1.0.12/GOAT.apk",
            ),
        )
        assertFalse(
            AppUpdateChecker.isSafeUpdateUrl("https://evil.example.com/fake.apk"),
        )

        assertEquals("1.0.12", InAppUpdateInstaller.sanitizeVersionForFileName("1.0.12"))
        assertEquals("v1.0.12__bad", InAppUpdateInstaller.sanitizeVersionForFileName("v1.0.12//bad"))
        assertEquals("5.0 MB", InAppUpdateInstaller.formatBytesMb(5L * 1024L * 1024L))
    }

    @Test
    fun multiLanguageAndLevelsCatalog_matchRequestedPricesAndMultipliers() {
        // Default language is English; multiple selectable languages exist
        assertEquals(AppLanguage.ENGLISH, AppLanguage.fromCode(null))
        assertEquals(AppLanguage.ENGLISH, AppLanguage.fromCode("unknown"))
        assertTrue(AppLanguage.entries.size >= 8)
        val enStrings = stringsFor(AppLanguage.ENGLISH)
        AppLanguage.entries.forEach { lang ->
            assertEquals(lang, AppLanguage.fromCode(lang.code))
            val s = stringsFor(lang)
            assertTrue(s.appName.isNotBlank())
            assertTrue(s.walletTabGift.isNotBlank())
            assertTrue(s.rechargeRuleHeader.isNotBlank())
            assertTrue(s.exchangeRuleHeader.isNotBlank())
            assertTrue(s.withdrawalRuleHeader.isNotBlank())
            assertTrue(s.giftRuleHeader.isNotBlank())
            if (lang != AppLanguage.ENGLISH) {
                assertTrue("Gift tab must be localized for $lang", s.walletTabGift != enStrings.walletTabGift)
                assertTrue("Recharge rule must be localized for $lang", s.rechargeRuleHeader != enStrings.rechargeRuleHeader)
                assertTrue("Exchange rule must be localized for $lang", s.exchangeRuleHeader != enStrings.exchangeRuleHeader)
                assertTrue("Withdrawal rule must be localized for $lang", s.withdrawalRuleHeader != enStrings.withdrawalRuleHeader)
                assertTrue("Gift rule must be localized for $lang", s.giftRuleHeader != enStrings.giftRuleHeader)
                assertTrue("Remember me must be localized for $lang", s.authRememberMeLabel != enStrings.authRememberMeLabel)
            }
        }

        // Starter (Lv.0) + Levels 1..10 exact ETB prices and 50-tap coin multipliers
        val et = CountryRegistry.byIso("ET")
        assertEquals(11, LevelCatalog.levels.size)

        val expectedPricesEtb = listOf(
            0.0,
            1_000.0,
            3_500.0,
            7_000.0,
            15_000.0,
            25_000.0,
            50_000.0,
            75_000.0,
            100_000.0,
            150_000.0,
            200_000.0,
        )
        val expectedCoinsPer50 = listOf(1, 2, 4, 6, 10, 15, 25, 35, 50, 70, 100)

        for (lvl in 0..10) {
            val spec = LevelCatalog.forLevel(lvl)
            assertEquals(lvl, spec.level)
            assertEquals(expectedPricesEtb[lvl], spec.priceLocal(et), 0.001)
            assertEquals(expectedCoinsPer50[lvl], spec.coinsPer50Taps)
            assertEquals("${expectedCoinsPer50[lvl]}x", spec.tapMultiplierLabel)
            val expectedTitle = if (lvl == 0) "Starter" else "GOAT $lvl"
            assertEquals(expectedTitle, spec.accountTitle)
            assertEquals(expectedTitle, stringsFor(AppLanguage.ENGLISH).levelBadgeShort(lvl))
        }

        // Balanced daily tasks anchored at 10,000 taps = +5 bonus coins
        val tenKTapsTask = LevelCatalog.dailyTasks.firstOrNull { it.id == "daily_taps_10000" }
        assertNotNull(tenKTapsTask)
        assertEquals(10_000, tenKTapsTask!!.targetValue)
        assertEquals(5, tenKTapsTask.baseCoins)
    }

    @Test
    fun shortTimeRecoveryPassword_generatesStrongUniquePasswordAndVerifies() {
        val pwd1 = PasswordSecurity.generateShortTimeRecoveryPassword(8)
        val pwd2 = PasswordSecurity.generateShortTimeRecoveryPassword(8)
        assertEquals(8, pwd1.length)
        assertEquals(8, pwd2.length)
        assertTrue(PasswordSecurity.isValidPassword(pwd1))
        assertTrue(pwd1.all { it in "ABCDEFGHJKLMNPQRSTUVWXYZ23456789" })
        assertTrue(pwd1 != pwd2)
    }

    @Test
    fun inviteGiftCodeEngine_encodesInviterInfoGeneratesGiftCodeAndEnforcesOneTimeBonus() {
        val inviterName = "Abebe Kebede"
        val inviterPhone = "+251 911 223 344"
        val inviteeName = "Sara Tesfaye"
        val inviteePhone = "0922334455"

        // 1. Inviter generates personal Inviter Code encoding Name + Phone
        val inviterCode = InviteGiftCodeEngine.generateInviterCode(inviterName, inviterPhone)
        assertTrue(inviterCode.startsWith("GOAT-INV-"))

        // 2. Inviter cannot apply their own Inviter Code
        val selfDecode = InviteGiftCodeEngine.decodeInviterCode(inviterCode, "0911223344")
        assertEquals(InviterCodeDecodeResult.SelfInviteNotAllowed, selfDecode)

        // 3. Invited user decodes Inviter Code -> sees Inviter Name & Phone
        val decoded = InviteGiftCodeEngine.decodeInviterCode(inviterCode, inviteePhone)
        assertTrue(decoded is InviterCodeDecodeResult.Valid)
        val info = (decoded as InviterCodeDecodeResult.Valid).info
        assertEquals(inviterName, info.inviterName)
        assertEquals(inviterPhone, info.inviterPhone)

        // 4. Tampered Inviter Code is rejected
        val tamperedInviterCode = inviterCode.dropLast(2) + "XX"
        assertEquals(
            InviterCodeDecodeResult.InvalidFormat,
            InviteGiftCodeEngine.decodeInviterCode(tamperedInviterCode, inviteePhone),
        )

        // 5. Invited user's app generates Gift Bonus Code bound to Inviter + Invitee
        val giftCode = InviteGiftCodeEngine.generateGiftCodeForInviter(
            inviterPhone = info.inviterPhone,
            inviteeName = inviteeName,
            inviteePhone = inviteePhone,
        )
        assertTrue(giftCode.startsWith("GOAT-GIFT-"))

        // 6. Wrong user cannot redeem someone else's Gift Code
        val wrongRedeemer = InviteGiftCodeEngine.verifyGiftBonusCode(
            rawCode = giftCode,
            redeemerPhone = "0988776655",
            alreadyUsedCodes = emptySet(),
        )
        assertEquals(GiftBonusVerifyResult.NotForThisAccount, wrongRedeemer)

        // 7. Inviter redeems Gift Code -> receives +5 GOAT Coins
        val validRedeem = InviteGiftCodeEngine.verifyGiftBonusCode(
            rawCode = giftCode,
            redeemerPhone = "0911223344",
            alreadyUsedCodes = emptySet(),
        )
        assertTrue(validRedeem is GiftBonusVerifyResult.Valid)
        val giftBonus = (validRedeem as GiftBonusVerifyResult.Valid).bonus
        assertEquals(InviteGiftCodeEngine.INVITE_BONUS_COINS, 5)
        assertEquals(inviteeName, giftBonus.inviteeName)

        // 8. Replaying the same Gift Code (or a newly generated code from same invitee) is blocked (one-time)
        val replayRedeem = InviteGiftCodeEngine.verifyGiftBonusCode(
            rawCode = giftCode,
            redeemerPhone = "0911223344",
            alreadyUsedCodes = setOf(giftBonus.canonicalDedupeKey),
        )
        assertEquals(GiftBonusVerifyResult.AlreadyRedeemed, replayRedeem)

        // 9. Share message includes website download link & GOAT.apk (never github.com) and wraps ONLY the code in backticks for 1-tap copy
        val shareText = InviteGiftCodeEngine.buildInviteShareMessage(inviterName, inviterCode)
        assertTrue(shareText.contains("GOAT.apk"))
        assertTrue(shareText.contains("https://goat.nextonlineworks.workers.dev/"))
        assertFalse("Invite share message must not expose github.com", shareText.contains("github.com", ignoreCase = true))
        assertTrue(shareText.contains("`$inviterCode`"))

        val websiteShareText = InviteGiftCodeEngine.buildInviteShareMessage(
            inviterName = inviterName,
            inviterCode = inviterCode,
            useWebsiteLinkOnly = true,
        )
        assertTrue(websiteShareText.contains("https://goat.nextonlineworks.workers.dev/"))
        assertTrue(websiteShareText.contains("`$inviterCode`"))
        assertEquals(inviterCode, InviteGiftCodeEngine.extractInviterCode(websiteShareText))

        val giftShareText = InviteGiftCodeEngine.buildGiftCodeShareMessage(inviterName, inviteeName, giftCode)
        assertTrue(giftShareText.contains("`$giftCode`"))

        // 10. Pasting the entire shared message or backtick-wrapped code extracts ONLY the code cleanly
        assertEquals(inviterCode, InviteGiftCodeEngine.extractInviterCode(shareText))
        assertEquals(giftCode, InviteGiftCodeEngine.extractGiftCode(giftShareText))
        assertTrue(InviteGiftCodeEngine.decodeInviterCode(shareText, inviteePhone) is InviterCodeDecodeResult.Valid)
        assertTrue(
            InviteGiftCodeEngine.verifyGiftBonusCode(giftShareText, "0911223344", emptySet())
                is GiftBonusVerifyResult.Valid,
        )
    }

    @Test
    fun leaderboardTop1000Realistic_spans2000000To1000EtbAndIncreasesDaily() {
        val et = CountryRegistry.byIso("ET")
        val peers = LeaderboardLeagueData.defaultElitePeers()
        assertEquals(1_000, peers.size)
        assertEquals(1_000, peers.map { it.displayName }.toSet().size)

        // Day 0 baseline: #1 starts at 2,000,000 ETB (200,000 coins) and #1,000 starts at 1,000 ETB (100 coins)
        assertEquals(2_000_000.0, peers.first().allTimeCoins * et.currencyPerCoin, 0.001)
        assertEquals(1_000.0, peers.last().allTimeCoins * et.currencyPerCoin, 0.001)

        // Smooth monotonic non-increasing transition from #1 down to #1,000
        for (i in 0 until peers.size - 1) {
            assertTrue(
                "All-time earnings must transition smoothly downward at index $i",
                peers[i].allTimeCoins >= peers[i + 1].allTimeCoins,
            )
        }
        // Bottom transition (#999 -> #1,000) is realistic (close to 1,000 ETB)
        assertTrue(peers[998].allTimeCoins * et.currencyPerCoin in 1_005.0..1_100.0)
        // Weekly and Today also span down to 1,000 ETB (100 coins)
        assertEquals(100, peers.minOf { it.weeklyCoins })
        assertEquals(100, peers.minOf { it.todayCoins })

        // Verify STRICT daily income growth across Day 0 -> Day 1 -> Day 2 -> Day 7 for sampled ranks
        // (#1, #10, #250, #500, #1,000) across All-Time (1), Weekly (2), and Today (3)
        val anchorEpochDay = 20_795L
        val day0Millis = anchorEpochDay * LeaderboardLeagueData.MILLIS_PER_DAY + 6L * 3_600_000L
        val day1Millis = day0Millis + LeaderboardLeagueData.MILLIS_PER_DAY
        val day2Millis = day0Millis + 2L * LeaderboardLeagueData.MILLIS_PER_DAY
        val day7Millis = day0Millis + 7L * LeaderboardLeagueData.MILLIS_PER_DAY

        val sampleIndices = listOf(0, 9, 249, 499, 999)
        for (filterSalt in listOf(1, 2, 3)) {
            for (idx in sampleIndices) {
                val p = peers[idx]
                val base = when (filterSalt) {
                    1 -> p.allTimeCoins
                    2 -> p.weeklyCoins
                    else -> p.todayCoins
                }
                val c0 = LeaderboardLeagueData.liveAdjustedEliteCoins(base, idx + 1, filterSalt, day0Millis, anchorEpochDay)
                val c1 = LeaderboardLeagueData.liveAdjustedEliteCoins(base, idx + 1, filterSalt, day1Millis, anchorEpochDay)
                val c2 = LeaderboardLeagueData.liveAdjustedEliteCoins(base, idx + 1, filterSalt, day2Millis, anchorEpochDay)
                val c7 = LeaderboardLeagueData.liveAdjustedEliteCoins(base, idx + 1, filterSalt, day7Millis, anchorEpochDay)
                assertTrue("Peer #$idx (filter $filterSalt) must increase Day 0 -> Day 1 ($c0 -> $c1)", c1 > c0)
                assertTrue("Peer #$idx (filter $filterSalt) must increase Day 1 -> Day 2 ($c1 -> $c2)", c2 > c1)
                assertTrue("Peer #$idx (filter $filterSalt) must increase Day 2 -> Day 7 ($c2 -> $c7)", c7 > c2)
            }
        }

        // Across two 15-minute buckets, nearby ranks shift naturally while remaining >= floor
        val t1 = day1Millis
        val t2 = day1Millis + LeaderboardLeagueData.LIVE_BUCKET_MILLIS
        val orderAtT1 = peers.mapIndexed { idx, p ->
            p.displayName to LeaderboardLeagueData.liveAdjustedEliteCoins(p.allTimeCoins, idx + 1, 1, t1, anchorEpochDay)
        }.sortedByDescending { it.second }
        val orderAtT2 = peers.mapIndexed { idx, p ->
            p.displayName to LeaderboardLeagueData.liveAdjustedEliteCoins(p.allTimeCoins, idx + 1, 1, t2, anchorEpochDay)
        }.sortedByDescending { it.second }

        assertTrue(orderAtT1.all { (_, coins) -> coins >= 100 })
        assertTrue(orderAtT2.all { (_, coins) -> coins >= 100 })
        assertTrue("Top earner on Day 1 must exceed Day 0 baseline of 200,000 coins", orderAtT1.first().second > 200_000)
        assertFalse("Top 1,000 rankings should shift naturally over time", orderAtT1.map { it.first } == orderAtT2.map { it.first })
    }

    @Test
    fun inviterCode_silentlyEncodesInviterRankAndCopyCountForRealisticRanking() {
        // Inviter A is rank #1,001 (right after Top 1,000) and copies their code 1st time -> Invitee B gets #1,002
        val codeCopy1 = InviteGiftCodeEngine.generateInviterCode(
            inviterName = "Abebe Kebede",
            inviterPhone = "0911223344",
            inviterRank = 1_001,
            copyCount = 1,
        )
        val decodedB = InviteGiftCodeEngine.decodeInviterCode(codeCopy1, "0922334455") as InviterCodeDecodeResult.Valid
        assertEquals(1_001, decodedB.info.inviterRank)
        assertEquals(1, decodedB.info.inviterCopyCount)
        assertEquals(1_002, decodedB.info.assignedInviteeRank)

        // Inviter A copies their code 5th time -> Invitee C gets #1,006 (1,001 + 5)
        val codeCopy5 = InviteGiftCodeEngine.generateInviterCode(
            inviterName = "Abebe Kebede",
            inviterPhone = "0911223344",
            inviterRank = 1_001,
            copyCount = 5,
        )
        val decodedC = InviteGiftCodeEngine.decodeInviterCode(codeCopy5, "0933445566") as InviterCodeDecodeResult.Valid
        assertEquals(1_001, decodedC.info.inviterRank)
        assertEquals(5, decodedC.info.inviterCopyCount)
        assertEquals(1_006, decodedC.info.assignedInviteeRank)

        // Multi-level referral: Invitee C (#1,006) copies their own code 3rd time -> Invitee D gets #1,009 (1,006 + 3)
        val codeFromC = InviteGiftCodeEngine.generateInviterCode(
            inviterName = "Sara Tesfaye",
            inviterPhone = "0933445566",
            inviterRank = decodedC.info.assignedInviteeRank,
            copyCount = 3,
        )
        val decodedD = InviteGiftCodeEngine.decodeInviterCode(codeFromC, "0944556677") as InviterCodeDecodeResult.Valid
        assertEquals(1_006, decodedD.info.inviterRank)
        assertEquals(3, decodedD.info.inviterCopyCount)
        assertEquals(1_009, decodedD.info.assignedInviteeRank)

        // Even if an invalid rank <= 1,000 is passed, invited users NEVER enter #1..#1,000
        val clampedCode = InviteGiftCodeEngine.generateInviterCode(
            inviterName = "Test User",
            inviterPhone = "0955667788",
            inviterRank = 50,
            copyCount = 2,
        )
        val decodedClamped = InviteGiftCodeEngine.decodeInviterCode(clampedCode, "0966778899") as InviterCodeDecodeResult.Valid
        assertEquals(1_001, decodedClamped.info.inviterRank)
        assertEquals(1_003, decodedClamped.info.assignedInviteeRank)
    }

    @Test
    fun ethiopiaPhoneValidation_supportsEthioTelecom09AndSafaricom07() {
        // Ethio Telecom (09) formats
        assertTrue(PasswordSecurity.isValidPhone("0911234567", "ET"))
        assertTrue(PasswordSecurity.isValidPhone("+251911234567", "ET"))
        assertTrue(PasswordSecurity.isValidPhone("251911234567", "ET"))
        assertTrue(PasswordSecurity.isValidPhone("911234567", "ET"))
        assertTrue(PasswordSecurity.isValidPhone("+251 0911 234 567", "ET"))

        // Safaricom Ethiopia (07) formats
        assertTrue(PasswordSecurity.isValidPhone("0712345678", "ET"))
        assertTrue(PasswordSecurity.isValidPhone("+251712345678", "ET"))
        assertTrue(PasswordSecurity.isValidPhone("251712345678", "ET"))
        assertTrue(PasswordSecurity.isValidPhone("712345678", "ET"))
        assertTrue(PasswordSecurity.isValidPhone("+251 0712 345 678", "ET"))

        // Invalid Ethiopia prefixes / lengths rejected
        assertFalse(PasswordSecurity.isValidPhone("0812345678", "ET"))
        assertFalse(PasswordSecurity.isValidPhone("0112345678", "ET"))
        assertFalse(PasswordSecurity.isValidPhone("07123456", "ET"))
        assertFalse(PasswordSecurity.isValidPhone("07123456789", "ET"))

        // Cross-format login matching works seamlessly for Safaricom 07 and Ethio Telecom 09
        assertEquals(
            PasswordSecurity.phoneMatchKey("0712345678"),
            PasswordSecurity.phoneMatchKey("+251712345678"),
        )
        assertEquals(
            PasswordSecurity.phoneMatchKey("0911234567"),
            PasswordSecurity.phoneMatchKey("+251911234567"),
        )

        // Verification code generated for +2517... verifies cleanly against local 07...
        val now = 1_800_000_000L
        val safaricomCode = VerificationCodeEngine.generateCode(
            phone = "+251 712 345 678",
            amount = "500",
            reference = "FT26119SAF01",
            expiryMinutesFromNow = 60,
            nowSeconds = now,
        )
        val verified = VerificationCodeEngine.verifyCode(
            enteredCode = safaricomCode.code,
            userPhone = "0712345678",
            amount = 500.0,
            reference = "FT26119SAF01",
            usedCodes = emptySet(),
            nowSeconds = now + 60,
        )
        assertTrue(verified is VerificationResult.Valid)
    }

    @Test
    fun soundEngineSynthesizers_produceValidNonSilentWavBuffers() {
        val effects = listOf(
            com.example.ui.audio.TapSoundEngine.synthesizeShieldTapPcm(),
            com.example.ui.audio.TapSoundEngine.synthesizeCoinMintPcm(),
            com.example.ui.audio.TapSoundEngine.synthesizeWheelTickPcm(),
            com.example.ui.audio.TapSoundEngine.synthesizeGameStartPcm(),
            com.example.ui.audio.TapSoundEngine.synthesizeGameWinPcm(),
            com.example.ui.audio.TapSoundEngine.synthesizeGameLossPcm(),
            com.example.ui.audio.TapSoundEngine.synthesizeTaskClaimPcm(),
        )
        effects.forEach { pcm ->
            assertTrue("PCM buffer must be non-empty", pcm.isNotEmpty())
            assertTrue("PCM buffer must not be silent", pcm.any { it != 0.toShort() })
            val wav = com.example.ui.audio.TapSoundEngine.encodePcm16MonoWav(pcm, 44_100)
            assertEquals(44 + pcm.size * 2, wav.size)
            assertEquals('R'.code.toByte(), wav[0])
            assertEquals('I'.code.toByte(), wav[1])
            assertEquals('F'.code.toByte(), wav[2])
            assertEquals('F'.code.toByte(), wav[3])
        }
    }

    @Test
    fun withdrawal12PercentTaxAndVerificationFlow_verifiesWithAmountAndFtCode() {
        assertEquals(0.12, BirrTapConfig.WITHDRAWAL_TAX_RATE, 0.0001)
        val withdrawalAmount = 50_000.0
        val taxAmount = BirrTapConfig.calculateWithdrawalTax(withdrawalAmount)
        assertEquals(6_000.0, taxAmount, 0.001)

        val now = 1_800_000_000L
        val taxFtCode = "FT2633189241"
        val candidateAmounts = listOf(withdrawalAmount, taxAmount)

        // Case 1: Admin generates code using Withdrawal Amount (50,000) + Tax FT Code
        val codeWithWithdrawalAmt = VerificationCodeEngine.generateCode(
            phone = "+251 911 223 344",
            amount = "50000",
            reference = taxFtCode,
            expiryMinutesFromNow = 60,
            nowSeconds = now,
        )
        val res1 = VerificationCodeEngine.verifyCodeForCandidates(
            enteredCode = codeWithWithdrawalAmt.code,
            candidatePhones = listOf("0911223344"),
            candidateAmounts = candidateAmounts,
            candidateReferences = listOf(taxFtCode),
            usedCodes = emptySet(),
            nowSeconds = now + 90,
        )
        assertTrue(res1 is VerificationResult.Valid)

        // Case 2: Admin generates code using 12% Tax Amount (6,000) + Tax FT Code
        val codeWithTaxAmt = VerificationCodeEngine.generateCode(
            phone = "0911223344",
            amount = "6000",
            reference = "FT-26331-89241",
            expiryMinutesFromNow = 60,
            nowSeconds = now,
        )
        val res2 = VerificationCodeEngine.verifyCodeForCandidates(
            enteredCode = codeWithTaxAmt.code,
            candidatePhones = listOf("+251911223344"),
            candidateAmounts = candidateAmounts,
            candidateReferences = listOf(taxFtCode),
            usedCodes = emptySet(),
            nowSeconds = now + 90,
        )
        assertTrue(res2 is VerificationResult.Valid)

        // Case 3: Wrong amount or wrong FT code must fail
        val wrongAmountCode = VerificationCodeEngine.generateCode(
            phone = "0911223344",
            amount = "4500",
            reference = taxFtCode,
            expiryMinutesFromNow = 60,
            nowSeconds = now,
        )
        val resWrongAmt = VerificationCodeEngine.verifyCodeForCandidates(
            enteredCode = wrongAmountCode.code,
            candidatePhones = listOf("0911223344"),
            candidateAmounts = candidateAmounts,
            candidateReferences = listOf(taxFtCode),
            usedCodes = emptySet(),
            nowSeconds = now + 90,
        )
        assertEquals(VerificationResult.Mismatch, resWrongAmt)

        val wrongFtCode = VerificationCodeEngine.generateCode(
            phone = "0911223344",
            amount = "50000",
            reference = "FT9999999999",
            expiryMinutesFromNow = 60,
            nowSeconds = now,
        )
        val resWrongFt = VerificationCodeEngine.verifyCodeForCandidates(
            enteredCode = wrongFtCode.code,
            candidatePhones = listOf("0911223344"),
            candidateAmounts = candidateAmounts,
            candidateReferences = listOf(taxFtCode),
            usedCodes = emptySet(),
            nowSeconds = now + 90,
        )
        assertEquals(VerificationResult.Mismatch, resWrongFt)
    }

    @Test
    fun gameStakePresetClick_addsOnSameButtonAndSwitchesOnDifferentButton() {
        // Default starts on 5 with preset 5 active -> clicking 5 again adds +5
        var (stake, preset) = com.example.ui.screens.applyStakePresetClick(
            currentStake = 5,
            lastSelectedPreset = 5,
            clickedPreset = 5,
        )
        assertEquals(10, stake)
        assertEquals(5, preset)

        // Clicking 5 again keeps increasing by +5
        val step2 = com.example.ui.screens.applyStakePresetClick(stake, preset, 5)
        stake = step2.first
        preset = step2.second
        assertEquals(15, stake)
        assertEquals(5, preset)

        // Clicking another button (10) switches the amount to 10
        val step3 = com.example.ui.screens.applyStakePresetClick(stake, preset, 10)
        stake = step3.first
        preset = step3.second
        assertEquals(10, stake)
        assertEquals(10, preset)

        // Clicking 10 again increases by +10 -> 20 -> 30
        val step4 = com.example.ui.screens.applyStakePresetClick(stake, preset, 10)
        assertEquals(20, step4.first)
        assertEquals(10, step4.second)

        val step5 = com.example.ui.screens.applyStakePresetClick(step4.first, step4.second, 10)
        assertEquals(30, step5.first)
        assertEquals(10, step5.second)

        // After custom typed input (lastSelectedPreset = null), clicking 25 switches to 25,
        // then clicking 25 again increases to 50
        val afterTyped = com.example.ui.screens.applyStakePresetClick(
            currentStake = 17,
            lastSelectedPreset = null,
            clickedPreset = 25,
        )
        assertEquals(25, afterTyped.first)
        assertEquals(25, afterTyped.second)

        val afterTypedAgain = com.example.ui.screens.applyStakePresetClick(
            currentStake = afterTyped.first,
            lastSelectedPreset = afterTyped.second,
            clickedPreset = 25,
        )
        assertEquals(50, afterTypedAgain.first)
        assertEquals(25, afterTypedAgain.second)
    }

    @Test
    fun guidePdfStrings_allEightLanguagesTranslatedAndExcludeTaxAndLeaderboard() {
        val enCopy = com.example.ui.components.GoatGuideStrings.forLanguage(AppLanguage.ENGLISH)
        val forbiddenTerms = listOf(
            "tax",
            "12%",
            "leaderboard",
            "ranking",
            "ታክስ",
            "ግብር",
            "መሪ ሰሌዳ",
            "የደረጃ ሰንጠረዥ",
            "ضريبة",
            "الترتيب",
            "المتصدرين",
            "classement",
            "impôt",
            "ushuru",
            "orodha ya washindi",
            "canshuur",
            "gibira",
        )

        AppLanguage.entries.forEach { lang ->
            val copy = com.example.ui.components.GoatGuideStrings.forLanguage(lang)
            assertEquals(lang, copy.language)
            assertTrue("Cover title must not be blank for $lang", copy.coverTitle.isNotBlank())
            assertTrue("Settings CTA must not be blank for $lang", copy.readPdfCta.isNotBlank())
            assertTrue("Invitation title must not be blank for $lang", copy.sec5Title.isNotBlank())
            assertTrue("Withdrawal title must not be blank for $lang", copy.sec7Title.isNotBlank())

            if (lang != AppLanguage.ENGLISH) {
                assertTrue(
                    "PDF cover subtitle must be translated for $lang",
                    copy.coverSubtitle != enCopy.coverSubtitle,
                )
                assertTrue(
                    "PDF settings card title must be translated for $lang",
                    copy.settingsCardTitle != enCopy.settingsCardTitle,
                )
                assertTrue(
                    "PDF invitation intro must be translated for $lang",
                    copy.inviteIntro != enCopy.inviteIntro,
                )
            }

            val allText = buildString {
                appendLine(copy.settingsSectionTitle)
                appendLine(copy.settingsCardTitle)
                appendLine(copy.settingsCardSubtitle)
                appendLine(copy.coverTitle)
                appendLine(copy.coverSubtitle)
                appendLine(copy.coverTagline)
                appendLine(copy.roadmapHeading)
                copy.roadmapSteps.forEach { appendLine(it) }
                appendLine(copy.sec1Title)
                copy.sec1Items.forEach { appendLine(it.first); appendLine(it.second) }
                appendLine(copy.passkeyBadge)
                appendLine(copy.sec2Title)
                copy.sec2TapBullets.forEach { appendLine(it) }
                appendLine(copy.boostTableTitle)
                appendLine(copy.boostOneTimeNote)
                appendLine(copy.sec3Title)
                copy.sec3WheelBullets.forEach { appendLine(it) }
                appendLine(copy.sec4Title)
                appendLine(copy.streakTitle)
                appendLine(copy.missionsSummary)
                appendLine(copy.vipTableTitle)
                appendLine(copy.sec5Title)
                appendLine(copy.inviteIntro)
                appendLine(copy.inviteStep1Title); appendLine(copy.inviteStep1Body)
                appendLine(copy.inviteStep2Title); appendLine(copy.inviteStep2Body)
                appendLine(copy.inviteStep3Title); appendLine(copy.inviteStep3Body)
                appendLine(copy.inviteRulesTitle)
                copy.inviteRules.forEach { appendLine(it) }
                appendLine(copy.sec6Title)
                appendLine(copy.wallet1Title); appendLine(copy.wallet1Body)
                appendLine(copy.wallet2Title); appendLine(copy.wallet2Body)
                appendLine(copy.wallet3Title); appendLine(copy.wallet3Body)
                appendLine(copy.rechargeTitle); appendLine(copy.rechargeBody)
                appendLine(copy.rechargeCustomerServiceLabel); appendLine(copy.rechargeCustomerServiceNotice)
                appendLine(copy.vipTransferTitle); appendLine(copy.vipTransferBody)
                appendLine(copy.sec7Title)
                copy.withdrawBadges.forEach { appendLine(it) }
                copy.withdrawSteps.forEach { appendLine(it.first); appendLine(it.second) }
                appendLine(copy.sec8Title)
                copy.sec8Bullets.forEach { appendLine(it) }
                appendLine(copy.footerText)
            }.lowercase()

            assertFalse(
                "PDF guide for $lang must NOT expose any hardcoded CBE bank account number",
                allText.contains("1000548291734") || allText.contains("goat digital platform"),
            )
            assertTrue(
                "PDF guide for $lang must direct users to Customer Service for deposit account",
                copy.rechargeBody.contains("t.me/GOATSupportOfficial") && copy.rechargeCustomerServiceNotice.isNotBlank(),
            )

            forbiddenTerms.forEach { term ->
                assertFalse(
                    "PDF guide for $lang must NOT contain forbidden term '$term'",
                    allText.contains(term.lowercase()),
                )
            }
        }
    }

    @Test
    fun guideScreenshotLoader_matchesAll11ScreensLanguageOverridesAndPreAnnotatedFiles() {
        // All 11 guide screens (including WALLET_RECHARGE) must be present
        assertEquals(11, GuideScreenShotKey.entries.size)
        assertEquals(
            "https://raw.githubusercontent.com/medrockonlineworks-cyber/GOAT/main/guide-screenshots/recharge.png",
            GoatGuideScreenshotLoader.buildRemoteScreenshotUrl(GuideScreenShotKey.WALLET_RECHARGE),
        )
        assertEquals(
            "https://raw.githubusercontent.com/medrockonlineworks-cyber/GOAT/main/guide-screenshots/recharge_am.jpg",
            GoatGuideScreenshotLoader.buildRemoteScreenshotUrl(
                key = GuideScreenShotKey.WALLET_RECHARGE,
                extension = "jpg",
                languageCode = "am",
            ),
        )

        // Safe HTTPS GitHub download URL validation
        assertTrue(
            GoatGuideScreenshotLoader.isSafeScreenshotDownloadUrl(
                "https://raw.githubusercontent.com/medrockonlineworks-cyber/GOAT/main/guide-screenshots/recharge.png",
            ),
        )
        assertFalse(
            GoatGuideScreenshotLoader.isSafeScreenshotDownloadUrl(
                "http://raw.githubusercontent.com/medrockonlineworks-cyber/GOAT/main/guide-screenshots/recharge.png",
            ),
        )
        assertFalse(
            GoatGuideScreenshotLoader.isSafeScreenshotDownloadUrl(
                "https://evil.example.com/guide-screenshots/recharge.png",
            ),
        )

        // Case-insensitive, numbered-prefix, and alias matching across screens
        assertTrue(GoatGuideScreenshotLoader.fileNameMatchesScreenshotKey("Recharge.PNG", GuideScreenShotKey.WALLET_RECHARGE))
        assertTrue(GoatGuideScreenshotLoader.fileNameMatchesScreenshotKey("10_cbe_recharge.jpg", GuideScreenShotKey.WALLET_RECHARGE))
        assertTrue(GoatGuideScreenshotLoader.fileNameMatchesScreenshotKey("01_Register.png", GuideScreenShotKey.AUTH))
        assertTrue(GoatGuideScreenshotLoader.fileNameMatchesScreenshotKey("tap-tap.webp", GuideScreenShotKey.TAP_ARENA))
        assertTrue(GoatGuideScreenshotLoader.fileNameMatchesScreenshotKey("VIP Level.png", GuideScreenShotKey.VIP_LEVELS))
        assertTrue(GoatGuideScreenshotLoader.fileNameMatchesScreenshotKey("share_apk.png", GuideScreenShotKey.GIFT_SHARE))
        assertTrue(GoatGuideScreenshotLoader.fileNameMatchesScreenshotKey("send_receive_gift.jpg", GuideScreenShotKey.GIFT_REDEEM))
        assertTrue(GoatGuideScreenshotLoader.fileNameMatchesScreenshotKey("exchange.png", GuideScreenShotKey.WALLET_EXCHANGE))
        assertTrue(GoatGuideScreenshotLoader.fileNameMatchesScreenshotKey("vip_transfer.png", GuideScreenShotKey.WALLET_TRANSFER))
        assertTrue(GoatGuideScreenshotLoader.fileNameMatchesScreenshotKey("withdraw.png", GuideScreenShotKey.WALLET_WITHDRAW))

        // Language-specific override takes priority over language-neutral; other languages are ignored
        val files = listOf("recharge.png", "recharge_am.png", "recharge_ar.png")
        assertEquals(
            "recharge_am.png",
            GoatGuideScreenshotLoader.resolveBestFileNameFromList(files, GuideScreenShotKey.WALLET_RECHARGE, AppLanguage.AMHARIC),
        )
        assertEquals(
            "recharge.png",
            GoatGuideScreenshotLoader.resolveBestFileNameFromList(files, GuideScreenShotKey.WALLET_RECHARGE, AppLanguage.ENGLISH),
        )
        assertFalse(
            GoatGuideScreenshotLoader.fileNameMatchesScreenshotKey(
                "recharge_ar.png",
                GuideScreenShotKey.WALLET_RECHARGE,
                AppLanguage.AMHARIC,
            ),
        )

        // Pre-annotated screenshot detection (skip duplicate auto-arrows)
        assertTrue(GoatGuideScreenshotLoader.isPreAnnotatedFileName("recharge_annotated.png"))
        assertTrue(GoatGuideScreenshotLoader.isPreAnnotatedFileName("register_am_arrows.jpg"))
        assertFalse(GoatGuideScreenshotLoader.isPreAnnotatedFileName("recharge.png"))
        assertTrue(
            GoatGuideScreenshotLoader.fileNameMatchesScreenshotKey(
                "recharge_annotated_am.png",
                GuideScreenShotKey.WALLET_RECHARGE,
                AppLanguage.AMHARIC,
            ),
        )
    }
}

