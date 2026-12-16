package com.example.localization

import androidx.compose.runtime.Immutable

@Immutable
object AmharicStrings : AppStrings {
    override val appName = "GOAT"
    override val tagline = "ይንኩ፣ ይጫወቱ፣ የGOAT ሳንቲም ያግኙ"
    override val navTap = "መንኪያ"
    override val navGames = "ጨዋታ"
    override val navTasks = "ተግባር"
    override val navWallet = "ቦርሳ"
    override val navLeaderboard = "ደረጃ"
    override val navSettings = "ቅንብር"
    override val backContentDesc = "ተመለስ"
    override val coinBalance = "የGOAT ሳንቲም"
    override val currencyWalletLabel = "የገንዘብ ቦርሳ"
    override val coinsUnit = "ሳንቲም"
    override val coinSingular = "ሳንቲም"
    override val tapsRuleBadge: (Int) -> String = { coinsPer50 -> "200 ንክኪ = $coinsPer50 ሳንቲም" }
    override val tapToEarnHint = "ሳንቲሙን ይንኩ"
    override val tapsToNextCoin: (Int) -> String = { remaining -> "ለቀጣዩ ሳንቲም $remaining ንክኪ ቀርቷል" }
    override val coinEarnedBanner: (Int) -> String = { earned -> "+$earned ሳንቲም አግኝተዋል!" }
    override val todayTapsLabel = "የዛሬ ንክኪ"
    override val lifetimeCoinsLabel = "ጠቅላላ ገቢ"
    override val dailyGoalLabel = "የዕለት ግብ"
    override val tapCoinContentDesc = "ሳንቲም ለማግኘት የወርቅ GOAT ሳንቲሙን ይንኩ"
    override val conversionRateNote: (String) -> String = { rate -> "1 GOAT ሳንቲም = $rate" }
    override val levelBadgeShort: (Int) -> String = { lv -> if (lv == 0) "ጀማሪ" else "GOAT $lv" }
    override val countryRegionSection = "ሀገር እና የአካባቢ ገንዘብ"
    override val countryAutoDetectedTag = "በራስ-ሰር የተለየ"
    override val countrySelectedTag = "የተመረጠ"
    override val selectCountryTitle = "ሀገር እና ገንዘብ ይምረጡ"
    override val useAutoDetectCountry = "በራስ-ሰር ሀገሬን ለይ"
    override val localCountryMethodsTab: (String) -> String = { countryName -> "የ$countryName ባንኮች" }
    override val universalMethodsTab = "ዓለም አቀፍ ክፍያ"
    override val walletTitle = "የGOAT ቦርሳ"
    override val walletTabRecharge = "ገንዘብ ጨምር"
    override val walletTabExchange = "ምንዛሪ"
    override val walletTabWithdraw = "ገንዘብ አውጣ"
    override val availableCoinsLabel = "GOAT ሳንቲም"
    override val availableCashLabel: (String) -> String = { currency -> "የ$currency ቦርሳ" }
    override val savedAccountsTitle = "የተቀመጡ ሂሳቦች"
    override val selectWithdrawMethodTitle: (String) -> String = { currency -> "$currency ወደ ባንክ ወይም ዓለም አቀፍ ክፍያ ያውጡ" }
    override val selectRechargeMethodTitle: (String) -> String = { currency -> "$currency ወደ ቦርሳዎ ይጨምሩ" }
    override val withdrawMustExchangeBanner: (String) -> String = { currency ->
        "ወጪ የሚፈጸመው ከየ$currency ቦርሳ ብቻ ነው። ከማውጣትዎ በፊት GOAT ሳንቲም ↔ $currency መቀየር ይችላሉ።"
    }
    override val rechargeMustExchangeBanner: (String) -> String = { currency ->
        "የሚጨምሩት ማንኛውም $currency በየግዢ ቦርሳ ውስጥ ይጠራቀማል። ታፕ-ታፕ እና የVIP ደረጃዎችን ለመግዛት ብቻ ያገለግላል።"
    }
    override val goToExchangeCta = "አሁን ቀይር"
    override val walletHistoryTitle = "የቦርሳ እንቅስቃሴ ታሪክ"
    override val noHistoryYet = "እስካሁን ምንም እንቅስቃሴ የለም"
    override val noHistorySub = "ገንዘብ ሲጨምሩ፣ ሳንቲም ሲቀይሩ፣ የGOAT ደረጃ በሀገር ውስጥ ገንዘብ ሲገዙ ወይም ገንዘብ ሲያወጡ ደረሰኞች እዚህ ይታያሉ።"
    override val viewHistoryCta = "ታሪክ"
    override val backToWalletCta = "ቦርሳ"
    override val minLocalTag: (String) -> String = { minStr -> "ዝቅተኛ $minStr" }
    override val instantProcessing = "ወዲያውኑ - 15 ደቂቃ"
    override val fastBankTransfer = "1 - 24 ሰዓት"
    override val internationalTransfer = "1 - 2 የሥራ ቀናት"
    override val rechargeVia: (String) -> String = { provider -> "በ${provider} ገንዘብ ጨምር" }
    override val rechargeStep1Title = "ደረጃ 1 • ወደ GOAT ሂሳብ ገንዘብ ይላኩ"
    override val rechargeStep1Sub = "ገንዘቡን ከታች ወዳለው ሂሳብ ካስተላለፉ በኋላ ተመልሰው የባንክ ማጣቀሻ / Transaction ID ያስገቡ።"
    override val depositAccountHolderLabel = "የሂሳብ ባለቤት"
    override val depositAccountNumberLabel = "የሂሳብ ቁጥር / መለያ"
    override val depositBranchLabel = "ቅርንጫፍ / ኔትወርክ"
    override val copyAccountCta = "ቅዳ"
    override val copiedAccountToast = "ተቀድቷል!"
    override val rechargeStep2Title = "ደረጃ 2 • የዝውውር ማስረጃ ያስገቡ"
    override val rechargeAmountLabel: (String) -> String = { currency -> "የላኩት መጠን ($currency)" }
    override val transactionRefLabel = "የባንክ ማጣቀሻ / Transaction ID *"
    override val transactionRefPlaceholder = "ለምሳሌ፡ FT2633189241 ወይም TXID"
    override val senderNameOptionalLabel = "የላኪ ስም (አማራጭ)"
    override val senderNameOptionalPlaceholder = "ለምሳሌ፡ አበበ ከበደ"
    override val confirmRechargeCta = "ለማረጋገጫ ላክ"
    override val pendingApprovalPreviewNote = "ኦፕሬተሩ ወይም ሲስተሙ የTransaction ID ማስረጃዎን ሲያጸድቅ ገንዘቡ ወደ ቦርሳዎ ይገባል።"
    override val invalidRechargeAmountError: (String) -> String = { minStr -> "ዝቅተኛው የመጨመሪያ መጠን $minStr ነው።" }
    override val invalidTransactionRefError = "ትክክለኛ የባንክ ማጣቀሻ / Transaction ID ያስገቡ (ቢያንስ 6 ፊደላት ወይም ቁጥሮች)።"
    override val duplicateTransactionRefError = "ይህ FT ኮድ / Transaction ID ከዚህ በፊት ጥቅም ላይ ውሏል። እያንዳንዱ FT ኮድ ወይም Transaction ID መጠቀም የሚቻለው አንድ ጊዜ ብቻ ነው።"
    override val rechargeAccountPreviewPrefix = "የGOAT ሂሳብ"
    override val operatorReviewTitle = "ማረጋገጫ የሚጠብቁ ጥያቄዎች"
    override val operatorReviewSub = "የሲስተም / ኦፕሬተር ማረጋገጫ ዝርዝር። ገንዘቡን ወደ ቦርሳ ለማስገባት «አጽድቅ» ወይም «ውድቅ አድርግ» ይምረጡ።"
    override val pendingCountBadge: (Int) -> String = { count -> "$count በመጠባበቅ ላይ" }
    override val txIdPrefix = "ማጣቀሻ / TxID"
    override val approveDepositCta = "አጽድቅ"
    override val rejectDepositCta = "ውድቅ አድርግ"
    override val depositApprovedToast: (String) -> String = { amt -> "ጥያቄው ጸድቋል! +$amt ወደ ገንዘብ ቦርሳ ገብቷል።" }
    override val depositRejectedToast = "የገንዘብ መጨመር ጥያቄው ውድቅ ተደርጓል። ገንዘብ አልተጨመረም።"
    override val exchangeTitle = "የGOAT ሳንቲም ምንዛሪ"
    override val exchangeSubtitle: (String) -> String = { currency ->
        "የGOAT ደረጃዎች እና ታፕ-ታፕ በ$currency (የሀገር ውስጥ ገንዘብ ብቻ) ይገዛሉ። ጨዋታዎች በGOAT ሳንቲም ናቸው — እዚህ ይቀይሩ።"
    }
    override val sellCoinsMode: (String) -> String = { currency -> "ሳንቲም → $currency" }
    override val buyCoinsMode: (String) -> String = { currency -> "$currency → ሳንቲም" }
    override val exchangeRateLabel: (String) -> String = { rate -> "ዋጋ፡ 1 GOAT ሳንቲም = $rate (0% ክፍያ)" }
    override val amountToConvertLabel = "የሚቀየር መጠን"
    override val youReceivePreviewLabel = "የሚያገኙት መጠን"
    override val executeExchangeCta = "አሁን ቀይር"
    override val insufficientCurrencyError: (String) -> String = { bal -> "በቂ የገንዘብ ቦርሳ ቀሪ የለም ($bal ብቻ አለ)።" }
    override val minOneCoinError: (String) -> String = { minStr -> "ቢያንስ $minStr (1 ሳንቲም) ያስገቡ።" }
    override val withdrawVia: (String) -> String = { provider -> "በ$provider ገንዘብ አውጣ" }
    override val withdrawCurrencyNotice: (String) -> String = { currency -> "ከ$currency የገንዘብ ቦርሳዎ የሚወጣ" }
    override val accountHolderLabel = "ሙሉ ስም / የሂሳብ ባለቤት"
    override val accountHolderPlaceholder = "ለምሳሌ፡ አበበ ከበደ"
    override val bankAccountLabel = "የባንክ ሂሳብ ቁጥር"
    override val phoneNumberLabel = "የሞባይል ገንዘብ ስልክ ቁጥር"
    override val emailAddressLabel = "የኢሜይል አድራሻ / Pay ID"
    override val walletAddressLabel = "የUSDT (TRC-20) ቦርሳ አድራሻ"
    override val cardNumberLabel = "የቪዛ / ማስተርካርድ ቁጥር"
    override val ibanSwiftLabel = "የIBAN / SWIFT ሂሳብ ቁጥር"
    override val currencyToWithdrawLabel: (String) -> String = { currency -> "የሚወጣ መጠን ($currency)" }
    override val maxButton = "ሁሉም"
    override val saveAccountToggle = "ለቀጣይ ፈጣን ወጪ ሂሳቡን አስቀምጥ"
    override val youWillReceiveLabel = "የሚደርስዎት መጠን"
    override val confirmWithdrawalCta = "ወጪ ጠይቅ"
    override val cancelCta = "ሰርዝ"
    override val insufficientCoinsError: (Int) -> String = { balance -> "በቂ ሳንቲም የለዎትም። ያለዎት $balance ሳንቲም ነው።" }
    override val invalidCoinsAmountError: (Int) -> String = { min -> "ቢያንስ $min ሳንቲም ያስገቡ።" }
    override val invalidCashWithdrawError: (String) -> String = { minStr -> "ዝቅተኛው የወጪ መጠን $minStr ነው።" }
    override val emptyNameError = "እባክዎ የሂሳብ ባለቤቱን ሙሉ ስም ያስገቡ።"
    override val invalidAccountError = "ትክክለኛ የባንክ ሂሳብ ቁጥር ያስገቡ (8–20 አሃዝ)።"
    override val invalidPhoneError = "ትክክለኛ ስልክ ቁጥር ያስገቡ (9–15 አሃዝ)።"
    override val invalidEmailError = "ትክክለኛ ኢሜይል ወይም መለያ ያስገቡ።"
    override val invalidWalletError = "ትክክለኛ የTRC-20 አድራሻ ያስገቡ (በT የሚጀምር 34 ፊደላት)።"
    override val invalidCardError = "ትክክለኛ የካርድ ቁጥር ያስገቡ (13–19 አሃዝ)።"
    override val invalidIbanError = "ትክክለኛ የIBAN / SWIFT ቁጥር ያስገቡ።"
    override val transactionSuccessTitle = "ግብይቱ ተረጋግጧል"
    override val rechargeSubmittedTitle = "የዝውውር ማስረጃ ተልኳል"
    override val rechargeSuccessSub = "ገንዘቡ ወደ የአካባቢ ገንዘብ ቦርሳዎ ተጨምሯል። ደረጃ ለመግዛት ወደ GOAT ሳንቲም ይቀይሩ!"
    override val rechargePendingSub = "የባንክ ማጣቀሻ / Transaction ID ለኦፕሬተር ማረጋገጫ ተልኳል። ሲጸድቅ ገንዘቡ ወደ ቦርሳዎ ይገባል።"
    override val exchangeSuccessSub = "የገንዘብ እና የGOAT ሳንቲም ምንዛሪዎ ወዲያውኑ ተጠናቋል።"
    override val withdrawalSubmittedSub = "የገንዘብ ወጪ ጥያቄዎ ቀርቧል፤ በ0–72 ሰዓታት ውስጥ ይከናወናል።"
    override val levelPurchasedSub = "አዲሱ የGOAT ደረጃ በሀገር ውስጥ ገንዘብ ተከፍቷል! ከፍተኛ የንክኪ ማባዣዎ አሁን ነቅቷል።"
    override val referenceNumberLabel = "የመከታተያ ቁጥር"
    override val bankTxIdLabel = "የባንክ ማጣቀሻ / TxID"
    override val methodLabel = "የክፍያ ዘዴ"
    override val recipientLabel = "ዝርዝር"
    override val amountLabel = "መጠን"
    override val statusLabel = "ሁኔታ"
    override val statusProcessing = "በሂደት ላይ"
    override val statusCompleted = "ተጠናቋል"
    override val statusPending = "ግምገማ ላይ"
    override val statusPendingApproval = "ማረጋገጫ በመጠባበቅ ላይ"
    override val statusApproved = "ጸድቋል"
    override val statusRejected = "ውድቅ ተደርጓል"
    override val doneCta = "ተከናውኗል"
    override val localModeNotice = "ግብይቱ በGOAT አካውንትዎ ውስጥ ተመዝግቧል።"
    override val txTypeRecharge = "ገንዘብ መጨመር"
    override val txTypeExchangeSell = "ሳንቲም → ገንዘብ ምንዛሪ"
    override val txTypeExchangeBuy = "ገንዘብ → ሳንቲም ምንዛሪ"
    override val txTypeWithdrawal = "ገንዘብ ማውጣት"
    override val txTypeLevelPurchase = "የVIP ደረጃ ግዢ (ሳንቲም)"
    override val txTypeGameReward = "የጨዋታ ውርርድ ድል"
    override val txTypeGameLoss = "የጨዋታ ውርርድ ኪሳራ"
    override val txTypeGameBet = "የጨዋታ ውርርድ"
    override val txTypeTaskReward = "የተግባር ሽልማት"
    override val gamesTitle = "የGOAT ውርርድ ጨዋታ"
    override val gamesSubtitle = "የGOAT ሳንቲም በመመደብ እስከ 5x ያሸንፉ — ወይም ይሸነፉ!"
    override val gameSpinTab = "ዕድል ውርርድ"
    override val gameCatcherTab = "መያዣ ውርርድ"
    override val selectStakeLabel = "የውርርድ መጠን ይምረጡ (GOAT ሳንቲም)"
    override val betAmountTag: (Int) -> String = { bet -> "ውርርድ፡ $bet ሳንቲም" }
    override val maxWinPreview: (Int) -> String = { maxCoins -> "እስከ +$maxCoins ሳንቲም" }
    override val riskWarningNote = "ማስጠንቀቂያ፡ 0x ላይ ካረፈ የመደቡትን GOAT ሳንቲም ያጣሉ።"
    override val needCoinsToBetHint = "ለዚህ ውርርድ በቂ የGOAT ሳንቲም የለዎትም። ይንኩ፣ ተግባር ይሥሩ ወይም በቦርሳ ይቀይሩ!"
    override val spinWheelTitle = "የGOAT ዕድል ውርርድ መንኮራኩር"
    override val spinBetCta: (Int) -> String = { stake -> "$stake ሳንቲም መድበው ያሽከርክሩ" }
    override val spinningLabel = "በመሽከርከር ላይ..."
    override val spinWonBanner: (Int, Int) -> String = { payout, net -> "$payout ሳንቲም አሸንፈዋል! (+$net ትርፍ)" }
    override val spinPartialLossBanner: (Int, Int) -> String = { payout, lost -> "ከፊል ኪሳራ! $payout ሳንቲም ተመልሷል (-$lost ኪሳራ)" }
    override val spinLostBanner: (Int) -> String = { lost -> "ተሸንፈዋል! -$lost የGOAT ሳንቲም አጥተዋል!" }
    override val catcherTitle = "የውርርድ ሳንቲም መያዣ"
    override val catcherInstructions = "ወርቅ (+1) እና ዕንቁ (+3) ይያዙ። 15+ ነጥብ 2x ያሸንፋል (25+ = 3x)። ቀይ ወጥመድ 1 ልብ ❤️ ይቀንሳል — 3 ልብ ካለቀ ወይም ከ15 በታች ከሆነ ውርርድዎን ያጣሉ!"
    override val catcherWinRulesTag = "15+ ነጥብ = 2x • 25+ = 3x • <15 ወይም 0 ❤️ = ኪሳራ"
    override val startCatcherBetCta: (Int) -> String = { stake -> "$stake ሳንቲም መድበው ይጫወቱ (20ሰ)" }
    override val playAgainBetCta: (Int) -> String = { stake -> "እንደገና $stake ሳንቲም ይመድቡ" }
    override val timeLeftLabel: (Int) -> String = { sec -> "${sec}ሰ" }
    override val scoreTargetLabel: (Int, Int) -> String = { pts, target -> "$pts/$target ነጥብ" }
    override val bestScoreLabel: (Int) -> String = { best -> "ከፍተኛ: $best" }
    override val catcherWonTitle = "ውርርዱን አሸንፈዋል!"
    override val catcherLostTitle = "ግቡ አልተሳካም — ተሸንፈዋል!"
    override val catcherBustedTitle = "ልብዎ አልቋል — ተሸንፈዋል!"
    override val catcherCoinsWon: (Int, Int) -> String = { payout, net -> "ሽልማት፡ $payout ሳንቲም (+$net ትርፍ)" }
    override val catcherCoinsLost: (Int) -> String = { lost -> "-$lost የGOAT ሳንቲም አጥተዋል!" }
    override val tasksHubTitle = "ተግባራት እና ደረጃዎች"
    override val tabDailyTasks = "የዕለት ተግባር"
    override val tabVipLevels = "ደረጃዎች (VIP)"
    override val dailyCheckInTitle = "የ7 ቀን ተከታታይ ጉርሻ"
    override val streakDaysLabel: (Int) -> String = { days -> "$days ቀን ተከታታይ" }
    override val dayShort: (Int) -> String = { d -> "ቀ$d" }
    override val claimCta = "ተቀበል"
    override val claimedLabel = "ተቀብለዋል"
    override val dailyMissionsTitle = "የዕለት ተግባራት"
    override val currentLevelLabel = "ያሉበት ደረጃ"
    override val unlockedBadge = "ተከፍቷል"
    override val activeBadge = "ንቁ"
    override val lockedBadge = "ተቆልፏል"
    override val buyWithCoinsCta: (Int) -> String = { coins -> "በ$coins ሳንቲም አሳድግ" }
    override val buyLevelLocalCta: (String) -> String = { amount -> "በ$amount አሳድግ" }
    override val coinOnlyPlatformRule = "በሀገር ውስጥ ገንዘብ ብቻ፡ ጀማሪ ደረጃ ነፃ ነው። ደረጃ 1–10 የሚገዙት በሀገርዎ ገንዘብ ቦርሳ ብቻ ነው (በሳንቲም አይገዛም)።"
    override val levelTasksHeader = "ልዩ የደረጃ ተግባራት (ከንክኪ ውጭ)"
    override val startTaskCta = "ተግባር ሥራ"
    override val submitAnswerCta = "አረጋግጥና ተቀበል"
    override val wrongAnswerRetry = "ትክክል አይደለም — እንደገና ይሞክሩ!"
    override val correctRewardToast: (Int) -> String = { coins -> "ተግባሩ ተሳክቷል! +$coins ሳንቲም አግኝተዋል!" }
    override val needMoreCoinsHint: (String) -> String = { currency -> "ተጨማሪ ገንዘብ ይፈልጋሉ? በቦርሳ $currency ይሙሉ።" }
    override val leaderboardTitle = "ቀዳሚ አግኚዎች"
    override val filterAllTime = "ሁሉም ጊዜ"
    override val filterWeekly = "ሳምንታዊ"
    override val filterToday = "ዛሬ"
    override val localLeagueBadge = "የGOAT ሊግ"
    override val yourRankLabel = "የእርስዎ ደረጃ"
    override val youBadge = "እርስዎ"
    override val coinsAheadToPass: (Int, String) -> String = { diff, name -> "${name}ን ለመብለጥ $diff ሳንቲም ይቀራል" }
    override val topEarnerCrownNote = "እርስዎ 1ኛ የGOAT ቀዳሚ አግኚ ነዎት!"
    override val tapsCountLabel: (Long) -> String = { taps -> "$taps ንክኪ" }
    override val settingsTitle = "ቅንብሮች"
    override val profileSection = "የተጠቃሚ መገለጫ"
    override val editNameCta = "ስም ቀይር"
    override val displayNameLabel = "መጠሪያ ስም"
    override val saveCta = "አስቀምጥ"
    override val avatarColorLabel = "የመለያ ቀለም"
    override val languageSection = "ቋንቋ / Language"
    override val languageDescription = "በአማርኛ እና በእንግሊዝኛ መካከል ወዲያውኑ ይቀይሩ።"
    override val appearanceSection = "ገጽታ እና ንዝረት"
    override val darkModeLabel = "የGOAT ጨለማ ገጽታ"
    override val darkModeSub = "ጥቁር እና ወርቃማ ዘመናዊ ገጽታ"
    override val hapticFeedbackLabel = "የንክኪ ንዝረት"
    override val hapticFeedbackSub = "ሳንቲሙን ሲነኩ ቀላል ንዝረት"
    override val soundFeedbackLabel = "የጋሻ ንክኪ ድምፅ"
    override val soundFeedbackSub = "ጋሻውን ሲነኩ እና ሳንቲም ሲያገኙ የድምፅ ውጤት"
    override val tapSoundToggleDesc: (Boolean) -> String = { enabled ->
        if (enabled) "የጋሻ ንክኪ ድምፅ በርቷል። ለማጥፋት ይንኩ።" else "የጋሻ ንክኪ ድምፅ ጠፍቷል። ለማብራት ይንኩ።"
    }
    override val savedAccountsSection = "የተቀመጡ የባንክ እና ዓለም አቀፍ ሂሳቦች"
    override val noSavedAccounts = "እስካሁን የተቀመጠ ሂሳብ የለም።"
    override val deleteAccountDesc = "የተቀመጠ ሂሳብ ሰርዝ"
    override val ratesInfoSection = "የGOAT ኢኮኖሚ ሕጎች"
    override val rateTapsPerCoin = "መሠረታዊ ሕግ፡ 200 ንክኪ = 1 ሳንቲም (በደረጃ ይጨምራል)"
    override val rateCoinValue: (String) -> String = { rate -> "የአካባቢዎ ምንዛሪ፡ 1 GOAT ሳንቲም = $rate" }
    override val ratePlatformEconomy = "ጀማሪ ደረጃ ነፃ (200 ንክኪ = 1 ሳንቲም) • ደረጃ 1–10 በሀገርዎ ገንዘብ እስከ 100x ድረስ ይግዙ"
    override val offlineStorageNote = "የGOAT ሳንቲሞችዎ፣ የገንዘብ ቦርሳዎ፣ ደረጃዎ፣ የሀገር ቅንብርዎ እና ደረሰኞችዎ በGOAT አካውንትዎ ውስጥ የተጠበቁ ናቸው።"
    override val switchLanguageDesc = "ቋንቋ በአማርኛ እና በእንግሊዝኛ ቀይር"
    override val notificationsSection = "ማሳወቂያዎች እና አስታዋሾች"
    override val notificationPermissionMissing = "የዕለት ተግባር አስታዋሾችን እና የባንክ ዝውውር ማረጋገጫዎችን ለመቀበል ማሳወቂያዎችን ይፍቀዱ።"
    override val allowNotificationsCta = "ፍቀድ"
    override val dailyRemindersLabel = "የዕለት ተግባር አስታዋሽ"
    override val dailyRemindersSub = "ላልተቀበሉት የዕለት ተግባራት እና የ7 ቀን ጉርሻ ዕለታዊ አስታዋሽ"
    override val reminderTimeLabel = "የአስታዋሽ ሰዓት"
    override val transactionAlertsLabel = "የምንዛሪ እና የባንክ ዝውውር ማሳወቂያ"
    override val transactionAlertsSub = "የሳንቲም ምንዛሪ ወይም የባንክ ዝውውር ሲጠናቀቅ ማሳወቂያ ይላካል"
    override val testNotificationCta = "የሙከራ አስታዋሽ ላክ"
    override val testNotificationSentToast = "የሙከራ አስታዋሽ በWorkManager ተልኳል!"
    override val appUpdatesSection = "የመተግበሪያ ማሻሻያ"
    override val currentVersionLabel: (String, Int) -> String = { ver, code -> "GOAT v$ver (Build $code)" }
    override val updateKeepDataNote = "ማሻሻያው ሳንቲምዎንና መረጃዎን ሳይሰርዝ በቀጥታ በነባሩ መተግበሪያ ላይ ይጫናል።"
    override val autoCheckUpdatesLabel = "መተግበሪያው ሲከፈት አሳውቅ"
    override val autoCheckUpdatesSub = "አዲስ የGOAT ማሻሻያ ሲዘጋጅ በራስ-ሰር ያሳውቅዎታል"
    override val checkUpdatesCta = "ማሻሻያ ፈልግ"
    override val checkingUpdatesLabel = "ማሻሻያ በመፈተሽ ላይ..."
    override val downloadUpdateApkCta = "አውርደው ይጫኑ"
    override val updateReadyBadge: (String) -> String = { ver -> "v$ver ዝግጁ" }
    override val updateNotAvailableBanner: (String) -> String = { ver -> "ማሻሻያ የለም — GOAT v$ver የቅርብ ጊዜው ስሪት ነው።" }
    override val updateNetworkError = "አሁን ማሻሻያ መፈተሽ አልተቻለም። እባክዎ ኢንተርኔትዎን ያረጋግጡ።"
    override val updateDialogTitle = "ማሻሻያ ለመጫን ዝግጁ ነው!"
    override val updateDialogVersionLine: (String, String) -> String = { current, latest -> "v$current → v$latest ለመጫን ዝግጁ ነው" }
    override val updateDialogDefaultNotes = "አዲስ የGOAT ስሪት ዝግጁ ነው። ነባሩን መተግበሪያ ሳይሰርዙ በቀጥታ መጫን ይችላሉ።"
    override val updateLaterCta = "በኋላ"
    override val updateBannerTitle: (String) -> String = { ver -> "አዲስ ማሻሻያ v$ver ለመጫን ዝግጁ ነው!" }
    override val updateBannerInstallCta = "ጫን"
    override val authRegisterTitle = "የGOAT አካውንት ይፍጠሩ"
    override val authRegisterSubtitle = "የGOAT ሳንቲም ለማግኘት በስልክ ቁጥርዎ እና በይለፍ ቃል ይመዝገቡ።"
    override val authLoginTitle = "ወደ GOAT እንኳን ደህና መጡ"
    override val authLoginSubtitle = "ወደ መተግበሪያው ለመግባት የተመዘገበውን ስልክ ቁጥር እና የይለፍ ቃል ያስገቡ።"
    override val authTabRegister = "ተመዝገብ"
    override val authTabLogin = "ግባ"
    override val authFullNameOptionalLabel = "ሙሉ ስም (አማራጭ)"
    override val authPhoneLabel = "ስልክ ቁጥር"
    override val authPhonePlaceholder = "ለምሳሌ፡ 09... / 07... ወይም +251..."
    override val authPasswordLabel = "የይለፍ ቃል (Password)"
    override val authPasswordPlaceholder = "ቢያንስ 6 ፊደላት ወይም ቁጥሮች"
    override val authConfirmPasswordLabel = "የይለፍ ቃል ያረጋግጡ"
    override val authRegisterCta = "ተመዝግበው ይግቡ"
    override val authLoginCta = "ግባ"
    override val authSwitchToLoginPrompt = "ከዚህ በፊት አካውንት አለዎት? ይግቡ"
    override val authSwitchToRegisterPrompt = "አዲስ ተጠቃሚ ነዎት? ይመዝገቡ"
    override val authShowPasswordDesc = "የይለፍ ቃል አሳይ"
    override val authHidePasswordDesc = "የይለፍ ቃል ደብቅ"
    override val authInvalidPhoneError = "ትክክለኛ ስልክ ቁጥር ያስገቡ (ለምሳሌ፡ 09... / 07... ወይም +251...)።"
    override val authWeakPasswordError = "የይለፍ ቃል ቢያንስ 6 ፊደላት ወይም ቁጥሮች መሆን አለበት።"
    override val authPasswordMismatchError = "የይለፍ ቃሎቹ አይመሳሰሉም።"
    override val authInvalidCredentialsError = "ስልክ ቁጥሩ ወይም የይለፍ ቃሉ ትክክል አይደለም።"
    override val authNoAccountError = "እስካሁን የተመዘገበ አካውንት የለም። እባክዎ መጀመሪያ ይመዝገቡ።"
    override val authTooManyAttemptsError: (Int) -> String = { sec -> "በተደጋጋሚ ስህተት ተሞክሯል። ከ${sec} ሰከንድ በኋላ እንደገና ይሞክሩ።" }
    override val authLocalSecurityNote = "አካውንትዎ እና የይለፍ ቃልዎ በተመሰጠረ ደህንነት የተጠበቁ ናቸው።"
    override val logoutCta = "ውጣ (Log Out)"
    override val registeredPhoneBadge: (String) -> String = { phone -> "ስልክ፡ $phone" }

