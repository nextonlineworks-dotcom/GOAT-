package com.example.data

import android.content.Context
import com.example.auth.GiftBonusVerifyResult
import com.example.auth.InviteGiftCodeEngine
import com.example.auth.InviterCodeDecodeResult
import com.example.auth.PasswordSecurity
import com.example.auth.SecureCredentialVault
import com.example.auth.TransferCodeDecodeResult
import com.example.auth.VerificationCodeEngine
import com.example.auth.VerificationResult
import com.example.auth.VipTransferCodeEngine
import com.example.domain.BirrTapConfig
import com.example.domain.CountryRegistry
import com.example.domain.PaymentCatalog
import com.example.domain.PaymentProvider
import com.example.domain.ProcessingTier
import com.example.domain.SupportedCountry
import com.example.localization.AppLanguage
import com.example.notifications.GoatNotificationHelper
import com.example.notifications.GoatWorkScheduler
import com.example.update.InAppUpdateInstaller
import com.example.update.InstallLaunchResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.random.Random

enum class AuthSessionRole {
    USER,
    ADMIN,
}

data class AuthLoginOutcome(
    val role: AuthSessionRole,
    val usedTempRecoveryPassword: Boolean = false,
)

enum class PasskeyRecoveryEligibility {
    ELIGIBLE,
    INVALID_PHONE,
    NO_ACCOUNT,
    PHONE_MISMATCH,
    PASSKEY_NOT_ACTIVATED,
    ADMIN_NOT_SUPPORTED,
}

data class RecoveryPasswordIssued(
    val phoneNumber: String,
    val notificationSent: Boolean,
    val validMinutes: Int,
)

data class InviterAppliedOutcome(
    val inviterName: String,
    val inviterPhone: String,
    val generatedGiftCode: String,
)

data class VipTransferSettleOutcome(
    val transfer: VipMoneyTransferEntity,
    val isRefund: Boolean,
)

