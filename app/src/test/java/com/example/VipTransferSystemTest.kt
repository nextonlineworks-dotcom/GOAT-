package com.example

import com.example.auth.InviteGiftCodeEngine
import com.example.auth.TransferCodeDecodeResult
import com.example.auth.VerificationCodeEngine
import com.example.auth.VipTransferCodeEngine
import com.example.data.BirrTapDao
import com.example.data.GeneratedCodeEntity
import com.example.data.LeaderboardPeerEntity
import com.example.data.SavedPayoutAccountEntity
import com.example.data.TaskClaimEntity
import com.example.data.TransferAuditLogEntity
import com.example.data.UsedVerificationCodeEntity
import com.example.data.UserProfileEntity
import com.example.data.VipMoneyTransferEntity
import com.example.data.WalletTransactionEntity
import com.example.domain.CountryRegistry
import com.example.localization.AppLanguage
import com.example.localization.stringsFor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Comprehensive verification suite for all 12 GOAT VIP Wallet Money Transfer System requirements:
 * 1. VIP user generates transfer code & reserves balance (5,000 -> 4,000 available, 1,000 reserved)
 * 2. Non-VIP user blocked from sending money (backend DAO enforcement + audit log)
 * 3. Recipient successfully receives money within 24 hours
 * 4. Incorrect phone number rejected from redeeming
 * 5. Expired code (>= 24 hours) rejected for recipient
 * 6. Original sender recovers unclaimed money after 24 hours (4,000 -> 5,000, status = REFUNDED)
 * 7. Original sender blocked from refunding before 24-hour expiration
 * 8. Single-use transfer code enforcement
 * 9. Double redemption strictly prevented
 * 10. Double refund strictly prevented & refunded code never redeemable again
 * 11. Exact wallet balance & ledger accounting + immutable audit logs
 * 12. Simultaneous concurrent redemption attempts (10 parallel coroutines) -> strictly 1 success, 9 blocked
 */
class VipTransferSystemTest {

    private lateinit var dao: InMemoryAtomicBirrTapDao
    private val ethiopia = CountryRegistry.byIso("ET")
    private val senderPhone = "+251911111111"
    private val recipientPhone = "+251922222222"
    private val strangerPhone = "+251933333333"
    private val baseTimeMs = 1_750_000_000_000L
    private val todayKey = "2026-12-06"

    @Before
    fun setUp() {
        dao = InMemoryAtomicBirrTapDao()
    }

    private suspend fun seedUser(
        vipLevel: Int,
        coinBalance: Int,
        walletEtb: Double = 50_000.0,
        purchaseWalletEtb: Double = 25_000.0,
    ) {
        dao.upsertProfile(
            UserProfileEntity(
                id = 1,
                displayName = "GOAT Member",
                currentLevel = vipLevel,
                coinBalance = coinBalance,
                walletFiatUsd = ethiopia.localToUsd(walletEtb),
                purchaseWalletUsd = ethiopia.localToUsd(purchaseWalletEtb),
                lastTapDayKey = todayKey,
            )
        )
    }

    private suspend fun availableCoins(): Int =
        dao.getProfileOnce()!!.coinBalance

    private suspend fun reservedCoins(): Int =
        dao.getVipTransfersOnce()
            .filter { it.direction == "SENT" && it.status in listOf("PENDING", "EXPIRED") }
            .sumOf { VipTransferCodeEngine.resolveTransferCoins(it.amountLocal, it.currencyCode, it.amountUsd) }

    private suspend fun sendCoins(
        sender: String,
        recipient: String,
        coinsAmount: Int,
        nowMs: Long = baseTimeMs,
    ): Pair<VipMoneyTransferEntity?, String?> {
        val usd = coinsAmount * com.example.domain.BirrTapConfig.USD_PER_COIN
        val gen = VipTransferCodeEngine.generateTransferCode(
            senderPhone = sender,
            recipientPhone = recipient,
            amountLocal = coinsAmount.toDouble(),
            currencyCode = VipTransferCodeEngine.TRANSFER_CURRENCY_COINS,
            amountUsd = usd,
            nowMs = nowMs,
        ) ?: return null to "INVALID_INPUT"

        val entity = VipMoneyTransferEntity(
            transactionId = gen.transactionId,
            codeHash = gen.codeHash,
            transferCode = gen.transferCode,
            direction = "SENT",
            senderPhone = gen.senderPhone,
            senderPhoneKey = gen.senderPhoneKey,
            recipientPhone = gen.recipientPhone,
            recipientPhoneKey = gen.recipientPhoneKey,
            amountLocal = gen.amountLocal,
            currencyCode = gen.currencyCode,
            amountUsd = gen.amountUsd,
            status = "PENDING",
            createdAtMs = gen.createdAtMs,
            expiresAtMs = gen.expiresAtMs,
        )
        return dao.runAtomic { dao.createVipTransferTransaction(entity, todayKey) }
    }

    private suspend fun receiveOrRefund(
        targetDao: InMemoryAtomicBirrTapDao,
        actorPhone: String,
        rawCode: String,
        nowMs: Long,
    ): Pair<VipMoneyTransferEntity?, String?> = targetDao.runAtomic {
        targetDao.syncExpiredVipTransfersTransaction(nowMs)
        val actorKey = VipTransferCodeEngine.normalizePhoneKey(actorPhone)
        val decode = VipTransferCodeEngine.decodeTransferCode(rawCode)
        if (decode !is TransferCodeDecodeResult.Valid) {
            return@runAtomic null to "TRANSFER_CODE_INVALID"
        }
        val d = decode.data
        when {
            actorKey == d.recipientPhoneKey -> {
                targetDao.redeemVipTransferByRecipientTransaction(
                    transactionId = d.transactionId,
                    codeHash = d.codeHash,
                    senderPhoneDisplay = d.senderPhoneKey,
                    senderPhoneKey = d.senderPhoneKey,
                    recipientPhoneDisplay = actorPhone,
                    recipientPhoneKey = actorKey,
                    amountLocal = d.amountLocal,
                    currencyCode = d.currencyCode,
                    amountUsd = d.amountUsd,
                    createdAtMs = d.createdAtMs,
                    expiresAtMs = d.expiresAtMs,
                    nowMs = nowMs,
                    todayKey = todayKey,
                )
            }
            actorKey == d.senderPhoneKey -> {
                targetDao.refundExpiredVipTransferBySenderTransaction(
                    transactionId = d.transactionId,
                    codeHash = d.codeHash,
                    actorPhoneDisplay = actorPhone,
                    actorPhoneKey = actorKey,
                    expiresAtMs = d.expiresAtMs,
                    nowMs = nowMs,
                    todayKey = todayKey,
                )
            }
            else -> {
                targetDao.insertTransferAuditLog(
                    TransferAuditLogEntity(
                        transactionId = d.transactionId,
                        codeHashPrefix = d.codeHash.take(12),
                        actorPhoneKey = actorKey,
                        action = "REDEEM_DENIED",
                        outcome = "DENIED",
                        amountUsd = d.amountUsd,
                        currencyCode = d.currencyCode,
                        details = "Phone mismatch rejected",
                        createdAtMs = nowMs,
                    )
                )
                null to "WRONG_PHONE_NUMBER"
            }
        }
    }