    override val buyTapTapTitle = "ታፕ-ታፕ ይግዙ"
    override val buyTapTapSubtitle: (String) -> String = { minAmt -> "ጊዜዎን ይቆጥቡ! በሀገር ውስጥ ገንዘብ በ$minAmt 12,500 ታፕ-ታፕ ይግዙ።" }
    override val buyTapTapCta = "ታፕ-ታፕ ግዛ"
    override val buyTapTapModalTitle = "ታፕ-ታፕ መጨመሪያ ግዛ"
    override val buyTapTapLocalOnlyBadge: (String) -> String = { curr -> "ክፍያው በ$curr (የሀገር ውስጥ ገንዘብ) ብቻ ነው" }
    override val buyTapTapRateSummary: (String, String, String) -> String = { minAmt, maxAmt, sample -> "መደበኛ፡ 200 ታፕ = 1 ሳንቲም  •  ግዢ፡ $sample = 12,500 ታፕ  •  ገደብ፡ $minAmt – $maxAmt" }
    override val buyTapTapAmountLabel: (String) -> String = { curr -> "የሚከፈል መጠን ($curr)" }
    override val buyTapTapPreviewTapsLabel = "የሚጨመሩ ታፕ-ታፖች"
    override val buyTapTapPreviewCoinsLabel = "የሚገኙ GOAT ሳንቲሞች"
    override val buyTapTapConfirmCta = "የታፕ-ታፕ ግዢን አረጋግጥ"
    override val buyTapTapMinError: (String) -> String = { minAmt -> "ዝቅተኛው የታፕ-ታፕ ግዢ $minAmt ነው።" }
    override val buyTapTapMaxError: (String) -> String = { maxAmt -> "ከፍተኛው የታፕ-ታፕ ግዢ $maxAmt ነው።" }
    override val buyTapTapInsufficientCashError: (String) -> String = { avail -> "በቂ የሀገር ውስጥ ገንዘብ የለዎትም (ያለዎት፡ $avail)። መጀመሪያ በCBE ይጨምሩ።" }
    override val buyTapTapRechargeNowCta = "በCBE ገንዘብ ጨምር"
    override val txTypePurchaseTaps = "የታፕ-ታፕ ግዢ"
    override val tapPurchaseSuccessSub = "ታፕ-ታፖቹ ተጨምረዋል እንዲሁም የGOAT ሳንቲሞችዎ ወዲያውኑ ወደ ሂሳብዎ ገብተዋል!"
    override val comingSoonBadge = "በቅርቡ ይመጣል"
    override val availableNowBadge = "ዝግጁ"
    override val rechargeOnlyCbeNotice = "በቅርቡ ይመጣል — ለአሁን ገንዘብ መጨመር የሚቻለው በኢትዮጵያ ንግድ ባንክ (CBE) ብቻ ነው።"
    override val withdrawMinRequirementTitle = "ዝቅተኛ የማውጫ መስፈርት"
    override val withdrawMinRequirementBody: (String) -> String = { minAmt -> "ዝቅተኛው የማውጫ መጠን $minAmt (5,000 GOAT ሳንቲም / 1,000,000 ታፕ-ታፕ) ነው።" }
    override val withdrawSupportedBanksNote = "የማውጫ ዘዴዎች፡ ቴሌብር፣ CBE፣ ዳሽን ባንክ እና ኮኦፕ (Coop)"

