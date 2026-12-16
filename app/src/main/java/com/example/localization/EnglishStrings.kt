package com.example.localization

import androidx.compose.runtime.Immutable

@Immutable
object EnglishStrings : AppStrings {
    override val appName = "GOAT"
    override val tagline = "Tap, Play & Earn GOAT Coins"
    override val navTap = "Tap"
    override val navGames = "Games"
    override val navTasks = "Tasks"
    override val navWallet = "Wallet"
    override val navLeaderboard = "Ranks"
    override val navSettings = "Settings"
    override val backContentDesc = "Go back"
    override val coinBalance = "GOAT Coins"
    override val currencyWalletLabel = "Cash Wallet"
    override val coinsUnit = "Coins"
    override val coinSingular = "Coin"
    override val tapsRuleBadge: (Int) -> String = { coinsPer50 -> "200 Taps = $coinsPer50 ${if (coinsPer50 == 1) "Coin" else "Coins"}" }
    override val tapToEarnHint = "TAP THE COIN"
    override val tapsToNextCoin: (Int) -> String = { remaining -> "$remaining taps to next coin" }
    override val coinEarnedBanner: (Int) -> String = { earned -> "+$earned ${if (earned == 1) "COIN" else "COINS"} EARNED!" }
    override val todayTapsLabel = "Today's Taps"
    override val lifetimeCoinsLabel = "Total Earned"
    override val dailyGoalLabel = "Daily Goal"
    override val tapCoinContentDesc = "Tap golden GOAT coin to earn taps toward coins"
    override val conversionRateNote: (String) -> String = { rate -> "1 GOAT Coin = $rate" }
    override val levelBadgeShort: (Int) -> String = { lv -> if (lv == 0) "Starter" else "GOAT $lv" }
    override val countryRegionSection = "Country & Local Currency"
    override val countryAutoDetectedTag = "Auto-Detected"
    override val countrySelectedTag = "Selected"
    override val selectCountryTitle = "Select Country & Currency"
    override val useAutoDetectCountry = "Use Auto-Detected Country"
    override val localCountryMethodsTab: (String) -> String = { countryName -> "$countryName Banks" }
    override val universalMethodsTab = "Universal Global"
    override val walletTitle = "GOAT Wallet"
    override val walletTabRecharge = "Recharge"
    override val walletTabExchange = "Exchange"
    override val walletTabWithdraw = "Withdraw"
    override val availableCoinsLabel = "GOAT Coins"
    override val availableCashLabel: (String) -> String = { currency -> "$currency Wallet" }
    override val savedAccountsTitle = "Saved Payout Accounts"
    override val selectWithdrawMethodTitle: (String) -> String = { currency -> "Withdraw $currency to Bank or Global Method" }
    override val selectRechargeMethodTitle: (String) -> String = { currency -> "Recharge $currency into Your Wallet" }
    override val withdrawMustExchangeBanner: (String) -> String = { currency ->
        "Withdrawals use your $currency Wallet only. Exchange GOAT Coins ↔ $currency anytime before withdrawing."
    }
    override val rechargeMustExchangeBanner: (String) -> String = { currency ->
        "All approved $currency recharges accumulate in your Purchase Wallet — used exclusively to buy Tap-Tap and VIP Levels."
    }
    override val goToExchangeCta = "Exchange Now"
    override val walletHistoryTitle = "Wallet Activity"
    override val noHistoryYet = "No transactions yet"
    override val noHistorySub = "Recharge your currency wallet, exchange Coins, upgrade GOAT levels with local currency, or withdraw funds to see receipts here."
    override val viewHistoryCta = "History"
    override val backToWalletCta = "Wallet"
    override val minLocalTag: (String) -> String = { minStr -> "Min $minStr" }
    override val instantProcessing = "Instant - 15 min"
    override val fastBankTransfer = "1 - 24 hours"
    override val internationalTransfer = "1 - 2 business days"
    override val rechargeVia: (String) -> String = { provider -> "Recharge via $provider" }
    override val rechargeStep1Title = "Step 1 • Send Money to GOAT Account"
    override val rechargeStep1Sub = "Transfer funds to the account below, then come back and enter your Bank Reference / Transaction ID."
    override val depositAccountHolderLabel = "Account Holder"
    override val depositAccountNumberLabel = "Account / ID"
    override val depositBranchLabel = "Branch / Network"
    override val copyAccountCta = "Copy"
    override val copiedAccountToast = "Copied!"
    override val rechargeStep2Title = "Step 2 • Submit Transfer Proof"
    override val rechargeAmountLabel: (String) -> String = { currency -> "Amount Sent ($currency)" }
    override val transactionRefLabel = "Bank Reference / Transaction ID *"
    override val transactionRefPlaceholder = "e.g., FT2633189241 or TXID"
    override val senderNameOptionalLabel = "Sender Name (Optional)"
    override val senderNameOptionalPlaceholder = "e.g., Abebe Kebede"
    override val confirmRechargeCta = "Submit for Approval"
    override val pendingApprovalPreviewNote = "Funds will be credited to your wallet once the operator verifies and approves your Transaction ID."
    override val invalidRechargeAmountError: (String) -> String = { minStr -> "Minimum recharge is $minStr." }
    override val invalidTransactionRefError = "Enter a valid Bank Reference / Transaction ID (at least 6 letters or numbers)."
    override val duplicateTransactionRefError = "This FT Code / Transaction ID has already been used. Each FT Code or Transaction ID can only be used one time."
    override val rechargeAccountPreviewPrefix = "Deposit Acct"
    override val operatorReviewTitle = "Pending Recharge Approvals"
    override val operatorReviewSub = "System / Operator verification queue. Approve to credit the user's wallet or Reject if transfer proof is invalid."
    override val pendingCountBadge: (Int) -> String = { count -> "$count Pending" }
    override val txIdPrefix = "Ref / TxID"
    override val approveDepositCta = "Approve"
    override val rejectDepositCta = "Reject"
    override val depositApprovedToast: (String) -> String = { amt -> "Recharge approved! +$amt credited to Cash Wallet." }
    override val depositRejectedToast = "Recharge rejected. No funds were credited."
    override val exchangeTitle = "GOAT Currency Exchange"
    override val exchangeSubtitle: (String) -> String = { currency ->
        "GOAT Levels & Tap-Tap Boosts use $currency (local currency only). Games use GOAT Coins — exchange seamlessly here."
    }
    override val sellCoinsMode: (String) -> String = { currency -> "Coins → $currency" }
    override val buyCoinsMode: (String) -> String = { currency -> "$currency → Coins" }
    override val exchangeRateLabel: (String) -> String = { rate -> "Live Rate: 1 GOAT Coin = $rate (0% Fee)" }
    override val amountToConvertLabel = "Amount to Exchange"
    override val youReceivePreviewLabel = "You Will Receive"
    override val executeExchangeCta = "Exchange Now"
    override val insufficientCurrencyError: (String) -> String = { bal -> "Insufficient Cash Wallet balance ($bal available)." }
    override val minOneCoinError: (String) -> String = { minStr -> "Enter at least $minStr (1 Coin)." }
    override val withdrawVia: (String) -> String = { provider -> "Withdraw via $provider" }
    override val withdrawCurrencyNotice: (String) -> String = { currency -> "Withdrawing from your $currency Cash Wallet" }
    override val accountHolderLabel = "Full Name / Account Holder"
    override val accountHolderPlaceholder = "e.g., Abebe Kebede"
    override val bankAccountLabel = "Bank Account Number"
    override val phoneNumberLabel = "Mobile Money Phone Number"
    override val emailAddressLabel = "Account Email / Pay ID"
    override val walletAddressLabel = "USDT TRC-20 Wallet Address"
    override val cardNumberLabel = "Visa / Mastercard Number"
    override val ibanSwiftLabel = "IBAN / SWIFT Account Number"
    override val currencyToWithdrawLabel: (String) -> String = { currency -> "Amount to Withdraw ($currency)" }
    override val maxButton = "MAX"
    override val saveAccountToggle = "Save account for faster withdrawals"
    override val youWillReceiveLabel = "Payout Amount"
    override val confirmWithdrawalCta = "Request Withdrawal"
    override val cancelCta = "Cancel"
    override val insufficientCoinsError: (Int) -> String = { balance -> "Insufficient Coins. You have $balance GOAT Coins." }
    override val invalidCoinsAmountError: (Int) -> String = { min -> "Enter at least $min Coins." }
    override val invalidCashWithdrawError: (String) -> String = { minStr -> "Minimum withdrawal is $minStr." }
    override val emptyNameError = "Please enter the account holder name."
    override val invalidAccountError = "Enter a valid bank account number (8–20 digits)."
    override val invalidPhoneError = "Enter a valid mobile number (9–15 digits)."
    override val invalidEmailError = "Enter a valid email or wallet ID (name@domain)."
    override val invalidWalletError = "Enter a valid TRC-20 wallet address (starts with T, 34 chars)."
    override val invalidCardError = "Enter a valid 13–19 digit card number."
    override val invalidIbanError = "Enter a valid IBAN or SWIFT account (10–34 alphanumeric chars)."
    override val transactionSuccessTitle = "Transaction Confirmed"
    override val rechargeSubmittedTitle = "Deposit Proof Submitted"
    override val rechargeSuccessSub = "Funds have been credited to your local currency wallet. Exchange to GOAT Coins to purchase Levels!"
    override val rechargePendingSub = "Your Bank Reference / Transaction ID has been submitted for system/operator approval. Funds will be credited once approved."
    override val exchangeSuccessSub = "Your currency ↔ GOAT Coin exchange completed instantly."
    override val withdrawalSubmittedSub = "Your withdrawal request has been submitted and will be processed within 0–72 hours."
    override val levelPurchasedSub = "GOAT Level unlocked with Local Currency! Your boosted tap multiplier is now active."
    override val referenceNumberLabel = "Tracking ID"
    override val bankTxIdLabel = "Bank Ref / TxID"
    override val methodLabel = "Method"
    override val recipientLabel = "Details"
    override val amountLabel = "Amount"
    override val statusLabel = "Status"
    override val statusProcessing = "Processing"
    override val statusCompleted = "Completed"
    override val statusPending = "Pending Review"
    override val statusPendingApproval = "Pending Approval"
    override val statusApproved = "Approved"
    override val statusRejected = "Rejected"
    override val doneCta = "Done"
    override val localModeNotice = "Transaction recorded in your GOAT account."
    override val txTypeRecharge = "Wallet Recharge"
    override val txTypeExchangeSell = "Exchanged Coins → Currency"
    override val txTypeExchangeBuy = "Exchanged Currency → Coins"
    override val txTypeWithdrawal = "Currency Withdrawal"
    override val txTypeLevelPurchase = "VIP Level (Coins)"
    override val txTypeGameReward = "Game Bet Won"
    override val txTypeGameLoss = "Game Bet Lost"
    override val txTypeGameBet = "Game Stake"
    override val txTypeTaskReward = "Task Reward"
    override val gamesTitle = "GOAT Coin Arena"
    override val gamesSubtitle = "Stake GOAT Coins to win up to 5x — or lose your bet!"
    override val gameSpinTab = "Fortune Bet"
    override val gameCatcherTab = "Catcher Bet"
    override val selectStakeLabel = "Choose Your Bet (GOAT Coins)"
    override val betAmountTag: (Int) -> String = { bet -> "Bet: $bet Coins" }
    override val maxWinPreview: (Int) -> String = { maxCoins -> "Up to +$maxCoins Coins" }
    override val riskWarningNote = "High risk: You can lose your staked GOAT Coins on 0x slices."
    override val needCoinsToBetHint = "Not enough GOAT Coins for this bet. Tap, claim tasks, or exchange in Wallet!"
    override val spinWheelTitle = "GOAT Fortune Bet Wheel"
    override val spinBetCta: (Int) -> String = { stake -> "BET $stake COINS & SPIN" }
    override val spinningLabel = "Spinning..."
    override val spinWonBanner: (Int, Int) -> String = { payout, net -> "YOU WON $payout Coins! (+$net Profit)" }
    override val spinPartialLossBanner: (Int, Int) -> String = { payout, lost -> "Partial Loss! Returned $payout Coins (-$lost Lost)" }
    override val spinLostBanner: (Int) -> String = { lost -> "BUST! You lost -$lost GOAT Coins!" }
    override val catcherTitle = "High-Stakes Coin Catcher"
    override val catcherInstructions = "Catch Gold (+1) & Gems (+3). Hit 15+ pts to win 2x (25+ = 3x). Red traps cost 1 Heart ❤️ — lose all 3 hearts or score under 15 and you lose your bet!"
    override val catcherWinRulesTag = "15+ pts = 2x  •  25+ pts = 3x  •  <15 or 0 ❤️ = LOSE"
    override val startCatcherBetCta: (Int) -> String = { stake -> "Bet $stake Coins & Play (20s)" }
    override val playAgainBetCta: (Int) -> String = { stake -> "Bet $stake Coins Again" }
    override val timeLeftLabel: (Int) -> String = { sec -> "${sec}s" }
    override val scoreTargetLabel: (Int, Int) -> String = { pts, target -> "$pts/$target pts" }
    override val bestScoreLabel: (Int) -> String = { best -> "Best: $best" }
    override val catcherWonTitle = "BET WON!"
    override val catcherLostTitle = "TARGET MISSED — BET LOST!"
    override val catcherBustedTitle = "OUT OF HEARTS — BUSTED!"
    override val catcherCoinsWon: (Int, Int) -> String = { payout, net -> "Payout: $payout Coins (+$net Profit)" }
    override val catcherCoinsLost: (Int) -> String = { lost -> "You lost -$lost GOAT Coins!" }
    override val tasksHubTitle = "Tasks & VIP Levels"
    override val tabDailyTasks = "Daily Tasks"
    override val tabVipLevels = "VIP Levels"
    override val dailyCheckInTitle = "7-Day Check-In Streak"
    override val streakDaysLabel: (Int) -> String = { days -> "$days-Day Streak" }
    override val dayShort: (Int) -> String = { d -> "D$d" }
    override val claimCta = "Claim"
    override val claimedLabel = "Claimed"
    override val dailyMissionsTitle = "Daily Claimable Tasks"
    override val currentLevelLabel = "Current Tier"
    override val unlockedBadge = "Unlocked"
    override val activeBadge = "Active"
    override val lockedBadge = "Locked"
    override val buyWithCoinsCta: (Int) -> String = { coins -> "Upgrade for $coins Coins" }
    override val buyLevelLocalCta: (String) -> String = { amount -> "Upgrade for $amount" }
    override val coinOnlyPlatformRule = "Local Currency Only: Starter is free. Levels 1–10 can only be purchased with your Local Currency wallet (not Coins)."
    override val levelTasksHeader = "Exclusive Level Tasks (Non-Tap)"
    override val startTaskCta = "Do Task"
    override val submitAnswerCta = "Verify & Claim"
    override val wrongAnswerRetry = "Not quite right — try another answer!"
    override val correctRewardToast: (Int) -> String = { coins -> "Task complete! +$coins GOAT Coins claimed!" }
    override val needMoreCoinsHint: (String) -> String = { currency -> "Need more cash to upgrade? Recharge $currency in Wallet." }
    override val leaderboardTitle = "Top Earners"
    override val filterAllTime = "All-Time"
    override val filterWeekly = "Weekly"
    override val filterToday = "Today"
    override val localLeagueBadge = "GOAT League"
    override val yourRankLabel = "Your Rank"
    override val youBadge = "YOU"
    override val coinsAheadToPass: (Int, String) -> String = { diff, name -> "$diff coins behind $name" }
    override val topEarnerCrownNote = "You are #1 GOAT Top Earner!"
    override val tapsCountLabel: (Long) -> String = { taps -> "$taps taps" }
    override val settingsTitle = "Settings"
    override val profileSection = "Earner Profile"
    override val editNameCta = "Edit Profile"
    override val displayNameLabel = "Display Name"
    override val saveCta = "Save"
    override val avatarColorLabel = "Badge Color"
    override val languageSection = "Language / ቋንቋ"
    override val languageDescription = "Switch instantly between English and Amharic."
    override val appearanceSection = "Display & Feel"
    override val darkModeLabel = "GOAT Dark Theme"
    override val darkModeSub = "Obsidian & gold dark interface"
    override val hapticFeedbackLabel = "Tap Vibration"
    override val hapticFeedbackSub = "Tactile feedback on every coin tap"
    override val soundFeedbackLabel = "Shield Tap Sound"
    override val soundFeedbackSub = "Crisp shield clink & coin chime on every tap"
    override val tapSoundToggleDesc: (Boolean) -> String = { enabled ->
        if (enabled) "Shield tap sound is on. Tap to mute." else "Shield tap sound is muted. Tap to turn on."
    }
    override val savedAccountsSection = "Saved Bank & Universal Accounts"
    override val noSavedAccounts = "No saved payout accounts yet."
    override val deleteAccountDesc = "Delete saved account"
    override val ratesInfoSection = "GOAT Economy Rules"
    override val rateTapsPerCoin = "Base Rate: 200 Taps = 1 Coin (Scales with VIP Level)"
    override val rateCoinValue: (String) -> String = { rate -> "Your Currency Rate: 1 GOAT Coin = $rate" }
    override val ratePlatformEconomy = "Starter Level is free (200 Taps = 1 Coin) • Upgrade Levels 1–10 with Local Currency up to 100x Tap Boost"
    override val offlineStorageNote = "Your GOAT Coins, wallet balance, VIP level, country settings, and receipts stay protected in your GOAT account."
    override val switchLanguageDesc = "Toggle language between English and Amharic"
    override val notificationsSection = "Notifications & Reminders"
    override val notificationPermissionMissing = "Allow notifications to receive daily task reminders and transfer confirmations."
    override val allowNotificationsCta = "Allow"
    override val dailyRemindersLabel = "Daily Task Reminders"
    override val dailyRemindersSub = "Scheduled daily reminder for unclaimed tasks & check-in streak"
    override val reminderTimeLabel = "Daily Reminder Time"
    override val transactionAlertsLabel = "Exchange & Transfer Alerts"
    override val transactionAlertsSub = "Push alert when coin exchanges or bank transfers are processed"
    override val testNotificationCta = "Send Test Reminder"
    override val testNotificationSentToast = "Reminder queued via WorkManager!"
    override val appUpdatesSection = "App Updates"
    override val currentVersionLabel: (String, Int) -> String = { ver, code -> "GOAT v$ver (Build $code)" }
    override val updateKeepDataNote = "Updates install directly over your current app without deleting your coins or data."
    override val autoCheckUpdatesLabel = "Notify on App Launch"
    override val autoCheckUpdatesSub = "Automatically alert you when a new GOAT update is ready to install"
    override val checkUpdatesCta = "Check for Updates"
    override val checkingUpdatesLabel = "Checking for updates..."
    override val downloadUpdateApkCta = "Download & Install Update"
    override val updateReadyBadge: (String) -> String = { ver -> "v$ver Ready" }
    override val updateNotAvailableBanner: (String) -> String = { ver -> "Update not available — GOAT v$ver is up to date." }
    override val updateNetworkError = "Unable to check for updates right now. Please check your internet connection."
    override val updateDialogTitle = "Update Ready to Install!"
    override val updateDialogVersionLine: (String, String) -> String = { current, latest -> "v$current → v$latest is ready to install" }
    override val updateDialogDefaultNotes = "A newer version of GOAT is ready. Install it directly without removing your existing app or coins."
    override val updateLaterCta = "Later"
    override val updateBannerTitle: (String) -> String = { ver -> "Update v$ver is available & ready to install!" }
    override val updateBannerInstallCta = "Install"
    override val authRegisterTitle = "Create Your GOAT Account"
    override val authRegisterSubtitle = "Register with your phone number and password to start earning GOAT Coins."
    override val authLoginTitle = "Welcome Back to GOAT"
    override val authLoginSubtitle = "Log in with your registered phone number and password to access your wallet."
    override val authTabRegister = "Register"
    override val authTabLogin = "Log In"
    override val authFullNameOptionalLabel = "Full Name (Optional)"
    override val authPhoneLabel = "Phone Number"
    override val authPhonePlaceholder = "e.g., 09... / 07... or +251..."
    override val authPasswordLabel = "Password"
    override val authPasswordPlaceholder = "At least 6 characters"
    override val authConfirmPasswordLabel = "Confirm Password"
    override val authRegisterCta = "Register & Enter GOAT"
    override val authLoginCta = "Log In"
    override val authSwitchToLoginPrompt = "Already have an account? Log In"
    override val authSwitchToRegisterPrompt = "New user? Create an account"
    override val authShowPasswordDesc = "Show password"
    override val authHidePasswordDesc = "Hide password"
    override val authInvalidPhoneError = "Enter a valid phone number (e.g., 09... / 07... or +251...)."
    override val authWeakPasswordError = "Password must be at least 6 characters long."
    override val authPasswordMismatchError = "Passwords do not match."
    override val authInvalidCredentialsError = "Incorrect phone number or password."
    override val authNoAccountError = "No account registered yet. Please register first."
    override val authTooManyAttemptsError: (Int) -> String = { sec -> "Too many failed attempts. Try again in ${sec}s." }
    override val authLocalSecurityNote = "Your account and password are protected with salted encryption."
    override val logoutCta = "Log Out"
    override val registeredPhoneBadge: (String) -> String = { phone -> "Phone: $phone" }