class BirrTapRepository(
    private val appContext: Context,
    private val dao: BirrTapDao,
    private val preferencesRepository: UserPreferencesRepository,
) {
    private val transferMutex = Mutex()

    val profileFlow: Flow<UserProfileEntity?> = dao.observeProfile()
        .catch { emit(null) }
    val savedAccountsFlow: Flow<List<SavedPayoutAccountEntity>> = dao.observeSavedAccounts()
        .catch { emit(emptyList()) }
    val walletTransactionsFlow: Flow<List<WalletTransactionEntity>> = dao.observeWalletTransactions()
        .catch { emit(emptyList()) }
    val vipTransfersFlow: Flow<List<VipMoneyTransferEntity>> = dao.observeVipTransfers()
        .catch { emit(emptyList()) }
    val reservedTransferUsdFlow: Flow<Double> = dao.observeReservedTransferUsd()
        .catch { emit(0.0) }
    val transferAuditLogsFlow: Flow<List<TransferAuditLogEntity>> = dao.observeTransferAuditLogs()
        .catch { emit(emptyList()) }
    val leaderboardPeersFlow: Flow<List<LeaderboardPeerEntity>> = dao.observeLeaderboardPeers()
        .catch { emit(emptyList()) }
    val generatedCodesFlow: Flow<List<GeneratedCodeEntity>> = dao.observeGeneratedCodes()
        .catch { emit(emptyList()) }
    val usedCodesFlow: Flow<List<String>> = dao.observeUsedVerificationCodes()
        .catch { emit(emptyList()) }
    val preferencesFlow: Flow<UserPreferences> = preferencesRepository.preferencesFlow

    fun observeClaimedTasksToday(): Flow<List<String>> =
        dao.observeClaimedTaskKeysForDay(currentDayKey())
            .catch { emit(emptyList()) }

    suspend fun ensureInitialized() = withContext(Dispatchers.IO) {
        val today = currentDayKey()
        if (dao.getProfileOnce() == null) {
            dao.upsertProfile(
                UserProfileEntity(
                    id = 1,
                    displayName = "GOAT Earner",
                    avatarColorLong = 0xFFF5B700L,
                    lastTapDayKey = today,
                )
            )
        }
        val todayEpochDay = System.currentTimeMillis() / com.example.domain.LeaderboardLeagueData.MILLIS_PER_DAY
        preferencesRepository.ensureLeaderboardAnchorEpochDay(todayEpochDay)

        val peerCount = dao.countLeaderboardPeers()
        val minPeerCoins = dao.minLeaderboardAllTimeCoins()
        val maxPeerCoins = dao.maxLeaderboardAllTimeCoins()
        if (
            peerCount != com.example.domain.LeaderboardLeagueData.ELITE_TOP_COUNT ||
            minPeerCoins != com.example.domain.LeaderboardLeagueData.TOP_1000_FLOOR_COINS ||
            maxPeerCoins < com.example.domain.LeaderboardLeagueData.TOP_1000_CEILING_COINS - 5_000
        ) {
            dao.replaceLeaderboardPeersTransaction(defaultLocalLeaguePeers())
        }
    }

    suspend fun recordTaps(tapDelta: Int): Int {
        if (tapDelta <= 0) return 0
        return dao.applyTapsTransaction(tapDelta = tapDelta, todayKey = currentDayKey())
    }

    suspend fun updateProfileIdentity(displayName: String, avatarColorLong: Long) {
        val current = dao.getProfileOnce() ?: UserProfileEntity(lastTapDayKey = currentDayKey())
        val cleanedName = displayName.trim().take(28).ifEmpty { current.displayName }
        dao.upsertProfile(
            current.copy(
                displayName = cleanedName,
                avatarColorLong = avatarColorLong,
            )
        )
    }

    suspend fun registerAccount(
        displayName: String,
        rawPhone: String,
        rawPassword: String,
        rememberMe: Boolean = false,
    ): Result<AuthSessionRole> {
        val existingPrefs = preferencesRepository.preferencesFlow.first()
        if (!PasswordSecurity.isValidPhone(rawPhone, existingPrefs.countryIso)) {
            return Result.failure(IllegalArgumentException("INVALID_PHONE"))
        }
        if (!PasswordSecurity.isValidPassword(rawPassword)) {
            return Result.failure(IllegalArgumentException("INVALID_PASSWORD"))
        }
        if (PasswordSecurity.isReservedAdminPhone(rawPhone)) {
            val adminOk = withContext(Dispatchers.Default) {
                PasswordSecurity.verifyAdminCredentials(rawPhone, rawPassword)
            }
            return if (adminOk) {
                Result.success(AuthSessionRole.ADMIN)
            } else {
                Result.failure(IllegalArgumentException("INVALID_CREDENTIALS"))
            }
        }
        val replacingExistingAccount = existingPrefs.hasRegisteredAccount
        if (replacingExistingAccount) {
            val inputKey = PasswordSecurity.phoneMatchKey(rawPhone)
            val storedKey = PasswordSecurity.phoneMatchKey(existingPrefs.registeredPhone)
            if (inputKey == storedKey) {
                return Result.failure(IllegalStateException("ACCOUNT_EXISTS"))
            }
        }
        val normalizedPhone = PasswordSecurity.normalizePhone(rawPhone)
        val passwordHash = withContext(Dispatchers.Default) {
            PasswordSecurity.hashPassword(rawPassword)
        }
        val cleanedName = displayName.trim().take(28)
        if (replacingExistingAccount) {
            dao.resetLocalAccountDataTransaction(
                displayName = cleanedName,
                todayKey = currentDayKey(),
            )
        } else if (cleanedName.isNotEmpty()) {
            val current = dao.getProfileOnce() ?: UserProfileEntity(lastTapDayKey = currentDayKey())
            dao.upsertProfile(current.copy(displayName = cleanedName))
        }
        preferencesRepository.saveRegisteredAccount(
            normalizedPhone = normalizedPhone,
            passwordHash = passwordHash,
        )
        if (rememberMe) {
            val encrypted = withContext(Dispatchers.Default) {
                SecureCredentialVault.encryptForRememberMe(rawPassword)
            }
            preferencesRepository.setRememberMe(enabled = encrypted.isNotBlank(), encryptedPassword = encrypted)
        } else {
            preferencesRepository.setRememberMe(enabled = false)
        }
        GoatWorkScheduler.syncPasskeySecurityReminder(
            context = appContext,
            shouldRemind = true,
            resetSchedule = true,
        )
        return Result.success(AuthSessionRole.USER)
    }

    suspend fun loginAccount(
        rawPhone: String,
        rawPassword: String,
        rememberMe: Boolean = false,
    ): Result<AuthLoginOutcome> {
        val prefs = preferencesRepository.preferencesFlow.first()
        if (!PasswordSecurity.isValidPhone(rawPhone, prefs.countryIso)) {
            return Result.failure(IllegalArgumentException("INVALID_PHONE"))
        }
        if (rawPassword.isEmpty()) {
            return Result.failure(IllegalArgumentException("INVALID_PASSWORD"))
        }
        if (PasswordSecurity.isReservedAdminPhone(rawPhone)) {
            val adminOk = withContext(Dispatchers.Default) {
                PasswordSecurity.verifyAdminCredentials(rawPhone, rawPassword)
            }
            return if (adminOk) {
                Result.success(AuthLoginOutcome(role = AuthSessionRole.ADMIN))
            } else {
                Result.failure(IllegalArgumentException("INVALID_CREDENTIALS"))
            }
        }
        if (!prefs.hasRegisteredAccount) {
            return Result.failure(IllegalStateException("NO_ACCOUNT"))
        }
        val inputKey = PasswordSecurity.phoneMatchKey(rawPhone)
        val storedKey = PasswordSecurity.phoneMatchKey(prefs.registeredPhone)
        if (inputKey != storedKey) {
            return Result.failure(IllegalArgumentException("INVALID_CREDENTIALS"))
        }

        val permanentOk = withContext(Dispatchers.Default) {
            PasswordSecurity.verifyPassword(rawPassword, prefs.registeredPasswordHash)
        }
        if (permanentOk) {
            if (prefs.tempRecoveryPasswordHash.isNotBlank()) {
                preferencesRepository.clearTempRecoveryPassword()
            }
            if (rememberMe) {
                val encrypted = withContext(Dispatchers.Default) {
                    SecureCredentialVault.encryptForRememberMe(rawPassword)
                }
                preferencesRepository.setRememberMe(enabled = encrypted.isNotBlank(), encryptedPassword = encrypted)
            } else {
                preferencesRepository.setRememberMe(enabled = false)
            }
            return Result.success(AuthLoginOutcome(role = AuthSessionRole.USER, usedTempRecoveryPassword = false))
        }

        // Check short-time recovery password if passkey recovery was activated and not expired
        val nowMs = System.currentTimeMillis()
        val hasValidTemp = prefs.passkeyRecoveryEnabled &&
            prefs.tempRecoveryPasswordHash.isNotBlank() &&
            nowMs <= prefs.tempRecoveryPasswordExpiryMs
        if (hasValidTemp) {
            val candidateTemp = rawPassword.trim()
            val tempOk = withContext(Dispatchers.Default) {
                PasswordSecurity.verifyPassword(candidateTemp, prefs.tempRecoveryPasswordHash) ||
                    PasswordSecurity.verifyPassword(candidateTemp.uppercase(Locale.US), prefs.tempRecoveryPasswordHash)
            }
            if (tempOk) {
                // One-time use: invalidate the temporary recovery password right after login
                preferencesRepository.clearTempRecoveryPassword()
                // Never persist a temporary recovery password in Remember Me
                preferencesRepository.setRememberMe(enabled = false)
                return Result.success(AuthLoginOutcome(role = AuthSessionRole.USER, usedTempRecoveryPassword = true))
            }
        } else if (prefs.tempRecoveryPasswordHash.isNotBlank() && nowMs > prefs.tempRecoveryPasswordExpiryMs) {
            preferencesRepository.clearTempRecoveryPassword()
        }

        return Result.failure(IllegalArgumentException("INVALID_CREDENTIALS"))
    }

    suspend fun getRememberedPassword(): String {
        val prefs = preferencesRepository.preferencesFlow.first()
        if (!prefs.rememberMeEnabled || prefs.rememberedPasswordCipher.isBlank()) return ""
        return withContext(Dispatchers.Default) {
            SecureCredentialVault.decryptRememberMe(prefs.rememberedPasswordCipher)
        }
    }

    suspend fun setPasskeyRecoveryEnabled(enabled: Boolean) {
        preferencesRepository.setPasskeyRecoveryEnabled(enabled)
        GoatWorkScheduler.syncPasskeySecurityReminder(
            context = appContext,
            shouldRemind = !enabled,
            resetSchedule = !enabled,
        )
    }

    suspend fun checkPasskeyRecoveryEligibility(rawPhone: String): PasskeyRecoveryEligibility {
        val prefs = preferencesRepository.preferencesFlow.first()
        if (!PasswordSecurity.isValidPhone(rawPhone, prefs.countryIso)) {
            return PasskeyRecoveryEligibility.INVALID_PHONE
        }
        if (PasswordSecurity.isReservedAdminPhone(rawPhone)) {
            return PasskeyRecoveryEligibility.ADMIN_NOT_SUPPORTED
        }
        if (!prefs.hasRegisteredAccount) {
            return PasskeyRecoveryEligibility.NO_ACCOUNT
        }
        val inputKey = PasswordSecurity.phoneMatchKey(rawPhone)
        val storedKey = PasswordSecurity.phoneMatchKey(prefs.registeredPhone)
        if (inputKey != storedKey) {
            return PasskeyRecoveryEligibility.PHONE_MISMATCH
        }
        if (!prefs.passkeyRecoveryEnabled) {
            return PasskeyRecoveryEligibility.PASSKEY_NOT_ACTIVATED
        }
        return PasskeyRecoveryEligibility.ELIGIBLE
    }

    suspend fun issueShortTimeRecoveryPassword(rawPhone: String): Result<RecoveryPasswordIssued> {
        val eligibility = checkPasskeyRecoveryEligibility(rawPhone)
        if (eligibility != PasskeyRecoveryEligibility.ELIGIBLE) {
            return Result.failure(IllegalStateException(eligibility.name))
        }
        val prefs = preferencesRepository.preferencesFlow.first()
        val validMinutes = 10
        val tempPassword = PasswordSecurity.generateShortTimeRecoveryPassword(length = 8)
        val tempHash = withContext(Dispatchers.Default) {
            PasswordSecurity.hashPassword(tempPassword)
        }
        val expiryMs = System.currentTimeMillis() + validMinutes * 60_000L
        preferencesRepository.saveTempRecoveryPassword(passwordHash = tempHash, expiryMs = expiryMs)
        val notificationSent = GoatNotificationHelper.showRecoveryPasswordNotification(
            context = appContext,
            language = prefs.language,
            phoneNumber = prefs.registeredPhone,
            tempPassword = tempPassword,
            validMinutes = validMinutes,
        )
        return Result.success(
            RecoveryPasswordIssued(
                phoneNumber = prefs.registeredPhone,
                notificationSent = notificationSent,
                validMinutes = validMinutes,
            ),
        )
    }

    suspend fun changeAccountPassword(
        currentPassword: String,
        newPassword: String,
        allowRecoveryBypass: Boolean,
    ): Result<Unit> {
        if (!PasswordSecurity.isValidPassword(newPassword)) {
            return Result.failure(IllegalArgumentException("INVALID_NEW_PASSWORD"))
        }
        val prefs = preferencesRepository.preferencesFlow.first()
        if (!prefs.hasRegisteredAccount) {
            return Result.failure(IllegalStateException("NO_ACCOUNT"))
        }
        if (!allowRecoveryBypass) {
            val currentOk = withContext(Dispatchers.Default) {
                PasswordSecurity.verifyPassword(currentPassword, prefs.registeredPasswordHash)
            }
            if (!currentOk) {
                return Result.failure(IllegalArgumentException("WRONG_CURRENT_PASSWORD"))
            }
        }
        val newHash = withContext(Dispatchers.Default) {
            PasswordSecurity.hashPassword(newPassword)
        }
        val updatedRememberCipher = if (prefs.rememberMeEnabled) {
            withContext(Dispatchers.Default) {
                SecureCredentialVault.encryptForRememberMe(newPassword)
            }
        } else {
            null
        }
        preferencesRepository.updatePasswordHash(
            newPasswordHash = newHash,
            updatedEncryptedRememberMe = updatedRememberCipher,
        )
        return Result.success(Unit)
    }

    private val rechargeMutex = Mutex()

    suspend fun rechargeWallet(
        provider: PaymentProvider,
        country: SupportedCountry,
        localAmount: Double,
        transactionReference: String,
        senderName: String,
        screenshotBase64: String = "",
    ): Result<WalletTransactionEntity> = rechargeMutex.withLock {
        if (!PaymentCatalog.isRechargeProviderAvailable(provider.id)) {
            return@withLock Result.failure(IllegalArgumentException("COMING_SOON"))
        }
        if (localAmount + 0.001 < country.minRechargeLocal) {
            return@withLock Result.failure(
                IllegalArgumentException("Minimum recharge is ${country.formatAmount(country.minRechargeLocal)}")
            )
        }
        val cleanTxRef = transactionReference.trim().uppercase(Locale.US)
        if (!PaymentCatalog.validateTransactionReference(cleanTxRef)) {
            return@withLock Result.failure(IllegalArgumentException("INVALID_TX_REF"))
        }
        val canonicalRefLockKey = VerificationCodeEngine.rechargeReferenceLockKey(cleanTxRef)
        if (canonicalRefLockKey.isBlank()) {
            return@withLock Result.failure(IllegalArgumentException("INVALID_TX_REF"))
        }
        val prefs = preferencesRepository.preferencesFlow.first()
        val usdToAdd = country.localToUsd(localAmount)
        val tx = WalletTransactionEntity(
            referenceCode = buildReferenceCode("RCH-${provider.shortCode}"),
            type = "RECHARGE",
            providerId = provider.id,
            title = provider.nameEn,
            accountHolderName = senderName.trim().ifEmpty { "Bank Transfer Proof" },
            accountIdentifier = cleanTxRef,
            coinsDelta = 0,
            localAmountDelta = localAmount,
            currencyCode = country.currencyCode,
            usdEquivalent = usdToAdd,
            status = "PENDING_APPROVAL",
            createdAt = System.currentTimeMillis(),
            userPhone = prefs.registeredPhone,
            description = "Recharge via ${provider.nameEn}",
            screenshotBase64 = screenshotBase64,
        )
        val saved = dao.submitPendingRechargeTransaction(
            tx = tx,
            canonicalRefLockKey = canonicalRefLockKey,
        ) ?: return@withLock Result.failure(IllegalStateException("DUPLICATE_TX_REF"))
        Result.success(saved)
    }

    suspend fun approveRecharge(txId: Int): Result<WalletTransactionEntity> {
        val approved = dao.approveRechargeTransaction(txId = txId, todayKey = currentDayKey())
            ?: return Result.failure(IllegalStateException("Recharge is no longer pending"))
        val amountFormatted = formatTxLocalAmount(approved.localAmountDelta, approved.currencyCode)
        GoatWorkScheduler.enqueueTransactionNotification(
            context = appContext,
            txId = approved.id,
            txType = "RECHARGE_APPROVED",
            referenceCode = approved.accountIdentifier,
            methodLabel = approved.title,
            amountSummary = amountFormatted,
            delaySeconds = 1L,
            markCompleted = false,
        )
        return Result.success(approved)
    }

    suspend fun rejectRecharge(txId: Int): Result<WalletTransactionEntity> {
        val rejected = dao.rejectRechargeTransaction(txId = txId)
            ?: return Result.failure(IllegalStateException("Recharge is no longer pending"))
        val amountFormatted = formatTxLocalAmount(rejected.localAmountDelta, rejected.currencyCode)
        GoatWorkScheduler.enqueueTransactionNotification(
            context = appContext,
            txId = rejected.id,
            txType = "RECHARGE_REJECTED",
            referenceCode = rejected.accountIdentifier,
            methodLabel = rejected.title,
            amountSummary = amountFormatted,
            delaySeconds = 1L,
            markCompleted = false,
        )
        return Result.success(rejected)
    }

    private fun formatTxLocalAmount(amount: Double, currencyCode: String): String {
        if (currencyCode.equals(VipTransferCodeEngine.TRANSFER_CURRENCY_COINS, ignoreCase = true)) {
            return VipTransferCodeEngine.formatCoinsAmount(kotlin.math.round(amount).toInt())
        }
        val match = CountryRegistry.countries.firstOrNull { it.currencyCode == currencyCode }
        return match?.formatAmount(amount)
            ?: String.format(Locale.US, "%,.2f %s", amount, currencyCode)
    }

    suspend fun exchangeCoinsToCurrency(
        coins: Int,
        country: SupportedCountry,
    ): Result<WalletTransactionEntity> {
        val saved = dao.exchangeCoinsToCurrencyTransaction(
            coinsToSell = coins,
            country = country,
            referenceCode = buildReferenceCode("EXC"),
            todayKey = currentDayKey(),
        )
        return if (saved != null) {
            GoatWorkScheduler.enqueueTransactionNotification(
                context = appContext,
                txId = saved.id,
                txType = saved.type,
                referenceCode = saved.referenceCode,
                methodLabel = "GOAT Exchange",
                amountSummary = saved.accountIdentifier,
                delaySeconds = 2L,
                markCompleted = false,
            )
            Result.success(saved)
        } else {
            Result.failure(IllegalStateException("Insufficient GOAT Coin balance"))
        }
    }

    suspend fun exchangeCurrencyToCoins(
        localAmount: Double,
        country: SupportedCountry,
    ): Result<WalletTransactionEntity> {
        val saved = dao.exchangeCurrencyToCoinsTransaction(
            localAmountToSpend = localAmount,
            country = country,
            referenceCode = buildReferenceCode("EXC"),
            todayKey = currentDayKey(),
        )
        return if (saved != null) {
            GoatWorkScheduler.enqueueTransactionNotification(
                context = appContext,
                txId = saved.id,
                txType = saved.type,
                referenceCode = saved.referenceCode,
                methodLabel = "GOAT Exchange",
                amountSummary = saved.accountIdentifier,
                delaySeconds = 2L,
                markCompleted = false,
            )
            Result.success(saved)
        } else {
            Result.failure(IllegalStateException("Insufficient ${country.currencyCode} wallet balance"))
        }
    }

    suspend fun purchaseTaps(
        localAmount: Double,
        country: SupportedCountry,
    ): Result<WalletTransactionEntity> {
        val packageCoinUnits = country.resolveTapPurchasePackageCoinUnits(localAmount)
            ?: return Result.failure(IllegalArgumentException("INVALID_TAP_PACKAGE"))
        val canonicalLocalAmount = packageCoinUnits * country.currencyPerCoin
        val purchasedTaps = country.calculatePurchasedTaps(canonicalLocalAmount)
        if (purchasedTaps <= 0L) {
            return Result.failure(IllegalArgumentException("INVALID_TAP_PACKAGE"))
        }
        val currentLevel = dao.getProfileOnce()?.currentLevel ?: 0
        val packageKey = BirrTapConfig.tapPurchasePackageKey(currentLevel, packageCoinUnits)
        if (dao.countTapPackagePurchases(packageKey) > 0) {
            return Result.failure(IllegalStateException("PACKAGE_ALREADY_PURCHASED"))
        }
        val saved = dao.purchaseTapsTransaction(
            localAmountToSpend = canonicalLocalAmount,
            purchasedTaps = purchasedTaps,
            country = country,
            referenceCode = buildReferenceCode("TAP"),
            todayKey = currentDayKey(),
            packageCoinUnits = packageCoinUnits,
        )
        return if (saved != null) {
            GoatWorkScheduler.enqueueTransactionNotification(
                context = appContext,
                txId = saved.id,
                txType = saved.type,
                referenceCode = saved.referenceCode,
                methodLabel = "Buy Tap-Tap",
                amountSummary = saved.accountIdentifier,
                delaySeconds = 1L,
                markCompleted = false,
            )
            Result.success(saved)
        } else {
            if (dao.countTapPackagePurchases(packageKey) > 0) {
                Result.failure(IllegalStateException("PACKAGE_ALREADY_PURCHASED"))
            } else {
                Result.failure(IllegalStateException("INSUFFICIENT_PURCHASE_WALLET:${country.currencyCode}"))
            }
        }
    }

    suspend fun requestCurrencyWithdrawal(
        provider: PaymentProvider,
        country: SupportedCountry,
        accountHolderName: String,
        accountIdentifier: String,
        localAmount: Double,
        saveAccount: Boolean,
    ): Result<WalletTransactionEntity> {
        if (!PaymentCatalog.isWithdrawalProviderAllowed(provider.id)) {
            return Result.failure(IllegalArgumentException("WITHDRAWAL_CHANNEL_UNSUPPORTED"))
        }
        val minWithdrawLocal = country.minWithdrawalLocal
        if (localAmount + 0.001 < minWithdrawLocal) {
            return Result.failure(
                IllegalArgumentException("MIN_WITHDRAWAL:${country.formatAmount(minWithdrawLocal)}")
            )
        }
        val prefs = preferencesRepository.preferencesFlow.first()
        if (prefs.requireTaskForWithdraw) {
            val claimedToday = dao.getClaimedTaskKeysForDayOnce(currentDayKey())
            if (claimedToday.isEmpty()) {
                return Result.failure(IllegalStateException("TASK_PREREQ_REQUIRED"))
            }
        }
        val usdToDeduct = country.localToUsd(localAmount)
        val todayWithdrawUsd = dao.sumTodayWithdrawalsUsd(startOfTodayMillis())
        if (todayWithdrawUsd + usdToDeduct > DAILY_WITHDRAWAL_LIMIT_USD + 0.001) {
            val remainingLocal = country.usdToLocal((DAILY_WITHDRAWAL_LIMIT_USD - todayWithdrawUsd).coerceAtLeast(0.0))
            return Result.failure(
                IllegalStateException("DAILY_LIMIT:${country.formatAmount(remainingLocal)}")
            )
        }
        val tx = WalletTransactionEntity(
            referenceCode = buildReferenceCode("WD-${provider.shortCode}"),
            type = "WITHDRAWAL",
            providerId = provider.id,
            title = provider.nameEn,
            accountHolderName = accountHolderName.trim(),
            accountIdentifier = accountIdentifier.trim(),
            coinsDelta = 0,
            localAmountDelta = -localAmount,
            currencyCode = country.currencyCode,
            usdEquivalent = usdToDeduct,
            status = "PENDING",
            createdAt = System.currentTimeMillis(),
            userPhone = prefs.registeredPhone,
            description = "Payout to ${provider.nameEn} (0–72 hours)",
        )
        val saved = dao.executeCurrencyWithdrawalTransaction(
            tx = tx,
            usdToDeduct = usdToDeduct,
            saveAccount = saveAccount,
            todayKey = currentDayKey(),
        )
        return if (saved != null) {
            if (saveAccount) {
                preferencesRepository.saveWithdrawalAccount(
                    providerId = provider.id,
                    accountNumber = accountIdentifier.trim(),
                    accountHolderName = accountHolderName.trim(),
                )
            }
            GoatWorkScheduler.enqueueTransactionNotification(
                context = appContext,
                txId = saved.id,
                txType = saved.type,
                referenceCode = saved.referenceCode,
                methodLabel = provider.nameEn,
                amountSummary = country.formatAmount(localAmount),
                delaySeconds = 2L,
                markCompleted = false,
            )
            Result.success(saved)
        } else {
            Result.failure(IllegalStateException("Insufficient ${country.currencyCode} cash wallet balance"))
        }
    }

    suspend fun submitWithdrawalTaxProof(
        txId: Int,
        taxRef: String,
        taxScreenshotBase64: String,
    ): Result<WalletTransactionEntity> {
        val cleanRef = taxRef.trim().uppercase(Locale.US)
        if (!PaymentCatalog.validateTransactionReference(cleanRef)) {
            return Result.failure(IllegalArgumentException("INVALID_TX_REF"))
        }
        val taxLockKey = VerificationCodeEngine.withdrawalTaxReferenceLockKey(cleanRef)
        val rechargeLockKey = VerificationCodeEngine.rechargeReferenceLockKey(cleanRef)
        if (
            taxLockKey.isBlank() ||
            dao.countUsedCode(taxLockKey) > 0 ||
            (rechargeLockKey.isNotBlank() && dao.countUsedCode(rechargeLockKey) > 0)
        ) {
            return Result.failure(IllegalArgumentException("DUPLICATE_TX_REF"))
        }
        val updated = dao.submitWithdrawalTaxTransaction(
            txId = txId,
            taxRef = cleanRef,
            taxScreenshotBase64 = taxScreenshotBase64,
            canonicalTaxRefLockKey = taxLockKey,
            rechargeRefLockKey = rechargeLockKey,
        ) ?: return Result.failure(IllegalStateException("Withdrawal is not awaiting 12% tax submission"))
        return Result.success(updated)
    }

    private fun candidatePhonesForTransaction(
        tx: WalletTransactionEntity,
        prefs: UserPreferences,
    ): List<String> = buildList {
        if (tx.userPhone.isNotBlank()) add(tx.userPhone)
        if (prefs.registeredPhone.isNotBlank()) add(prefs.registeredPhone)
    }

    private fun candidateRefsForTransaction(tx: WalletTransactionEntity): List<String> = buildList {
        if (tx.type == "WITHDRAWAL") {
            // Withdrawals MUST verify against the submitted 12% tax FT Code / Transaction ID
            if (tx.taxRef.isNotBlank()) add(tx.taxRef)
        } else {
            if (tx.accountIdentifier.isNotBlank()) add(tx.accountIdentifier)
            if (tx.referenceCode.isNotBlank()) add(tx.referenceCode)
        }
    }

    private fun candidateAmountsForTransaction(tx: WalletTransactionEntity): List<Double> {
        val baseAmount = abs(tx.localAmountDelta)
        return if (tx.type == "WITHDRAWAL") {
            // Accept admin code generated with either the Withdrawal Amount or the 12% Tax Amount
            listOf(baseAmount, BirrTapConfig.calculateWithdrawalTax(baseAmount))
        } else {
            listOf(baseAmount)
        }
    }

    private suspend fun finalizeVerifiedTransaction(
        tx: WalletTransactionEntity,
        canonicalCode: String,
    ): Result<WalletTransactionEntity> {
        return when (tx.type) {
            "RECHARGE" -> {
                val approved = dao.verifyAndApproveRechargeWithCode(
                    txId = tx.id,
                    canonicalCode = canonicalCode,
                    todayKey = currentDayKey(),
                ) ?: return Result.failure(IllegalStateException("CODE_ALREADY_USED"))
                val amountFormatted = formatTxLocalAmount(approved.localAmountDelta, approved.currencyCode)
                GoatWorkScheduler.enqueueTransactionNotification(
                    context = appContext,
                    txId = approved.id,
                    txType = "RECHARGE_APPROVED",
                    referenceCode = approved.accountIdentifier,
                    methodLabel = approved.title,
                    amountSummary = amountFormatted,
                    delaySeconds = 1L,
                    markCompleted = false,
                )
                Result.success(approved)
            }
            "WITHDRAWAL" -> {
                val approved = dao.verifyAndApproveWithdrawalWithCode(
                    txId = tx.id,
                    canonicalCode = canonicalCode,
                ) ?: return Result.failure(IllegalStateException("CODE_ALREADY_USED"))
                val amountFormatted = formatTxLocalAmount(abs(approved.localAmountDelta), approved.currencyCode)
                GoatWorkScheduler.enqueueTransactionNotification(
                    context = appContext,
                    txId = approved.id,
                    txType = "WITHDRAWAL_APPROVED",
                    referenceCode = approved.taxRef.ifBlank { approved.referenceCode },
                    methodLabel = approved.title,
                    amountSummary = amountFormatted,
                    delaySeconds = 1L,
                    markCompleted = false,
                )
                Result.success(approved)
            }
            else -> Result.failure(IllegalStateException("Unsupported transaction type"))
        }
    }

    suspend fun verifyTransactionWithCode(
        txId: Int,
        enteredCode: String,
    ): Result<WalletTransactionEntity> {
        val tx = dao.getTransactionById(txId)
            ?: return Result.failure(IllegalStateException("Transaction not found"))
        if (tx.type == "WITHDRAWAL" && (tx.status != "TAX_SUBMITTED" || tx.taxRef.isBlank())) {
            return Result.failure(IllegalStateException("TAX_NOT_SUBMITTED"))
        }
        val prefs = preferencesRepository.preferencesFlow.first()
        val usedSet = dao.getUsedVerificationCodesOnce().toSet()
        val candidatePhones = candidatePhonesForTransaction(tx, prefs)
        val candidateAmounts = candidateAmountsForTransaction(tx)
        val candidateRefs = candidateRefsForTransaction(tx)

        val verification = withContext(Dispatchers.Default) {
            VerificationCodeEngine.verifyCodeForCandidates(
                enteredCode = enteredCode,
                candidatePhones = candidatePhones,
                candidateAmounts = candidateAmounts,
                candidateReferences = candidateRefs,
                usedCodes = usedSet,
            )
        }

        return when (verification) {
            is VerificationResult.Valid -> finalizeVerifiedTransaction(tx, verification.canonicalCode)
            VerificationResult.InvalidFormat -> Result.failure(IllegalArgumentException("CODE_INVALID_FORMAT"))
            VerificationResult.AlreadyUsed -> Result.failure(IllegalStateException("CODE_ALREADY_USED"))
            VerificationResult.Expired -> Result.failure(IllegalStateException("CODE_EXPIRED"))
            VerificationResult.Mismatch -> Result.failure(IllegalArgumentException("CODE_MISMATCH"))
        }
    }

    /**
     * Automatically matches an Admin-generated offline code (bound to Phone + Amount + FT Code / Transaction ID)
     * against ALL verification-ready local Recharges and Withdrawals on this device and approves the matching transaction.
     */
    suspend fun verifyAnyPendingTransactionWithCode(
        enteredCode: String,
        allowedType: String? = null,
    ): Result<WalletTransactionEntity> {
        val rawClean = enteredCode.trim().uppercase(Locale.US).replace("-", "").replace(" ", "")
        if (rawClean.length != 10 || !rawClean.all { it.isLetterOrDigit() }) {
            return Result.failure(IllegalArgumentException("CODE_INVALID_FORMAT"))
        }
        val allPending = dao.getPendingApprovableTransactionsOnce()
        val scopedPending = if (allowedType != null) {
            allPending.filter { it.type == allowedType }
        } else {
            allPending
        }
        if (scopedPending.isEmpty()) {
            return Result.failure(IllegalStateException("NO_PENDING_TRANSACTIONS"))
        }
        val verifiableList = scopedPending.filter { tx ->
            if (tx.type == "WITHDRAWAL") {
                tx.status == "TAX_SUBMITTED" && tx.taxRef.isNotBlank()
            } else {
                true
            }
        }
        if (verifiableList.isEmpty()) {
            return Result.failure(IllegalStateException("TAX_NOT_SUBMITTED"))
        }
        val prefs = preferencesRepository.preferencesFlow.first()
        val usedSet = dao.getUsedVerificationCodesOnce().toSet()

        val matchOutcome: Pair<WalletTransactionEntity?, VerificationResult> = withContext(Dispatchers.Default) {
            var bestError: VerificationResult = VerificationResult.Mismatch
            for (tx in verifiableList) {
                val res = VerificationCodeEngine.verifyCodeForCandidates(
                    enteredCode = enteredCode,
                    candidatePhones = candidatePhonesForTransaction(tx, prefs),
                    candidateAmounts = candidateAmountsForTransaction(tx),
                    candidateReferences = candidateRefsForTransaction(tx),
                    usedCodes = usedSet,
                )
                if (res is VerificationResult.Valid) {
                    return@withContext tx to res
                }
                if (res is VerificationResult.AlreadyUsed) {
                    bestError = res
                } else if (res is VerificationResult.Expired && bestError !is VerificationResult.AlreadyUsed) {
                    bestError = res
                }
            }
            null to bestError
        }

        val matchedTx = matchOutcome.first
        return when (val result = matchOutcome.second) {
            is VerificationResult.Valid -> {
                if (matchedTx == null) {
                    Result.failure(IllegalArgumentException("CODE_MISMATCH"))
                } else {
                    finalizeVerifiedTransaction(matchedTx, result.canonicalCode)
                }
            }
            VerificationResult.InvalidFormat -> Result.failure(IllegalArgumentException("CODE_INVALID_FORMAT"))
            VerificationResult.AlreadyUsed -> Result.failure(IllegalStateException("CODE_ALREADY_USED"))
            VerificationResult.Expired -> Result.failure(IllegalStateException("CODE_EXPIRED"))
            VerificationResult.Mismatch -> Result.failure(IllegalArgumentException("CODE_MISMATCH"))
        }
    }

    suspend fun generateAdminVerificationCode(
        phone: String,
        amount: String,
        reference: String,
        expiryMinutes: Long,
    ): Result<GeneratedCodeEntity> {
        val cleanRef = reference.trim()
        val parsedAmount = amount.trim().replace(",", "").toDoubleOrNull()
        if (phone.trim().isEmpty()) {
            return Result.failure(IllegalArgumentException("Phone or ALL is required"))
        }
        if (parsedAmount == null || parsedAmount <= 0.0) {
            return Result.failure(IllegalArgumentException("Enter a valid positive amount"))
        }
        if (cleanRef.length < 3) {
            return Result.failure(IllegalArgumentException("Enter a valid reference or tax ID"))
        }
        val output = withContext(Dispatchers.Default) {
            VerificationCodeEngine.generateCode(
                phone = phone,
                amount = amount,
                reference = cleanRef,
                expiryMinutesFromNow = expiryMinutes,
            )
        }
        val entity = GeneratedCodeEntity(
            code = output.code,
            phone = output.normalizedPhone,
            amount = output.normalizedAmount,
            reference = output.normalizedRef,
            expiryTime = output.expiryEpochSeconds,
            createdAt = System.currentTimeMillis(),
        )
        val insertedId = dao.insertGeneratedCode(entity)
        return Result.success(entity.copy(id = insertedId.toInt()))
    }

    suspend fun approveWithdrawal(txId: Int): Result<WalletTransactionEntity> {
        val approved = dao.approveWithdrawalTransaction(txId)
            ?: return Result.failure(IllegalStateException("Withdrawal is no longer pending"))
        return Result.success(approved)
    }

    suspend fun rejectWithdrawal(txId: Int): Result<WalletTransactionEntity> {
        val rejected = dao.rejectWithdrawalAndRefundTransaction(txId = txId, todayKey = currentDayKey())
            ?: return Result.failure(IllegalStateException("Withdrawal is no longer pending"))
        return Result.success(rejected)
    }

    suspend fun saveRegisteredWithdrawalAccount(
        providerId: String,
        accountNumber: String,
        accountHolderName: String,
    ) {
        preferencesRepository.saveWithdrawalAccount(
            providerId = providerId,
            accountNumber = accountNumber,
            accountHolderName = accountHolderName,
        )
        val existing = dao.findSavedAccount(providerId, accountNumber.trim())
        if (existing == null) {
            dao.insertSavedAccount(
                SavedPayoutAccountEntity(
                    providerId = providerId,
                    accountHolderName = accountHolderName.trim(),
                    accountIdentifier = accountNumber.trim(),
                )
            )
        }
    }

    suspend fun setRequireTaskForWithdraw(required: Boolean) =
        preferencesRepository.setRequireTaskForWithdraw(required)

    private val inviteGiftMutex = Mutex()

    suspend fun applyInviterCode(rawInviterCode: String): Result<InviterAppliedOutcome> = inviteGiftMutex.withLock {
        val prefs = preferencesRepository.preferencesFlow.first()
        val myPhone = prefs.registeredPhone.trim()
        if (myPhone.isEmpty()) {
            return@withLock Result.failure(IllegalStateException("NO_ACCOUNT_PHONE"))
        }
        val deviceLockKey = InviteGiftCodeEngine.DEVICE_INVITE_GENERATION_LOCK_KEY
        val phoneLockKey = InviteGiftCodeEngine.phoneInviteGenerationLockKey(myPhone)
        if (
            prefs.hasUsedOneTimeGiftGeneration ||
            dao.countUsedCode(deviceLockKey) > 0 ||
            dao.countUsedCode(phoneLockKey) > 0
        ) {
            return@withLock Result.failure(IllegalStateException("ALREADY_BOUND_INVITER"))
        }

        val decodeResult = withContext(Dispatchers.Default) {
            InviteGiftCodeEngine.decodeInviterCode(
                rawCode = rawInviterCode,
                currentUserPhone = myPhone,
            )
        }
        when (decodeResult) {
            InviterCodeDecodeResult.InvalidFormat -> {
                Result.failure(IllegalArgumentException("INVITER_CODE_INVALID"))
            }
            InviterCodeDecodeResult.SelfInviteNotAllowed -> {
                Result.failure(IllegalArgumentException("SELF_INVITE_NOT_ALLOWED"))
            }
            is InviterCodeDecodeResult.Valid -> {
                val profile = dao.getProfileOnce() ?: UserProfileEntity(lastTapDayKey = currentDayKey())
                val giftCode = withContext(Dispatchers.Default) {
                    InviteGiftCodeEngine.generateGiftCodeForInviter(
                        inviterPhone = decodeResult.info.inviterPhone,
                        inviteeName = profile.displayName,
                        inviteePhone = myPhone,
                    )
                }
                if (giftCode.isBlank()) {
                    return@withLock Result.failure(IllegalStateException("INVITER_CODE_INVALID"))
                }
                val lockedOnce = dao.recordOneTimeInviterGiftCodeGeneratedTransaction(
                    deviceLockKey = deviceLockKey,
                    phoneLockKey = phoneLockKey,
                )
                if (!lockedOnce) {
                    return@withLock Result.failure(IllegalStateException("ALREADY_BOUND_INVITER"))
                }
                preferencesRepository.saveBoundInviter(
                    inviterName = decodeResult.info.inviterName,
                    inviterPhone = decodeResult.info.inviterPhone,
                    generatedGiftCode = giftCode,
                    assignedUserRank = decodeResult.info.assignedInviteeRank,
                )
                Result.success(
                    InviterAppliedOutcome(
                        inviterName = decodeResult.info.inviterName,
                        inviterPhone = decodeResult.info.inviterPhone,
                        generatedGiftCode = giftCode,
                    ),
                )
            }
        }
    }

    suspend fun recordInviterCodeCopy(minFloor: Int = 0) {
        preferencesRepository.incrementInviterCodeCopyCount(minFloor = minFloor)
    }

    suspend fun redeemInviteGiftBonusCode(rawGiftCode: String): Result<WalletTransactionEntity> {
        val prefs = preferencesRepository.preferencesFlow.first()
        val myPhone = prefs.registeredPhone.trim()
        if (myPhone.isEmpty()) {
            return Result.failure(IllegalStateException("NO_ACCOUNT_PHONE"))
        }
        val usedSet = dao.getUsedVerificationCodesOnce().toSet()
        val verifyResult = withContext(Dispatchers.Default) {
            InviteGiftCodeEngine.verifyGiftBonusCode(
                rawCode = rawGiftCode,
                redeemerPhone = myPhone,
                alreadyUsedCodes = usedSet,
            )
        }
        return when (verifyResult) {
            GiftBonusVerifyResult.InvalidFormat -> {
                Result.failure(IllegalArgumentException("GIFT_CODE_INVALID"))
            }
            GiftBonusVerifyResult.NotForThisAccount -> {
                Result.failure(IllegalArgumentException("GIFT_CODE_NOT_FOR_YOU"))
            }
            GiftBonusVerifyResult.SelfReferralNotAllowed -> {
                Result.failure(IllegalArgumentException("GIFT_SELF_REFERRAL"))
            }
            GiftBonusVerifyResult.AlreadyRedeemed -> {
                Result.failure(IllegalStateException("GIFT_ALREADY_CLAIMED"))
            }
            is GiftBonusVerifyResult.Valid -> {
                val tx = dao.claimInviteGiftBonusTransaction(
                    canonicalDedupeKey = verifyResult.bonus.canonicalDedupeKey,
                    inviteeName = verifyResult.bonus.inviteeName,
                    bonusCoins = InviteGiftCodeEngine.INVITE_BONUS_COINS,
                    referenceCode = buildReferenceCode("GIFT"),
                    todayKey = currentDayKey(),
                ) ?: return Result.failure(IllegalStateException("GIFT_ALREADY_CLAIMED"))
                Result.success(tx)
            }
        }
    }

    // --- VIP Wallet Money Transfer System ---

    /**
     * Generates a cryptographically signed, recipient-bound, 24-hour VIP transfer code
     * and atomically reserves the transfer amount strictly from the sender's GOAT Coin balance.
     */
    suspend fun generateVipTransfer(
        recipientPhone: String,
        coinsAmount: Int,
        nowMs: Long = System.currentTimeMillis(),
    ): Result<VipMoneyTransferEntity> = transferMutex.withLock {
        val prefs = preferencesRepository.preferencesFlow.first()
        val senderPhone = prefs.registeredPhone.trim()
        val senderKey = VipTransferCodeEngine.normalizePhoneKey(senderPhone)
        if (senderKey.isEmpty()) {
            return@withLock Result.failure(IllegalStateException("NO_ACCOUNT_PHONE"))
        }

        // Backend VIP eligibility check (also strictly enforced atomically inside DAO transaction)
        val profile = dao.getProfileOnce() ?: UserProfileEntity(lastTapDayKey = currentDayKey())
        if (profile.currentLevel < 1) {
            dao.insertTransferAuditLog(
                TransferAuditLogEntity(
                    transactionId = "BLOCKED",
                    codeHashPrefix = "",
                    actorPhoneKey = senderKey,
                    action = "CODE_GENERATED",
                    outcome = "DENIED",
                    amountUsd = 0.0,
                    currencyCode = VipTransferCodeEngine.TRANSFER_CURRENCY_COINS,
                    details = "Non-VIP user (level=${profile.currentLevel}) cannot generate transfer codes",
                    createdAtMs = nowMs,
                )
            )
            return@withLock Result.failure(IllegalStateException("VIP_REQUIRED"))
        }

        if (!VipTransferCodeEngine.isValidRecipientPhone(recipientPhone)) {
            return@withLock Result.failure(IllegalArgumentException("INVALID_RECIPIENT_PHONE"))
        }
        val recipientKey = VipTransferCodeEngine.normalizePhoneKey(recipientPhone)
        if (recipientKey == senderKey) {
            return@withLock Result.failure(IllegalArgumentException("SELF_TRANSFER_NOT_ALLOWED"))
        }
        if (coinsAmount < VipTransferCodeEngine.MIN_TRANSFER_COINS) {
            return@withLock Result.failure(IllegalArgumentException("INVALID_AMOUNT"))
        }
        val usdAmount = coinsAmount * com.example.domain.BirrTapConfig.USD_PER_COIN

        val generated = withContext(Dispatchers.Default) {
            VipTransferCodeEngine.generateTransferCode(
                senderPhone = senderPhone,
                recipientPhone = recipientPhone.trim(),
                amountLocal = coinsAmount.toDouble(),
                currencyCode = VipTransferCodeEngine.TRANSFER_CURRENCY_COINS,
                amountUsd = usdAmount,
                nowMs = nowMs,
            )
        } ?: return@withLock Result.failure(IllegalArgumentException("INVALID_AMOUNT"))

        val entity = VipMoneyTransferEntity(
            transactionId = generated.transactionId,
            codeHash = generated.codeHash,
            transferCode = generated.transferCode,
            direction = "SENT",
            senderPhone = generated.senderPhone,
            senderPhoneKey = generated.senderPhoneKey,
            recipientPhone = generated.recipientPhone,
            recipientPhoneKey = generated.recipientPhoneKey,
            amountLocal = generated.amountLocal,
            currencyCode = generated.currencyCode,
            amountUsd = generated.amountUsd,
            status = "PENDING",
            createdAtMs = generated.createdAtMs,
            expiresAtMs = generated.expiresAtMs,
            settledAtMs = 0L,
        )

        val (created, errorCode) = dao.createVipTransferTransaction(
            transfer = entity,
            todayKey = currentDayKey(),
        )
        if (created == null) {
            return@withLock Result.failure(IllegalStateException(errorCode ?: "TRANSFER_FAILED"))
        }

        if (prefs.transactionAlertsEnabled) {
            runCatching {
                GoatNotificationHelper.showTransactionProcessed(
                    context = appContext,
                    language = prefs.language,
                    txId = created.id + 5000,
                    txType = "TRANSFER_SENT",
                    referenceCode = created.transactionId,
                    methodLabel = created.recipientPhone,
                    amountSummary = formatTxLocalAmount(created.amountLocal, created.currencyCode),
                )
            }
        }
        Result.success(created)
    }

    /**
     * Validates and settles a VIP transfer code based on the authenticated user's phone relationship:
     * - If the user is the assigned recipient: claims the transfer before the 24-hour expiry.
     * - If the user is the original sender: refunds the unclaimed transfer strictly after the 24-hour expiry.
     * - Any other phone number is rejected and logged in the immutable audit trail.
     */
    suspend fun redeemOrRefundVipTransfer(
        rawCode: String,
        nowMs: Long = System.currentTimeMillis(),
    ): Result<VipTransferSettleOutcome> = transferMutex.withLock {
        syncExpiredVipTransfersLocked(nowMs)

        val prefs = preferencesRepository.preferencesFlow.first()
        val actorPhone = prefs.registeredPhone.trim()
        val actorKey = VipTransferCodeEngine.normalizePhoneKey(actorPhone)
        if (actorKey.isEmpty()) {
            return@withLock Result.failure(IllegalStateException("NO_ACCOUNT_PHONE"))
        }

        val decodeResult = withContext(Dispatchers.Default) {
            VipTransferCodeEngine.decodeTransferCode(rawCode)
        }
        val decoded = when (decodeResult) {
            TransferCodeDecodeResult.InvalidFormat -> {
                return@withLock Result.failure(IllegalArgumentException("TRANSFER_CODE_INVALID"))
            }
            TransferCodeDecodeResult.TamperedSignature -> {
                dao.insertTransferAuditLog(
                    TransferAuditLogEntity(
                        transactionId = "TAMPERED",
                        codeHashPrefix = VipTransferCodeEngine.sha256Hex(rawCode.trim()).take(12),
                        actorPhoneKey = actorKey,
                        action = "REDEEM_DENIED",
                        outcome = "DENIED",
                        amountUsd = 0.0,
                        currencyCode = "",
                        details = "Invalid cryptographic signature on submitted transfer code",
                        createdAtMs = nowMs,
                    )
                )
                return@withLock Result.failure(IllegalArgumentException("TRANSFER_CODE_INVALID"))
            }
            is TransferCodeDecodeResult.Valid -> decodeResult.data
        }

        when {
            actorKey == decoded.recipientPhoneKey -> {
                val (received, errorCode) = dao.redeemVipTransferByRecipientTransaction(
                    transactionId = decoded.transactionId,
                    codeHash = decoded.codeHash,
                    senderPhoneDisplay = decoded.senderPhoneKey,
                    senderPhoneKey = decoded.senderPhoneKey,
                    recipientPhoneDisplay = actorPhone,
                    recipientPhoneKey = actorKey,
                    amountLocal = decoded.amountLocal,
                    currencyCode = decoded.currencyCode,
                    amountUsd = decoded.amountUsd,
                    createdAtMs = decoded.createdAtMs,
                    expiresAtMs = decoded.expiresAtMs,
                    nowMs = nowMs,
                    todayKey = currentDayKey(),
                )
                if (received == null) {
                    return@withLock Result.failure(IllegalStateException(errorCode ?: "REDEEM_FAILED"))
                }
                if (prefs.transactionAlertsEnabled) {
                    runCatching {
                        GoatNotificationHelper.showTransactionProcessed(
                            context = appContext,
                            language = prefs.language,
                            txId = received.id + 6000,
                            txType = "TRANSFER_RECEIVED",
                            referenceCode = received.transactionId,
                            methodLabel = received.senderPhone,
                            amountSummary = formatTxLocalAmount(received.amountLocal, received.currencyCode),
                        )
                    }
                }
                Result.success(VipTransferSettleOutcome(transfer = received, isRefund = false))
            }

            actorKey == decoded.senderPhoneKey -> {
                val (refunded, errorCode) = dao.refundExpiredVipTransferBySenderTransaction(
                    transactionId = decoded.transactionId,
                    codeHash = decoded.codeHash,
                    actorPhoneDisplay = actorPhone,
                    actorPhoneKey = actorKey,
                    expiresAtMs = decoded.expiresAtMs,
                    nowMs = nowMs,
                    todayKey = currentDayKey(),
                )
                if (refunded == null) {
                    val codeWithCountdown = if (errorCode == "REFUND_TOO_EARLY") {
                        val remainingMs = (decoded.expiresAtMs - nowMs).coerceAtLeast(1_000L)
                        "REFUND_TOO_EARLY:$remainingMs"
                    } else {
                        errorCode ?: "REFUND_FAILED"
                    }
                    return@withLock Result.failure(IllegalStateException(codeWithCountdown))
                }
                if (prefs.transactionAlertsEnabled) {
                    runCatching {
                        GoatNotificationHelper.showTransactionProcessed(
                            context = appContext,
                            language = prefs.language,
                            txId = refunded.id + 7000,
                            txType = "TRANSFER_REFUNDED",
                            referenceCode = refunded.transactionId,
                            methodLabel = refunded.recipientPhone,
                            amountSummary = formatTxLocalAmount(refunded.amountLocal, refunded.currencyCode),
                        )
                    }
                }
                Result.success(VipTransferSettleOutcome(transfer = refunded, isRefund = true))
            }

            else -> {
                dao.insertTransferAuditLog(
                    TransferAuditLogEntity(
                        transactionId = decoded.transactionId,
                        codeHashPrefix = decoded.codeHash.take(12),
                        actorPhoneKey = actorKey,
                        action = "REDEEM_DENIED",
                        outcome = "DENIED",
                        amountUsd = decoded.amountUsd,
                        currencyCode = decoded.currencyCode,
                        details = "Authenticated phone ($actorKey) does not match assigned recipient or original sender",
                        createdAtMs = nowMs,
                    )
                )
                Result.failure(IllegalArgumentException("WRONG_PHONE_NUMBER"))
            }
        }
    }

    /**
     * Transitions any PENDING sent transfers past their 24-hour deadline to EXPIRED
     * and dispatches expiration notifications so senders know they can recover their funds.
     */
    suspend fun syncExpiredVipTransfers(
        nowMs: Long = System.currentTimeMillis(),
    ): List<VipMoneyTransferEntity> = transferMutex.withLock {
        syncExpiredVipTransfersLocked(nowMs)
    }

    private suspend fun syncExpiredVipTransfersLocked(nowMs: Long): List<VipMoneyTransferEntity> {
        val newlyExpired = dao.syncExpiredVipTransfersTransaction(nowMs)
        if (newlyExpired.isNotEmpty()) {
            val prefs = preferencesRepository.preferencesFlow.first()
            if (prefs.transactionAlertsEnabled) {
                newlyExpired.forEach { expired ->
                    runCatching {
                        GoatNotificationHelper.showTransactionProcessed(
                            context = appContext,
                            language = prefs.language,
                            txId = expired.id + 8000,
                            txType = "TRANSFER_EXPIRED",
                            referenceCode = expired.transactionId,
                            methodLabel = expired.recipientPhone,
                            amountSummary = formatTxLocalAmount(expired.amountLocal, expired.currencyCode),
                        )
                    }
                }
            }
        }
        return newlyExpired
    }

    private fun startOfTodayMillis(): Long {
        val cal = Calendar.getInstance()
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    companion object {
        const val DAILY_WITHDRAWAL_LIMIT_USD: Double = 20_000.0 // 2,500,000 ETB daily cap (above 200,000 ETB / 1M tap minimum)
    }

    suspend fun purchaseLevelWithLocalCurrency(
        targetLevel: Int,
        country: SupportedCountry,
    ): Result<WalletTransactionEntity> {
        val spec = com.example.domain.LevelCatalog.forLevel(targetLevel)
        val localPrice = spec.priceLocal(country)
        val saved = dao.purchaseLevelWithLocalCurrencyTransaction(
            targetLevel = targetLevel,
            country = country,
            referenceCode = buildReferenceCode("LV$targetLevel"),
            todayKey = currentDayKey(),
        )
        return if (saved != null) Result.success(saved)
        else Result.failure(
            IllegalStateException(
                "INSUFFICIENT_PURCHASE_WALLET_LEVEL:${country.formatAmount(localPrice)}"
            )
        )
    }

    suspend fun claimTask(
        taskKey: String,
        coinsAwarded: Int,
        isCheckIn: Boolean,
        taskTitle: String,
    ): Boolean {
        return dao.claimTaskTransaction(
            taskKey = taskKey,
            dayKey = currentDayKey(),
            coinsAwarded = coinsAwarded,
            isCheckIn = isCheckIn,
            taskTitle = taskTitle,
            referenceCode = buildReferenceCode("TSK"),
        )
    }

    suspend fun placeGameBet(
        gameTitle: String,
        stakeCoins: Int,
        isSpinWheel: Boolean,
    ): Long {
        return dao.placeGameBetTransaction(
            gameTitle = gameTitle,
            stakeCoins = stakeCoins,
            isSpinWheel = isSpinWheel,
            todayKey = currentDayKey(),
            referenceCode = buildReferenceCode("BET"),
        )
    }

    suspend fun settleGameBet(
        txId: Int,
        stakeCoins: Int,
        payoutCoins: Int,
        catcherScore: Int = 0,
    ) {
        dao.settleGameBetTransaction(
            txId = txId,
            stakeCoins = stakeCoins,
            payoutCoins = payoutCoins,
            catcherScore = catcherScore,
            todayKey = currentDayKey(),
        )
    }

    suspend fun deleteSavedAccount(id: Int) {
        dao.deleteSavedAccount(id)
    }

    suspend fun setLanguage(language: AppLanguage) {
        preferencesRepository.setLanguage(language)
    }

    suspend fun setDarkTheme(enabled: Boolean) {
        preferencesRepository.setDarkTheme(enabled)
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        preferencesRepository.setHapticsEnabled(enabled)
    }

    suspend fun setSoundEnabled(enabled: Boolean) {
        preferencesRepository.setSoundEnabled(enabled)
    }

    suspend fun setCountryOverride(isoCode: String?) {
        preferencesRepository.setCountryOverride(isoCode)
    }

    suspend fun setDailyRemindersEnabled(enabled: Boolean) {
        preferencesRepository.setDailyRemindersEnabled(enabled)
        val prefs = preferencesRepository.preferencesFlow.first()
        GoatWorkScheduler.syncDailyTaskReminder(appContext, enabled, prefs.reminderHour)
    }

    suspend fun setTransactionAlertsEnabled(enabled: Boolean) {
        preferencesRepository.setTransactionAlertsEnabled(enabled)
    }

    suspend fun setReminderHour(hour: Int) {
        preferencesRepository.setReminderHour(hour)
        val prefs = preferencesRepository.preferencesFlow.first()
        GoatWorkScheduler.syncDailyTaskReminder(appContext, prefs.dailyRemindersEnabled, hour)
    }

    fun sendTestDailyReminder() {
        GoatWorkScheduler.triggerTestDailyReminder(appContext)
    }

    suspend fun setAutoCheckUpdates(enabled: Boolean) {
        preferencesRepository.setAutoCheckUpdates(enabled)
        GoatWorkScheduler.syncPeriodicUpdateCheck(appContext, enabled)
    }

    suspend fun setDismissedUpdateVersion(version: String) {
        preferencesRepository.setDismissedUpdateVersion(version)
    }

    suspend fun notifyUpdateAvailableIfNew(latestVersion: String) {
        val prefs = preferencesRepository.preferencesFlow.first()
        if (prefs.lastNotifiedUpdateVersion != latestVersion) {
            GoatNotificationHelper.showAppUpdateAvailable(
                context = appContext,
                language = prefs.language,
                latestVersion = latestVersion,
            )
            preferencesRepository.setLastNotifiedUpdateVersion(latestVersion)
        }
    }

    suspend fun downloadUpdateApk(
        version: String,
        downloadUrl: String,
        onProgress: (downloadedBytes: Long, totalBytes: Long) -> Unit,
    ): Result<File> = InAppUpdateInstaller.downloadUpdateApk(
        context = appContext,
        version = version,
        downloadUrl = downloadUrl,
        onProgress = onProgress,
    )

    fun launchDownloadedUpdateInstaller(apkFilePath: String): InstallLaunchResult =
        InAppUpdateInstaller.launchApkInstaller(
            context = appContext,
            apkFilePath = apkFilePath,
        )

    fun currentDayKey(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return sdf.format(Date())
    }

    private fun buildReferenceCode(prefix: String): String {
        val suffix = Random.nextInt(100000, 999999)
        return "GOAT-$prefix-$suffix"
    }

    private fun defaultLocalLeaguePeers(): List<LeaderboardPeerEntity> =
        com.example.domain.LeaderboardLeagueData.defaultElitePeers()
}
