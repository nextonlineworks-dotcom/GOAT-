package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.example.domain.BirrTapConfig
import com.example.domain.LevelCatalog
import com.example.domain.SupportedCountry
import kotlinx.coroutines.flow.Flow
import kotlin.math.max

@Dao
interface BirrTapDao {
    @Query("SELECT * FROM user_profile WHERE id = 1")
    fun observeProfile(): Flow<UserProfileEntity?>

    @Query("SELECT * FROM user_profile WHERE id = 1")
    suspend fun getProfileOnce(): UserProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: UserProfileEntity)

    @Query("SELECT * FROM saved_payout_accounts ORDER BY createdAt DESC")
    fun observeSavedAccounts(): Flow<List<SavedPayoutAccountEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSavedAccount(account: SavedPayoutAccountEntity)

    @Query("DELETE FROM saved_payout_accounts WHERE id = :id")
    suspend fun deleteSavedAccount(id: Int)

    @Query("SELECT * FROM saved_payout_accounts WHERE providerId = :providerId AND accountIdentifier = :identifier LIMIT 1")
    suspend fun findSavedAccount(providerId: String, identifier: String): SavedPayoutAccountEntity?

    @Query("SELECT * FROM wallet_transactions ORDER BY createdAt DESC")
    fun observeWalletTransactions(): Flow<List<WalletTransactionEntity>>

    @Query("SELECT * FROM wallet_transactions WHERE id = :txId LIMIT 1")
    suspend fun getTransactionById(txId: Int): WalletTransactionEntity?

    @Query(
        "SELECT * FROM wallet_transactions " +
            "WHERE (type = 'RECHARGE' AND status = 'PENDING_APPROVAL') " +
            "OR (type = 'WITHDRAWAL' AND status IN ('PENDING', 'TAX_SUBMITTED')) " +
            "ORDER BY createdAt DESC"
    )
    suspend fun getPendingApprovableTransactionsOnce(): List<WalletTransactionEntity>

    @Query(
        "SELECT COUNT(*) FROM wallet_transactions " +
            "WHERE type = 'RECHARGE' AND LOWER(accountIdentifier) = LOWER(:txRef)"
    )
    suspend fun countActiveRechargeReference(txRef: String): Int

    @Query("SELECT accountIdentifier FROM wallet_transactions WHERE type = 'RECHARGE'")
    suspend fun getAllRechargeReferencesOnce(): List<String>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWalletTransaction(tx: WalletTransactionEntity): Long

    @Query("UPDATE wallet_transactions SET status = :status WHERE id = :txId")
    suspend fun updateTransactionStatus(txId: Int, status: String)

    @Query(
        "UPDATE wallet_transactions " +
            "SET taxRef = :taxRef, taxScreenshotBase64 = :taxScreenshotBase64, status = 'TAX_SUBMITTED' " +
            "WHERE id = :txId"
    )
    suspend fun updateWithdrawalTaxProof(
        txId: Int,
        taxRef: String,
        taxScreenshotBase64: String,
    )

    @Query(
        "SELECT COALESCE(SUM(usdEquivalent), 0.0) FROM wallet_transactions " +
            "WHERE type = 'WITHDRAWAL' AND status != 'REJECTED' AND createdAt >= :startOfDayMillis"
    )
    suspend fun sumTodayWithdrawalsUsd(startOfDayMillis: Long): Double

    @Query("SELECT code FROM used_verification_codes")
    fun observeUsedVerificationCodes(): Flow<List<String>>

    @Query("SELECT code FROM used_verification_codes")
    suspend fun getUsedVerificationCodesOnce(): List<String>

    @Query("SELECT COUNT(*) FROM used_verification_codes WHERE code = :code")
    suspend fun countUsedCode(code: String): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertUsedCode(entity: UsedVerificationCodeEntity)

    @Query("SELECT * FROM generated_verification_codes ORDER BY createdAt DESC")
    fun observeGeneratedCodes(): Flow<List<GeneratedCodeEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGeneratedCode(entity: GeneratedCodeEntity): Long

    @Query(
        "UPDATE wallet_transactions " +
            "SET type = :type, accountIdentifier = :accountIdentifier, coinsDelta = :coinsDelta, " +
            "usdEquivalent = :usdEquivalent, status = :status " +
            "WHERE id = :txId"
    )
    suspend fun updateGameBetSettlement(
        txId: Int,
        type: String,
        accountIdentifier: String,
        coinsDelta: Int,
        usdEquivalent: Double,
        status: String,
    )

    @Query("SELECT taskKey FROM task_claims WHERE dayKey = :dayKey")
    fun observeClaimedTaskKeysForDay(dayKey: String): Flow<List<String>>

    @Query("SELECT taskKey FROM task_claims WHERE dayKey = :dayKey")
    suspend fun getClaimedTaskKeysForDayOnce(dayKey: String): List<String>

    @Query("SELECT COUNT(*) FROM task_claims WHERE taskKey = :taskKey AND dayKey = :dayKey")
    suspend fun countTaskClaim(taskKey: String, dayKey: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTaskClaim(claim: TaskClaimEntity)

    @Query("SELECT * FROM leaderboard_peers ORDER BY allTimeCoins DESC")
    fun observeLeaderboardPeers(): Flow<List<LeaderboardPeerEntity>>

    @Query("SELECT COUNT(*) FROM leaderboard_peers")
    suspend fun countLeaderboardPeers(): Int

    @Query("SELECT COALESCE(MIN(allTimeCoins), 0) FROM leaderboard_peers")
    suspend fun minLeaderboardAllTimeCoins(): Int

    @Query("SELECT COALESCE(MAX(allTimeCoins), 0) FROM leaderboard_peers")
    suspend fun maxLeaderboardAllTimeCoins(): Int

    @Query("DELETE FROM leaderboard_peers")
    suspend fun clearLeaderboardPeers()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLeaderboardPeers(peers: List<LeaderboardPeerEntity>)

    @Transaction
    suspend fun replaceLeaderboardPeersTransaction(peers: List<LeaderboardPeerEntity>) {
        clearLeaderboardPeers()
        insertLeaderboardPeers(peers)
    }

    @Query("DELETE FROM saved_payout_accounts")
    suspend fun clearSavedAccounts()

    @Query("DELETE FROM wallet_transactions")
    suspend fun clearWalletTransactions()

    @Query("DELETE FROM task_claims")
    suspend fun clearTaskClaims()

    @Transaction
    suspend fun resetLocalAccountDataTransaction(displayName: String, todayKey: String) {
        val cleaned = displayName.trim().take(28).ifEmpty { "GOAT Earner" }
        clearSavedAccounts()
        clearWalletTransactions()
        clearTaskClaims()
        upsertProfile(
            UserProfileEntity(
                id = 1,
                displayName = cleaned,
                avatarColorLong = 0xFFF5B700L,
                lastTapDayKey = todayKey,
            )
        )
    }

    private fun resetDailyIfNeeded(profile: UserProfileEntity, todayKey: String): UserProfileEntity {
        return if (profile.lastTapDayKey == todayKey) {
            profile
        } else {
            profile.copy(
                dailyTaps = 0,
                dailyCoinsEarned = 0,
                dailySpinsUsed = 0,
                dailyGamesPlayed = 0,
                dailyExchangesDone = 0,
                lastTapDayKey = todayKey,
            )
        }
    }

    @Transaction
    suspend fun applyTapsTransaction(tapDelta: Int, todayKey: String): Int {
        val base = resetDailyIfNeeded(getProfileOnce() ?: UserProfileEntity(lastTapDayKey = todayKey), todayKey)
        val levelSpec = LevelCatalog.forLevel(base.currentLevel)

        val totalProgress = base.currentTapProgress + tapDelta
        val batchesCompleted = totalProgress / BirrTapConfig.TAPS_PER_COIN
        val remainderProgress = totalProgress % BirrTapConfig.TAPS_PER_COIN
        val coinsEarned = batchesCompleted * levelSpec.coinsPer50Taps

        upsertProfile(
            base.copy(
                totalTaps = base.totalTaps + tapDelta,
                currentTapProgress = remainderProgress,
                coinBalance = base.coinBalance + coinsEarned,
                lifetimeCoinsEarned = base.lifetimeCoinsEarned + coinsEarned,
                dailyTaps = base.dailyTaps + tapDelta,
                dailyCoinsEarned = base.dailyCoinsEarned + coinsEarned,
                lastTapDayKey = todayKey,
            )
        )
        return coinsEarned
    }

    @Query("SELECT COUNT(*) FROM wallet_transactions WHERE type = 'PURCHASE_TAPS' AND providerId = :packageKey")
    suspend fun countTapPackagePurchases(packageKey: String): Int

    /**
     * Atomically purchases a listed Tap-Tap package using strictly the user's Purchase Wallet (purchaseWalletUsd).
     * Each listed package can be purchased strictly once per VIP level; upgrading VIP level unlocks a fresh set.
     */
    @Transaction
    suspend fun purchaseTapsTransaction(
        localAmountToSpend: Double,
        purchasedTaps: Long,
        country: SupportedCountry,
        referenceCode: String,
        todayKey: String,
        packageCoinUnits: Int? = null,
    ): WalletTransactionEntity? {
        if (localAmountToSpend <= 0.0 || purchasedTaps <= 0L) return null
        val base = resetDailyIfNeeded(getProfileOnce() ?: UserProfileEntity(lastTapDayKey = todayKey), todayKey)
        val packageKey = if (packageCoinUnits != null) {
            BirrTapConfig.tapPurchasePackageKey(base.currentLevel, packageCoinUnits)
        } else {
            "tap_boost"
        }
        if (packageCoinUnits != null && countTapPackagePurchases(packageKey) > 0) {
            return null
        }

        val usdCost = country.localToUsd(localAmountToSpend)
        if (base.purchaseWalletUsd + 0.0005 < usdCost) return null

        val levelSpec = LevelCatalog.forLevel(base.currentLevel)
        val totalProgress = base.currentTapProgress.toLong() + purchasedTaps
        val batchesCompleted = (totalProgress / BirrTapConfig.TAPS_PER_COIN).toInt()
        val remainderProgress = (totalProgress % BirrTapConfig.TAPS_PER_COIN).toInt()
        val coinsEarned = batchesCompleted * levelSpec.coinsPer50Taps

        upsertProfile(
            base.copy(
                totalTaps = base.totalTaps + purchasedTaps,
                currentTapProgress = remainderProgress,
                coinBalance = base.coinBalance + coinsEarned,
                lifetimeCoinsEarned = base.lifetimeCoinsEarned + coinsEarned,
                dailyTaps = (base.dailyTaps.toLong() + purchasedTaps).coerceAtMost(Int.MAX_VALUE.toLong()).toInt(),
                dailyCoinsEarned = base.dailyCoinsEarned + coinsEarned,
                purchaseWalletUsd = (base.purchaseWalletUsd - usdCost).coerceAtLeast(0.0),
                lastTapDayKey = todayKey,
            )
        )

        val formattedTaps = java.lang.String.format(java.util.Locale.US, "%,d", purchasedTaps)
        val tx = WalletTransactionEntity(
            referenceCode = referenceCode,
            type = "PURCHASE_TAPS",
            providerId = packageKey,
            title = "Buy Tap-Tap",
            accountHolderName = base.displayName,
            accountIdentifier = "+$formattedTaps Taps (+$coinsEarned Coins)",
            coinsDelta = coinsEarned,
            localAmountDelta = -localAmountToSpend,
            currencyCode = country.currencyCode,
            usdEquivalent = usdCost,
            status = "COMPLETED",
            description = "Purchased $formattedTaps Tap-Taps using ${country.formatAmount(localAmountToSpend)} from Purchase Wallet (${levelSpec.accountTitle})",
        )
        val insertedId = insertWalletTransaction(tx)
        return tx.copy(id = insertedId.toInt())
    }

    /**
     * Submits a recharge deposit proof with status = PENDING_APPROVAL.
     * Does NOT credit walletFiatUsd until an operator/system approves the transaction.
     * Permanently locks the normalized FT Code / Transaction ID in `used_verification_codes`
     * so each FT Code or Transaction ID can be used strictly ONE TIME ONLY (even across
     * spacing/dash variations, rejections, or local account resets).
     */
    @Transaction
    suspend fun submitPendingRechargeTransaction(
        tx: WalletTransactionEntity,
        canonicalRefLockKey: String,
    ): WalletTransactionEntity? {
        if (canonicalRefLockKey.isBlank()) return null
        if (countUsedCode(canonicalRefLockKey) > 0) return null
        if (countActiveRechargeReference(tx.accountIdentifier) > 0) return null
        val normalizedIncoming = tx.accountIdentifier.filter { it.isLetterOrDigit() }.uppercase()
        if (normalizedIncoming.isEmpty()) return null
        val alreadyExistsNormalized = getAllRechargeReferencesOnce().any { existing ->
            existing.filter { it.isLetterOrDigit() }.uppercase() == normalizedIncoming
        }
        if (alreadyExistsNormalized) return null

        val pendingTx = tx.copy(status = "PENDING_APPROVAL")
        val insertedId = insertWalletTransaction(pendingTx)
        insertUsedCode(
            UsedVerificationCodeEntity(
                code = canonicalRefLockKey,
                txId = insertedId.toInt(),
            )
        )
        return pendingTx.copy(id = insertedId.toInt())
    }

    /**
     * Operator/System approval: atomically verifies the recharge is still PENDING_APPROVAL,
     * marks it APPROVED, and accumulates the recharge strictly in purchaseWalletUsd once.
     */
    @Transaction
    suspend fun approveRechargeTransaction(
        txId: Int,
        todayKey: String,
    ): WalletTransactionEntity? {
        val existing = getTransactionById(txId) ?: return null
        if (existing.type != "RECHARGE" || existing.status != "PENDING_APPROVAL") return null
        val base = resetDailyIfNeeded(getProfileOnce() ?: UserProfileEntity(lastTapDayKey = todayKey), todayKey)
        upsertProfile(
            base.copy(
                purchaseWalletUsd = base.purchaseWalletUsd + existing.usdEquivalent,
            )
        )
        updateTransactionStatus(txId = txId, status = "APPROVED")
        return existing.copy(status = "APPROVED")
    }

    /**
     * Operator/System rejection: atomically marks a PENDING_APPROVAL recharge as REJECTED
     * without crediting any funds to the user's wallet.
     */
    @Transaction
    suspend fun rejectRechargeTransaction(
        txId: Int,
    ): WalletTransactionEntity? {
        val existing = getTransactionById(txId) ?: return null
        if (existing.type != "RECHARGE" || existing.status != "PENDING_APPROVAL") return null
        updateTransactionStatus(txId = txId, status = "REJECTED")
        return existing.copy(status = "REJECTED")
    }

    /**
     * Offline cryptographic recharge approval:
     * Atomically verifies code is unused and recharge is PENDING_APPROVAL,
     * marks code used, sets status APPROVED, and accumulates the recharge strictly in purchaseWalletUsd once.
     */
    @Transaction
    suspend fun verifyAndApproveRechargeWithCode(
        txId: Int,
        canonicalCode: String,
        todayKey: String,
    ): WalletTransactionEntity? {
        if (countUsedCode(canonicalCode) > 0) return null
        val existing = getTransactionById(txId) ?: return null
        if (existing.type != "RECHARGE" || existing.status != "PENDING_APPROVAL") return null
        insertUsedCode(UsedVerificationCodeEntity(code = canonicalCode, txId = txId))
        val base = resetDailyIfNeeded(getProfileOnce() ?: UserProfileEntity(lastTapDayKey = todayKey), todayKey)
        upsertProfile(
            base.copy(
                purchaseWalletUsd = base.purchaseWalletUsd + existing.usdEquivalent,
            )
        )
        updateTransactionStatus(txId = txId, status = "APPROVED")
        return existing.copy(status = "APPROVED")
    }

    /**
     * Submits 12% tax FT Code / Transaction ID and optional receipt screenshot for a pending withdrawal,
     * permanently locking the FT code against reuse and transitioning status from PENDING to TAX_SUBMITTED.
     */
    @Transaction
    suspend fun submitWithdrawalTaxTransaction(
        txId: Int,
        taxRef: String,
        taxScreenshotBase64: String,
        canonicalTaxRefLockKey: String = "",
        rechargeRefLockKey: String = "",
    ): WalletTransactionEntity? {
        val existing = getTransactionById(txId) ?: return null
        if (existing.type != "WITHDRAWAL" || existing.status != "PENDING") return null
        if (canonicalTaxRefLockKey.isNotBlank() && countUsedCode(canonicalTaxRefLockKey) > 0) return null
        if (rechargeRefLockKey.isNotBlank() && countUsedCode(rechargeRefLockKey) > 0) return null
        updateWithdrawalTaxProof(
            txId = txId,
            taxRef = taxRef,
            taxScreenshotBase64 = taxScreenshotBase64,
        )
        if (canonicalTaxRefLockKey.isNotBlank()) {
            insertUsedCode(
                UsedVerificationCodeEntity(
                    code = canonicalTaxRefLockKey,
                    txId = txId,
                )
            )
        }
        return existing.copy(
            taxRef = taxRef,
            taxScreenshotBase64 = taxScreenshotBase64,
            status = "TAX_SUBMITTED",
        )
    }

    /**
     * Offline cryptographic withdrawal / tax approval:
     * Atomically verifies code is unused and withdrawal has completed 12% tax submission (TAX_SUBMITTED),
     * marks code used, and sets status APPROVED.
     */
    @Transaction
    suspend fun verifyAndApproveWithdrawalWithCode(
        txId: Int,
        canonicalCode: String,
    ): WalletTransactionEntity? {
        if (countUsedCode(canonicalCode) > 0) return null
        val existing = getTransactionById(txId) ?: return null
        if (existing.type != "WITHDRAWAL" || existing.status != "TAX_SUBMITTED" || existing.taxRef.isBlank()) return null
        insertUsedCode(UsedVerificationCodeEntity(code = canonicalCode, txId = txId))
        updateTransactionStatus(txId = txId, status = "APPROVED")
        return existing.copy(status = "APPROVED")
    }

    /**
     * Admin manual approval for a PENDING or TAX_SUBMITTED withdrawal.
     */
    @Transaction
    suspend fun approveWithdrawalTransaction(
        txId: Int,
    ): WalletTransactionEntity? {
        val existing = getTransactionById(txId) ?: return null
        if (existing.type != "WITHDRAWAL" || existing.status !in listOf("PENDING", "TAX_SUBMITTED")) return null
        updateTransactionStatus(txId = txId, status = "APPROVED")
        return existing.copy(status = "APPROVED")
    }

    /**
     * Admin manual rejection for a PENDING or TAX_SUBMITTED withdrawal:
     * Atomically marks it REJECTED and refunds tx.usdEquivalent back to walletFiatUsd.
     */
    @Transaction
    suspend fun rejectWithdrawalAndRefundTransaction(
        txId: Int,
        todayKey: String,
    ): WalletTransactionEntity? {
        val existing = getTransactionById(txId) ?: return null
        if (existing.type != "WITHDRAWAL" || existing.status !in listOf("PENDING", "TAX_SUBMITTED")) return null
        val base = resetDailyIfNeeded(getProfileOnce() ?: UserProfileEntity(lastTapDayKey = todayKey), todayKey)
        upsertProfile(
            base.copy(
                walletFiatUsd = base.walletFiatUsd + existing.usdEquivalent,
            )
        )
        updateTransactionStatus(txId = txId, status = "REJECTED")
        return existing.copy(status = "REJECTED")
    }

    /**
     * Exchange GOAT Coins -> User's Local Currency Cash Wallet (required before withdrawing).
     */
    @Transaction
    suspend fun exchangeCoinsToCurrencyTransaction(
        coinsToSell: Int,
        country: SupportedCountry,
        referenceCode: String,
        todayKey: String,
    ): WalletTransactionEntity? {
        val base = resetDailyIfNeeded(getProfileOnce() ?: UserProfileEntity(lastTapDayKey = todayKey), todayKey)
        if (coinsToSell <= 0 || base.coinBalance < coinsToSell) return null

        val usdGained = coinsToSell * BirrTapConfig.USD_PER_COIN
        val localGained = coinsToSell * country.currencyPerCoin
        upsertProfile(
            base.copy(
                coinBalance = base.coinBalance - coinsToSell,
                walletFiatUsd = base.walletFiatUsd + usdGained,
                dailyExchangesDone = base.dailyExchangesDone + 1,
            )
        )
        val tx = WalletTransactionEntity(
            referenceCode = referenceCode,
            type = "EXCHANGE_SELL",
            providerId = "goat_exchange",
            title = "GOAT Exchange",
            accountHolderName = base.displayName,
            accountIdentifier = "$coinsToSell Coins → ${country.formatAmount(localGained)}",
            coinsDelta = -coinsToSell,
            localAmountDelta = localGained,
            currencyCode = country.currencyCode,
            usdEquivalent = usdGained,
            status = "COMPLETED",
        )
        val insertedId = insertWalletTransaction(tx)
        return tx.copy(id = insertedId.toInt())
    }

    /**
     * Exchange User's Local Currency Cash Wallet -> GOAT Coins (required to purchase VIP levels on platform).
     */
    @Transaction
    suspend fun exchangeCurrencyToCoinsTransaction(
        localAmountToSpend: Double,
        country: SupportedCountry,
        referenceCode: String,
        todayKey: String,
    ): WalletTransactionEntity? {
        val base = resetDailyIfNeeded(getProfileOnce() ?: UserProfileEntity(lastTapDayKey = todayKey), todayKey)
        val coinsGained = (localAmountToSpend / country.currencyPerCoin).toInt()
        if (coinsGained <= 0) return null

        val exactLocalCost = coinsGained * country.currencyPerCoin
        val exactUsdCost = coinsGained * BirrTapConfig.USD_PER_COIN
        if (base.walletFiatUsd + 0.0005 < exactUsdCost) return null

        upsertProfile(
            base.copy(
                coinBalance = base.coinBalance + coinsGained,
                walletFiatUsd = (base.walletFiatUsd - exactUsdCost).coerceAtLeast(0.0),
                dailyExchangesDone = base.dailyExchangesDone + 1,
            )
        )
        val tx = WalletTransactionEntity(
            referenceCode = referenceCode,
            type = "EXCHANGE_BUY",
            providerId = "goat_exchange",
            title = "GOAT Exchange",
            accountHolderName = base.displayName,
            accountIdentifier = "${country.formatAmount(exactLocalCost)} → $coinsGained Coins",
            coinsDelta = coinsGained,
            localAmountDelta = -exactLocalCost,
            currencyCode = country.currencyCode,
            usdEquivalent = exactUsdCost,
            status = "COMPLETED",
        )
        val insertedId = insertWalletTransaction(tx)
        return tx.copy(id = insertedId.toInt())
    }

    /**
     * Withdraw strictly deducts from the user's Local Currency Cash Wallet (walletFiatUsd).
     * Users must exchange GOAT Coins into their local currency before withdrawing.
     */
    @Transaction
    suspend fun executeCurrencyWithdrawalTransaction(
        tx: WalletTransactionEntity,
        usdToDeduct: Double,
        saveAccount: Boolean,
        todayKey: String,
    ): WalletTransactionEntity? {
        val base = resetDailyIfNeeded(getProfileOnce() ?: UserProfileEntity(lastTapDayKey = todayKey), todayKey)
        if (usdToDeduct <= 0.0 || base.walletFiatUsd + 0.0005 < usdToDeduct) return null

        upsertProfile(
            base.copy(
                walletFiatUsd = (base.walletFiatUsd - usdToDeduct).coerceAtLeast(0.0),
            )
        )
        val insertedId = insertWalletTransaction(tx)

        if (saveAccount) {
            val existing = findSavedAccount(tx.providerId, tx.accountIdentifier)
            if (existing == null) {
                insertSavedAccount(
                    SavedPayoutAccountEntity(
                        providerId = tx.providerId,
                        accountHolderName = tx.accountHolderName,
                        accountIdentifier = tx.accountIdentifier,
                    )
                )
            }
        }
        return tx.copy(id = insertedId.toInt())
    }

    /**
     * Starter Level (0) is free by default; Levels 1..10 are purchased strictly using
     * the user's Purchase Wallet (`purchaseWalletUsd`, funded exclusively by Recharges).
     */
    @Transaction
    suspend fun purchaseLevelWithLocalCurrencyTransaction(
        targetLevel: Int,
        country: SupportedCountry,
        referenceCode: String,
        todayKey: String,
    ): WalletTransactionEntity? {
        val base = resetDailyIfNeeded(getProfileOnce() ?: UserProfileEntity(lastTapDayKey = todayKey), todayKey)
        if (targetLevel <= base.currentLevel || targetLevel <= 0) return null
        val spec = LevelCatalog.forLevel(targetLevel)
        if (spec.level != targetLevel || spec.priceEtbBase <= 0.0) return null

        val localPrice = spec.priceLocal(country)
        val usdCost = country.localToUsd(localPrice)
        if (base.purchaseWalletUsd + 0.0005 < usdCost) return null

        upsertProfile(
            base.copy(
                purchaseWalletUsd = (base.purchaseWalletUsd - usdCost).coerceAtLeast(0.0),
                currentLevel = targetLevel,
            )
        )
        val tx = WalletTransactionEntity(
            referenceCode = referenceCode,
            type = "LEVEL_PURCHASE",
            providerId = "vip_level",
            title = spec.nameEn,
            accountHolderName = base.displayName,
            accountIdentifier = "${country.formatAmount(localPrice)} • ${spec.tapMultiplierLabel} Tap-Tap",
            coinsDelta = 0,
            localAmountDelta = -localPrice,
            currencyCode = country.currencyCode,
            usdEquivalent = usdCost,
            status = "COMPLETED",
            description = "Upgraded account to ${spec.accountTitle} (${spec.tapMultiplierLabel}: ${BirrTapConfig.TAPS_PER_COIN} Taps = ${spec.coinsPer50Taps} Coins) via Purchase Wallet",
        )
        val insertedId = insertWalletTransaction(tx)
        return tx.copy(id = insertedId.toInt())
    }

    @Transaction
    suspend fun claimTaskTransaction(
        taskKey: String,
        dayKey: String,
        coinsAwarded: Int,
        isCheckIn: Boolean,
        taskTitle: String,
        referenceCode: String,
    ): Boolean {
        if (countTaskClaim(taskKey, dayKey) > 0) return false
        val base = resetDailyIfNeeded(getProfileOnce() ?: UserProfileEntity(lastTapDayKey = dayKey), dayKey)
        val newStreak = if (isCheckIn) (base.checkInStreak % 7) + 1 else base.checkInStreak
        upsertProfile(
            base.copy(
                coinBalance = base.coinBalance + coinsAwarded,
                lifetimeCoinsEarned = base.lifetimeCoinsEarned + coinsAwarded,
                dailyCoinsEarned = base.dailyCoinsEarned + coinsAwarded,
                checkInStreak = newStreak,
                lastCheckInDayKey = if (isCheckIn) dayKey else base.lastCheckInDayKey,
            )
        )
        insertTaskClaim(
            TaskClaimEntity(
                taskKey = taskKey,
                dayKey = dayKey,
                coinsAwarded = coinsAwarded,
            )
        )
        insertWalletTransaction(
            WalletTransactionEntity(
                referenceCode = referenceCode,
                type = "TASK_REWARD",
                providerId = "task_reward",
                title = taskTitle,
                accountHolderName = base.displayName,
                accountIdentifier = "+$coinsAwarded GOAT Coins",
                coinsDelta = coinsAwarded,
                localAmountDelta = 0.0,
                currencyCode = "COINS",
                usdEquivalent = coinsAwarded * BirrTapConfig.USD_PER_COIN,
                status = "COMPLETED",
            )
        )
        return true
    }

    /**
     * Atomically places a GOAT Coin bet before a game round starts.
     * Deducts stakeCoins immediately so players can genuinely lose their wager.
     * Returns the inserted transaction ID (> 0) on success, or -1L if balance is insufficient.
     */
    @Transaction
    suspend fun placeGameBetTransaction(
        gameTitle: String,
        stakeCoins: Int,
        isSpinWheel: Boolean,
        todayKey: String,
        referenceCode: String,
    ): Long {
        if (stakeCoins <= 0) return -1L
        val base = resetDailyIfNeeded(getProfileOnce() ?: UserProfileEntity(lastTapDayKey = todayKey), todayKey)
        if (base.coinBalance < stakeCoins) return -1L

        upsertProfile(
            base.copy(
                coinBalance = base.coinBalance - stakeCoins,
                dailyGamesPlayed = base.dailyGamesPlayed + 1,
                dailySpinsUsed = if (isSpinWheel) base.dailySpinsUsed + 1 else base.dailySpinsUsed,
            )
        )
        return insertWalletTransaction(
            WalletTransactionEntity(
                referenceCode = referenceCode,
                type = "GAME_BET",
                providerId = "game_bet",
                title = gameTitle,
                accountHolderName = base.displayName,
                accountIdentifier = "Staked $stakeCoins GOAT Coins",
                coinsDelta = -stakeCoins,
                localAmountDelta = 0.0,
                currencyCode = "COINS",
                usdEquivalent = stakeCoins * BirrTapConfig.USD_PER_COIN,
                status = "PROCESSING",
            )
        )
    }

    /**
     * Settles a previously placed GOAT Coin bet after the round concludes.
     * Credits payoutCoins (0 on full loss, >0 on partial return or win) and updates the wallet ledger.
     */
    @Transaction
    suspend fun settleGameBetTransaction(
        txId: Int,
        stakeCoins: Int,
        payoutCoins: Int,
        catcherScore: Int,
        todayKey: String,
    ) {
        val base = resetDailyIfNeeded(getProfileOnce() ?: UserProfileEntity(lastTapDayKey = todayKey), todayKey)
        val safePayout = payoutCoins.coerceAtLeast(0)
        val netDelta = safePayout - stakeCoins
        val netProfit = netDelta.coerceAtLeast(0)

        upsertProfile(
            base.copy(
                coinBalance = base.coinBalance + safePayout,
                lifetimeCoinsEarned = base.lifetimeCoinsEarned + netProfit,
                dailyCoinsEarned = base.dailyCoinsEarned + netProfit,
                bestCatcherScore = max(base.bestCatcherScore, catcherScore),
            )
        )

        if (txId > 0) {
            val isLoss = safePayout < stakeCoins
            val txType = if (isLoss) "GAME_LOSS" else "GAME_REWARD"
            val summary = when {
                safePayout == 0 -> "Bet $stakeCoins → Lost"
                isLoss -> "Bet $stakeCoins → Returned $safePayout Coins"
                else -> "Bet $stakeCoins → Won $safePayout Coins"
            }
            updateGameBetSettlement(
                txId = txId,
                type = txType,
                accountIdentifier = summary,
                coinsDelta = netDelta,
                usdEquivalent = kotlin.math.abs(netDelta) * BirrTapConfig.USD_PER_COIN,
                status = "COMPLETED",
            )
        }
    }

    /**
     * Atomically locks one-time Gift Code generation for an invited user in `used_verification_codes`
     * (both device-level and phone-level keys). Because `used_verification_codes` uses PRIMARY KEY
     * ABORT and is never cleared on account reset, an invited person can generate a Gift Code
     * strictly ONE TIME ONLY to send back to their inviter.
     */
    @Transaction
    suspend fun recordOneTimeInviterGiftCodeGeneratedTransaction(
        deviceLockKey: String,
        phoneLockKey: String,
    ): Boolean {
        if (deviceLockKey.isBlank() || phoneLockKey.isBlank()) return false
        if (countUsedCode(deviceLockKey) > 0 || countUsedCode(phoneLockKey) > 0) {
            return false
        }
        insertUsedCode(UsedVerificationCodeEntity(code = deviceLockKey, txId = 0))
        if (phoneLockKey != deviceLockKey) {
            insertUsedCode(UsedVerificationCodeEntity(code = phoneLockKey, txId = 0))
        }
        return true
    }

    /**
     * Atomically redeems an invite gift bonus code once per invited user's phone key.
     * Credits [bonusCoins] (5 GOAT Coins) and records the dedupe key in `used_verification_codes`
     * so the same invited friend can never grant a second bonus.
     */
    @Transaction
    suspend fun claimInviteGiftBonusTransaction(
        canonicalDedupeKey: String,
        inviteeName: String,
        bonusCoins: Int,
        referenceCode: String,
        todayKey: String,
    ): WalletTransactionEntity? {
        if (bonusCoins <= 0 || canonicalDedupeKey.isBlank()) return null
        if (countUsedCode(canonicalDedupeKey) > 0) return null

        val base = resetDailyIfNeeded(getProfileOnce() ?: UserProfileEntity(lastTapDayKey = todayKey), todayKey)
        upsertProfile(
            base.copy(
                coinBalance = base.coinBalance + bonusCoins,
                lifetimeCoinsEarned = base.lifetimeCoinsEarned + bonusCoins,
                dailyCoinsEarned = base.dailyCoinsEarned + bonusCoins,
            )
        )
        val tx = WalletTransactionEntity(
            referenceCode = referenceCode,
            type = "GIFT_BONUS",
            providerId = "invite_gift",
            title = "Invite Gift Bonus",
            accountHolderName = inviteeName,
            accountIdentifier = "Invited $inviteeName • +$bonusCoins Coins",
            coinsDelta = bonusCoins,
            localAmountDelta = 0.0,
            currencyCode = "COINS",
            usdEquivalent = bonusCoins * BirrTapConfig.USD_PER_COIN,
            status = "COMPLETED",
            description = "One-time +$bonusCoins GOAT Coins bonus from invited friend $inviteeName",
        )
        val insertedId = insertWalletTransaction(tx).toInt()
        insertUsedCode(UsedVerificationCodeEntity(code = canonicalDedupeKey, txId = insertedId))
        return tx.copy(id = insertedId)
    }

    // --- VIP Wallet Money Transfer System ---

    @Query("SELECT * FROM vip_money_transfers ORDER BY createdAtMs DESC")
    fun observeVipTransfers(): Flow<List<VipMoneyTransferEntity>>

    @Query("SELECT * FROM vip_money_transfers ORDER BY createdAtMs DESC")
    suspend fun getVipTransfersOnce(): List<VipMoneyTransferEntity>

    @Query("SELECT * FROM vip_money_transfers WHERE codeHash = :codeHash AND direction = :direction LIMIT 1")
    suspend fun getVipTransferByHashAndDirection(codeHash: String, direction: String): VipMoneyTransferEntity?

    @Query("SELECT * FROM vip_money_transfers WHERE codeHash = :codeHash")
    suspend fun getVipTransfersByHash(codeHash: String): List<VipMoneyTransferEntity>

    @Query("SELECT * FROM vip_money_transfers WHERE direction = 'SENT' AND status = 'PENDING' AND expiresAtMs <= :nowMs")
    suspend fun getExpiredPendingSentTransfers(nowMs: Long): List<VipMoneyTransferEntity>

    @Query(
        "SELECT COALESCE(SUM(amountUsd), 0.0) FROM vip_money_transfers " +
            "WHERE direction = 'SENT' AND status IN ('PENDING', 'EXPIRED')"
    )
    fun observeReservedTransferUsd(): Flow<Double>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertVipTransfer(entity: VipMoneyTransferEntity): Long

    @Query(
        "UPDATE vip_money_transfers SET status = :newStatus, settledAtMs = :settledAtMs " +
            "WHERE id = :transferId AND status = :expectedStatus"
    )
    suspend fun updateVipTransferStatusIfMatches(
        transferId: Int,
        expectedStatus: String,
        newStatus: String,
        settledAtMs: Long,
    ): Int

    @Query(
        "UPDATE vip_money_transfers SET status = :newStatus, settledAtMs = :settledAtMs " +
            "WHERE id = :transferId AND status IN ('PENDING', 'EXPIRED')"
    )
    suspend fun settlePendingOrExpiredTransfer(
        transferId: Int,
        newStatus: String,
        settledAtMs: Long,
    ): Int

    @Query("UPDATE wallet_transactions SET status = :status WHERE referenceCode = :referenceCode")
    suspend fun updateWalletTransactionStatusByRef(referenceCode: String, status: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransferAuditLog(log: TransferAuditLogEntity): Long

    @Query("SELECT * FROM transfer_audit_logs ORDER BY createdAtMs DESC")
    fun observeTransferAuditLogs(): Flow<List<TransferAuditLogEntity>>

    @Query("SELECT * FROM transfer_audit_logs ORDER BY createdAtMs DESC")
    suspend fun getTransferAuditLogsOnce(): List<TransferAuditLogEntity>

    /**
     * Atomically verifies VIP membership (currentLevel >= 1) and available GOAT Coin balance,
     * reserves the transfer coins strictly from `coinBalance`, persists the PENDING transfer record,
     * appends a permanent wallet ledger entry, and records an audit log.
     *
     * Returns pair of (created VipMoneyTransferEntity?, errorCode?).
     */
    @Transaction
    suspend fun createVipTransferTransaction(
        transfer: VipMoneyTransferEntity,
        todayKey: String,
    ): Pair<VipMoneyTransferEntity?, String?> {
        val base = resetDailyIfNeeded(getProfileOnce() ?: UserProfileEntity(lastTapDayKey = todayKey), todayKey)
        val coinsAmount = com.example.auth.VipTransferCodeEngine.resolveTransferCoins(
            amountLocal = transfer.amountLocal,
            currencyCode = transfer.currencyCode,
            amountUsd = transfer.amountUsd,
        )
        val canonicalUsd = coinsAmount * BirrTapConfig.USD_PER_COIN
        if (base.currentLevel < 1) {
            insertTransferAuditLog(
                TransferAuditLogEntity(
                    transactionId = transfer.transactionId,
                    codeHashPrefix = transfer.codeHash.take(12),
                    actorPhoneKey = transfer.senderPhoneKey,
                    action = "CODE_GENERATED",
                    outcome = "DENIED",
                    amountUsd = canonicalUsd,
                    currencyCode = com.example.auth.VipTransferCodeEngine.TRANSFER_CURRENCY_COINS,
                    details = "Non-VIP account (level=${base.currentLevel}) blocked from generating transfer code",
                    createdAtMs = transfer.createdAtMs,
                )
            )
            return null to "VIP_REQUIRED"
        }
        if (coinsAmount < com.example.auth.VipTransferCodeEngine.MIN_TRANSFER_COINS ||
            !transfer.currencyCode.equals(com.example.auth.VipTransferCodeEngine.TRANSFER_CURRENCY_COINS, ignoreCase = true)
        ) {
            return null to "INVALID_AMOUNT"
        }
        if (transfer.senderPhoneKey.isBlank() || transfer.recipientPhoneKey.isBlank() ||
            transfer.senderPhoneKey == transfer.recipientPhoneKey
        ) {
            return null to "INVALID_RECIPIENT"
        }
        if (base.coinBalance < coinsAmount) {
            insertTransferAuditLog(
                TransferAuditLogEntity(
                    transactionId = transfer.transactionId,
                    codeHashPrefix = transfer.codeHash.take(12),
                    actorPhoneKey = transfer.senderPhoneKey,
                    action = "CODE_GENERATED",
                    outcome = "DENIED",
                    amountUsd = canonicalUsd,
                    currencyCode = com.example.auth.VipTransferCodeEngine.TRANSFER_CURRENCY_COINS,
                    details = "Insufficient available GOAT Coins (have=${base.coinBalance}, need=$coinsAmount)",
                    createdAtMs = transfer.createdAtMs,
                )
            )
            return null to "INSUFFICIENT_BALANCE"
        }

        // Deduct & reserve atomically strictly from sender's GOAT Coin balance
        upsertProfile(
            base.copy(
                coinBalance = (base.coinBalance - coinsAmount).coerceAtLeast(0),
            )
        )
        val normalizedTransfer = transfer.copy(
            amountLocal = coinsAmount.toDouble(),
            currencyCode = com.example.auth.VipTransferCodeEngine.TRANSFER_CURRENCY_COINS,
            amountUsd = canonicalUsd,
            status = "PENDING",
            direction = "SENT",
        )
        val insertedId = insertVipTransfer(normalizedTransfer).toInt()
        insertWalletTransaction(
            WalletTransactionEntity(
                referenceCode = transfer.transactionId,
                type = "TRANSFER_SENT",
                providerId = "vip_transfer",
                title = "VIP Coin Transfer Sent",
                accountHolderName = transfer.recipientPhone,
                accountIdentifier = "To ${transfer.recipientPhone} • Reserved 24h",
                coinsDelta = -coinsAmount,
                localAmountDelta = 0.0,
                currencyCode = com.example.auth.VipTransferCodeEngine.TRANSFER_CURRENCY_COINS,
                usdEquivalent = canonicalUsd,
                status = "PENDING",
                createdAt = transfer.createdAtMs,
                userPhone = transfer.senderPhone,
                description = "Reserved $coinsAmount GOAT Coins (${transfer.transactionId}) for recipient ${transfer.recipientPhone}",
            )
        )
        insertTransferAuditLog(
            TransferAuditLogEntity(
                transactionId = transfer.transactionId,
                codeHashPrefix = transfer.codeHash.take(12),
                actorPhoneKey = transfer.senderPhoneKey,
                action = "CODE_GENERATED",
                outcome = "SUCCESS",
                amountUsd = canonicalUsd,
                currencyCode = com.example.auth.VipTransferCodeEngine.TRANSFER_CURRENCY_COINS,
                details = "Reserved $coinsAmount GOAT Coins for ${transfer.recipientPhoneKey}",
                createdAtMs = transfer.createdAtMs,
            )
        )
        return normalizedTransfer.copy(id = insertedId) to null
    }

    /**
     * Atomically redeems a valid, unexpired VIP transfer code for the assigned recipient,
     * crediting strictly GOAT Coins (`coinBalance`).
     * Uses DB-level single-use enforcement (`used_verification_codes` PK ABORT) and conditional
     * status transitions so double-redemption and race conditions are impossible.
     */
    @Transaction
    suspend fun redeemVipTransferByRecipientTransaction(
        transactionId: String,
        codeHash: String,
        senderPhoneDisplay: String,
        senderPhoneKey: String,
        recipientPhoneDisplay: String,
        recipientPhoneKey: String,
        amountLocal: Double,
        currencyCode: String,
        amountUsd: Double,
        createdAtMs: Long,
        expiresAtMs: Long,
        nowMs: Long,
        todayKey: String,
    ): Pair<VipMoneyTransferEntity?, String?> {
        val dedupeKey = "VIP_TX:$codeHash"
        val existingRows = getVipTransfersByHash(codeHash)
        val existingSent = existingRows.firstOrNull { it.direction == "SENT" }
        val existingReceived = existingRows.firstOrNull { it.direction == "RECEIVED" }
        val coinsAmount = com.example.auth.VipTransferCodeEngine.resolveTransferCoins(
            amountLocal = amountLocal,
            currencyCode = currencyCode,
            amountUsd = amountUsd,
        )
        val canonicalUsd = coinsAmount * BirrTapConfig.USD_PER_COIN
        if (coinsAmount < com.example.auth.VipTransferCodeEngine.MIN_TRANSFER_COINS) {
            return null to "INVALID_AMOUNT"
        }

        if (existingReceived != null || existingSent?.status == "RECEIVED") {
            insertTransferAuditLog(
                TransferAuditLogEntity(
                    transactionId = transactionId,
                    codeHashPrefix = codeHash.take(12),
                    actorPhoneKey = recipientPhoneKey,
                    action = "REDEEM_DENIED",
                    outcome = "DENIED",
                    amountUsd = canonicalUsd,
                    currencyCode = com.example.auth.VipTransferCodeEngine.TRANSFER_CURRENCY_COINS,
                    details = "Duplicate redemption blocked (already received)",
                    createdAtMs = nowMs,
                )
            )
            return null to "ALREADY_REDEEMED"
        }
        if (existingSent?.status == "REFUNDED") {
            insertTransferAuditLog(
                TransferAuditLogEntity(
                    transactionId = transactionId,
                    codeHashPrefix = codeHash.take(12),
                    actorPhoneKey = recipientPhoneKey,
                    action = "REDEEM_DENIED",
                    outcome = "DENIED",
                    amountUsd = canonicalUsd,
                    currencyCode = com.example.auth.VipTransferCodeEngine.TRANSFER_CURRENCY_COINS,
                    details = "Redemption blocked (code already refunded to sender)",
                    createdAtMs = nowMs,
                )
            )
            return null to "ALREADY_REFUNDED"
        }
        if (countUsedCode(dedupeKey) > 0) {
            insertTransferAuditLog(
                TransferAuditLogEntity(
                    transactionId = transactionId,
                    codeHashPrefix = codeHash.take(12),
                    actorPhoneKey = recipientPhoneKey,
                    action = "REDEEM_DENIED",
                    outcome = "DENIED",
                    amountUsd = canonicalUsd,
                    currencyCode = com.example.auth.VipTransferCodeEngine.TRANSFER_CURRENCY_COINS,
                    details = "Duplicate redemption blocked by single-use code ledger",
                    createdAtMs = nowMs,
                )
            )
            return null to "ALREADY_REDEEMED"
        }
        if (nowMs >= expiresAtMs || existingSent?.status == "EXPIRED") {
            if (existingSent != null && existingSent.status == "PENDING") {
                updateVipTransferStatusIfMatches(existingSent.id, "PENDING", "EXPIRED", 0L)
                updateWalletTransactionStatusByRef(existingSent.transactionId, "EXPIRED")
            }
            insertTransferAuditLog(
                TransferAuditLogEntity(
                    transactionId = transactionId,
                    codeHashPrefix = codeHash.take(12),
                    actorPhoneKey = recipientPhoneKey,
                    action = "REDEEM_DENIED",
                    outcome = "DENIED",
                    amountUsd = canonicalUsd,
                    currencyCode = com.example.auth.VipTransferCodeEngine.TRANSFER_CURRENCY_COINS,
                    details = "Recipient attempted to claim expired transfer code",
                    createdAtMs = nowMs,
                )
            )
            return null to "CODE_EXPIRED"
        }

        // If sender's row exists locally, atomically transition it PENDING -> RECEIVED
        if (existingSent != null) {
            val updated = updateVipTransferStatusIfMatches(existingSent.id, "PENDING", "RECEIVED", nowMs)
            if (updated != 1) {
                return null to "ALREADY_REDEEMED"
            }
            updateWalletTransactionStatusByRef(existingSent.transactionId, "COMPLETED")
        }

        val base = resetDailyIfNeeded(getProfileOnce() ?: UserProfileEntity(lastTapDayKey = todayKey), todayKey)
        upsertProfile(
            base.copy(
                coinBalance = base.coinBalance + coinsAmount,
            )
        )

        val walletTx = WalletTransactionEntity(
            referenceCode = "$transactionId-RCV",
            type = "TRANSFER_RECEIVED",
            providerId = "vip_transfer",
            title = "VIP Coin Transfer Received",
            accountHolderName = senderPhoneDisplay,
            accountIdentifier = "From $senderPhoneDisplay • Ref $transactionId",
            coinsDelta = coinsAmount,
            localAmountDelta = 0.0,
            currencyCode = com.example.auth.VipTransferCodeEngine.TRANSFER_CURRENCY_COINS,
            usdEquivalent = canonicalUsd,
            status = "COMPLETED",
            createdAt = nowMs,
            userPhone = recipientPhoneDisplay,
            description = "Claimed $coinsAmount GOAT Coins ($transactionId) from $senderPhoneDisplay",
        )
        val walletTxId = insertWalletTransaction(walletTx).toInt()
        insertUsedCode(UsedVerificationCodeEntity(code = dedupeKey, txId = walletTxId, usedAt = nowMs))

        val receivedRow = VipMoneyTransferEntity(
            transactionId = transactionId,
            codeHash = codeHash,
            transferCode = "",
            direction = "RECEIVED",
            senderPhone = existingSent?.senderPhone ?: senderPhoneDisplay,
            senderPhoneKey = senderPhoneKey,
            recipientPhone = recipientPhoneDisplay,
            recipientPhoneKey = recipientPhoneKey,
            amountLocal = coinsAmount.toDouble(),
            currencyCode = com.example.auth.VipTransferCodeEngine.TRANSFER_CURRENCY_COINS,
            amountUsd = canonicalUsd,
            status = "RECEIVED",
            createdAtMs = createdAtMs,
            expiresAtMs = expiresAtMs,
            settledAtMs = nowMs,
        )
        val insertedTransferId = insertVipTransfer(receivedRow).toInt()

        insertTransferAuditLog(
            TransferAuditLogEntity(
                transactionId = transactionId,
                codeHashPrefix = codeHash.take(12),
                actorPhoneKey = recipientPhoneKey,
                action = "TRANSFER_RECEIVED",
                outcome = "SUCCESS",
                amountUsd = canonicalUsd,
                currencyCode = com.example.auth.VipTransferCodeEngine.TRANSFER_CURRENCY_COINS,
                details = "Recipient $recipientPhoneKey claimed $coinsAmount GOAT Coins from $senderPhoneKey",
                createdAtMs = nowMs,
            )
        )
        return receivedRow.copy(id = insertedTransferId) to null
    }

    /**
     * Atomically refunds an expired unclaimed VIP transfer back to the original sender's
     * GOAT Coin balance (`coinBalance`) after the 24-hour window has elapsed.
     */
    @Transaction
    suspend fun refundExpiredVipTransferBySenderTransaction(
        transactionId: String,
        codeHash: String,
        actorPhoneDisplay: String,
        actorPhoneKey: String,
        expiresAtMs: Long,
        nowMs: Long,
        todayKey: String,
    ): Pair<VipMoneyTransferEntity?, String?> {
        val dedupeKey = "VIP_TX:$codeHash"
        val sentRow = getVipTransferByHashAndDirection(codeHash, "SENT")

        if (sentRow == null || sentRow.senderPhoneKey != actorPhoneKey) {
            insertTransferAuditLog(
                TransferAuditLogEntity(
                    transactionId = transactionId,
                    codeHashPrefix = codeHash.take(12),
                    actorPhoneKey = actorPhoneKey,
                    action = "REFUND_DENIED",
                    outcome = "DENIED",
                    amountUsd = 0.0,
                    currencyCode = "",
                    details = "Unauthorized or unknown transfer refund attempt",
                    createdAtMs = nowMs,
                )
            )
            return null to "UNAUTHORIZED_REFUND"
        }

        val coinsAmount = com.example.auth.VipTransferCodeEngine.resolveTransferCoins(
            amountLocal = sentRow.amountLocal,
            currencyCode = sentRow.currencyCode,
            amountUsd = sentRow.amountUsd,
        )
        val canonicalUsd = coinsAmount * BirrTapConfig.USD_PER_COIN

        if (sentRow.status == "RECEIVED") {
            insertTransferAuditLog(
                TransferAuditLogEntity(
                    transactionId = transactionId,
                    codeHashPrefix = codeHash.take(12),
                    actorPhoneKey = actorPhoneKey,
                    action = "REFUND_DENIED",
                    outcome = "DENIED",
                    amountUsd = canonicalUsd,
                    currencyCode = com.example.auth.VipTransferCodeEngine.TRANSFER_CURRENCY_COINS,
                    details = "Refund blocked because transfer was already claimed by recipient",
                    createdAtMs = nowMs,
                )
            )
            return null to "ALREADY_REDEEMED"
        }

        if (sentRow.status == "REFUNDED" || countUsedCode(dedupeKey) > 0) {
            insertTransferAuditLog(
                TransferAuditLogEntity(
                    transactionId = transactionId,
                    codeHashPrefix = codeHash.take(12),
                    actorPhoneKey = actorPhoneKey,
                    action = "REFUND_DENIED",
                    outcome = "DENIED",
                    amountUsd = canonicalUsd,
                    currencyCode = com.example.auth.VipTransferCodeEngine.TRANSFER_CURRENCY_COINS,
                    details = "Duplicate refund blocked",
                    createdAtMs = nowMs,
                )
            )
            return null to "ALREADY_REFUNDED"
        }

        val effectiveExpiryMs = max(sentRow.expiresAtMs, expiresAtMs)
        if (nowMs < effectiveExpiryMs) {
            insertTransferAuditLog(
                TransferAuditLogEntity(
                    transactionId = transactionId,
                    codeHashPrefix = codeHash.take(12),
                    actorPhoneKey = actorPhoneKey,
                    action = "REFUND_DENIED",
                    outcome = "DENIED",
                    amountUsd = canonicalUsd,
                    currencyCode = com.example.auth.VipTransferCodeEngine.TRANSFER_CURRENCY_COINS,
                    details = "Early refund rejected before 24-hour expiration",
                    createdAtMs = nowMs,
                )
            )
            return null to "REFUND_TOO_EARLY"
        }

        val updated = settlePendingOrExpiredTransfer(sentRow.id, "REFUNDED", nowMs)
        if (updated != 1) {
            return null to "ALREADY_REFUNDED"
        }

        val base = resetDailyIfNeeded(getProfileOnce() ?: UserProfileEntity(lastTapDayKey = todayKey), todayKey)
        upsertProfile(
            base.copy(
                coinBalance = base.coinBalance + coinsAmount,
            )
        )

        updateWalletTransactionStatusByRef(sentRow.transactionId, "REFUNDED")
        val refundTx = WalletTransactionEntity(
            referenceCode = "${sentRow.transactionId}-REF",
            type = "TRANSFER_REFUNDED",
            providerId = "vip_transfer",
            title = "VIP Coin Transfer Refunded",
            accountHolderName = sentRow.recipientPhone,
            accountIdentifier = "Expired transfer recovered • Ref ${sentRow.transactionId}",
            coinsDelta = coinsAmount,
            localAmountDelta = 0.0,
            currencyCode = com.example.auth.VipTransferCodeEngine.TRANSFER_CURRENCY_COINS,
            usdEquivalent = canonicalUsd,
            status = "COMPLETED",
            createdAt = nowMs,
            userPhone = actorPhoneDisplay,
            description = "Recovered unclaimed expired transfer ${sentRow.transactionId} ($coinsAmount GOAT Coins)",
        )
        val refundTxId = insertWalletTransaction(refundTx).toInt()
        insertUsedCode(UsedVerificationCodeEntity(code = dedupeKey, txId = refundTxId, usedAt = nowMs))

        insertTransferAuditLog(
            TransferAuditLogEntity(
                transactionId = sentRow.transactionId,
                codeHashPrefix = codeHash.take(12),
                actorPhoneKey = actorPhoneKey,
                action = "TRANSFER_REFUNDED",
                outcome = "SUCCESS",
                amountUsd = canonicalUsd,
                currencyCode = com.example.auth.VipTransferCodeEngine.TRANSFER_CURRENCY_COINS,
                details = "Sender $actorPhoneKey recovered $coinsAmount GOAT Coins after 24h expiration",
                createdAtMs = nowMs,
            )
        )
        return sentRow.copy(status = "REFUNDED", settledAtMs = nowMs) to null
    }

    /**
     * Atomically marks any PENDING sent transfers whose 24-hour deadline has passed as EXPIRED
     * and writes audit logs for each newly expired transfer.
     */
    @Transaction
    suspend fun syncExpiredVipTransfersTransaction(nowMs: Long): List<VipMoneyTransferEntity> {
        val expiredList = getExpiredPendingSentTransfers(nowMs)
        if (expiredList.isEmpty()) return emptyList()
        val transitioned = mutableListOf<VipMoneyTransferEntity>()
        for (item in expiredList) {
            val updated = updateVipTransferStatusIfMatches(item.id, "PENDING", "EXPIRED", 0L)
            if (updated == 1) {
                updateWalletTransactionStatusByRef(item.transactionId, "EXPIRED")
                insertTransferAuditLog(
                    TransferAuditLogEntity(
                        transactionId = item.transactionId,
                        codeHashPrefix = item.codeHash.take(12),
                        actorPhoneKey = item.senderPhoneKey,
                        action = "TRANSFER_EXPIRED",
                        outcome = "SUCCESS",
                        amountUsd = item.amountUsd,
                        currencyCode = item.currencyCode,
                        details = "Transfer expired after 24h unclaimed; eligible for sender refund",
                        createdAtMs = nowMs,
                    )
                )
                transitioned.add(item.copy(status = "EXPIRED"))
            }
        }
        return transitioned
    }
}