    override val buyTapTapTitle = "Buy Tap-Tap"
    override val buyTapTapSubtitle: (String) -> String = { minAmt -> "Save time & earn faster! Buy 12,500 Tap-Taps for $minAmt using local currency." }
    override val buyTapTapCta = "Buy Tap-Tap"
    override val buyTapTapModalTitle = "Purchase Tap-Tap Boost"
    override val buyTapTapLocalOnlyBadge: (String) -> String = { curr -> "Paid strictly in $curr (Local Currency Only)" }
    override val buyTapTapRateSummary: (String, String, String) -> String = { minAmt, maxAmt, sample -> "Normal: 200 Taps = 1 Coin  •  Buy: $sample = 12,500 Taps  •  Range: $minAmt – $maxAmt" }
    override val buyTapTapAmountLabel: (String) -> String = { curr -> "Amount to Spend ($curr)" }
    override val buyTapTapPreviewTapsLabel = "Tap-Taps Added"
    override val buyTapTapPreviewCoinsLabel = "GOAT Coins Minted"
    override val buyTapTapConfirmCta = "Confirm Tap-Tap Purchase"
    override val buyTapTapMinError: (String) -> String = { minAmt -> "Minimum Tap-Tap purchase is $minAmt." }
    override val buyTapTapMaxError: (String) -> String = { maxAmt -> "Maximum Tap-Tap purchase is $maxAmt." }
    override val buyTapTapInsufficientCashError: (String) -> String = { avail -> "Insufficient local currency balance (Available: $avail). Recharge first via CBE." }
    override val buyTapTapRechargeNowCta = "Recharge via CBE"
    override val txTypePurchaseTaps = "Tap-Tap Purchase"
    override val tapPurchaseSuccessSub = "Tap-Taps have been added to your counter and your GOAT Coins were minted immediately!"
    override val comingSoonBadge = "Coming Soon"
    override val availableNowBadge = "Available"
    override val rechargeOnlyCbeNotice = "Coming Soon — Only Commercial Bank of Ethiopia (CBE) is available for recharge right now."
    override val withdrawMinRequirementTitle = "Minimum Withdrawal Requirement"
    override val withdrawMinRequirementBody: (String) -> String = { minAmt -> "Minimum withdrawal is $minAmt (5,000 GOAT Coins / 1,000,000 Tap-Taps)." }
    override val withdrawSupportedBanksNote = "Payout channels: Telebirr, CBE, Dashen Bank, and Coop"