    override val walletTabGift = "ስጦታ"
    override val txTypeGiftBonus = "የግብዣ ስጦታ ቦነስ"
    override val rechargeRuleHeader = "የገንዘብ መጨመሪያ ህግ"
    override val rechargeRuleTitle: (String) -> String = { minAmt -> "ዝቅተኛ መጨመሪያ፡ $minAmt" }
    override val rechargeRuleDetail: (String, Int) -> String = { minAmt, coins ->
        "ዝቅተኛው የገንዘብ መጨመሪያ መጠን $minAmt ($coins GOAT ሳንቲም ዋጋ) በCBE ነው። የማስገቢያ ሂሳብ ለማግኘት የደንበኞች አገልግሎትን በቴሌግራም ያነጋግሩ፣ የFT ኮድና ደረሰኝ ያስገቡ (እያንዳንዱ FT ኮድ / Transaction ID አንድ ጊዜ ብቻ ይሠራል) እና በሲስተም ማረጋገጫ ኮድ ያረጋግጡ።"
    }
    override val exchangeRuleHeader = "የምንዛሪ ህግ"
    override val exchangeRuleTitle: (String, Int) -> String = { rate, tapsPerCoin ->
        "ተመን፡ 1 GOAT ሳንቲም = $rate • $tapsPerCoin ንክኪ = 1 ሳንቲም"
    }
    override val exchangeRuleDetail: (String, String, String) -> String = { currency, minTap, maxTap ->
        "ገንዘብ ከማውጣትዎ በፊት የGOAT ሳንቲምን ወደ $currency ይቀይሩ፣ ወይም የጨመሩትን $currency ወደ GOAT ሳንቲም እና ታፕ-ታፕ ($minTap–$maxTap) ይቀይሩ። ምንዛሪው ወዲያውኑ ያለ ክፍያ ይፈጸማል።"
    }
    override val withdrawalRuleHeader = "የገንዘብ ማውጫ ህግ"
    override val withdrawalRuleTitle: (String) -> String = { minAmt -> "ዝቅተኛ ማውጫ፡ $minAmt" }
    override val withdrawalRuleDetail: (String, String, String, String) -> String = { minAmt, coinsFmt, tapsFmt, currency ->
        "ዝቅተኛው የማውጫ መጠን $minAmt ($coinsFmt GOAT ሳንቲም / $tapsFmt ንክኪ) ነው። መጀመሪያ ሳንቲምን ወደ $currency ይቀይሩ፣ በቴሌብር፣ CBE፣ ዳሽን ባንክ ወይም ኮኦፕ ያውጡ እና በሲስተም ማረጋገጫ ኮድ ያረጋግጡ።"
    }
    override val giftRuleHeader = "የግብዣ እና የስጦታ ቦነስ ህግ"
    override val giftRuleTitle: (Int) -> String = { coins -> "የግብዣ ቦነስ፡ +$coins GOAT ሳንቲም (አንድ ጊዜ)" }
    override val giftRuleDetail: (Int) -> String = { coins ->
        "የAPK ማውረጃ ሊንክዎን እና የጋባዥ ኮድዎን ያጋሩ። የጋበዙት ጓደኛ ኮድዎን በስጦታ ገጽ ሲያስገባ ስምዎንና ስልክዎን ያያል እንዲሁም አንድ ጊዜ ብቻ የሚፈጠር ልዩ የስጦታ ኮድ ይዘጋጅለታል። ጓደኛዎ ያንን ኮድ በቴሌግራም ወይም በማህበራዊ ሚዲያ ሲልክልዎ ከታች በማስገባት በእያንዳንዱ ተጋባዥ +$coins GOAT ሳንቲም አንድ ጊዜ ያግኙ።"
    }