    // 1. VIP user successfully generates a transfer code & reserves GOAT Coins (500 -> 400 + 100 reserved)
    //    while ETB Wallet & Purchase Wallet remain completely untouched
    @Test
    fun test01_vipUserSuccessfullyGeneratesTransferCode() = runBlocking {
        seedUser(vipLevel = 1, coinBalance = 500, walletEtb = 50_000.0, purchaseWalletEtb = 25_000.0)

        val (created, err) = sendCoins(senderPhone, recipientPhone, 100, baseTimeMs)
        assertNull(err)
        assertNotNull(created)
        assertTrue(created!!.transferCode.startsWith("GOAT-TX-"))
        assertEquals("PENDING", created.status)
        assertEquals("SENT", created.direction)
        assertEquals(VipTransferCodeEngine.TRANSFER_CURRENCY_COINS, created.currencyCode)
        assertEquals(VipTransferCodeEngine.TRANSFER_EXPIRY_MS, created.expiresAtMs - created.createdAtMs)
        assertEquals(400, availableCoins())
        assertEquals(100, reservedCoins())
        // ETB Wallet & Purchase Wallet strictly untouched
        val profile = dao.getProfileOnce()!!
        assertEquals(50_000.0, ethiopia.usdToLocal(profile.walletFiatUsd), 0.05)
        assertEquals(25_000.0, ethiopia.usdToLocal(profile.purchaseWalletUsd), 0.05)

        val logs = dao.getTransferAuditLogsOnce()
        assertTrue(logs.any { it.action == "CODE_GENERATED" && it.outcome == "SUCCESS" })
    }

    // 2. Non-VIP user cannot send GOAT Coins
    @Test
    fun test02_nonVipUserCannotSendMoney() = runBlocking {
        seedUser(vipLevel = 0, coinBalance = 500)

        val (created, err) = sendCoins(senderPhone, recipientPhone, 100, baseTimeMs)
        assertNull(created)
        assertEquals("VIP_REQUIRED", err)
        assertEquals(500, availableCoins())
        assertEquals(0, reservedCoins())
        assertTrue(dao.getVipTransfersOnce().isEmpty())

        val logs = dao.getTransferAuditLogsOnce()
        assertTrue(logs.any { it.action == "CODE_GENERATED" && it.outcome == "DENIED" })
    }

    // 3. Recipient successfully receives GOAT Coins & balances stay accurate across sender & recipient
    @Test
    fun test03_recipientSuccessfullyReceivesMoney() = runBlocking {
        seedUser(vipLevel = 3, coinBalance = 500)
        val (sent, err) = sendCoins(senderPhone, recipientPhone, 100, baseTimeMs)
        assertNull(err)
        assertEquals(400, availableCoins())
        assertEquals(100, reservedCoins())

        // Separate recipient wallet DB
        val recipientDao = InMemoryAtomicBirrTapDao()
        recipientDao.upsertProfile(
            UserProfileEntity(
                id = 1,
                displayName = "Recipient",
                currentLevel = 0,
                coinBalance = 0,
                walletFiatUsd = 0.0,
                purchaseWalletUsd = 0.0,
                lastTapDayKey = todayKey,
            )
        )

        val (received, claimErr) = receiveOrRefund(
            targetDao = recipientDao,
            actorPhone = "0922222222", // local format normalized to same key as +251922222222
            rawCode = sent!!.transferCode,
            nowMs = baseTimeMs + 3_600_000L,
        )
        assertNull(claimErr)
        assertNotNull(received)
        assertEquals("RECEIVED", received!!.status)
        assertEquals("RECEIVED", received.direction)
        val recipientProfile = recipientDao.getProfileOnce()!!
        assertEquals(100, recipientProfile.coinBalance)
        assertEquals(0.0, recipientProfile.walletFiatUsd, 0.0001)
        assertEquals(0.0, recipientProfile.purchaseWalletUsd, 0.0001)
        assertEquals(400, availableCoins())
    }

    // 4. Incorrect phone number cannot redeem a code
    @Test
    fun test04_incorrectPhoneNumberCannotRedeemCode() = runBlocking {
        seedUser(vipLevel = 1, coinBalance = 500)
        val (sent, _) = sendCoins(senderPhone, recipientPhone, 100, baseTimeMs)

        val strangerDao = InMemoryAtomicBirrTapDao()
        strangerDao.upsertProfile(UserProfileEntity(id = 1, coinBalance = 0, lastTapDayKey = todayKey))

        val (res, err) = receiveOrRefund(
            targetDao = strangerDao,
            actorPhone = strangerPhone,
            rawCode = sent!!.transferCode,
            nowMs = baseTimeMs + 60_000L,
        )
        assertNull(res)
        assertEquals("WRONG_PHONE_NUMBER", err)
        assertEquals(0, strangerDao.getProfileOnce()!!.coinBalance)
        assertTrue(strangerDao.getTransferAuditLogsOnce().any { it.action == "REDEEM_DENIED" })
    }

    // 5. Expired codes cannot be redeemed by recipients
    @Test
    fun test05_expiredCodesCannotBeRedeemedByRecipients() = runBlocking {
        seedUser(vipLevel = 1, coinBalance = 500)
        val (sent, _) = sendCoins(senderPhone, recipientPhone, 100, baseTimeMs)

        val recipientDao = InMemoryAtomicBirrTapDao()
        recipientDao.upsertProfile(UserProfileEntity(id = 1, coinBalance = 0, lastTapDayKey = todayKey))

        val after24h = baseTimeMs + VipTransferCodeEngine.TRANSFER_EXPIRY_MS + 1_000L
        val (res, err) = receiveOrRefund(
            targetDao = recipientDao,
            actorPhone = recipientPhone,
            rawCode = sent!!.transferCode,
            nowMs = after24h,
        )
        assertNull(res)
        assertEquals("CODE_EXPIRED", err)
        assertEquals(0, recipientDao.getProfileOnce()!!.coinBalance)
    }