    override val walletTabGift = "Gift"
    override val txTypeGiftBonus = "Invite Gift Bonus"
    override val rechargeRuleHeader = "Recharge Rule"
    override val rechargeRuleTitle: (String) -> String = { minAmt -> "Minimum Recharge: $minAmt" }
    override val rechargeRuleDetail: (String, Int) -> String = { minAmt, coins ->
        "Minimum deposit is $minAmt ($coins GOAT Coins value) via CBE. Contact Customer Service on Telegram for the deposit account, upload your FT Code & receipt (each FT Code / Transaction ID can only be used one time), and approve with your System Verification Code."
    }
    override val exchangeRuleHeader = "Exchange Rule"
    override val exchangeRuleTitle: (String, Int) -> String = { rate, tapsPerCoin ->
        "Rate: 1 GOAT Coin = $rate • $tapsPerCoin Taps = 1 Coin"
    }
    override val exchangeRuleDetail: (String, String, String) -> String = { currency, minTap, maxTap ->
        "Exchange GOAT Coins into $currency before withdrawing, or swap recharged $currency into GOAT Coins and Tap-Tap Boosts ($minTap–$maxTap). All swaps are instant with zero fee."
    }
    override val withdrawalRuleHeader = "Withdrawal Rule"
    override val withdrawalRuleTitle: (String) -> String = { minAmt -> "Minimum Withdrawal: $minAmt" }
    override val withdrawalRuleDetail: (String, String, String, String) -> String = { minAmt, coinsFmt, tapsFmt, currency ->
        "Minimum payout is $minAmt ($coinsFmt GOAT Coins / $tapsFmt Taps). Exchange coins to $currency first, withdraw via Telebirr, CBE, Dashen Bank, or Coop, and approve with your System Verification Code."
    }
    override val giftRuleHeader = "Invitation & Gift Bonus Rule"
    override val giftRuleTitle: (Int) -> String = { coins -> "Invitation Bonus: +$coins GOAT Coins (One Time)" }
    override val giftRuleDetail: (Int) -> String = { coins ->
        "Share your APK download link & Inviter Code. When your invited friend enters your code in Gift & Bonus, GOAT shows your Name & Phone and generates a unique Gift Code strictly ONE TIME ONLY for them to send back to you via Telegram or social media — redeem it below to earn +$coins GOAT Coins once per invited friend."
    }