    override val inviteShareCardTitle = "ጓደኞችን ይጋብዙ እና የAPK ሊንክ ያጋሩ"
    override val inviteShareCardSubtitle = "የጋባዥ ኮድዎን ያጋሩ እና በእያንዳንዱ ጓደኛ +5 GOAT ሳንቲም ያግኙ"
    override val inviteBonusCoinsBadge: (Int) -> String = { coins -> "+$coins ሳንቲም" }
    override val personalInviterCodeLabel = "የእርስዎ የግል ጋባዥ ኮድ"
    override val encodedInviterSummary: (String, String) -> String = { name, phone -> "የተካተተ፡ $name • $phone" }
    override val officialApkDownloadReadyNote = "ኦፊሴላዊ GOAT APK ማውረጃ • ሲያጋሩ አብሮ ይላካል"
    override val copyCodeCta = "ኮድ ቅዳ"
    override val shareApkAndCodeCta = "APK እና ኮድ አጋራ"
    override val copyApkAndCodeCta = "APK እና ኮድ ቅዳ"
    override val apkSavedAndCodeCopiedToast = "GOAT.apk በDownloads ተቀምጧል እና የጋባዥ ኮድ ተቀድቷል!"
    override val purchaseWalletLabel = "የግዢ ቦርሳ"
    override val etbWalletRoleSubtitle = "ወጪ እና ምንዛሪ"
    override val purchaseWalletSubtitle = "በመሙላት ብቻ • Tap-Tap እና ደረጃዎች"
    override val purchaseWalletRechargeOnlyNote = "ማንኛውም ገንዘብ መሙላት ለTap-Tap እና VIP ደረጃዎች በግዢ ቦርሳዎ ውስጥ ይጠራቀማል።"
    override fun insufficientPurchaseWalletError(availableFormatted: String) =
        "በቂ የግዢ ቦርሳ ቀሪ ሂሳብ የለም ($availableFormatted)። እባክዎ የግዢ ቦርሳዎን ይሙሉ።"
    override fun insufficientPurchaseWalletForLevelError(neededFormatted: String, availableFormatted: String) =
        "በቂ የግዢ ቦርሳ ቀሪ ሂሳብ የለም ($availableFormatted)። $neededFormatted ያስፈልጋል — እባክዎ የግዢ ቦርሳዎን ይሙሉ።"
    override val inviterCodeCopiedToast = "የጋባዥ ኮዱ ተቀድቷል!"
    override val signInToGenerateInviterCodeNote = "የግል ጋባዥ ኮድዎን እና የAPK ማጋሪያ ሊንክ ለማግኘት በስልክ ቁጥርዎ ይመዝገቡና ይግቡ።"
    override val invitedBySomeoneTitle = "በሰው ተጋብዘዋል? ስጦታ ይላኩላቸው"
    override val invitedBySomeoneSubtitle = "አንድ ጊዜ ብቻ፡ ስማቸውንና ስልካቸውን ለማየት እና ለጋባዥዎ 1 የስጦታ ኮድ ለመፍጠር የጋባዥ ኮዳቸውን ያስገቡ።"
    override val inviterVerifiedBadge = "ጋባዥ ተረጋግጧል"
    override val inviterNameLabel: (String) -> String = { name -> "የጋባዥ ስም፡ $name" }
    override val inviterPhoneLabel: (String) -> String = { phone -> "የጋባዥ ስልክ፡ $phone" }
    override val generatedGiftCodeHeader = "ለጋባዥዎ የተፈጠረ የስጦታ ኮድ"
    override val shareGiftCodeInstruction: (String, Int) -> String = { name, coins ->
        "ይህንን የስጦታ ኮድ ለ$name በቴሌግራም ወይም በማህበራዊ ሚዲያ ይላኩላቸው፤ +$coins GOAT ሳንቲም ቦነስ እንዲቀበሉ!"
    }
    override val sendToInviterCta = "ለጋባዥ ላክ"
    override val giftCodeCopiedToast: (String) -> String = { name -> "የስጦታ ኮዱ ተቀድቷል! ለ$name ይላኩት።" }
    override val pasteInviterCodeLabel = "የጋባዥ ኮድ ያስገቡ (GOAT-INV-...)"
    override val verifyInviterGenerateGiftCta = "ጋባዥን አረጋግጥ እና የስጦታ ኮድ ፍጠር"
    override val inviterVerifiedToast: (String, String) -> String = { name, phone ->
        "ጋባዥ $name ($phone) ተረጋግጧል! የስጦታ ኮዱን መልሰው ይላኩላቸው።"
    }
    override val redeemGiftBoxTitle = "የስጦታ / ቦነስ ሳጥን (ኮድ መቀበያ)"
    override val redeemGiftBoxSubtitle: (Int) -> String = { coins ->
        "ከጋበዙት ጓደኛዎ በቴሌግራም ወይም በማህበራዊ ሚዲያ የተላከልዎትን የስጦታ ኮድ በማስገባት +$coins GOAT ሳንቲም (አንድ ጊዜ) ይቀበሉ።"
    }
    override val claimedGiftCountBadge: (Int) -> String = { count -> "$count ተቀብለዋል" }
    override val pasteGiftBonusCodeLabel = "የስጦታ ቦነስ ኮድ ያስገቡ (GOAT-GIFT-...)"
    override val claimGiftBonusCta: (Int) -> String = { coins -> "+$coins GOAT ሳንቲም ቦነስ ተቀበል" }
    override val giftBonusClaimedToast: (Int, String) -> String = { coins, name ->
        "+$coins GOAT ሳንቲም ተቀብለዋል! ከ$name የተገኘ የግብዣ ቦነስ።"
    }
    override val giftErrNoAccountPhone = "እባክዎ መጀመሪያ በተመዘገበ ስልክ ቁጥር ይግቡ።"
    override val giftErrAlreadyBoundInviter = "የአንድ ጊዜ ገደብ ተጠናቋል፡ ለጋባዥዎ የስጦታ ኮድ ቀድመው ፈጥረዋል። እያንዳንዱ ተጋባዥ ኮድ መፍጠር የሚችለው አንድ ጊዜ ብቻ ነው።"
    override val giftErrSelfInvite = "የራስዎን የጋባዥ ኮድ ማስገባት አይችሉም።"
    override val giftErrInvalidInviterCode = "ልክ ያልሆነ የጋባዥ ኮድ። ከጓደኛዎ የተላከውን ሙሉ GOAT-INV-... ኮድ ያስገቡ።"
    override val giftErrNotForYou = "ይህ የስጦታ ኮድ የተፈጠረው ለሌላ ጋባዥ ስልክ ቁጥር ነው።"
    override val giftErrSelfReferral = "የራስዎን የስጦታ ኮድ መቀበል አይቻልም።"
    override val giftErrAlreadyClaimed = "ለዚህ ተጋባዥ ተጠቃሚ የአንድ ጊዜ +5 GOAT ሳንቲም ቦነስ አስቀድመው ተቀብለዋል።"
    override val giftErrInvalidGiftCode = "ልክ ያልሆነ የስጦታ ኮድ። ከተጋባዥ ጓደኛዎ የተላከውን ሙሉ GOAT-GIFT-... ኮድ ያስገቡ።"
    override val giftOneTimeOnlyBadge = "አንድ ጊዜ ብቻ"
    override val giftOneTimeLockedNote = "ተቆልፏል፡ እያንዳንዱ ተጋባዥ ለጋባዡ የስጦታ ኮድ መፍጠር የሚችለው 1 ጊዜ ብቻ ነው። ይህንን ኮድ ለጋባዥዎ ይላኩ።"