    // 6. Sender can recover unclaimed GOAT Coins after 24 hours (400 -> 500 Coins, status = REFUNDED)
    @Test
    fun test06_senderRecoversUnclaimedMoneyAfter24Hours() = runBlocking {
        seedUser(vipLevel = 1, coinBalance = 500)
        val (sent, _) = sendCoins(senderPhone, recipientPhone, 100, baseTimeMs)
        assertEquals(400, availableCoins())
        assertEquals(100, reservedCoins())

        val after24h = baseTimeMs + VipTransferCodeEngine.TRANSFER_EXPIRY_MS + 5_000L
        val expired = dao.syncExpiredVipTransfersTransaction(after24h)
        assertEquals(1, expired.size)
        assertEquals("EXPIRED", expired.first().status)

        val (refunded, err) = receiveOrRefund(
            targetDao = dao,
            actorPhone = senderPhone,
            rawCode = sent!!.transferCode,
            nowMs = after24h + 1_000L,
        )
        assertNull(err)
        assertNotNull(refunded)
        assertEquals("REFUNDED", refunded!!.status)
        assertEquals(500, availableCoins())
        assertEquals(0, reservedCoins())

        val logs = dao.getTransferAuditLogsOnce()
        assertTrue(logs.any { it.action == "TRANSFER_EXPIRED" && it.outcome == "SUCCESS" })
        assertTrue(logs.any { it.action == "TRANSFER_REFUNDED" && it.outcome == "SUCCESS" })
    }

    // 7. Sender cannot recover GOAT Coins before 24-hour expiration
    @Test
    fun test07_senderCannotRecoverMoneyBeforeExpiration() = runBlocking {
        seedUser(vipLevel = 1, coinBalance = 500)
        val (sent, _) = sendCoins(senderPhone, recipientPhone, 100, baseTimeMs)

        val after12h = baseTimeMs + 12L * 60L * 60L * 1000L
        val (res, err) = receiveOrRefund(
            targetDao = dao,
            actorPhone = senderPhone,
            rawCode = sent!!.transferCode,
            nowMs = after12h,
        )
        assertNull(res)
        assertEquals("REFUND_TOO_EARLY", err)
        assertEquals(400, availableCoins())
        assertEquals(100, reservedCoins())
        assertTrue(dao.getTransferAuditLogsOnce().any { it.action == "REFUND_DENIED" })
    }

    // 8 & 9. Each code works only once; double redemption strictly prevented
    @Test
    fun test08_09_singleUseAndDoubleRedemptionPrevented() = runBlocking {
        seedUser(vipLevel = 2, coinBalance = 500)
        val (sent, _) = sendCoins(senderPhone, recipientPhone, 100, baseTimeMs)

        val recipientDao = InMemoryAtomicBirrTapDao()
        recipientDao.upsertProfile(UserProfileEntity(id = 1, coinBalance = 0, lastTapDayKey = todayKey))

        val (first, firstErr) = receiveOrRefund(recipientDao, recipientPhone, sent!!.transferCode, baseTimeMs + 10_000L)
        assertNull(firstErr)
        assertNotNull(first)
        assertEquals(100, recipientDao.getProfileOnce()!!.coinBalance)

        val (second, secondErr) = receiveOrRefund(recipientDao, recipientPhone, sent.transferCode, baseTimeMs + 20_000L)
        assertNull(second)
        assertEquals("ALREADY_REDEEMED", secondErr)
        assertEquals(100, recipientDao.getProfileOnce()!!.coinBalance)
    }

    // 10. Double refunds prevented & refunded code never redeemable again
    @Test
    fun test10_doubleRefundPreventedAndRefundedCodeNeverRedeemable() = runBlocking {
        seedUser(vipLevel = 1, coinBalance = 500)
        val (sent, _) = sendCoins(senderPhone, recipientPhone, 100, baseTimeMs)

        val after24h = baseTimeMs + VipTransferCodeEngine.TRANSFER_EXPIRY_MS + 10_000L
        val (firstRefund, err1) = receiveOrRefund(dao, senderPhone, sent!!.transferCode, after24h)
        assertNull(err1)
        assertNotNull(firstRefund)
        assertEquals(500, availableCoins())

        val (secondRefund, err2) = receiveOrRefund(dao, senderPhone, sent.transferCode, after24h + 5_000L)
        assertNull(secondRefund)
        assertEquals("ALREADY_REFUNDED", err2)
        assertEquals(500, availableCoins())

        // Recipient trying to redeem an already refunded code is blocked
        val (recipientRetry, err3) = receiveOrRefund(dao, recipientPhone, sent.transferCode, baseTimeMs + 5_000L)
        assertNull(recipientRetry)
        assertEquals("ALREADY_REFUNDED", err3)
        assertEquals(500, availableCoins())
    }

    // 11. Simultaneous concurrent redemption attempts are handled safely (10 parallel coroutines -> strictly 1 succeeds)
    @Test
    fun test11_simultaneousConcurrentRedemptionHandledSafely() = runBlocking {
        seedUser(vipLevel = 4, coinBalance = 500)
        val (sent, _) = sendCoins(senderPhone, recipientPhone, 100, baseTimeMs)

        val recipientDao = InMemoryAtomicBirrTapDao()
        recipientDao.upsertProfile(UserProfileEntity(id = 1, coinBalance = 0, lastTapDayKey = todayKey))

        val results = (1..10).map {
            async(Dispatchers.Default) {
                receiveOrRefund(
                    targetDao = recipientDao,
                    actorPhone = recipientPhone,
                    rawCode = sent!!.transferCode,
                    nowMs = baseTimeMs + 60_000L,
                )
            }
        }.awaitAll()

        val successes = results.count { it.first != null && it.second == null }
        val failures = results.count { it.first == null && it.second != null }

        assertEquals("Exactly 1 concurrent claim must succeed", 1, successes)
        assertEquals("Remaining 9 concurrent claims must be rejected", 9, failures)
        assertEquals(100, recipientDao.getProfileOnce()!!.coinBalance)
    }

