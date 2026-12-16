package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.AuthSessionRole
import com.example.data.BirrTapRepository
import com.example.data.GeneratedCodeEntity
import com.example.data.InviterAppliedOutcome
import com.example.data.LeaderboardPeerEntity
import com.example.data.PasskeyRecoveryEligibility
import com.example.data.RecoveryPasswordIssued
import com.example.data.SavedPayoutAccountEntity
import com.example.data.UserPreferences
import com.example.data.UserProfileEntity
import com.example.data.VipMoneyTransferEntity
import com.example.data.VipTransferSettleOutcome
import com.example.data.WalletTransactionEntity
import com.example.domain.BirrTapConfig
import com.example.domain.CountryRegistry
import com.example.domain.LeaderboardLeagueData
import com.example.domain.PaymentProvider
import com.example.domain.SupportedCountry
import com.example.BuildConfig
import com.example.localization.AppLanguage
import com.example.update.AppUpdateChecker
import com.example.update.AppUpdateStatus
import com.example.update.InAppUpdateDownloadState
import com.example.update.InstallLaunchResult
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class LeaderboardFilter {
    ALL_TIME,
    WEEKLY,
    TODAY,
}

data class LeaderboardEntry(
    val rank: Int,
    val displayName: String,
    val avatarColorLong: Long,
    val coins: Int,
    val totalTaps: Long,
    val isCurrentUser: Boolean,
)

data class VipTransferNotificationEvent(
    val eventId: Long = System.currentTimeMillis(),
    val type: String, // "TRANSFER_SENT" | "TRANSFER_RECEIVED" | "TRANSFER_EXPIRED" | "TRANSFER_REFUNDED"
    val amountFormatted: String,
    val transactionId: String,
    val counterpartyPhone: String,
)

data class BirrTapUiState(
    val profile: UserProfileEntity = UserProfileEntity(),
    val preferences: UserPreferences = UserPreferences(),
    val activeCountry: SupportedCountry = CountryRegistry.byIso("ET"),
    val walletLocalBalance: Double = 0.0,
    val purchaseWalletLocalBalance: Double = 0.0,
    val reservedTransferCoins: Int = 0,
    val savedAccounts: List<SavedPayoutAccountEntity> = emptyList(),
    val walletTransactions: List<WalletTransactionEntity> = emptyList(),
    val vipTransfers: List<VipMoneyTransferEntity> = emptyList(),
    val transferNotification: VipTransferNotificationEvent? = null,
    val generatedCodes: List<GeneratedCodeEntity> = emptyList(),
    val usedVerificationCodes: Set<String> = emptySet(),
    val claimedTaskKeysToday: Set<String> = emptySet(),
    val leaderboardFilter: LeaderboardFilter = LeaderboardFilter.ALL_TIME,
    val leaderboard: List<LeaderboardEntry> = emptyList(),
    val userLeaderboardEntry: LeaderboardEntry? = null,
    val nextRankAboveUser: LeaderboardEntry? = null,
    val coinEarnedEventCount: Int = 0,
    val lastCoinsMintedBatch: Int = 1,
    val latestTransactionReceipt: WalletTransactionEntity? = null,
    val updateStatus: AppUpdateStatus = AppUpdateStatus.Idle,
    val updateDownloadState: InAppUpdateDownloadState = InAppUpdateDownloadState.Idle,
    val showStartupUpdateDialog: Boolean = false,
    val isAuthenticated: Boolean = false,
    val isAdmin: Boolean = false,
    val rememberedPassword: String = "",
    val loggedInWithTempPassword: Boolean = false,
    val isLoaded: Boolean = false,
)