    override val approveWithAdminCodeTitle = "በሲስተም ማረጋገጫ ኮድ አጽድቅ"
    override val approveWithAdminCodeSub: (String) -> String = { summary ->
        "በመጠባበቅ ላይ ያለ መጨመር ወይም ማውጣትን በራስ-ሰር ያረጋግጣል ($summary)"
    }
    override val approveCodeCta = "አጽድቅ"
    override val adminCodeErrInvalidFormat = "ትክክለኛ 10-ፊደል የሲስተም ማረጋገጫ ኮድ ያስገቡ (XXXXX-XXXXX)።"
    override val adminCodeErrAlreadyUsed = "ይህ የሲስተም ማረጋገጫ ኮድ ከዚህ በፊት ጥቅም ላይ ውሏል።"
    override val adminCodeErrExpired = "የዚህ የሲስተም ማረጋገጫ ኮድ ጊዜ አልፎበታል። አዲስ ኮድ ይጠይቁ።"
    override val adminCodeErrNoPending = "የሚጸድቅ በመጠባበቅ ላይ ያለ ግብይት አልተገኘም።"
    override val adminCodeErrMismatch = "ኮዱ ከማንኛውም በመጠባበቅ ላይ ካለ ግብይት ጋር አይመሳሰልም (ስልክ፣ መጠን እና FT/Transaction ቁጥር ያረጋግጡ)።"