    // 12. Security, GOAT Coins-only balance check (ETB/Purchase Wallet cannot fund transfer), tamper resistance & localization
    @Test
    fun test12_securityTamperCheckInsufficientBalanceAndLocalization() = runBlocking {
        // Plenty of ETB Wallet (50,000) & Purchase Wallet (25,000), but only 50 GOAT Coins
        seedUser(vipLevel = 1, coinBalance = 50, walletEtb = 50_000.0, purchaseWalletEtb = 25_000.0)
        val (tooMuch, err) = sendCoins(senderPhone, recipientPhone, 100, baseTimeMs)
        assertNull(tooMuch)
        assertEquals("INSUFFICIENT_BALANCE", err)
        assertEquals(50, availableCoins())
        assertEquals(50_000.0, ethiopia.usdToLocal(dao.getProfileOnce()!!.walletFiatUsd), 0.05)
        assertEquals(25_000.0, ethiopia.usdToLocal(dao.getProfileOnce()!!.purchaseWalletUsd), 0.05)

        val (valid, validErr) = sendCoins(senderPhone, recipientPhone, 20, baseTimeMs)
        assertNull(validErr)
        assertEquals(30, availableCoins())

        // Tamper signature -> must be rejected (flip a non-padding Base64 character inside the signature)
        val tamperIdx = valid!!.transferCode.length - 3
        val origChar = valid.transferCode[tamperIdx]
        val flippedChar = if (origChar == 'A') 'Z' else 'A'
        val tampered = valid.transferCode.substring(0, tamperIdx) + flippedChar + valid.transferCode.substring(tamperIdx + 1)
        assertTrue(VipTransferCodeEngine.decodeTransferCode(tampered) is TransferCodeDecodeResult.TamperedSignature)

        // Share formatting wraps strictly the code in backticks & extracts cleanly
        val sharedText = VipTransferCodeEngine.buildTransferShareMessage(
            senderName = "GOAT Member",
            recipientPhone = recipientPhone,
            formattedAmount = VipTransferCodeEngine.formatCoinsAmount(20),
            transferCode = valid.transferCode,
            transactionId = valid.transactionId,
        )
        assertTrue(sharedText.contains("`${valid.transferCode}`"))
        assertEquals(valid.transferCode, VipTransferCodeEngine.extractTransferCode(sharedText))

        // Verify all 8 app languages have populated localized transfer & warning strings
        val en = stringsFor(AppLanguage.ENGLISH)
        AppLanguage.entries.forEach { lang ->
            val s = stringsFor(lang)
            assertTrue(s.walletTabTransfer.isNotBlank())
            assertTrue(s.transferSendMoneyTab.isNotBlank())
            assertTrue(s.transferReceiveMoneyTab.isNotBlank())
            assertTrue(s.transferStatusPending.isNotBlank())
            assertTrue(s.transferStatusReceived.isNotBlank())
            assertTrue(s.transferStatusExpired.isNotBlank())
            assertTrue(s.transferStatusRefunded.isNotBlank())
            assertTrue(s.transferImportantWarningTitle.isNotBlank())
            assertTrue(s.transferImportantWarningBody.isNotBlank())
            assertTrue(s.transferFieldPhoneWarning.isNotBlank())
            assertTrue(s.transferFieldSelfPhoneWarning.isNotBlank())
            assertTrue(s.transferFieldAmountExceedsWarning.isNotBlank())
            assertTrue(s.transferConfirmDialogTitle.isNotBlank())
            assertTrue(s.transferConfirmDialogBody("+251922222222", "1,000 ETB").isNotBlank())
            assertTrue(s.transferActiveExpiryWarning.isNotBlank())
            assertTrue(s.transferReceiveWarningTitle.isNotBlank())
            assertTrue(s.transferReceiveWarningBody.isNotBlank())
            if (lang != AppLanguage.ENGLISH) {
                assertFalse("Transfer tab should be localized for $lang", s.walletTabTransfer == en.walletTabTransfer)
                assertFalse("Transfer warning title should be localized for $lang", s.transferImportantWarningTitle == en.transferImportantWarningTitle)
                assertFalse("Transfer warning body should be localized for $lang", s.transferImportantWarningBody == en.transferImportantWarningBody)
                assertFalse("Gift one-time badge should be localized for $lang", s.giftOneTimeOnlyBadge == en.giftOneTimeOnlyBadge)
            }
            assertTrue(s.giftOneTimeOnlyBadge.isNotBlank())
            assertTrue(s.giftOneTimeLockedNote.isNotBlank())
        }
    }

    // 13. Inviter rule: invited person can generate a Gift Code strictly ONE TIME ONLY (even across re-registration or concurrent taps)
    @Test
    fun test13_invitedUserCanGenerateGiftCodeStrictlyOneTimeOnly() = runBlocking {
        val deviceKey = InviteGiftCodeEngine.DEVICE_INVITE_GENERATION_LOCK_KEY
        val phone1Key = InviteGiftCodeEngine.phoneInviteGenerationLockKey("0922334455")
        val phone2Key = InviteGiftCodeEngine.phoneInviteGenerationLockKey("0944556677")

        // First generation succeeds
        val firstLock = dao.runAtomic {
            dao.recordOneTimeInviterGiftCodeGeneratedTransaction(deviceKey, phone1Key)
        }
        assertTrue("First gift code generation must succeed", firstLock)

        // Second attempt with the same phone is strictly rejected
        val secondSamePhone = dao.runAtomic {
            dao.recordOneTimeInviterGiftCodeGeneratedTransaction(deviceKey, phone1Key)
        }
        assertFalse("Second gift code generation must be rejected", secondSamePhone)

        // Attempt after resetting/re-registering a new account with a different phone on the same device is ALSO rejected
        dao.resetLocalAccountDataTransaction("New Local Account", todayKey)
        val afterResetDifferentPhone = dao.runAtomic {
            dao.recordOneTimeInviterGiftCodeGeneratedTransaction(deviceKey, phone2Key)
        }
        assertFalse("Device must remain locked to 1 gift code generation even after re-registering", afterResetDifferentPhone)

        // Concurrent generation race -> strictly 1 succeeds
        val freshDao = InMemoryAtomicBirrTapDao()
        val concurrentResults = (1..8).map {
            async(Dispatchers.Default) {
                freshDao.runAtomic {
                    freshDao.recordOneTimeInviterGiftCodeGeneratedTransaction(deviceKey, phone1Key)
                }
            }
        }.awaitAll()
        assertEquals(1, concurrentResults.count { it })
        assertEquals(7, concurrentResults.count { !it })
    }