class BirrTapViewModel(
    private val repository: BirrTapRepository,
) : ViewModel() {

    private val leaderboardFilterFlow = MutableStateFlow(LeaderboardFilter.ALL_TIME)
    private val leaderboardTimeBucketFlow = MutableStateFlow(
        System.currentTimeMillis() / LeaderboardLeagueData.LIVE_BUCKET_MILLIS
    )
    private val coinEarnedEventFlow = MutableStateFlow(0 to 1)
    private val latestReceiptFlow = MutableStateFlow<WalletTransactionEntity?>(null)
    private val updateStatusFlow = MutableStateFlow<AppUpdateStatus>(AppUpdateStatus.Idle)
    private val updateDownloadStateFlow = MutableStateFlow<InAppUpdateDownloadState>(InAppUpdateDownloadState.Idle)
    private val showStartupUpdateDialogFlow = MutableStateFlow(false)
    private val isAuthenticatedFlow = MutableStateFlow(false)
    private val isAdminSessionFlow = MutableStateFlow(false)
    private val rememberedPasswordFlow = MutableStateFlow("")
    private val loggedInWithTempPasswordFlow = MutableStateFlow(false)
    private val initCompletedFlow = MutableStateFlow(false)
    private val transferNotificationFlow = MutableStateFlow<VipTransferNotificationEvent?>(null)
    private val tapChannel = Channel<Int>(Channel.UNLIMITED)
    private var updateDownloadJob: Job? = null

    private val coreDataFlow = combine(
        repository.profileFlow,
        repository.preferencesFlow,
        repository.savedAccountsFlow,
        repository.walletTransactionsFlow,
        repository.leaderboardPeersFlow,
    ) { profile, prefs, savedAccounts, transactions, peers ->
        CoreDataBundle(profile, prefs, savedAccounts, transactions, peers)
    }

    private val transferDataFlow = combine(
        repository.vipTransfersFlow,
        repository.reservedTransferUsdFlow,
        transferNotificationFlow,
    ) { transfers, reservedUsd, notification ->
        TransferBundle(
            vipTransfers = transfers,
            reservedTransferUsd = reservedUsd,
            transferNotification = notification,
        )
    }

    private val verificationDataFlow = combine(
        repository.generatedCodesFlow,
        repository.usedCodesFlow,
        initCompletedFlow,
        isAdminSessionFlow,
        combine(rememberedPasswordFlow, loggedInWithTempPasswordFlow) { remembered, usedTemp ->
            remembered to usedTemp
        },
    ) { generated, used, initDone, isAdmin, authMeta ->
        VerificationBundle(
            generatedCodes = generated,
            usedCodes = used.toSet(),
            initDone = initDone,
            isAdmin = isAdmin,
            rememberedPassword = authMeta.first,
            loggedInWithTempPassword = authMeta.second,
        )
    }

    private val extrasFlow = combine(
        repository.observeClaimedTasksToday(),
        combine(leaderboardFilterFlow, leaderboardTimeBucketFlow) { filter, _ -> filter },
        coinEarnedEventFlow,
        latestReceiptFlow,
        combine(
            updateStatusFlow,
            updateDownloadStateFlow,
            showStartupUpdateDialogFlow,
            isAuthenticatedFlow,
        ) { status, downloadState, showDialog, isAuth ->
            UpdateSessionBundle(status, downloadState, showDialog, isAuth)
        },
    ) { claimedKeys, filter, coinEvent, latestReceipt, updateBundle ->
        ExtrasBundle(
            claimedKeys = claimedKeys.toSet(),
            filter = filter,
            coinEvent = coinEvent,
            latestReceipt = latestReceipt,
            updateStatus = updateBundle.updateStatus,
            updateDownloadState = updateBundle.updateDownloadState,
            showStartupUpdateDialog = updateBundle.showStartupUpdateDialog,
            isAuthenticated = updateBundle.isAuthenticated,
        )
    }

    val uiState: StateFlow<BirrTapUiState> = combine(
        coreDataFlow,
        extrasFlow,
        verificationDataFlow,
        transferDataFlow,
    ) { core, extras, verification, transfer ->
        val effectiveProfile = core.profile ?: UserProfileEntity()
        val country = CountryRegistry.byIso(core.preferences.countryIso)
        val localCash = country.usdToLocal(effectiveProfile.walletFiatUsd)
        val purchaseWalletLocal = country.usdToLocal(effectiveProfile.purchaseWalletUsd)
        val reservedCoins = transfer.vipTransfers
            .filter { it.direction == "SENT" && it.status in listOf("PENDING", "EXPIRED") }
            .sumOf {
                com.example.auth.VipTransferCodeEngine.resolveTransferCoins(
                    amountLocal = it.amountLocal,
                    currencyCode = it.currencyCode,
                    amountUsd = it.amountUsd,
                )
            }
        val ranked = buildRankedLeaderboard(
            peers = core.peers,
            user = effectiveProfile,
            filter = extras.filter,
            assignedUserRank = core.preferences.assignedUserRank,
            anchorEpochDay = core.preferences.leaderboardAnchorEpochDay,
        )
        val userIndex = ranked.indexOfFirst { it.isCurrentUser }
        val userEntry = ranked.getOrNull(userIndex)
        val nextAbove = if (userIndex > 0) ranked.getOrNull(userIndex - 1) else null

        BirrTapUiState(
            profile = effectiveProfile,
            preferences = core.preferences,
            activeCountry = country,
            walletLocalBalance = localCash,
            purchaseWalletLocalBalance = purchaseWalletLocal,
            reservedTransferCoins = reservedCoins,
            savedAccounts = core.savedAccounts,
            walletTransactions = core.transactions,
            vipTransfers = transfer.vipTransfers,
            transferNotification = transfer.transferNotification,
            generatedCodes = verification.generatedCodes,
            usedVerificationCodes = verification.usedCodes,
            claimedTaskKeysToday = extras.claimedKeys,
            leaderboardFilter = extras.filter,
            leaderboard = ranked,
            userLeaderboardEntry = userEntry,
            nextRankAboveUser = nextAbove,
            coinEarnedEventCount = extras.coinEvent.first,
            lastCoinsMintedBatch = extras.coinEvent.second,
            latestTransactionReceipt = extras.latestReceipt,
            updateStatus = extras.updateStatus,
            updateDownloadState = extras.updateDownloadState,
            showStartupUpdateDialog = extras.showStartupUpdateDialog,
            isAuthenticated = extras.isAuthenticated,
            isAdmin = extras.isAuthenticated && verification.isAdmin,
            rememberedPassword = verification.rememberedPassword,
            loggedInWithTempPassword = extras.isAuthenticated && verification.loggedInWithTempPassword,
            isLoaded = core.profile != null || verification.initDone,
        )
    }.catch {
        emit(BirrTapUiState(isLoaded = true))
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = BirrTapUiState(),
    )

    init {
        viewModelScope.launch {
            try {
                repository.ensureInitialized()
                rememberedPasswordFlow.value = repository.getRememberedPassword()
                val expired = repository.syncExpiredVipTransfers()
                expired.firstOrNull()?.let { firstExpired ->
                    emitTransferNotification(
                        type = "TRANSFER_EXPIRED",
                        amountLocal = firstExpired.amountLocal,
                        currencyCode = firstExpired.currencyCode,
                        transactionId = firstExpired.transactionId,
                        counterpartyPhone = firstExpired.recipientPhone,
                    )
                }
            } catch (_: Throwable) {
                // Keep UI responsive even if local storage recovery occurs
            }
            initCompletedFlow.value = true
        }
        viewModelScope.launch {
            for (firstTap in tapChannel) {
                var batch = firstTap
                while (true) {
                    val next = tapChannel.tryReceive().getOrNull() ?: break
                    batch += next
                }
                val coinsEarned = runCatching { repository.recordTaps(batch) }.getOrDefault(0)
                if (coinsEarned > 0) {
                    val prev = coinEarnedEventFlow.value.first
                    coinEarnedEventFlow.value = (prev + 1) to coinsEarned
                }
            }
        }
        viewModelScope.launch {
            while (true) {
                delay(60_000L)
                val bucket = System.currentTimeMillis() / LeaderboardLeagueData.LIVE_BUCKET_MILLIS
                if (leaderboardTimeBucketFlow.value != bucket) {
                    leaderboardTimeBucketFlow.value = bucket
                }
            }
        }
    }

    fun onCoinTapped() {
        tapChannel.trySend(1)
    }

    fun setLeaderboardFilter(filter: LeaderboardFilter) {
        leaderboardFilterFlow.value = filter
    }

    fun toggleLanguage() {
        val current = uiState.value.preferences.language
        val next = if (current == AppLanguage.ENGLISH) AppLanguage.AMHARIC else AppLanguage.ENGLISH
        setLanguage(next)
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch {
            repository.setLanguage(language)
        }
    }

    fun setCountryOverride(isoCode: String?) {
        viewModelScope.launch {
            repository.setCountryOverride(isoCode)
        }
    }

    fun setDarkTheme(enabled: Boolean) {
        viewModelScope.launch {
            repository.setDarkTheme(enabled)
        }
    }

    fun setHapticsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setHapticsEnabled(enabled)
        }
    }

    fun setSoundEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setSoundEnabled(enabled)
        }
    }

    fun setDailyRemindersEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setDailyRemindersEnabled(enabled)
        }
    }

    fun setTransactionAlertsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setTransactionAlertsEnabled(enabled)
        }
    }

    fun setReminderHour(hour: Int) {
        viewModelScope.launch {
            repository.setReminderHour(hour)
        }
    }

    fun sendTestDailyReminder() {
        repository.sendTestDailyReminder()
    }

    fun setAutoCheckUpdates(enabled: Boolean) {
        viewModelScope.launch {
            repository.setAutoCheckUpdates(enabled)
        }
    }

    fun checkForAppUpdate(isAutoCheck: Boolean = false) {
        if (updateStatusFlow.value is AppUpdateStatus.Checking) return
        viewModelScope.launch {
            updateStatusFlow.value = AppUpdateStatus.Checking
            val result = AppUpdateChecker.checkLatestRelease(
                currentVersion = BuildConfig.VERSION_NAME,
            )
            updateStatusFlow.value = result
            if (result is AppUpdateStatus.UpdateAvailable) {
                repository.notifyUpdateAvailableIfNew(result.latestVersion)
                val dismissed = uiState.value.preferences.dismissedUpdateVersion
                if (!isAutoCheck || dismissed != result.latestVersion) {
                    showStartupUpdateDialogFlow.value = true
                }
            }
        }
    }

    fun openUpdateDialog() {
        showStartupUpdateDialogFlow.value = true
    }

    fun dismissUpdateDialog(versionToSnooze: String?) {
        showStartupUpdateDialogFlow.value = false
        if (!versionToSnooze.isNullOrBlank()) {
            viewModelScope.launch {
                repository.setDismissedUpdateVersion(versionToSnooze)
            }
        }
    }

    fun startInAppUpdateDownload(update: AppUpdateStatus.UpdateAvailable) {
        val current = updateDownloadStateFlow.value
        if (current is InAppUpdateDownloadState.Downloading && current.version == update.latestVersion) {
            return
        }
        updateDownloadJob?.cancel()
        updateDownloadStateFlow.value = InAppUpdateDownloadState.Downloading(
            version = update.latestVersion,
            downloadedBytes = 0L,
            totalBytes = -1L,
        )
        updateDownloadJob = viewModelScope.launch {
            val result = repository.downloadUpdateApk(
                version = update.latestVersion,
                downloadUrl = update.downloadUrl,
                onProgress = { downloaded, total ->
                    updateDownloadStateFlow.value = InAppUpdateDownloadState.Downloading(
                        version = update.latestVersion,
                        downloadedBytes = downloaded,
                        totalBytes = total,
                    )
                },
            )
            result.onSuccess { apkFile ->
                triggerApkInstall(update.latestVersion, apkFile.absolutePath)
            }.onFailure { err ->
                updateDownloadStateFlow.value = InAppUpdateDownloadState.Error(
                    version = update.latestVersion,
                    message = err.message ?: "Download failed. Please try again.",
                )
            }
        }
    }

    fun cancelInAppUpdateDownload() {
        updateDownloadJob?.cancel()
        updateDownloadJob = null
        updateDownloadStateFlow.value = InAppUpdateDownloadState.Idle
    }

    fun installDownloadedUpdate() {
        when (val state = updateDownloadStateFlow.value) {
            is InAppUpdateDownloadState.ReadyToInstall -> {
                triggerApkInstall(state.version, state.apkFilePath)
            }
            is InAppUpdateDownloadState.PermissionRequired -> {
                triggerApkInstall(state.version, state.apkFilePath)
            }
            else -> {
                val available = updateStatusFlow.value as? AppUpdateStatus.UpdateAvailable
                if (available != null) {
                    startInAppUpdateDownload(available)
                }
            }
        }
    }

    private fun triggerApkInstall(version: String, apkFilePath: String) {
        when (repository.launchDownloadedUpdateInstaller(apkFilePath)) {
            InstallLaunchResult.LAUNCHED -> {
                updateDownloadStateFlow.value = InAppUpdateDownloadState.ReadyToInstall(
                    version = version,
                    apkFilePath = apkFilePath,
                )
            }
            InstallLaunchResult.NEEDS_PERMISSION -> {
                updateDownloadStateFlow.value = InAppUpdateDownloadState.PermissionRequired(
                    version = version,
                    apkFilePath = apkFilePath,
                )
            }
            InstallLaunchResult.FILE_MISSING -> {
                val available = updateStatusFlow.value as? AppUpdateStatus.UpdateAvailable
                if (available != null) {
                    startInAppUpdateDownload(available)
                } else {
                    updateDownloadStateFlow.value = InAppUpdateDownloadState.Error(
                        version = version,
                        message = "Downloaded update file was cleared. Tap retry to download again.",
                    )
                }
            }
            InstallLaunchResult.SIGNATURE_MISMATCH -> {
                updateDownloadStateFlow.value = InAppUpdateDownloadState.Error(
                    version = version,
                    message = "Update v$version uses a different signing key than your older GOAT install. Uninstall GOAT once and install v$version fresh — all future updates will install automatically without conflicts.",
                )
            }
            InstallLaunchResult.PACKAGE_MISMATCH -> {
                updateDownloadStateFlow.value = InAppUpdateDownloadState.Error(
                    version = version,
                    message = "Downloaded package does not match GOAT's app ID.",
                )
            }
            InstallLaunchResult.VERSION_DOWNGRADE -> {
                updateDownloadStateFlow.value = InAppUpdateDownloadState.Error(
                    version = version,
                    message = "Your installed GOAT build is already newer than v$version.",
                )
            }
            InstallLaunchResult.FAILED -> {
                updateDownloadStateFlow.value = InAppUpdateDownloadState.Error(
                    version = version,
                    message = "Unable to start Android package installer on this device.",
                )
            }
        }
    }

    fun updateProfile(displayName: String, avatarColorLong: Long) {
        viewModelScope.launch {
            repository.updateProfileIdentity(displayName, avatarColorLong)
        }
    }

    fun registerWithPhone(
        displayName: String,
        phone: String,
        password: String,
        rememberMe: Boolean,
        onFinished: (String?) -> Unit,
    ) {
        viewModelScope.launch {
            repository.registerAccount(displayName, phone, password, rememberMe)
                .onSuccess { role ->
                    rememberedPasswordFlow.value = if (rememberMe && role == AuthSessionRole.USER) password else ""
                    loggedInWithTempPasswordFlow.value = false
                    isAdminSessionFlow.value = (role == AuthSessionRole.ADMIN)
                    isAuthenticatedFlow.value = true
                    onFinished(null)
                }
                .onFailure { err ->
                    onFinished(err.message ?: "INVALID_PASSWORD")
                }
        }
    }

    fun loginWithPhone(
        phone: String,
        password: String,
        rememberMe: Boolean,
        onFinished: (String?) -> Unit,
    ) {
        viewModelScope.launch {
            repository.loginAccount(phone, password, rememberMe)
                .onSuccess { outcome ->
                    rememberedPasswordFlow.value = if (
                        rememberMe &&
                        outcome.role == AuthSessionRole.USER &&
                        !outcome.usedTempRecoveryPassword
                    ) {
                        password
                    } else {
                        ""
                    }
                    loggedInWithTempPasswordFlow.value = outcome.usedTempRecoveryPassword
                    isAdminSessionFlow.value = (outcome.role == AuthSessionRole.ADMIN)
                    isAuthenticatedFlow.value = true
                    onFinished(null)
                }
                .onFailure { err ->
                    onFinished(err.message ?: "INVALID_CREDENTIALS")
                }
        }
    }

    fun checkPasskeyRecoveryEligibility(
        phone: String,
        onResult: (PasskeyRecoveryEligibility) -> Unit,
    ) {
        viewModelScope.launch {
            val eligibility = repository.checkPasskeyRecoveryEligibility(phone)
            onResult(eligibility)
        }
    }

    fun issueShortTimeRecoveryPassword(
        phone: String,
        onResult: (Result<RecoveryPasswordIssued>) -> Unit,
    ) {
        viewModelScope.launch {
            val result = repository.issueShortTimeRecoveryPassword(phone)
            onResult(result)
        }
    }

    fun setPasskeyRecoveryEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setPasskeyRecoveryEnabled(enabled)
        }
    }

    fun changeAccountPassword(
        currentPassword: String,
        newPassword: String,
        onResult: (String?) -> Unit,
    ) {
        viewModelScope.launch {
            val allowBypass = loggedInWithTempPasswordFlow.value
            repository.changeAccountPassword(
                currentPassword = currentPassword,
                newPassword = newPassword,
                allowRecoveryBypass = allowBypass,
            ).onSuccess {
                loggedInWithTempPasswordFlow.value = false
                rememberedPasswordFlow.value = repository.getRememberedPassword()
                onResult(null)
            }.onFailure { err ->
                onResult(err.message ?: "FAILED")
            }
        }
    }

    fun logout() {
        isAdminSessionFlow.value = false
        loggedInWithTempPasswordFlow.value = false
        isAuthenticatedFlow.value = false
        viewModelScope.launch {
            rememberedPasswordFlow.value = repository.getRememberedPassword()
        }
    }

    fun deleteSavedAccount(id: Int) {
        viewModelScope.launch {
            repository.deleteSavedAccount(id)
        }
    }

    fun submitRecharge(
        provider: PaymentProvider,
        localAmount: Double,
        transactionReference: String,
        senderName: String,
        screenshotBase64: String = "",
        onSuccess: () -> Unit,
        onError: (String) -> Unit,
    ) {
        val country = uiState.value.activeCountry
        viewModelScope.launch {
            repository.rechargeWallet(
                provider = provider,
                country = country,
                localAmount = localAmount,
                transactionReference = transactionReference,
                senderName = senderName,
                screenshotBase64 = screenshotBase64,
            )
                .onSuccess { receipt ->
                    latestReceiptFlow.value = receipt
                    onSuccess()
                }
                .onFailure { err -> onError(err.message ?: "Recharge failed") }
        }
    }

    fun approveRecharge(
        txId: Int,
        onCompleted: (WalletTransactionEntity?) -> Unit = {},
    ) {
        if (!isAdminSessionFlow.value) {
            onCompleted(null)
            return
        }
        viewModelScope.launch {
            val result = repository.approveRecharge(txId)
            onCompleted(result.getOrNull())
        }
    }

    fun rejectRecharge(
        txId: Int,
        onCompleted: (WalletTransactionEntity?) -> Unit = {},
    ) {
        if (!isAdminSessionFlow.value) {
            onCompleted(null)
            return
        }
        viewModelScope.launch {
            val result = repository.rejectRecharge(txId)
            onCompleted(result.getOrNull())
        }
    }

    fun verifyTransactionWithCode(
        txId: Int,
        enteredCode: String,
        onSuccess: (WalletTransactionEntity) -> Unit,
        onError: (String) -> Unit,
    ) {
        viewModelScope.launch {
            repository.verifyTransactionWithCode(txId = txId, enteredCode = enteredCode)
                .onSuccess { updated ->
                    if (latestReceiptFlow.value?.id == updated.id) {
                        latestReceiptFlow.value = updated
                    }
                    onSuccess(updated)
                }
                .onFailure { err ->
                    onError(err.message ?: "CODE_MISMATCH")
                }
        }
    }

    fun verifyAnyPendingTransactionWithCode(
        enteredCode: String,
        allowedType: String? = null,
        onSuccess: (WalletTransactionEntity) -> Unit,
        onError: (String) -> Unit,
    ) {
        viewModelScope.launch {
            repository.verifyAnyPendingTransactionWithCode(
                enteredCode = enteredCode,
                allowedType = allowedType,
            )
                .onSuccess { updated ->
                    if (latestReceiptFlow.value?.id == updated.id) {
                        latestReceiptFlow.value = updated
                    }
                    onSuccess(updated)
                }
                .onFailure { err ->
                    onError(err.message ?: "CODE_MISMATCH")
                }
        }
    }

    fun applyInviterCode(
        rawInviterCode: String,
        onSuccess: (InviterAppliedOutcome) -> Unit,
        onError: (String) -> Unit,
    ) {
        viewModelScope.launch {
            repository.applyInviterCode(rawInviterCode)
                .onSuccess(onSuccess)
                .onFailure { err -> onError(err.message ?: "INVITER_CODE_INVALID") }
        }
    }

    fun recordInviterCodeCopy(minFloor: Int = 0) {
        viewModelScope.launch {
            repository.recordInviterCodeCopy(minFloor = minFloor)
        }
    }

    fun redeemInviteGiftBonusCode(
        rawGiftCode: String,
        onSuccess: (WalletTransactionEntity) -> Unit,
        onError: (String) -> Unit,
    ) {
        viewModelScope.launch {
            repository.redeemInviteGiftBonusCode(rawGiftCode)
                .onSuccess(onSuccess)
                .onFailure { err -> onError(err.message ?: "GIFT_CODE_INVALID") }
        }
    }

    fun generateVipTransfer(
        recipientPhone: String,
        coinsAmount: Int,
        onSuccess: (VipMoneyTransferEntity) -> Unit,
        onError: (String) -> Unit,
    ) {
        viewModelScope.launch {
            repository.generateVipTransfer(
                recipientPhone = recipientPhone,
                coinsAmount = coinsAmount,
            ).onSuccess { created ->
                emitTransferNotification(
                    type = "TRANSFER_SENT",
                    amountLocal = created.amountLocal,
                    currencyCode = created.currencyCode,
                    transactionId = created.transactionId,
                    counterpartyPhone = created.recipientPhone,
                )
                onSuccess(created)
            }.onFailure { err ->
                onError(err.message ?: "TRANSFER_FAILED")
            }
        }
    }

    fun redeemOrRefundVipTransfer(
        rawCode: String,
        onSuccess: (VipTransferSettleOutcome) -> Unit,
        onError: (String) -> Unit,
    ) {
        viewModelScope.launch {
            repository.redeemOrRefundVipTransfer(rawCode)
                .onSuccess { outcome ->
                    emitTransferNotification(
                        type = if (outcome.isRefund) "TRANSFER_REFUNDED" else "TRANSFER_RECEIVED",
                        amountLocal = outcome.transfer.amountLocal,
                        currencyCode = outcome.transfer.currencyCode,
                        transactionId = outcome.transfer.transactionId,
                        counterpartyPhone = if (outcome.isRefund) outcome.transfer.recipientPhone else outcome.transfer.senderPhone,
                    )
                    onSuccess(outcome)
                }.onFailure { err ->
                    onError(err.message ?: "TRANSFER_CODE_INVALID")
                }
        }
    }

    fun syncExpiredVipTransfers() {
        viewModelScope.launch {
            val expired = runCatching { repository.syncExpiredVipTransfers() }.getOrDefault(emptyList())
            expired.firstOrNull()?.let { firstExpired ->
                emitTransferNotification(
                    type = "TRANSFER_EXPIRED",
                    amountLocal = firstExpired.amountLocal,
                    currencyCode = firstExpired.currencyCode,
                    transactionId = firstExpired.transactionId,
                    counterpartyPhone = firstExpired.recipientPhone,
                )
            }
        }
    }

    fun dismissTransferNotification() {
        transferNotificationFlow.value = null
    }

    private fun emitTransferNotification(
        type: String,
        amountLocal: Double,
        currencyCode: String,
        transactionId: String,
        counterpartyPhone: String,
    ) {
        val formatted = if (currencyCode.equals(com.example.auth.VipTransferCodeEngine.TRANSFER_CURRENCY_COINS, ignoreCase = true)) {
            com.example.auth.VipTransferCodeEngine.formatCoinsAmount(kotlin.math.round(amountLocal).toInt())
        } else {
            val countryMatch = CountryRegistry.countries.firstOrNull { it.currencyCode == currencyCode }
            countryMatch?.formatAmount(amountLocal)
                ?: String.format(java.util.Locale.US, "%,.2f %s", amountLocal, currencyCode)
        }
        transferNotificationFlow.value = VipTransferNotificationEvent(
            eventId = System.currentTimeMillis(),
            type = type,
            amountFormatted = formatted,
            transactionId = transactionId,
            counterpartyPhone = counterpartyPhone,
        )
    }

    fun submitWithdrawalTaxProof(
        txId: Int,
        taxRef: String,
        taxScreenshotBase64: String,
        onSuccess: (WalletTransactionEntity) -> Unit,
        onError: (String) -> Unit,
    ) {
        viewModelScope.launch {
            repository.submitWithdrawalTaxProof(
                txId = txId,
                taxRef = taxRef,
                taxScreenshotBase64 = taxScreenshotBase64,
            )
                .onSuccess(onSuccess)
                .onFailure { err -> onError(err.message ?: "Tax submission failed") }
        }
    }

    fun approveWithdrawal(
        txId: Int,
        onCompleted: (WalletTransactionEntity?) -> Unit = {},
    ) {
        if (!isAdminSessionFlow.value) {
            onCompleted(null)
            return
        }
        viewModelScope.launch {
            val result = repository.approveWithdrawal(txId)
            onCompleted(result.getOrNull())
        }
    }

    fun rejectWithdrawal(
        txId: Int,
        onCompleted: (WalletTransactionEntity?) -> Unit = {},
    ) {
        if (!isAdminSessionFlow.value) {
            onCompleted(null)
            return
        }
        viewModelScope.launch {
            val result = repository.rejectWithdrawal(txId)
            onCompleted(result.getOrNull())
        }
    }

    fun generateAdminCode(
        phone: String,
        amount: String,
        reference: String,
        expiryMinutes: Long,
        onSuccess: (GeneratedCodeEntity) -> Unit,
        onError: (String) -> Unit,
    ) {
        if (!isAdminSessionFlow.value) {
            onError("Admin authorization required.")
            return
        }
        viewModelScope.launch {
            repository.generateAdminVerificationCode(
                phone = phone,
                amount = amount,
                reference = reference,
                expiryMinutes = expiryMinutes,
            )
                .onSuccess(onSuccess)
                .onFailure { err -> onError(err.message ?: "Code generation failed") }
        }
    }

    fun saveRegisteredWithdrawalAccount(
        providerId: String,
        accountNumber: String,
        accountHolderName: String,
    ) {
        viewModelScope.launch {
            repository.saveRegisteredWithdrawalAccount(
                providerId = providerId,
                accountNumber = accountNumber,
                accountHolderName = accountHolderName,
            )
        }
    }

    fun setRequireTaskForWithdraw(required: Boolean) {
        if (!isAdminSessionFlow.value) return
        viewModelScope.launch {
            repository.setRequireTaskForWithdraw(required)
        }
    }

    fun exchangeCoinsToCurrency(
        coins: Int,
        onError: (String) -> Unit,
    ) {
        val country = uiState.value.activeCountry
        viewModelScope.launch {
            repository.exchangeCoinsToCurrency(coins, country)
                .onSuccess { receipt -> latestReceiptFlow.value = receipt }
                .onFailure { err -> onError(err.message ?: "Exchange failed") }
        }
    }

    fun exchangeCurrencyToCoins(
        localAmount: Double,
        onError: (String) -> Unit,
    ) {
        val country = uiState.value.activeCountry
        viewModelScope.launch {
            repository.exchangeCurrencyToCoins(localAmount, country)
                .onSuccess { receipt -> latestReceiptFlow.value = receipt }
                .onFailure { err -> onError(err.message ?: "Exchange failed") }
        }
    }

    fun purchaseTaps(
        localAmount: Double,
        onSuccess: () -> Unit = {},
        onError: (String) -> Unit,
    ) {
        val country = uiState.value.activeCountry
        viewModelScope.launch {
            repository.purchaseTaps(localAmount, country)
                .onSuccess { receipt ->
                    latestReceiptFlow.value = receipt
                    onSuccess()
                }
                .onFailure { err ->
                    onError(err.message ?: "Tap purchase failed")
                }
        }
    }

    fun submitCurrencyWithdrawal(
        provider: PaymentProvider,
        accountHolderName: String,
        accountIdentifier: String,
        localAmount: Double,
        saveAccount: Boolean,
        onSuccess: () -> Unit = {},
        onError: (String) -> Unit,
    ) {
        val country = uiState.value.activeCountry
        viewModelScope.launch {
            repository.requestCurrencyWithdrawal(
                provider = provider,
                country = country,
                accountHolderName = accountHolderName,
                accountIdentifier = accountIdentifier,
                localAmount = localAmount,
                saveAccount = saveAccount,
            ).onSuccess { receipt ->
                latestReceiptFlow.value = receipt
                onSuccess()
            }.onFailure { err ->
                onError(err.message ?: "Withdrawal failed")
            }
        }
    }

    fun purchaseLevelWithLocalCurrency(
        targetLevel: Int,
        onError: (String) -> Unit,
    ) {
        viewModelScope.launch {
            val country = uiState.value.activeCountry
            repository.purchaseLevelWithLocalCurrency(targetLevel, country)
                .onSuccess { receipt -> latestReceiptFlow.value = receipt }
                .onFailure { err -> onError(err.message ?: "Level purchase failed") }
        }
    }

    fun claimTask(
        taskKey: String,
        coinsAwarded: Int,
        isCheckIn: Boolean,
        taskTitle: String,
        onResult: (Boolean) -> Unit = {},
    ) {
        viewModelScope.launch {
            val ok = repository.claimTask(
                taskKey = taskKey,
                coinsAwarded = coinsAwarded,
                isCheckIn = isCheckIn,
                taskTitle = taskTitle,
            )
            onResult(ok)
        }
    }

    fun placeGameBet(
        gameTitle: String,
        stakeCoins: Int,
        isSpinWheel: Boolean,
        onResult: (Long) -> Unit,
    ) {
        viewModelScope.launch {
            val txId = repository.placeGameBet(
                gameTitle = gameTitle,
                stakeCoins = stakeCoins,
                isSpinWheel = isSpinWheel,
            )
            onResult(txId)
        }
    }

    fun settleGameBet(
        txId: Int,
        stakeCoins: Int,
        payoutCoins: Int,
        catcherScore: Int = 0,
    ) {
        viewModelScope.launch {
            repository.settleGameBet(
                txId = txId,
                stakeCoins = stakeCoins,
                payoutCoins = payoutCoins,
                catcherScore = catcherScore,
            )
        }
    }

    fun dismissTransactionReceipt() {
        latestReceiptFlow.value = null
    }

    private fun buildRankedLeaderboard(
        peers: List<LeaderboardPeerEntity>,
        user: UserProfileEntity,
        filter: LeaderboardFilter,
        assignedUserRank: Int,
        anchorEpochDay: Long,
    ): List<LeaderboardEntry> {
        val nowMillis = System.currentTimeMillis()
        val filterSalt = when (filter) {
            LeaderboardFilter.ALL_TIME -> 1
            LeaderboardFilter.WEEKLY -> 2
            LeaderboardFilter.TODAY -> 3
        }
        val eliteSource = if (peers.size >= LeaderboardLeagueData.ELITE_TOP_COUNT) {
            peers.take(LeaderboardLeagueData.ELITE_TOP_COUNT)
        } else {
            LeaderboardLeagueData.defaultElitePeers()
        }

        // Build the 1,000 realistic peers whose incomes increase daily
        val livePeers = eliteSource.mapIndexed { idx, peer ->
            val baseCoins = when (filter) {
                LeaderboardFilter.ALL_TIME -> peer.allTimeCoins
                LeaderboardFilter.WEEKLY -> peer.weeklyCoins
                LeaderboardFilter.TODAY -> peer.todayCoins
            }
            val liveCoins = LeaderboardLeagueData.liveAdjustedEliteCoins(
                baseCoins = baseCoins,
                peerSeed = (peer.id.takeIf { it > 0 } ?: (idx + 1)),
                filterSalt = filterSalt,
                nowMillis = nowMillis,
                anchorEpochDay = anchorEpochDay,
            )
            LeaderboardEntry(
                rank = 0,
                displayName = peer.displayName,
                avatarColorLong = peer.avatarColorLong,
                coins = liveCoins,
                totalTaps = maxOf(peer.totalTaps, liveCoins.toLong() * BirrTapConfig.TAPS_PER_COIN.toLong()),
                isCurrentUser = false,
            )
        }

        val userCoins = when (filter) {
            LeaderboardFilter.ALL_TIME -> user.lifetimeCoinsEarned
            LeaderboardFilter.WEEKLY -> user.lifetimeCoinsEarned
            LeaderboardFilter.TODAY -> user.dailyCoinsEarned
        }

        val lowestEliteCoins = livePeers.minOfOrNull { it.coins } ?: LeaderboardLeagueData.TOP_1000_FLOOR_COINS

        // Any user earning strictly above the #1,000 earner enters the Top 1,000 list at their real rank
        return if (userCoins > lowestEliteCoins) {
            val currentUserRaw = LeaderboardEntry(
                rank = 0,
                displayName = user.displayName,
                avatarColorLong = user.avatarColorLong,
                coins = userCoins,
                totalTaps = user.totalTaps,
                isCurrentUser = true,
            )
            (livePeers + currentUserRaw)
                .sortedWith(
                    compareByDescending<LeaderboardEntry> { it.coins }
                        .thenByDescending { it.isCurrentUser }
                        .thenByDescending { it.totalTaps }
                )
                .take(LeaderboardLeagueData.ELITE_TOP_COUNT)
                .mapIndexed { index, entry -> entry.copy(rank = index + 1) }
        } else {
            val top1000 = livePeers
                .sortedWith(
                    compareByDescending<LeaderboardEntry> { it.coins }
                        .thenByDescending { it.totalTaps }
                )
                .take(LeaderboardLeagueData.ELITE_TOP_COUNT)
                .mapIndexed { index, entry -> entry.copy(rank = index + 1) }

            val resolvedUserRank = maxOf(top1000.size + 1, assignedUserRank)
            val currentUserEntry = LeaderboardEntry(
                rank = resolvedUserRank,
                displayName = user.displayName,
                avatarColorLong = user.avatarColorLong,
                coins = userCoins,
                totalTaps = user.totalTaps,
                isCurrentUser = true,
            )
            top1000 + currentUserEntry
        }
    }

    private data class CoreDataBundle(
        val profile: UserProfileEntity?,
        val preferences: UserPreferences,
        val savedAccounts: List<SavedPayoutAccountEntity>,
        val transactions: List<WalletTransactionEntity>,
        val peers: List<LeaderboardPeerEntity>,
    )

    private data class UpdateSessionBundle(
        val updateStatus: AppUpdateStatus,
        val updateDownloadState: InAppUpdateDownloadState,
        val showStartupUpdateDialog: Boolean,
        val isAuthenticated: Boolean,
    )

    private data class ExtrasBundle(
        val claimedKeys: Set<String>,
        val filter: LeaderboardFilter,
        val coinEvent: Pair<Int, Int>,
        val latestReceipt: WalletTransactionEntity?,
        val updateStatus: AppUpdateStatus,
        val updateDownloadState: InAppUpdateDownloadState,
        val showStartupUpdateDialog: Boolean,
        val isAuthenticated: Boolean,
    )

    private data class VerificationBundle(
        val generatedCodes: List<GeneratedCodeEntity>,
        val usedCodes: Set<String>,
        val initDone: Boolean,
        val isAdmin: Boolean,
        val rememberedPassword: String,
        val loggedInWithTempPassword: Boolean,
    )

    private data class TransferBundle(
        val vipTransfers: List<VipMoneyTransferEntity>,
        val reservedTransferUsd: Double,
        val transferNotification: VipTransferNotificationEvent?,
    )

    companion object {
        fun factory(repository: BirrTapRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return BirrTapViewModel(repository) as T
                }
            }
    }
}