    override val authRememberMeLabel = "አስታውሰኝ"
    override val authForgotPasswordCta = "የይለፍ ቃል ረሱ?"
    override val passkeyNotActivatedTitle = "Passkey አልነቃም"
    override val passkeyNotActivatedBody = "የመሳሪያ Passkey ማገገሚያ አስቀድሞ በGOAT ቅንብር ውስጥ ስላልነቃ ይህን አካውንት መመለስ አይቻልም። ወደፊት የይለፍ ቃል ለመመለስ ከገቡ በኋላ በቅንብር ውስጥ ያንቁት።"
    override val understoodCta = "ተረድቻለሁ"
    override val registerNewAccountDialogTitle = "አዲስ አካውንት ይመዝገቡ?"
    override val registerNewAccountDialogBody: (String) -> String = { phone ->
        "ቀድሞ የገባ የGOAT አካውንት ($phone) አለ። አዲስ አካውንት መፍጠር በ0 ሳንቲም አዲስ ጀማሪ ቦርሳ ይጀምራል።"
    }
    override val createAccountCta = "አካውንት ፍጠር"
    override val accountSecuritySectionTitle = "የአካውንት ደህንነት እና Passkey"
    override val devicePasskeyRecoveryTitle = "የመሳሪያ Passkey ማገገሚያ"
    override val devicePasskeyRecoverySub = "የረሱትን የይለፍ ቃል ለመመለስ የጣት አሻራ፣ Face ID፣ PIN ወይም Pattern ያንቁ። ቀድሞ ካልነቃ አካውንቱ አይመለስም።"
    override val statusActiveLabel = "ንቁ"
    override val statusOffLabel = "ጠፍቷል"
    override val changePasswordCta = "የይለፍ ቃል ቀይር"
    override val tempPasswordBannerNote = "በጊዜያዊ የይለፍ ቃል ገብተዋል። አዲስ ቋሚ የይለፍ ቃል ለማዘጋጀት ከታች «የይለፍ ቃል ቀይር» የሚለውን ይጫኑ።"