    // 14. Recharge FT Code / Transaction ID can be used strictly ONE TIME ONLY (blocks reformats, resets, and concurrent duplicates)
    @Test
    fun test14_rechargeFtCodeAndTransactionIdStrictlyOneTimeOnly() = runBlocking {
        fun buildRecharge(rawRef: String): Pair<WalletTransactionEntity, String> {
            val clean = rawRef.trim().uppercase()
            val lockKey = VerificationCodeEngine.rechargeReferenceLockKey(clean)
            val tx = WalletTransactionEntity(
                referenceCode = "RCH-CBE-TEST",
                type = "RECHARGE",
                providerId = "cbe",
                title = "CBE",
                accountHolderName = "Test User",
                accountIdentifier = clean,
                coinsDelta = 0,
                localAmountDelta = 1_000.0,
                currencyCode = "ETB",
                usdEquivalent = ethiopia.localToUsd(1_000.0),
                status = "PENDING_APPROVAL",
            )
            return tx to lockKey
        }

        // 1. First submission of FT-2633-189241 succeeds
        val (tx1, key1) = buildRecharge("FT-2633-189241")
        val first = dao.runAtomic { dao.submitPendingRechargeTransaction(tx1, key1) }
        assertNotNull("First recharge FT code submission must succeed", first)

        // 2. Exact duplicate is rejected
        val second = dao.runAtomic { dao.submitPendingRechargeTransaction(tx1, key1) }
        assertNull("Duplicate FT code must be rejected", second)

        // 3. Reformatted variants (lowercase, no dashes, spaces/slashes) map to same canonical lock key and are rejected
        listOf("ft2633189241", "FT 2633 189241", "FT/2633_189241").forEach { variant ->
            val (txVar, keyVar) = buildRecharge(variant)
            assertEquals(key1, keyVar)
            val blocked = dao.runAtomic { dao.submitPendingRechargeTransaction(txVar, keyVar) }
            assertNull("Reformatted variant '$variant' must be rejected", blocked)
        }

        // 4. Even after resetting local account wallet_transactions, the FT code remains permanently blocked
        dao.resetLocalAccountDataTransaction("Re-Registered User", todayKey)
        val afterReset = dao.runAtomic { dao.submitPendingRechargeTransaction(tx1, key1) }
        assertNull("FT code must remain blocked even after local account reset", afterReset)

        // 5. Concurrent submissions of a brand-new FT code -> strictly 1 succeeds, 7 rejected
        val (txConcurrent, keyConcurrent) = buildRecharge("FT9988776655")
        val concurrent = (1..8).map {
            async(Dispatchers.Default) {
                dao.runAtomic { dao.submitPendingRechargeTransaction(txConcurrent, keyConcurrent) }
            }
        }.awaitAll()
        assertEquals(1, concurrent.count { it != null })
        assertEquals(7, concurrent.count { it == null })
    }

