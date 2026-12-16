package com.example.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "user_profile")
data class UserProfileEntity(
    @PrimaryKey val id: Int = 1,
    val displayName: String = "GOAT Earner",
    val avatarColorLong: Long = 0xFFF5B700L,
    val totalTaps: Long = 0L,
    val currentTapProgress: Int = 0, // 0..49
    val coinBalance: Int = 0,
    val walletFiatUsd: Double = 0.0, // Canonical fiat cash wallet value, displayed in user's tracked country currency
    @ColumnInfo(defaultValue = "0.0") val purchaseWalletUsd: Double = 0.0, // Recharge-only Purchase Wallet strictly for Tap-Tap & VIP Levels
    val lifetimeCoinsEarned: Int = 0,
    val currentLevel: Int = 0, // 0..5
    val dailyTaps: Int = 0,
    val dailyCoinsEarned: Int = 0,
    val dailySpinsUsed: Int = 0,
    val dailyGamesPlayed: Int = 0,
    val dailyExchangesDone: Int = 0,
    val bestCatcherScore: Int = 0,
    val checkInStreak: Int = 0,
    val lastCheckInDayKey: String = "",
    val lastTapDayKey: String = "",
)

@Entity(tableName = "saved_payout_accounts")
data class SavedPayoutAccountEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val providerId: String,
    val accountHolderName: String,
    val accountIdentifier: String,
    val createdAt: Long = System.currentTimeMillis(),
)

/**
 * Unified financial ledger for GOAT Wallet activity:
 * RECHARGE, EXCHANGE_SELL, EXCHANGE_BUY, WITHDRAWAL, LEVEL_PURCHASE, GAME_REWARD, TASK_REWARD
 */
@Entity(tableName = "wallet_transactions")
data class WalletTransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val referenceCode: String,
    val type: String,
    val providerId: String,
    val title: String,
    val accountHolderName: String,
    val accountIdentifier: String,
    val coinsDelta: Int,
    val localAmountDelta: Double,
    val currencyCode: String,
    val usdEquivalent: Double,
    val status: String, // PENDING_APPROVAL, PENDING, TAX_SUBMITTED, APPROVED, REJECTED, COMPLETED, PROCESSING
    val createdAt: Long = System.currentTimeMillis(),
    @ColumnInfo(defaultValue = "") val userPhone: String = "",
    @ColumnInfo(defaultValue = "") val description: String = "",
    @ColumnInfo(defaultValue = "") val screenshotBase64: String = "",
    @ColumnInfo(defaultValue = "") val taxRef: String = "",
    @ColumnInfo(defaultValue = "") val taxScreenshotBase64: String = "",
)

@Entity(tableName = "used_verification_codes")
data class UsedVerificationCodeEntity(
    @PrimaryKey val code: String,
    val txId: Int,
    val usedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "generated_verification_codes")
data class GeneratedCodeEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val code: String,
    val phone: String,
    val amount: String,
    val reference: String,
    val expiryTime: Long, // Epoch seconds
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "task_claims")
data class TaskClaimEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val taskKey: String,
    val dayKey: String,
    val coinsAwarded: Int,
    val claimedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "leaderboard_peers")
data class LeaderboardPeerEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val displayName: String,
    val avatarColorLong: Long,
    val allTimeCoins: Int,
    val weeklyCoins: Int,
    val todayCoins: Int,
    val totalTaps: Long,
)

/**
 * Permanent financial record for GOAT VIP Wallet Money Transfers.
 * Status values: PENDING, RECEIVED, EXPIRED, REFUNDED.
 * Direction values: SENT, RECEIVED.
 */
@Entity(
    tableName = "vip_money_transfers",
    indices = [
        androidx.room.Index(value = ["codeHash", "direction"], unique = true),
        androidx.room.Index(value = ["transactionId"]),
        androidx.room.Index(value = ["status"]),
    ],
)
data class VipMoneyTransferEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val transactionId: String,
    val codeHash: String,
    val transferCode: String,
    val direction: String, // SENT or RECEIVED
    val senderPhone: String,
    val senderPhoneKey: String,
    val recipientPhone: String,
    val recipientPhoneKey: String,
    val amountLocal: Double,
    val currencyCode: String,
    val amountUsd: Double,
    val status: String, // PENDING, RECEIVED, EXPIRED, REFUNDED
    val createdAtMs: Long,
    val expiresAtMs: Long,
    val settledAtMs: Long = 0L,
)

/**
 * Immutable audit log capturing every VIP money transfer attempt, settlement, expiration, and refund.
 */
@Entity(
    tableName = "transfer_audit_logs",
    indices = [
        androidx.room.Index(value = ["transactionId"]),
        androidx.room.Index(value = ["createdAtMs"]),
    ],
)
data class TransferAuditLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val transactionId: String,
    val codeHashPrefix: String,
    val actorPhoneKey: String,
    val action: String, // CODE_GENERATED, TRANSFER_RECEIVED, TRANSFER_EXPIRED, TRANSFER_REFUNDED, REDEEM_DENIED, REFUND_DENIED
    val outcome: String, // SUCCESS or DENIED
    val amountUsd: Double,
    val currencyCode: String,
    val details: String,
    val createdAtMs: Long = System.currentTimeMillis(),
)
