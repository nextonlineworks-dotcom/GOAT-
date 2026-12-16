package com.example.localization

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf

enum class AppLanguage(
    val code: String,
    val nativeLabel: String,
    val shortBadge: String,
    val flagEmoji: String,
    val englishName: String,
) {
    ENGLISH("en", "English", "EN", "🇬🇧", "English"),
    AMHARIC("am", "አማርኛ", "አማ", "🇪🇹", "Amharic"),
    AFAN_OROMO("om", "Afaan Oromoo", "OM", "🇪🇹", "Afaan Oromo"),
    TIGRINYA("ti", "ትግርኛ", "ትግ", "🇪🇹", "Tigrinya"),
    SOMALI("so", "Soomaali", "SO", "🇸🇴", "Somali"),
    ARABIC("ar", "العربية", "AR", "🇸🇦", "Arabic"),
    FRENCH("fr", "Français", "FR", "🇫🇷", "French"),
    SWAHILI("sw", "Kiswahili", "SW", "🇰🇪", "Swahili");

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code == code } ?: ENGLISH
    }
}

/**
 * Interface-backed localization contract (avoids the JVM/DEX 255-parameter constructor limit
 * that caused ClassFormatError when AppStrings was a large data class).
 */
@Immutable
interface AppStrings {
    val appName: String
    val tagline: String

    // Navigation tabs
    val navTap: String
    val navGames: String
    val navTasks: String
    val navWallet: String
    val navLeaderboard: String
    val navSettings: String
    val backContentDesc: String

    // Tap Arena
    val coinBalance: String
    val currencyWalletLabel: String
    val coinsUnit: String
    val coinSingular: String
    val tapsRuleBadge: (Int) -> String
    val tapToEarnHint: String
    val tapsToNextCoin: (Int) -> String
    val coinEarnedBanner: (Int) -> String
    val todayTapsLabel: String
    val lifetimeCoinsLabel: String
    val dailyGoalLabel: String
    val tapCoinContentDesc: String
    val conversionRateNote: (String) -> String
    val levelBadgeShort: (Int) -> String

    // Country & Region
    val countryRegionSection: String
    val countryAutoDetectedTag: String
    val countrySelectedTag: String
    val selectCountryTitle: String
    val useAutoDetectCountry: String
    val localCountryMethodsTab: (String) -> String
    val universalMethodsTab: String

    // Wallet Screen (Recharge, Exchange, Withdraw, History)
    val walletTitle: String
    val walletTabRecharge: String
    val walletTabExchange: String
    val walletTabWithdraw: String
    val availableCoinsLabel: String
    val availableCashLabel: (String) -> String
    val savedAccountsTitle: String
    val selectWithdrawMethodTitle: (String) -> String
    val selectRechargeMethodTitle: (String) -> String
    val withdrawMustExchangeBanner: (String) -> String
    val rechargeMustExchangeBanner: (String) -> String
    val goToExchangeCta: String
    val walletHistoryTitle: String
    val noHistoryYet: String
    val noHistorySub: String
    val viewHistoryCta: String
    val backToWalletCta: String
    val minLocalTag: (String) -> String
    val instantProcessing: String
    val fastBankTransfer: String
    val internationalTransfer: String

    // Recharge Sheet (2-Step Deposit Account + Reference ID Proof)
    val rechargeVia: (String) -> String
    val rechargeStep1Title: String
    val rechargeStep1Sub: String
    val depositAccountHolderLabel: String
    val depositAccountNumberLabel: String
    val depositBranchLabel: String
    val copyAccountCta: String
    val copiedAccountToast: String
    val rechargeStep2Title: String
    val rechargeAmountLabel: (String) -> String
    val transactionRefLabel: String
    val transactionRefPlaceholder: String
    val senderNameOptionalLabel: String
    val senderNameOptionalPlaceholder: String
    val confirmRechargeCta: String
    val pendingApprovalPreviewNote: String
    val invalidRechargeAmountError: (String) -> String
    val invalidTransactionRefError: String
    val duplicateTransactionRefError: String
    val rechargeAccountPreviewPrefix: String

    // Operator Recharge Approval Queue
    val operatorReviewTitle: String
    val operatorReviewSub: String
    val pendingCountBadge: (Int) -> String
    val txIdPrefix: String
    val approveDepositCta: String
    val rejectDepositCta: String
    val depositApprovedToast: (String) -> String
    val depositRejectedToast: String