    @Test
    fun purchaseWallet_accumulatesRechargesOnlyAndExclusivelyFundsTapTapAndLevels() = runBlocking {
        val todayKey = "2026-12-06"
        val level1PriceEtb = com.example.domain.LevelCatalog.forLevel(1).priceLocal(ethiopia)

        // Start with plenty of ETB Wallet (50,000 ETB) and GOAT Coins (500), but 0 Purchase Wallet
        dao.upsertProfile(
            UserProfileEntity(
                id = 1,
                displayName = "Purchase Wallet Tester",
                currentLevel = 0,
                coinBalance = 500,
                walletFiatUsd = ethiopia.localToUsd(50_000.0),
                purchaseWalletUsd = 0.0,
                lastTapDayKey = todayKey,
            )
        )

        // 1. Even with 50,000 ETB in ETB Wallet, Tap-Tap and VIP Level purchases MUST fail when Purchase Wallet is 0
        val blockedTap = dao.runAtomic {
            dao.purchaseTapsTransaction(
                localAmountToSpend = 500.0,
                purchasedTaps = 1_000L,
                country = ethiopia,
                referenceCode = "TAP-BLOCKED-1",
                todayKey = todayKey,
            )
        }
        assertNull("Tap-Tap purchase must fail when Purchase Wallet has insufficient funds", blockedTap)

        val blockedLevel = dao.runAtomic {
            dao.purchaseLevelWithLocalCurrencyTransaction(
                targetLevel = 1,
                country = ethiopia,
                referenceCode = "LVL-BLOCKED-1",
                todayKey = todayKey,
            )
        }
        assertNull("VIP Level purchase must fail when Purchase Wallet has insufficient funds", blockedLevel)

        // 2. ETB Wallet <-> GOAT Coins exchange still works as before and never touches Purchase Wallet
        val sellTx = dao.runAtomic {
            dao.exchangeCoinsToCurrencyTransaction(
                coinsToSell = 100,
                country = ethiopia,
                referenceCode = "EX-SELL-1",
                todayKey = todayKey,
            )
        }
        assertNotNull("Coin -> ETB exchange must succeed", sellTx)
        val afterSell = dao.getProfileOnce()!!
        assertEquals(400, afterSell.coinBalance)
        assertEquals(51_000.0, ethiopia.usdToLocal(afterSell.walletFiatUsd), 0.05)
        assertEquals(0.0, afterSell.purchaseWalletUsd, 0.0001)

        val buyTx = dao.runAtomic {
            dao.exchangeCurrencyToCoinsTransaction(
                localAmountToSpend = 500.0,
                country = ethiopia,
                referenceCode = "EX-BUY-1",
                todayKey = todayKey,
            )
        }
        assertNotNull("ETB -> Coin exchange must succeed", buyTx)
        val afterBuy = dao.getProfileOnce()!!
        assertEquals(450, afterBuy.coinBalance)
        assertEquals(50_500.0, ethiopia.usdToLocal(afterBuy.walletFiatUsd), 0.05)
        assertEquals(0.0, afterBuy.purchaseWalletUsd, 0.0001)

        // 3. Submit two recharges and approve them via both approval paths -> strictly accumulate in Purchase Wallet
        val recharge1Amount = level1PriceEtb
        val recharge2Amount = 700.0

        val pending1 = dao.runAtomic {
            dao.submitPendingRechargeTransaction(
                tx = WalletTransactionEntity(
                    referenceCode = "RCH-PW-1",
                    type = "RECHARGE",
                    providerId = "cbe",
                    title = "CBE",
                    accountHolderName = "Purchase Wallet Tester",
                    accountIdentifier = "FT-PW-10001",
                    coinsDelta = 0,
                    localAmountDelta = recharge1Amount,
                    currencyCode = "ETB",
                    usdEquivalent = ethiopia.localToUsd(recharge1Amount),
                    status = "PENDING_APPROVAL",
                ),
                canonicalRefLockKey = "RECHARGE_REF:FTPW10001",
            )
        }
        assertNotNull(pending1)
        val approved1 = dao.runAtomic {
            dao.approveRechargeTransaction(txId = pending1!!.id, todayKey = todayKey)
        }
        assertNotNull(approved1)

        val pending2 = dao.runAtomic {
            dao.submitPendingRechargeTransaction(
                tx = WalletTransactionEntity(
                    referenceCode = "RCH-PW-2",
                    type = "RECHARGE",
                    providerId = "telebirr",
                    title = "Telebirr",
                    accountHolderName = "Purchase Wallet Tester",
                    accountIdentifier = "FT-PW-10002",
                    coinsDelta = 0,
                    localAmountDelta = recharge2Amount,
                    currencyCode = "ETB",
                    usdEquivalent = ethiopia.localToUsd(recharge2Amount),
                    status = "PENDING_APPROVAL",
                ),
                canonicalRefLockKey = "RECHARGE_REF:FTPW10002",
            )
        }
        assertNotNull(pending2)
        val approved2 = dao.runAtomic {
            dao.verifyAndApproveRechargeWithCode(
                txId = pending2!!.id,
                canonicalCode = "RECHARGE_CODE:PW-APPROVE-2",
                todayKey = todayKey,
            )
        }
        assertNotNull(approved2)

        val afterRecharges = dao.getProfileOnce()!!
        // ETB Wallet remains untouched at 50,500 ETB; Purchase Wallet accumulates both recharges
        assertEquals(50_500.0, ethiopia.usdToLocal(afterRecharges.walletFiatUsd), 0.05)
        assertEquals(
            recharge1Amount + recharge2Amount,
            ethiopia.usdToLocal(afterRecharges.purchaseWalletUsd),
            0.05,
        )

        // 4. Purchase VIP Level 1 -> succeeds and deducts strictly from Purchase Wallet
        val boughtLevel = dao.runAtomic {
            dao.purchaseLevelWithLocalCurrencyTransaction(
                targetLevel = 1,
                country = ethiopia,
                referenceCode = "LVL-OK-1",
                todayKey = todayKey,
            )
        }
        assertNotNull("VIP Level 1 purchase must succeed using Purchase Wallet", boughtLevel)
        val afterLevel = dao.getProfileOnce()!!
        assertEquals(1, afterLevel.currentLevel)
        assertEquals(50_500.0, ethiopia.usdToLocal(afterLevel.walletFiatUsd), 0.05)
        assertEquals(recharge2Amount, ethiopia.usdToLocal(afterLevel.purchaseWalletUsd), 0.05)

        // 5. Purchase Tap-Tap for 500 ETB -> succeeds and deducts strictly from Purchase Wallet (200 ETB left)
        val boughtTaps = dao.runAtomic {
            dao.purchaseTapsTransaction(
                localAmountToSpend = 500.0,
                purchasedTaps = 1_000L,
                country = ethiopia,
                referenceCode = "TAP-OK-1",
                todayKey = todayKey,
            )
        }
        assertNotNull("Tap-Tap purchase must succeed using Purchase Wallet", boughtTaps)
        val afterTaps = dao.getProfileOnce()!!
        assertEquals(50_500.0, ethiopia.usdToLocal(afterTaps.walletFiatUsd), 0.05)
        assertEquals(200.0, ethiopia.usdToLocal(afterTaps.purchaseWalletUsd), 0.05)

        // 6. Attempting another 500 ETB Tap-Tap purchase with only 200 ETB left in Purchase Wallet MUST fail
        val blockedTap2 = dao.runAtomic {
            dao.purchaseTapsTransaction(
                localAmountToSpend = 500.0,
                purchasedTaps = 1_000L,
                country = ethiopia,
                referenceCode = "TAP-BLOCKED-2",
                todayKey = todayKey,
            )
        }
        assertNull("Subsequent Tap-Tap purchase exceeding remaining Purchase Wallet must fail", blockedTap2)
    }