    override val inviteShareCardTitle = "Invite Friends & Share APK Link"
    override val inviteShareCardSubtitle = "Share your Inviter Code and earn +5 GOAT Coins per friend"
    override val inviteBonusCoinsBadge: (Int) -> String = { coins -> "+$coins Coins" }
    override val personalInviterCodeLabel = "YOUR PERSONAL INVITER CODE"
    override val encodedInviterSummary: (String, String) -> String = { name, phone -> "Encoded: $name • $phone" }
    override val officialApkDownloadReadyNote = "Official GOAT APK Download • Included when you share"
    override val copyCodeCta = "Copy Code"
    override val shareApkAndCodeCta = "Share APK & Code"
    override val copyApkAndCodeCta = "Copy APK & Code"
    override val apkSavedAndCodeCopiedToast = "GOAT.apk saved to Downloads & Invite Code copied!"
    override val purchaseWalletLabel = "Purchase Wallet"
    override val etbWalletRoleSubtitle = "Withdraw & Exchange"
    override val purchaseWalletSubtitle = "Recharge only • Tap-Tap & Levels"
    override val purchaseWalletRechargeOnlyNote = "All recharges accumulate in your Purchase Wallet for Tap-Tap & VIP Levels."
    override fun insufficientPurchaseWalletError(availableFormatted: String) =
        "Insufficient Purchase Wallet balance ($availableFormatted). Please recharge your Purchase Wallet."
    override fun insufficientPurchaseWalletForLevelError(neededFormatted: String, availableFormatted: String) =
        "Insufficient Purchase Wallet balance ($availableFormatted). Need $neededFormatted — please recharge your Purchase Wallet."
    override val inviterCodeCopiedToast = "Inviter Code copied!"
    override val signInToGenerateInviterCodeNote = "Register and sign in with your phone number to generate your personal Inviter Code and APK share link."
    override val invitedBySomeoneTitle = "Invited by Someone? Send Them a Gift"
    override val invitedBySomeoneSubtitle = "One time only: enter their Inviter Code to see their Name & Phone and generate 1 Gift Code to send back."
    override val inviterVerifiedBadge = "INVITER VERIFIED"
    override val inviterNameLabel: (String) -> String = { name -> "Inviter Name: $name" }
    override val inviterPhoneLabel: (String) -> String = { phone -> "Inviter Phone: $phone" }
    override val generatedGiftCodeHeader = "GENERATED GIFT CODE FOR YOUR INVITER"
    override val shareGiftCodeInstruction: (String, Int) -> String = { name, coins ->
        "Share this Gift Code back to $name via Telegram or any social media so they can claim +$coins GOAT Coins!"
    }
    override val sendToInviterCta = "Send to Inviter"
    override val giftCodeCopiedToast: (String) -> String = { name -> "Gift Code copied! Send it to $name." }
    override val pasteInviterCodeLabel = "Paste Inviter Code (GOAT-INV-...)"
    override val verifyInviterGenerateGiftCta = "Verify Inviter & Generate Gift Code"
    override val inviterVerifiedToast: (String, String) -> String = { name, phone ->
        "Inviter $name ($phone) verified! Share the Gift Code back."
    }
    override val redeemGiftBoxTitle = "Gift / Bonus Box (Redeem Code)"
    override val redeemGiftBoxSubtitle: (Int) -> String = { coins ->
        "Enter the Gift Code received from your invited friend via Telegram or social media for +$coins GOAT Coins (1 time each)."
    }
    override val claimedGiftCountBadge: (Int) -> String = { count -> "$count Claimed" }
    override val pasteGiftBonusCodeLabel = "Paste Gift Bonus Code (GOAT-GIFT-...)"
    override val claimGiftBonusCta: (Int) -> String = { coins -> "Claim +$coins GOAT Coins Bonus" }
    override val giftBonusClaimedToast: (Int, String) -> String = { coins, name ->
        "+$coins GOAT Coins claimed! Invite bonus from $name."
    }
    override val giftErrNoAccountPhone = "Please sign in with a registered phone number first."
    override val giftErrAlreadyBoundInviter = "One-time limit reached: you already generated your Gift Code for your inviter. Each invited user can generate only 1 Gift Code."
    override val giftErrSelfInvite = "You cannot enter your own Inviter Code."
    override val giftErrInvalidInviterCode = "Invalid Inviter Code. Paste the full GOAT-INV-... code from your friend."
    override val giftErrNotForYou = "This Gift Code was generated for a different inviter's phone number."
    override val giftErrSelfReferral = "Self-referral gift codes cannot be redeemed."
    override val giftErrAlreadyClaimed = "You already claimed the one-time +5 GOAT Coins bonus for this invited user."
    override val giftErrInvalidGiftCode = "Invalid Gift Bonus Code. Paste the full GOAT-GIFT-... code sent by your invited friend."
    override val giftOneTimeOnlyBadge = "1 Time Only"
    override val giftOneTimeLockedNote = "Locked: Each invited person can generate a Gift Code strictly 1 time only. Copy or send this code to your inviter."