    // Platform Coin Exchange
    val exchangeTitle: String
    val exchangeSubtitle: (String) -> String
    val sellCoinsMode: (String) -> String
    val buyCoinsMode: (String) -> String
    val exchangeRateLabel: (String) -> String
    val amountToConvertLabel: String
    val youReceivePreviewLabel: String
    val executeExchangeCta: String
    val insufficientCurrencyError: (String) -> String
    val minOneCoinError: (String) -> String

    // Withdrawal Bottom Sheet (Strictly from Currency Wallet)
    val withdrawVia: (String) -> String
    val withdrawCurrencyNotice: (String) -> String
    val accountHolderLabel: String
    val accountHolderPlaceholder: String
    val bankAccountLabel: String
    val phoneNumberLabel: String
    val emailAddressLabel: String
    val walletAddressLabel: String
    val cardNumberLabel: String
    val ibanSwiftLabel: String
    val currencyToWithdrawLabel: (String) -> String
    val maxButton: String
    val saveAccountToggle: String
    val youWillReceiveLabel: String
    val confirmWithdrawalCta: String
    val cancelCta: String
    val insufficientCoinsError: (Int) -> String
    val invalidCoinsAmountError: (Int) -> String
    val invalidCashWithdrawError: (String) -> String
    val emptyNameError: String
    val invalidAccountError: String
    val invalidPhoneError: String
    val invalidEmailError: String
    val invalidWalletError: String
    val invalidCardError: String
    val invalidIbanError: String

    // Receipt Dialog
    val transactionSuccessTitle: String
    val rechargeSubmittedTitle: String
    val rechargeSuccessSub: String
    val rechargePendingSub: String
    val exchangeSuccessSub: String
    val withdrawalSubmittedSub: String
    val levelPurchasedSub: String
    val referenceNumberLabel: String
    val bankTxIdLabel: String
    val methodLabel: String
    val recipientLabel: String
    val amountLabel: String
    val statusLabel: String
    val statusProcessing: String
    val statusCompleted: String
    val statusPending: String
    val statusPendingApproval: String
    val statusApproved: String
    val statusRejected: String
    val doneCta: String
    val localModeNotice: String

    // Transaction types
    val txTypeRecharge: String
    val txTypeExchangeSell: String
    val txTypeExchangeBuy: String
    val txTypeWithdrawal: String
    val txTypeLevelPurchase: String
    val txTypeGameReward: String
    val txTypeGameLoss: String
    val txTypeGameBet: String
    val txTypeTaskReward: String

    // Games Screen (Coin Betting — Win or Lose)
    val gamesTitle: String
    val gamesSubtitle: String
    val gameSpinTab: String
    val gameCatcherTab: String
    val selectStakeLabel: String
    val betAmountTag: (Int) -> String
    val maxWinPreview: (Int) -> String
    val riskWarningNote: String
    val needCoinsToBetHint: String
    val spinWheelTitle: String
    val spinBetCta: (Int) -> String
    val spinningLabel: String
    val spinWonBanner: (Int, Int) -> String
    val spinPartialLossBanner: (Int, Int) -> String
    val spinLostBanner: (Int) -> String
    val catcherTitle: String
    val catcherInstructions: String
    val catcherWinRulesTag: String
    val startCatcherBetCta: (Int) -> String
    val playAgainBetCta: (Int) -> String
    val timeLeftLabel: (Int) -> String
    val scoreTargetLabel: (Int, Int) -> String
    val bestScoreLabel: (Int) -> String
    val catcherWonTitle: String
    val catcherLostTitle: String
    val catcherBustedTitle: String
    val catcherCoinsWon: (Int, Int) -> String
    val catcherCoinsLost: (Int) -> String

    // Daily Tasks & Levels Screen
    val tasksHubTitle: String
    val tabDailyTasks: String
    val tabVipLevels: String
    val dailyCheckInTitle: String
    val streakDaysLabel: (Int) -> String
    val dayShort: (Int) -> String
    val claimCta: String
    val claimedLabel: String
    val dailyMissionsTitle: String
    val currentLevelLabel: String
    val unlockedBadge: String
    val activeBadge: String
    val lockedBadge: String
    val buyWithCoinsCta: (Int) -> String
    val buyLevelLocalCta: (String) -> String
    val coinOnlyPlatformRule: String
    val levelTasksHeader: String
    val startTaskCta: String
    val submitAnswerCta: String
    val wrongAnswerRetry: String
    val correctRewardToast: (Int) -> String
    val needMoreCoinsHint: (String) -> String