    @Test
    fun tapPurchasePackages_scaledRateAndOneTimePerLevel_resetOnVipUpgrade() = runBlocking {
        val todayKey = "2026-12-07"

        // 1. Uniform scaling: 500 ETB -> 12,500 taps, 1,000 ETB -> 25,000 taps, 50,000 ETB -> 1,250,000 taps
        assertEquals(9, ethiopia.tapPurchasePresetsLocal.size)
        assertEquals(12_500L, ethiopia.calculatePurchasedTaps(500.0))
        assertEquals(25_000L, ethiopia.calculatePurchasedTaps(1_000.0))
        assertEquals(50_000L, ethiopia.calculatePurchasedTaps(2_000.0))
        assertEquals(75_000L, ethiopia.calculatePurchasedTaps(3_000.0))
        assertEquals(125_000L, ethiopia.calculatePurchasedTaps(5_000.0))
        assertEquals(250_000L, ethiopia.calculatePurchasedTaps(10_000.0))
        assertEquals(375_000L, ethiopia.calculatePurchasedTaps(15_000.0))
        assertEquals(625_000L, ethiopia.calculatePurchasedTaps(25_000.0))
        assertEquals(1_250_000L, ethiopia.calculatePurchasedTaps(50_000.0))

        // 2. Listed vs unlisted package resolution
        assertEquals(50, ethiopia.resolveTapPurchasePackageCoinUnits(500.0))
        assertEquals(100, ethiopia.resolveTapPurchasePackageCoinUnits(1_000.0))
        assertEquals(5_000, ethiopia.resolveTapPurchasePackageCoinUnits(50_000.0))
        assertNull("Unlisted custom amount must be rejected", ethiopia.resolveTapPurchasePackageCoinUnits(750.0))

        // 3. Seed Level 0 profile with generous Purchase Wallet (10,000 ETB)
        val localDao = InMemoryAtomicBirrTapDao()
        localDao.upsertProfile(
            UserProfileEntity(
                id = 1,
                displayName = "TapPkgUser",
                currentLevel = 0,
                totalTaps = 0L,
                coinBalance = 0,
                purchaseWalletUsd = ethiopia.localToUsd(10_000.0),
                lastTapDayKey = todayKey,
            )
        )

        // 4. First purchase of 500 ETB package at Level 0 succeeds (+12,500 taps, +62 coins at 1x)
        val pkg500 = ethiopia.resolveTapPurchasePackageCoinUnits(500.0)!!
        val buy1 = localDao.runAtomic {
            localDao.purchaseTapsTransaction(
                localAmountToSpend = 500.0,
                purchasedTaps = ethiopia.calculatePurchasedTaps(500.0),
                country = ethiopia,
                referenceCode = "TAP-L0-500-1",
                todayKey = todayKey,
                packageCoinUnits = pkg500,
            )
        }
        assertNotNull("First 500 ETB package purchase at Level 0 must succeed", buy1)
        assertEquals(12_500L, localDao.getProfileOnce()!!.totalTaps)
        assertEquals(62, localDao.getProfileOnce()!!.coinBalance) // 12,500 / 200 * 1x = 62

        // 5. Repeat purchase of 500 ETB package at Level 0 MUST be blocked
        val buy1Repeat = localDao.runAtomic {
            localDao.purchaseTapsTransaction(
                localAmountToSpend = 500.0,
                purchasedTaps = ethiopia.calculatePurchasedTaps(500.0),
                country = ethiopia,
                referenceCode = "TAP-L0-500-2",
                todayKey = todayKey,
                packageCoinUnits = pkg500,
            )
        }
        assertNull("Second purchase of same 500 ETB package at Level 0 must be blocked", buy1Repeat)

        // 6. Different listed package (1,000 ETB) at Level 0 succeeds
        val pkg1000 = ethiopia.resolveTapPurchasePackageCoinUnits(1_000.0)!!
        val buy1000 = localDao.runAtomic {
            localDao.purchaseTapsTransaction(
                localAmountToSpend = 1_000.0,
                purchasedTaps = ethiopia.calculatePurchasedTaps(1_000.0),
                country = ethiopia,
                referenceCode = "TAP-L0-1000-1",
                todayKey = todayKey,
                packageCoinUnits = pkg1000,
            )
        }
        assertNotNull("Different package (1,000 ETB) at Level 0 must succeed", buy1000)

        // 7. Upgrade to VIP Level 1 -> unlocks 500 ETB package fresh again with 2x coin multiplier
        val upgraded = localDao.runAtomic {
            localDao.purchaseLevelWithLocalCurrencyTransaction(
                targetLevel = 1,
                country = ethiopia,
                referenceCode = "LVL-UP-1",
                todayKey = todayKey,
            )
        }
        assertNotNull("VIP Level 1 upgrade must succeed", upgraded)
        assertEquals(1, localDao.getProfileOnce()!!.currentLevel)

        val coinsBeforeL1Buy = localDao.getProfileOnce()!!.coinBalance
        val buy500AtL1 = localDao.runAtomic {
            localDao.purchaseTapsTransaction(
                localAmountToSpend = 500.0,
                purchasedTaps = ethiopia.calculatePurchasedTaps(500.0),
                country = ethiopia,
                referenceCode = "TAP-L1-500-1",
                todayKey = todayKey,
                packageCoinUnits = pkg500,
            )
        }
        assertNotNull("500 ETB package must unlock again after VIP Level upgrade", buy500AtL1)
        // 12,500 taps at Level 1 (2x): 62 cycles * 2 = +124 coins (plus possible remainder carry)
        assertTrue(
            "Upgraded Level 1 purchase must mint 2x coins",
            localDao.getProfileOnce()!!.coinBalance - coinsBeforeL1Buy >= 124,
        )

        // 8. Second 500 ETB purchase at Level 1 is blocked again until Level 2
        val buy500AtL1Repeat = localDao.runAtomic {
            localDao.purchaseTapsTransaction(
                localAmountToSpend = 500.0,
                purchasedTaps = ethiopia.calculatePurchasedTaps(500.0),
                country = ethiopia,
                referenceCode = "TAP-L1-500-2",
                todayKey = todayKey,
                packageCoinUnits = pkg500,
            )
        }
        assertNull("Repeat 500 ETB purchase at Level 1 must be blocked until next level upgrade", buy500AtL1Repeat)
    }

    /**
     * Faithful in-memory Room-compliant BirrTapDao harness enforcing:
     * - Mutex-serialized atomic transactions
     * - Primary key OnConflictStrategy.ABORT on used_verification_codes
     * - Unique index (codeHash, direction) on vip_money_transfers
     * - Conditional SQL status transitions
     */
    private class InMemoryAtomicBirrTapDao : BirrTapDao {
        private val txMutex = Mutex()
        private var nextTransferId = 1
        private var nextTxId = 1
        private var nextAuditId = 1

        private val profileState = MutableStateFlow<UserProfileEntity?>(null)
        private val transfersState = MutableStateFlow<List<VipMoneyTransferEntity>>(emptyList())
        private val walletTxState = MutableStateFlow<List<WalletTransactionEntity>>(emptyList())
        private val usedCodes = linkedSetOf<String>()
        private val auditLogs = mutableListOf<TransferAuditLogEntity>()

        suspend fun <T> runAtomic(block: suspend () -> T): T = txMutex.withLock { block() }

        override fun observeProfile(): Flow<UserProfileEntity?> = profileState
        override suspend fun getProfileOnce(): UserProfileEntity? = profileState.value
        override suspend fun upsertProfile(profile: UserProfileEntity) {
            profileState.value = profile
        }

        override fun observeVipTransfers(): Flow<List<VipMoneyTransferEntity>> = transfersState
        override suspend fun getVipTransfersOnce(): List<VipMoneyTransferEntity> = transfersState.value

        override suspend fun getVipTransferByHashAndDirection(codeHash: String, direction: String): VipMoneyTransferEntity? =
            transfersState.value.firstOrNull { it.codeHash == codeHash && it.direction == direction }

        override suspend fun getVipTransfersByHash(codeHash: String): List<VipMoneyTransferEntity> =
            transfersState.value.filter { it.codeHash == codeHash }

        override suspend fun getExpiredPendingSentTransfers(nowMs: Long): List<VipMoneyTransferEntity> =
            transfersState.value.filter { it.direction == "SENT" && it.status == "PENDING" && it.expiresAtMs <= nowMs }