    override val approveWithAdminCodeTitle = "Approve with System Verification Code"
    override val approveWithAdminCodeSub: (String) -> String = { summary ->
        "Auto-matches pending Recharge or Withdrawal ($summary)"
    }
    override val approveCodeCta = "Approve"
    override val adminCodeErrInvalidFormat = "Enter a valid 10-character System Verification Code (XXXXX-XXXXX)."
    override val adminCodeErrAlreadyUsed = "This System Verification Code has already been used."
    override val adminCodeErrExpired = "This System Verification Code has expired. Request a new code."
    override val adminCodeErrNoPending = "No pending Recharge or Withdrawal found to approve."
    override val adminCodeErrMismatch = "Code does not match any pending Recharge or Withdrawal (check Phone, Amount & FT/Transaction No.)."

    override val authRememberMeLabel = "Remember me"
    override val authForgotPasswordCta = "Forgot Password?"
    override val passkeyNotActivatedTitle = "Passkey Not Activated"
    override val passkeyNotActivatedBody = "This account cannot be recovered because Device Passkey Recovery was not activated inside GOAT Settings beforehand. To use Forgot Password recovery in the future, enable Device Passkey Recovery in Settings after logging in."
    override val understoodCta = "Understood"
    override val registerNewAccountDialogTitle = "Register New Account?"
    override val registerNewAccountDialogBody: (String) -> String = { phone ->
        "An existing GOAT account ($phone) is currently signed in. Creating a new account will start a fresh Starter wallet with 0 coins and sign out the previous session."
    }
    override val createAccountCta = "Create Account"
    override val accountSecuritySectionTitle = "Account Security & Passkey"
    override val devicePasskeyRecoveryTitle = "Device Passkey Recovery"
    override val devicePasskeyRecoverySub = "Activate Fingerprint, Face ID, PIN, or Pattern passkey so you can recover a forgotten password. Accounts cannot be recovered unless activated first."
    override val statusActiveLabel = "Active"
    override val statusOffLabel = "Off"
    override val changePasswordCta = "Change Password"
    override val tempPasswordBannerNote = "You signed in with a temporary recovery password. Tap Change Password below to set a new permanent password now."