    // Leaderboard
    val leaderboardTitle: String
    val filterAllTime: String
    val filterWeekly: String
    val filterToday: String
    val localLeagueBadge: String
    val yourRankLabel: String
    val youBadge: String
    val coinsAheadToPass: (Int, String) -> String
    val topEarnerCrownNote: String
    val tapsCountLabel: (Long) -> String

    // Settings & Profile
    val settingsTitle: String
    val profileSection: String
    val editNameCta: String
    val displayNameLabel: String
    val saveCta: String
    val avatarColorLabel: String
    val languageSection: String
    val languageDescription: String
    val appearanceSection: String
    val darkModeLabel: String
    val darkModeSub: String
    val hapticFeedbackLabel: String
    val hapticFeedbackSub: String
    val soundFeedbackLabel: String
    val soundFeedbackSub: String
    val tapSoundToggleDesc: (Boolean) -> String
    val savedAccountsSection: String
    val noSavedAccounts: String
    val deleteAccountDesc: String
    val ratesInfoSection: String
    val rateTapsPerCoin: String
    val rateCoinValue: (String) -> String
    val ratePlatformEconomy: String
    val offlineStorageNote: String
    val switchLanguageDesc: String

    // Notifications & WorkManager Reminders
    val notificationsSection: String
    val notificationPermissionMissing: String
    val allowNotificationsCta: String
    val dailyRemindersLabel: String
    val dailyRemindersSub: String
    val reminderTimeLabel: String
    val transactionAlertsLabel: String
    val transactionAlertsSub: String
    val testNotificationCta: String
    val testNotificationSentToast: String

    // App Updates
    val appUpdatesSection: String
    val currentVersionLabel: (String, Int) -> String
    val updateKeepDataNote: String
    val autoCheckUpdatesLabel: String
    val autoCheckUpdatesSub: String
    val checkUpdatesCta: String
    val checkingUpdatesLabel: String
    val downloadUpdateApkCta: String
    val updateReadyBadge: (String) -> String
    val updateNotAvailableBanner: (String) -> String
    val updateNetworkError: String
    val updateDialogTitle: String
    val updateDialogVersionLine: (String, String) -> String
    val updateDialogDefaultNotes: String
    val updateLaterCta: String
    val updateBannerTitle: (String) -> String
    val updateBannerInstallCta: String

    // Authentication (Register & Login with Phone + Password)
    val authRegisterTitle: String
    val authRegisterSubtitle: String
    val authLoginTitle: String
    val authLoginSubtitle: String
    val authTabRegister: String
    val authTabLogin: String
    val authFullNameOptionalLabel: String
    val authPhoneLabel: String
    val authPhonePlaceholder: String
    val authPasswordLabel: String
    val authPasswordPlaceholder: String
    val authConfirmPasswordLabel: String
    val authRegisterCta: String
    val authLoginCta: String
    val authSwitchToLoginPrompt: String
    val authSwitchToRegisterPrompt: String
    val authShowPasswordDesc: String
    val authHidePasswordDesc: String
    val authInvalidPhoneError: String
    val authWeakPasswordError: String
    val authPasswordMismatchError: String
    val authInvalidCredentialsError: String
    val authNoAccountError: String
    val authTooManyAttemptsError: (Int) -> String
    val authLocalSecurityNote: String
    val logoutCta: String
    val registeredPhoneBadge: (String) -> String

    // Tap-Tap Purchase, CBE-Only Recharge & 1M Tap Minimum Withdrawal
    val buyTapTapTitle: String
    val buyTapTapSubtitle: (String) -> String
    val buyTapTapCta: String
    val buyTapTapModalTitle: String
    val buyTapTapLocalOnlyBadge: (String) -> String
    val buyTapTapRateSummary: (String, String, String) -> String
    val buyTapTapAmountLabel: (String) -> String
    val buyTapTapPreviewTapsLabel: String
    val buyTapTapPreviewCoinsLabel: String
    val buyTapTapConfirmCta: String
    val buyTapTapMinError: (String) -> String
    val buyTapTapMaxError: (String) -> String
    val buyTapTapInsufficientCashError: (String) -> String
    val buyTapTapRechargeNowCta: String
    val txTypePurchaseTaps: String
    val tapPurchaseSuccessSub: String
    val comingSoonBadge: String
    val availableNowBadge: String
    val rechargeOnlyCbeNotice: String
    val withdrawMinRequirementTitle: String
    val withdrawMinRequirementBody: (String) -> String
    val withdrawSupportedBanksNote: String