    // VIP Wallet Coin Transfer System
    override val walletTabTransfer = "ዝውውር"
    override val transferMoneyTitle = "የVIP ኮይን ዝውውር"
    override val transferMoneySubtitle = "በ24 ሰዓት የዝውውር ኮድ ደህንነቱ በተጠበቀ ሁኔታ GOAT ኮይን ይላኩና ይቀበሉ"
    override val transferNonVipBadge = "VIP ያልሆነ"
    override val transferSendMoneyTab = "ኮይን ላክ"
    override val transferReceiveMoneyTab = "ኮይን ተቀበል"
    override val transferHistoryTab = "ታሪክ"
    override val transferAvailableBalanceLabel = "ያለዎት ኮይን"
    override val transferReservedBalanceLabel = "የተያዘ (24 ሰዓት)"
    override val transferReservedShortLabel = "የተያዘ"
    override val transferVipRequiredTitle = "የVIP አባልነት ያስፈልጋል"
    override val transferVipRequiredDesc = "GOAT ኮይን መላክና የዝውውር ኮድ መፍጠር የሚችሉት ንቁ የVIP አባላት (GOAT 1–10) ብቻ ናቸው። VIP ያልሆኑ ተጠቃሚዎች ኮይን መቀበል ይችላሉ።"
    override val transferUpgradeVipCta = "ወደ VIP ያሳድጉ"
    override val transferRecipientPhoneLabel = "የተቀባዩ የተመዘገበ ስልክ ቁጥር"
    override val transferAmountLabel = "የዝውውር መጠን"
    override val transferReservedPreviewLabel = "የሚያዝ መጠን (24 ሰዓት)"
    override val transferRemainingAfterSendLabel = "ከዝውውር በኋላ የሚቀር ኮይን"
    override val transferGenerateCodeCta = "የዝውውር ኮድ ፍጠር"
    override val transferActiveCodeTitle = "ንቁ የዝውውር ኮድ"
    override val transferCodeLabel = "የዝውውር ኮድ (ለ24 ሰዓት ያገለግላል)"
    override val transferTxIdLabel = "የግብይት መለያ (TX ID)"
    override val transferSenderLabel = "የላኪ ስልክ"
    override val transferRecipientLabel = "የተቀባይ ስልክ"
    override val transferAmountShortLabel = "መጠን"
    override val transferCreatedDateLabel = "የተፈጠረበት ቀን"
    override val transferExpiryDateLabel = "የሚያበቃበት ቀን"
    override val transferCountdownLabel = "የቀረው ጊዜ"
    override val transferStatusLabel = "ሁኔታ"
    override val transferCopyCodeCta = "ኮድ ቅዳ"
    override val transferShareCodeCta = "ኮድ አጋራ"
    override val transferPasteCodeCta = "ኮድ ለጥፍ"
    override val transferRecoverFundsCta = "ጊዜው ያለፈበትን ኮይን መልስ"
    override val transferReceiveMoneyTitle = "GOAT ኮይን ተቀበል"
    override val transferReceiveMoneySubtitle = "ወደ ስልክዎ የተላከውን GOAT ኮይን ይቀበሉ ወይም ከ24 ሰዓት በኋላ ያልተወሰደ ዝውውርዎን ይመልሱ።"
    override val transferYourPhoneLabel = "የእርስዎ የተመዘገበ ስልክ"
    override val transferSenderRecoveryHint = "ተቀባዩ በ24 ሰዓት ውስጥ መቀበል አለበት። በ24 ሰዓት ውስጥ ካልተወሰደ ዋናው ላኪ ይህንኑ ኮድ እዚህ በማስገባት ሙሉ ኮይኑን መመለስ ይችላል።"
    override val transferEnterCodeLabel = "የዝውውር ኮድ ያስገቡ (GOAT-TX-...)"
    override val transferReceiveMoneyCta = "ኮይን ተቀበል"
    override val transferReceiveConfirmedTitle = "GOAT ኮይን በተሳካ ሁኔታ ገብቷል!"
    override val transferRefundConfirmedTitle = "ጊዜው ያለፈበት ዝውውር ተመልሷል!"
    override val transferFilterAll = "ሁሉም"
    override val transferFilterSent = "የተላኩ"
    override val transferFilterReceived = "የተቀበሉ"
    override val transferNoHistoryTitle = "እስካሁን ዝውውር የለም"
    override val transferNoHistorySub = "የላኳቸው እና የተቀበሏቸው የVIP GOAT ኮይን ዝውውሮች እዚህ ይታያሉ።"
    override val transferStatusPending = "በመጠባበቅ ላይ"
    override val transferStatusReceived = "ተቀብለዋል"
    override val transferStatusExpired = "ጊዜው አልፏል"
    override val transferStatusRefunded = "ተመልሷል"
    override val txTypeTransferSent = "የVIP ዝውውር ተልኳል"
    override val txTypeTransferReceived = "የVIP ዝውውር ተቀብለዋል"
    override val txTypeTransferRefunded = "የVIP ዝውውር ተመልሷል"
    override val transferCodeCopiedToast = "የዝውውር ኮዱ ተቀድቷል!"
    override val transferCodeGeneratedToast = "የዝውውር ኮዱ ተፈጥሯል! GOAT ኮይኑ ለ24 ሰዓት ተይዟል።"
    override val transferReceiveSuccessToast: (String) -> String = { amt -> "$amt ወደ ኮይን ቦርሳዎ ገብቷል!" }
    override val transferRefundSuccessToast: (String) -> String = { amt -> "$amt ወደ ኮይን ቀሪ ሂሳብዎ ተመልሷል!" }
    override val transferNotifGeneratedTitle = "የዝውውር ኮድ ተፈጥሯል"
    override val transferNotifGeneratedBody: (String, String) -> String = { amt, phone ->
        "$amt ለ $phone ተይዟል። ለ24 ሰዓት ያገለግላል።"
    }
    override val transferNotifReceivedTitle = "GOAT ኮይን ደርሶዎታል!"
    override val transferNotifReceivedBody: (String, String) -> String = { amt, txId ->
        "$amt ወደ ኮይን ቦርሳዎ ገብቷል ($txId)።"
    }
    override val transferNotifExpiredTitle = "ዝውውር ጊዜው አልፏል — መመለስ ይቻላል"
    override val transferNotifExpiredBody: (String, String) -> String = { amt, txId ->
        "ያልተወሰደው $amt ($txId) ከ24 ሰዓት በኋላ አልፏል። በ«ኮይን ተቀበል» ውስጥ ይመልሱት።"
    }
    override val transferNotifRefundedTitle = "የዝውውር ኮይን ተመልሷል!"
    override val transferNotifRefundedBody: (String, String) -> String = { amt, txId ->
        "$amt ($txId) ወደ GOAT ኮይን ቀሪ ሂሳብዎ ተመልሷል።"
    }
    override val transferErrVipRequired = "GOAT ኮይን ለመላክ ንቁ የVIP አባልነት (GOAT 1–10) ያስፈልጋል።"
    override val transferErrInvalidRecipient = "ትክክለኛ የተቀባይ ስልክ ቁጥር ያስገቡ (9–15 አሃዝ)።"
    override val transferErrSelfTransfer = "ወደ ራስዎ የተመዘገበ ስልክ ቁጥር ኮይን መላክ አይችሉም።"
    override val transferErrInvalidAmount = "ቢያንስ 1 GOAT ኮይን ያስገቡ።"
    override val transferErrInsufficientBalance = "ለዚህ ዝውውር በቂ የGOAT ኮይን ቀሪ ሂሳብ የለዎትም።"
    override val transferErrInvalidCode = "ልክ ያልሆነ የዝውውር ኮድ። ሙሉ GOAT-TX-... ኮድ ያረጋግጡ።"
    override val transferErrWrongPhone = "ይህ የዝውውር ኮድ የተመደበው ለሌላ ስልክ ቁጥር ነው።"
    override val transferErrCodeExpired = "ይህ የዝውውር ኮድ ከ24 ሰዓት በኋላ ጊዜው አልፎበታል፤ በተቀባይ ሊወሰድ አይችልም።"
    override val transferErrAlreadyRedeemed = "ይህ የዝውውር ኮድ አስቀድሞ ጥቅም ላይ ውሏል።"
    override val transferErrAlreadyRefunded = "ይህ ዝውውር አስቀድሞ ተመልሷል፤ ዳግም መጠቀም አይቻልም።"
    override val transferErrUnauthorizedRefund = "ጊዜው ያለፈበትን ዝውውር መመለስ የሚችለው ዋናው ላኪ ብቻ ነው።"
    override val transferErrNoAccountPhone = "እባክዎ መጀመሪያ በተመዘገበ ስልክ ቁጥር ይግቡ።"
    override val transferErrRefundTooEarly: (String) -> String = { rem ->
        "የ24 ሰዓት ጊዜው ሳይጠናቀቅ ላኪው ኮይን መመለስ አይችልም (የቀረው፡ $rem)።"
    }
    override val transferImportantWarningTitle = "አስፈላጊ የዝውውር ማስጠንቀቂያ"
    override val transferImportantWarningBody = "ዝውውር በGOAT ኮይን ብቻ ነው። ኮድ ከመፍጠርዎ በፊት የተቀባዩን ትክክለኛ የተመዘገበ ስልክ ቁጥር እና የኮይን መጠን በደንብ ያረጋግጡ።"
    override val transferFieldPhoneWarning = "ማስጠንቀቂያ፡ የተቀባዩን ትክክለኛ የተመዘገበ ስልክ ቁጥር (9–15 አሃዝ) ያስገቡ።"
    override val transferFieldSelfPhoneWarning = "ማስጠንቀቂያ፡ የራስዎን ስልክ ቁጥር አስገብተዋል። እባክዎ የተቀባዩን የተመዘገበ ስልክ ቁጥር ያስገቡ።"
    override val transferFieldAmountExceedsWarning = "ማስጠንቀቂያ፡ የገባው መጠን ካለዎት የGOAT ኮይን ቀሪ ሂሳብ ይበልጣል። ትክክለኛ መጠን ያስገቡ።"
    override val transferConfirmDialogTitle = "ስልክ ቁጥርና መጠን ያረጋግጡ"
    override val transferConfirmDialogBody: (String, String) -> String = { phone, amount ->
        "የተቀባይ ስልክ፡ $phone\nየዝውውር መጠን፡ $amount\n\nማስጠንቀቂያ፡ ስልክ ቁጥሩ እና መጠኑ 100% ትክክል መሆናቸውን ያረጋግጡ። የተሳሳተ ስልክ ቁጥር ወይም መጠን ከተጠቀሙ፣ ወይም ተቀባዩ በ24 ሰዓት ውስጥ ካልወሰደው፣ ኮዱ ጊዜው ያልፍበታል እና ገንዘቡ ይባክናል።"
    }
    override val transferConfirmGenerateCta = "አረጋግጥ እና ኮድ ፍጠር"
    override val transferActiveExpiryWarning = "ማስጠንቀቂያ፡ ይህን ኮድ ወዲያውኑ ይላኩ። ተቀባዩ በ24 ሰዓት ውስጥ ካልወሰደው ኮዱ ጊዜው ያልፍበታል እና ገንዘቡ ለተቀባዩ ይባክናል (ከ24 ሰዓት በኋላ ለመመለስ ኮዱን ያስቀምጡ)።"
    override val transferReceiveWarningTitle = "የስልክ ቁጥር እና የ24 ሰዓት ማስጠንቀቂያ"
    override val transferReceiveWarningBody = "ኮዱ የተመደበበትን ትክክለኛ የተመዘገበ ስልክ ቁጥር መጠቀም እና በ24 ሰዓት ውስጥ መቀበል አለብዎት፤ አለበለዚያ ኮዱ ጊዜው ያልፍበታል እና ገንዘቡ ይባክናል። ከ24 ሰዓት በኋላ ዋናው ላኪ ብቻ ይህንኑ ኮድ እዚህ በማስገባት መመለስ ይችላል።"