    // VIP Wallet Coin Transfer System
    override val walletTabTransfer = "Transfer"
    override val transferMoneyTitle = "VIP Coin Transfer"
    override val transferMoneySubtitle = "Send & receive GOAT Coins securely using 24-hour transfer codes"
    override val transferNonVipBadge = "Non-VIP"
    override val transferSendMoneyTab = "Send Coins"
    override val transferReceiveMoneyTab = "Receive"
    override val transferHistoryTab = "History"
    override val transferAvailableBalanceLabel = "Available Coins"
    override val transferReservedBalanceLabel = "Reserved (24h)"
    override val transferReservedShortLabel = "Reserved"
    override val transferVipRequiredTitle = "VIP Membership Required"
    override val transferVipRequiredDesc = "Only active VIP members (GOAT 1–10) can send GOAT Coins and generate transfer codes. Non-VIP users can still receive transfers."
    override val transferUpgradeVipCta = "Upgrade to VIP"
    override val transferRecipientPhoneLabel = "Recipient Registered Phone Number"
    override val transferAmountLabel = "Transfer Amount"
    override val transferReservedPreviewLabel = "Will Be Reserved (24h)"
    override val transferRemainingAfterSendLabel = "Coins After Send"
    override val transferGenerateCodeCta = "Generate Transfer Code"
    override val transferActiveCodeTitle = "Active Transfer Code"
    override val transferCodeLabel = "TRANSFER CODE (VALID 24 HOURS)"
    override val transferTxIdLabel = "Transaction ID"
    override val transferSenderLabel = "Sender Phone"
    override val transferRecipientLabel = "Recipient Phone"
    override val transferAmountShortLabel = "Amount"
    override val transferCreatedDateLabel = "Created"
    override val transferExpiryDateLabel = "Expires"
    override val transferCountdownLabel = "Expiration Countdown"
    override val transferStatusLabel = "Status"
    override val transferCopyCodeCta = "Copy Code"
    override val transferShareCodeCta = "Share Code"
    override val transferPasteCodeCta = "Paste Code"
    override val transferRecoverFundsCta = "Recover Expired Coins"
    override val transferReceiveMoneyTitle = "Receive GOAT Coins"
    override val transferReceiveMoneySubtitle = "Claim GOAT Coins sent to your phone or recover your own expired transfer after 24 hours."
    override val transferYourPhoneLabel = "Your Registered Phone"
    override val transferSenderRecoveryHint = "Recipients must claim within 24 hours. If unclaimed after 24 hours, the original sender can enter the same code here to recover a full coin refund."
    override val transferEnterCodeLabel = "Enter Transfer Code (GOAT-TX-...)"
    override val transferReceiveMoneyCta = "Receive Coins"
    override val transferReceiveConfirmedTitle = "GOAT Coins Received!"
    override val transferRefundConfirmedTitle = "Expired Transfer Refunded!"
    override val transferFilterAll = "All"
    override val transferFilterSent = "Sent"
    override val transferFilterReceived = "Received"
    override val transferNoHistoryTitle = "No Transfers Yet"
    override val transferNoHistorySub = "Your sent and received VIP GOAT Coin transfers will appear here with live status tracking."
    override val transferStatusPending = "Pending"
    override val transferStatusReceived = "Received"
    override val transferStatusExpired = "Expired"
    override val transferStatusRefunded = "Refunded"
    override val txTypeTransferSent = "VIP Transfer Sent"
    override val txTypeTransferReceived = "VIP Transfer Received"
    override val txTypeTransferRefunded = "VIP Transfer Refunded"
    override val transferCodeCopiedToast = "Transfer code copied!"
    override val transferCodeGeneratedToast = "Transfer code generated! GOAT Coins reserved for 24 hours."
    override val transferReceiveSuccessToast: (String) -> String = { amt -> "Received $amt into your GOAT Coins wallet!" }
    override val transferRefundSuccessToast: (String) -> String = { amt -> "Refunded $amt back to your GOAT Coins balance!" }
    override val transferNotifGeneratedTitle = "Transfer Code Generated"
    override val transferNotifGeneratedBody: (String, String) -> String = { amt, phone ->
        "$amt reserved for $phone. Valid for 24 hours."
    }
    override val transferNotifReceivedTitle = "GOAT Coins Received!"
    override val transferNotifReceivedBody: (String, String) -> String = { amt, txId ->
        "$amt credited to your GOAT Coins wallet (Ref: $txId)."
    }
    override val transferNotifExpiredTitle = "Transfer Expired — Refund Eligible"
    override val transferNotifExpiredBody: (String, String) -> String = { amt, txId ->
        "Unclaimed $amt ($txId) expired after 24h. Recover it in Receive."
    }
    override val transferNotifRefundedTitle = "Transfer Refunded!"
    override val transferNotifRefundedBody: (String, String) -> String = { amt, txId ->
        "$amt ($txId) returned to your GOAT Coins balance."
    }
    override val transferErrVipRequired = "Active VIP membership (GOAT 1–10) is required to send GOAT Coins."
    override val transferErrInvalidRecipient = "Enter a valid recipient phone number (9–15 digits)."
    override val transferErrSelfTransfer = "You cannot transfer GOAT Coins to your own registered phone number."
    override val transferErrInvalidAmount = "Enter at least 1 GOAT Coin to transfer."
    override val transferErrInsufficientBalance = "Insufficient available GOAT Coins for this transfer."
    override val transferErrInvalidCode = "Invalid or tampered transfer code. Check the full GOAT-TX-... code."
    override val transferErrWrongPhone = "This transfer code is bound to a different phone number."
    override val transferErrCodeExpired = "This transfer code has expired after 24 hours and can no longer be claimed by the recipient."
    override val transferErrAlreadyRedeemed = "This transfer code has already been redeemed."
    override val transferErrAlreadyRefunded = "This transfer has already been refunded and can never be redeemed again."
    override val transferErrUnauthorizedRefund = "Only the original sender account can recover an expired transfer."
    override val transferErrNoAccountPhone = "Please sign in with a registered phone number first."
    override val transferErrRefundTooEarly: (String) -> String = { rem ->
        "Sender refund is locked until the 24-hour expiration completes ($rem remaining)."
    }
    override val transferImportantWarningTitle = "Important Transfer Warning"
    override val transferImportantWarningBody = "Transfers use GOAT Coins only. Double-check the recipient's exact registered phone number and coin amount before sending. If you enter the wrong phone number or amount, or if the recipient does not claim within 24 hours, the code will expire."
    override val transferFieldPhoneWarning = "Warning: Enter the recipient's exact registered phone number (9–15 digits) or the transfer will fail for them."
    override val transferFieldSelfPhoneWarning = "Warning: You entered your own phone number. Enter the recipient's registered phone number instead."
    override val transferFieldAmountExceedsWarning = "Warning: Amount exceeds your available GOAT Coins. Enter an amount within your coin balance."
    override val transferConfirmDialogTitle = "Verify Phone Number & Coins"
    override val transferConfirmDialogBody: (String, String) -> String = { phone, amount ->
        "Recipient Phone: $phone\nTransfer Amount: $amount\n\nWarning: Check that both the phone number and GOAT Coins amount are 100% correct. Transfers are deducted strictly from your GOAT Coins balance and expire after 24 hours if unclaimed."
    }
    override val transferConfirmGenerateCta = "Confirm & Generate"
    override val transferActiveExpiryWarning = "Warning: Share this code immediately. If the recipient does not claim it within 24 hours, the code expires for the recipient (save the code if you need to recover your GOAT Coins after 24h)."
    override val transferReceiveWarningTitle = "Phone & 24-Hour Claim Warning"
    override val transferReceiveWarningBody = "You must use the exact registered phone number assigned to the code and claim within 24 hours, otherwise the code expires for the recipient. After 24 hours, only the original sender can enter the same code here to recover their GOAT Coins."

    override val rechargeNowTab = "Recharge Now"
    override val withdrawNowTab = "Withdraw Now"
    override val walletSubTabPending = "Pending"
    override val walletSubTabHistory = "History"
    override val noPendingRechargesTitle = "No Pending Recharges"
    override val noPendingRechargesSub = "Any recharge waiting for System Verification Code approval will appear right here."
    override val noRechargeHistoryTitle = "No Recharge History Yet"
    override val noRechargeHistorySub = "All your submitted and completed recharges will be listed inside this page."
    override val noPendingWithdrawalsTitle = "No Pending Withdrawals"
    override val noPendingWithdrawalsSub = "Any withdrawal waiting for System Verification Code approval will appear right here."
    override val noWithdrawalHistoryTitle = "No Withdrawal History Yet"
    override val noWithdrawalHistorySub = "All your submitted and approved withdrawals will be listed inside this page."
}