    // Wallet Gift Tab & Dedicated Per-Tab Rules
    val walletTabGift: String
    val txTypeGiftBonus: String
    val rechargeRuleHeader: String
    val rechargeRuleTitle: (String) -> String
    val rechargeRuleDetail: (String, Int) -> String
    val exchangeRuleHeader: String
    val exchangeRuleTitle: (String, Int) -> String
    val exchangeRuleDetail: (String, String, String) -> String
    val withdrawalRuleHeader: String
    val withdrawalRuleTitle: (String) -> String
    val withdrawalRuleDetail: (String, String, String, String) -> String
    val giftRuleHeader: String
    val giftRuleTitle: (Int) -> String
    val giftRuleDetail: (Int) -> String

    // Invitation & Gift Bonus Panel
    val inviteShareCardTitle: String
    val inviteShareCardSubtitle: String
    val inviteBonusCoinsBadge: (Int) -> String
    val personalInviterCodeLabel: String
    val encodedInviterSummary: (String, String) -> String
    val officialApkDownloadReadyNote: String
    val copyCodeCta: String
    val shareApkAndCodeCta: String
    val copyApkAndCodeCta: String
    val apkSavedAndCodeCopiedToast: String
    val purchaseWalletLabel: String
    val etbWalletRoleSubtitle: String
    val purchaseWalletSubtitle: String
    val purchaseWalletRechargeOnlyNote: String
    fun insufficientPurchaseWalletError(availableFormatted: String): String
    fun insufficientPurchaseWalletForLevelError(neededFormatted: String, availableFormatted: String): String
    val inviterCodeCopiedToast: String
    val signInToGenerateInviterCodeNote: String
    val invitedBySomeoneTitle: String
    val invitedBySomeoneSubtitle: String
    val inviterVerifiedBadge: String
    val inviterNameLabel: (String) -> String
    val inviterPhoneLabel: (String) -> String
    val generatedGiftCodeHeader: String
    val shareGiftCodeInstruction: (String, Int) -> String
    val sendToInviterCta: String
    val giftCodeCopiedToast: (String) -> String
    val pasteInviterCodeLabel: String
    val verifyInviterGenerateGiftCta: String
    val inviterVerifiedToast: (String, String) -> String
    val redeemGiftBoxTitle: String
    val redeemGiftBoxSubtitle: (Int) -> String
    val claimedGiftCountBadge: (Int) -> String
    val pasteGiftBonusCodeLabel: String
    val claimGiftBonusCta: (Int) -> String
    val giftBonusClaimedToast: (Int, String) -> String
    val giftErrNoAccountPhone: String
    val giftErrAlreadyBoundInviter: String
    val giftErrSelfInvite: String
    val giftErrInvalidInviterCode: String
    val giftErrNotForYou: String
    val giftErrSelfReferral: String
    val giftErrAlreadyClaimed: String
    val giftErrInvalidGiftCode: String
    val giftOneTimeOnlyBadge: String
    val giftOneTimeLockedNote: String

    // Offline Admin Code Verification Card
    val approveWithAdminCodeTitle: String
    val approveWithAdminCodeSub: (String) -> String
    val approveCodeCta: String
    val adminCodeErrInvalidFormat: String
    val adminCodeErrAlreadyUsed: String
    val adminCodeErrExpired: String
    val adminCodeErrNoPending: String
    val adminCodeErrMismatch: String

    // Auth Remember Me, Passkey Recovery, Register Confirm & Account Security Settings
    val authRememberMeLabel: String
    val authForgotPasswordCta: String
    val passkeyNotActivatedTitle: String
    val passkeyNotActivatedBody: String
    val understoodCta: String
    val registerNewAccountDialogTitle: String
    val registerNewAccountDialogBody: (String) -> String
    val createAccountCta: String
    val accountSecuritySectionTitle: String
    val devicePasskeyRecoveryTitle: String
    val devicePasskeyRecoverySub: String
    val statusActiveLabel: String
    val statusOffLabel: String
    val changePasswordCta: String
    val tempPasswordBannerNote: String