    override val rechargeNowTab = "አሁን ጨምር"
    override val withdrawNowTab = "አሁን አውጣ"
    override val walletSubTabPending = "በመጠባበቅ ላይ"
    override val walletSubTabHistory = "ታሪክ"
    override val noPendingRechargesTitle = "በመጠባበቅ ላይ ያለ መጨመር የለም"
    override val noPendingRechargesSub = "የሲስተም ማረጋገጫ ኮድ የሚጠብቅ ማንኛውም ገንዘብ መጨመር እዚህ ይታያል።"
    override val noRechargeHistoryTitle = "እስካሁን የገንዘብ መጨመር ታሪክ የለም"
    override val noRechargeHistorySub = "ያስገቧቸው እና የጸደቁ የገንዘብ መጨመር ግብይቶች በሙሉ በዚህ ገጽ ውስጥ ይዘረዘራሉ።"
    override val noPendingWithdrawalsTitle = "በመጠባበቅ ላይ ያለ ማውጣት የለም"
    override val noPendingWithdrawalsSub = "የታክስ ማረጋገጫ ወይም የሲስተም ማረጋገጫ ኮድ የሚጠብቅ ማንኛውም ማውጣት እዚህ ይታያል።"
    override val noWithdrawalHistoryTitle = "እስካሁን የገንዘብ ማውጣት ታሪክ የለም"
    override val noWithdrawalHistorySub = "ያስገቧቸው እና የጸደቁ የገንዘብ ማውጣት ግብይቶች በሙሉ በዚህ ገጽ ውስጥ ይዘረዘራሉ።"
}