        override fun observeReservedTransferUsd(): Flow<Double> = transfersState.map { list ->
            list.filter { it.direction == "SENT" && it.status in listOf("PENDING", "EXPIRED") }
                .sumOf { it.amountUsd }
        }

        override suspend fun insertVipTransfer(entity: VipMoneyTransferEntity): Long {
            val dup = transfersState.value.any { it.codeHash == entity.codeHash && it.direction == entity.direction }
            if (dup) throw IllegalStateException("UNIQUE constraint failed: vip_money_transfers(codeHash, direction)")
            val id = nextTransferId++
            transfersState.value = listOf(entity.copy(id = id)) + transfersState.value
            return id.toLong()
        }

        override suspend fun updateVipTransferStatusIfMatches(
            transferId: Int,
            expectedStatus: String,
            newStatus: String,
            settledAtMs: Long,
        ): Int {
            var updated = 0
            transfersState.value = transfersState.value.map { row ->
                if (row.id == transferId && row.status == expectedStatus) {
                    updated = 1
                    row.copy(status = newStatus, settledAtMs = settledAtMs)
                } else {
                    row
                }
            }
            return updated
        }

        override suspend fun settlePendingOrExpiredTransfer(
            transferId: Int,
            newStatus: String,
            settledAtMs: Long,
        ): Int {
            var updated = 0
            transfersState.value = transfersState.value.map { row ->
                if (row.id == transferId && row.status in listOf("PENDING", "EXPIRED")) {
                    updated = 1
                    row.copy(status = newStatus, settledAtMs = settledAtMs)
                } else {
                    row
                }
            }
            return updated
        }

        override suspend fun updateWalletTransactionStatusByRef(referenceCode: String, status: String) {
            walletTxState.value = walletTxState.value.map { tx ->
                if (tx.referenceCode == referenceCode) tx.copy(status = status) else tx
            }
        }

        override suspend fun insertTransferAuditLog(log: TransferAuditLogEntity): Long {
            val id = nextAuditId++
            auditLogs.add(log.copy(id = id))
            return id.toLong()
        }

        override fun observeTransferAuditLogs(): Flow<List<TransferAuditLogEntity>> =
            MutableStateFlow(auditLogs.toList())

        override suspend fun getTransferAuditLogsOnce(): List<TransferAuditLogEntity> = auditLogs.toList()

        override suspend fun insertWalletTransaction(tx: WalletTransactionEntity): Long {
            val id = nextTxId++
            walletTxState.value = listOf(tx.copy(id = id)) + walletTxState.value
            return id.toLong()
        }

        override suspend fun countUsedCode(code: String): Int = if (code in usedCodes) 1 else 0

        override suspend fun insertUsedCode(entity: UsedVerificationCodeEntity) {
            if (!usedCodes.add(entity.code)) {
                throw IllegalStateException("PRIMARY KEY constraint failed: used_verification_codes.code")
            }
        }

        // Unused DAO stubs for unrelated tables
        override fun observeSavedAccounts(): Flow<List<SavedPayoutAccountEntity>> = MutableStateFlow(emptyList())
        override suspend fun findSavedAccount(providerId: String, identifier: String): SavedPayoutAccountEntity? = null
        override suspend fun insertSavedAccount(account: SavedPayoutAccountEntity) {}
        override suspend fun deleteSavedAccount(id: Int) {}
        override fun observeWalletTransactions(): Flow<List<WalletTransactionEntity>> = walletTxState
        override suspend fun getTransactionById(txId: Int): WalletTransactionEntity? =
            walletTxState.value.firstOrNull { it.id == txId }
        override suspend fun getPendingApprovableTransactionsOnce(): List<WalletTransactionEntity> = emptyList()
        override suspend fun countActiveRechargeReference(txRef: String): Int =
            walletTxState.value.count { it.type == "RECHARGE" && it.accountIdentifier.equals(txRef, ignoreCase = true) }
        override suspend fun countTapPackagePurchases(packageKey: String): Int =
            walletTxState.value.count { it.type == "PURCHASE_TAPS" && it.providerId == packageKey }
        override suspend fun getAllRechargeReferencesOnce(): List<String> =
            walletTxState.value.filter { it.type == "RECHARGE" }.map { it.accountIdentifier }
        override suspend fun sumTodayWithdrawalsUsd(startOfDayMillis: Long): Double = 0.0
        override suspend fun updateTransactionStatus(txId: Int, status: String) {
            walletTxState.value = walletTxState.value.map { tx ->
                if (tx.id == txId) tx.copy(status = status) else tx
            }
        }
        override suspend fun updateWithdrawalTaxProof(txId: Int, taxRef: String, taxScreenshotBase64: String) {}
        override suspend fun updateGameBetSettlement(txId: Int, type: String, accountIdentifier: String, coinsDelta: Int, usdEquivalent: Double, status: String) {}
        override fun observeGeneratedCodes(): Flow<List<GeneratedCodeEntity>> = MutableStateFlow(emptyList())
        override suspend fun insertGeneratedCode(entity: GeneratedCodeEntity): Long = 0L
        override fun observeUsedVerificationCodes(): Flow<List<String>> = MutableStateFlow(usedCodes.toList())
        override suspend fun getUsedVerificationCodesOnce(): List<String> = usedCodes.toList()
        override fun observeClaimedTaskKeysForDay(dayKey: String): Flow<List<String>> = MutableStateFlow(emptyList())
        override suspend fun getClaimedTaskKeysForDayOnce(dayKey: String): List<String> = emptyList()
        override suspend fun countTaskClaim(taskKey: String, dayKey: String): Int = 0
        override suspend fun insertTaskClaim(claim: TaskClaimEntity) {}
        override fun observeLeaderboardPeers(): Flow<List<LeaderboardPeerEntity>> = MutableStateFlow(emptyList())
        override suspend fun countLeaderboardPeers(): Int = 0
        override suspend fun minLeaderboardAllTimeCoins(): Int = 0
        override suspend fun maxLeaderboardAllTimeCoins(): Int = 0
        override suspend fun insertLeaderboardPeers(peers: List<LeaderboardPeerEntity>) {}
        override suspend fun clearLeaderboardPeers() {}
        override suspend fun clearSavedAccounts() {}
        override suspend fun clearWalletTransactions() {}
        override suspend fun clearTaskClaims() {}
    }
}