    // VIP Wallet Money Transfer System
    val walletTabTransfer: String
    val transferMoneyTitle: String
    val transferMoneySubtitle: String
    val transferNonVipBadge: String
    val transferSendMoneyTab: String
    val transferReceiveMoneyTab: String
    val transferHistoryTab: String
    val transferAvailableBalanceLabel: String
    val transferReservedBalanceLabel: String
    val transferReservedShortLabel: String
    val transferVipRequiredTitle: String
    val transferVipRequiredDesc: String
    val transferUpgradeVipCta: String
    val transferRecipientPhoneLabel: String
    val transferAmountLabel: String
    val transferReservedPreviewLabel: String
    val transferRemainingAfterSendLabel: String
    val transferGenerateCodeCta: String
    val transferActiveCodeTitle: String
    val transferCodeLabel: String
    val transferTxIdLabel: String
    val transferSenderLabel: String
    val transferRecipientLabel: String
    val transferAmountShortLabel: String
    val transferCreatedDateLabel: String
    val transferExpiryDateLabel: String
    val transferCountdownLabel: String
    val transferStatusLabel: String
    val transferCopyCodeCta: String
    val transferShareCodeCta: String
    val transferPasteCodeCta: String
    val transferRecoverFundsCta: String
    val transferReceiveMoneyTitle: String
    val transferReceiveMoneySubtitle: String
    val transferYourPhoneLabel: String
    val transferSenderRecoveryHint: String
    val transferEnterCodeLabel: String
    val transferReceiveMoneyCta: String
    val transferReceiveConfirmedTitle: String
    val transferRefundConfirmedTitle: String
    val transferFilterAll: String
    val transferFilterSent: String
    val transferFilterReceived: String
    val transferNoHistoryTitle: String
    val transferNoHistorySub: String
    val transferStatusPending: String
    val transferStatusReceived: String
    val transferStatusExpired: String
    val transferStatusRefunded: String
    val txTypeTransferSent: String
    val txTypeTransferReceived: String
    val txTypeTransferRefunded: String
    val transferCodeCopiedToast: String
    val transferCodeGeneratedToast: String
    val transferReceiveSuccessToast: (String) -> String
    val transferRefundSuccessToast: (String) -> String
    val transferNotifGeneratedTitle: String
    val transferNotifGeneratedBody: (String, String) -> String
    val transferNotifReceivedTitle: String
    val transferNotifReceivedBody: (String, String) -> String
    val transferNotifExpiredTitle: String
    val transferNotifExpiredBody: (String, String) -> String
    val transferNotifRefundedTitle: String
    val transferNotifRefundedBody: (String, String) -> String
    val transferErrVipRequired: String
    val transferErrInvalidRecipient: String
    val transferErrSelfTransfer: String
    val transferErrInvalidAmount: String
    val transferErrInsufficientBalance: String
    val transferErrInvalidCode: String
    val transferErrWrongPhone: String
    val transferErrCodeExpired: String
    val transferErrAlreadyRedeemed: String
    val transferErrAlreadyRefunded: String
    val transferErrUnauthorizedRefund: String
    val transferErrNoAccountPhone: String
    val transferErrRefundTooEarly: (String) -> String
    val transferImportantWarningTitle: String
    val transferImportantWarningBody: String
    val transferFieldPhoneWarning: String
    val transferFieldSelfPhoneWarning: String
    val transferFieldAmountExceedsWarning: String
    val transferConfirmDialogTitle: String
    val transferConfirmDialogBody: (String, String) -> String
    val transferConfirmGenerateCta: String
    val transferActiveExpiryWarning: String
    val transferReceiveWarningTitle: String
    val transferReceiveWarningBody: String

    // Recharge & Withdraw Sub-Tabs (Now / Pending / History)
    val rechargeNowTab: String
    val withdrawNowTab: String
    val walletSubTabPending: String
    val walletSubTabHistory: String
    val noPendingRechargesTitle: String
    val noPendingRechargesSub: String
    val noRechargeHistoryTitle: String
    val noRechargeHistorySub: String
    val noPendingWithdrawalsTitle: String
    val noPendingWithdrawalsSub: String
    val noWithdrawalHistoryTitle: String
    val noWithdrawalHistorySub: String
}

fun stringsFor(language: AppLanguage): AppStrings =
    when (language) {
        AppLanguage.ENGLISH -> EnglishStrings
        AppLanguage.AMHARIC -> AmharicStrings
        AppLanguage.AFAN_OROMO -> AfanOromoStrings
        AppLanguage.TIGRINYA -> TigrinyaStrings
        AppLanguage.SOMALI -> SomaliStrings
        AppLanguage.ARABIC -> ArabicStrings
        AppLanguage.FRENCH -> FrenchStrings
        AppLanguage.SWAHILI -> SwahiliStrings
    }

val LocalStrings = staticCompositionLocalOf<AppStrings> { EnglishStrings }
