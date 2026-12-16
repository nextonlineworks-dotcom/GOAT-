package com.example.localization

/**
 * Detailed East African localizations (Afaan Oromo, Tigrinya, Somali)
 * covering Navigation, Tap Arena, Wallet (Recharge, Exchange, Withdraw, Gift & Rules),
 * Games, Tasks/Levels, Leaderboard, Auth, and Settings.
 */
object AfanOromoStrings : AppStrings by EnglishStrings {
    override val tagline = "Tuqi • Saantima Argadhu • Baasi"

    override val navTap = "Tuqi"
    override val navGames = "Tapha"
    override val navTasks = "Hojii"
    override val navWallet = "Boorsaa"
    override val navLeaderboard = "Sadarkaa"
    override val navSettings = "Qindaa'ina"
    override val backContentDesc = "Duubatti deebi'i"

    override val coinBalance = "Madaallii Saantimaa"
    override val currencyWalletLabel = "Boorsaa Maallaqaa"
    override val coinsUnit = "Saantima"
    override val coinSingular = "Saantima"
    override val tapsRuleBadge: (Int) -> String = { coinsPer50 -> "Tuqaatii 200 = Saantima $coinsPer50" }
    override val tapToEarnHint = "SAANTIMA GOAT TUQI"
    override val tapsToNextCoin: (Int) -> String = { rem -> "Saantima itti aanuuf tuqaatii $rem hafe" }
    override val coinEarnedBanner: (Int) -> String = { c -> "+$c Saantima Argatte!" }
    override val todayTapsLabel = "Tuqaatii Har'aa"
    override val lifetimeCoinsLabel = "Saantima Waliigalaa"
    override val dailyGoalLabel = "Galma Guyyaa"
    override val conversionRateNote: (String) -> String = { rate -> "1 Saantima GOAT = $rate" }
    override val levelBadgeShort: (Int) -> String = { lv -> if (lv == 0) "Jalqabaa" else "GOAT $lv" }

    override val countryRegionSection = "Biyya fi Maallaqa Naannoo"
    override val selectCountryTitle = "Biyya fi Maallaqa Filadhu"
    override val localCountryMethodsTab: (String) -> String = { country -> "Baankiiwwan $country" }
    override val universalMethodsTab = "Kaffaltii Idil-Addunyaa"

    override val walletTitle = "Boorsaa GOAT"
    override val walletTabRecharge = "Guuti"
    override val walletTabTransfer = "Ergi"
    override val walletTabExchange = "Jijjiiri"
    override val walletTabWithdraw = "Baasi"
    override val walletTabGift = "Kennaa"
    override val transferMoneyTitle = "Ergaa Saantima VIP"
    override val transferSendMoneyTab = "Saantima Ergi"
    override val transferReceiveMoneyTab = "Fudhadhu"
    override val transferHistoryTab = "Seenaa"
    override val transferGenerateCodeCta = "Koodii Ergaa Uumi"
    override val transferReceiveMoneyCta = "Saantima Fudhadhu"
    override val transferStatusPending = "Eegamaa"
    override val transferStatusReceived = "Fudhatame"
    override val transferStatusExpired = "Yeroon Darbe"
    override val transferStatusRefunded = "Deebi'eera"
    override val transferImportantWarningTitle = "Akeekkachiisa Barbaachisaa"
    override val transferImportantWarningBody = "Koodii uumuun dura lakkoofsa bilbilaa galmaa'e fi hamma maallaqaa sirriitti mirkaneessi. Lakkoofsi ykn hammi yoo dogoggore, ykn sa'aatii 24 keessatti yoo hin fudhatamin koodiin ni dhuma maallaqnis ni qisaasama."
    override val transferConfirmDialogTitle = "Bilbila fi Hamma Mirkaneessi"
    override val transferConfirmGenerateCta = "Mirkaneessi & Uumi"
    override val transferReceiveWarningTitle = "Akeekkachiisa Bilbilaa fi Sa'aatii 24"
    override val availableCoinsLabel = "Saantima Jiru"
    override val availableCashLabel: (String) -> String = { cur -> "Boorsaa $cur" }
    override val savedAccountsTitle = "Herregaalee Kuufaman"
    override val selectWithdrawMethodTitle: (String) -> String = { cur -> "$cur gara Baankiitti Baasi" }
    override val selectRechargeMethodTitle: (String) -> String = { cur -> "$cur gara Boorsaa Keetti Guuti" }
    override val withdrawMustExchangeBanner: (String) -> String = { cur -> "Baasuun Boorsaa $cur qofaa irraa kaffalama. Dura Saantima GOAT ↔ $cur jijjiiri." }
    override val rechargeMustExchangeBanner: (String) -> String = { cur -> "$cur guutame hundi Boorsaa Bittaa keessatti kuufama — Tap-Tap fi Sadarkaa VIP bituuf qofa." }
    override val goToExchangeCta = "Amma Jijjiiri"
    override val walletHistoryTitle = "Seenaa Boorsaa"
    override val noHistoryYet = "Hanga ammaatti sochiin hin jiru"
    override val viewHistoryCta = "Seenaa"
    override val backToWalletCta = "Boorsaa"
    override val comingSoonBadge = "Dhiyootti Dhufa"
    override val availableNowBadge = "Amma Argama"
    override val exchangeTitle = "Jijjiirraa Maallaqaa GOAT"
    override val sellCoinsMode: (String) -> String = { cur -> "Saantima → $cur" }
    override val buyCoinsMode: (String) -> String = { cur -> "$cur → Saantima" }
    override val amountToConvertLabel = "Hamma Jijjiiramu"
    override val youReceivePreviewLabel = "Kan Argattu"
    override val executeExchangeCta = "Amma Jijjiiri"
    override val confirmWithdrawalCta = "Baasuu Gaafadhu"
    override val cancelCta = "Haqi"
    override val doneCta = "Xumurame"
    override val txTypeRecharge = "Guutuu"
    override val txTypeWithdrawal = "Baasuu"
    override val txTypeGiftBonus = "Boonasii Kennaa Afeerraa"

    override val rechargeRuleHeader = "Seera Guutuu"
    override val duplicateTransactionRefError = "Koodiin FT / Transaction ID kun duraan fayyadameera. Koodiin FT yeroo tokko qofa fayyada."
    override val rechargeRuleTitle: (String) -> String = { minAmt -> "Guutuu Xiqqaa: $minAmt" }
    override val rechargeRuleDetail: (String, Int) -> String = { minAmt, coins ->
        "Hamma guutuu xiqqaan $minAmt (gatii Saantima GOAT $coins) CBE tiin. Herrega galchii argachuuf Telegram irratti Tajaajila Maamilaa qunnami, koodii FT fi nagahee olkaa'i, Koodii Mirkaneessaa Siistamaatiin mirkaneessi."
    }
    override val exchangeRuleHeader = "Seera Jijjiirraa"
    override val exchangeRuleTitle: (String, Int) -> String = { rate, taps -> "Gatii: 1 Saantima GOAT = $rate • Tuqaatii $taps = 1 Saantima" }
    override val exchangeRuleDetail: (String, String, String) -> String = { cur, minTap, maxTap ->
        "Baasuun dura Saantima GOAT gara $cur tti jijjiiri, ykn $cur guutte gara Saantima GOAT fi Tap-Tap ($minTap–$maxTap) jijjiiri. Kaffaltii malee yeruma sana raawwatama."
    }
    override val withdrawalRuleHeader = "Seera Baasuu"
    override val withdrawalRuleTitle: (String) -> String = { minAmt -> "Baasuu Xiqqaa: $minAmt" }
    override val withdrawalRuleDetail: (String, String, String, String) -> String = { minAmt, coinsFmt, tapsFmt, cur ->
        "Hamma baasuu xiqqaan $minAmt ($coinsFmt Saantima GOAT / $tapsFmt Tuqaatii) dha. Dura gara $cur jijjiiri, Telebirr, CBE, Dashen Bank ykn Coop tiin baasi."
    }
    override val giftRuleHeader = "Seera Afeerraa fi Kennaa"
    override val giftRuleTitle: (Int) -> String = { coins -> "Boonasii Afeerraa: +$coins Saantima GOAT (Yeroo Tokko)" }
    override val giftRuleDetail: (Int) -> String = { coins ->
        "Liinkii APK fi Koodii Afeerraa kee qoodi. Hiriyyaan kee koodii kee yeroo galchu Maqaa fi Bilbila kee arguun Koodii Kennaa siif uuma. Koodii sana Telegramiin siif ergee asitti galchuun +$coins Saantima GOAT argadhu."
    }

    override val inviteShareCardTitle = "Hiriyoota Afeeri & Liinkii APK Qoodi"
    override val inviteShareCardSubtitle = "Koodii Afeerraa kee qoodi, hiriyaa tokkoon +5 Saantima GOAT argadhu"
    override val inviteBonusCoinsBadge: (Int) -> String = { coins -> "+$coins Saantima" }
    override val personalInviterCodeLabel = "KOODII AFEERRAA KEE"
    override val encodedInviterSummary: (String, String) -> String = { name, phone -> "Galmaa'e: $name • $phone" }
    override val officialApkDownloadReadyNote = "Buufata GOAT APK • Yeroo qooddu waliin ergama"
    override val copyCodeCta = "Koodii Koppii"
    override val shareApkAndCodeCta = "APK & Koodii Qoodi"
    override val copyApkAndCodeCta = "APK & Koodii Koppii Godhi"
    override val apkSavedAndCodeCopiedToast = "GOAT.apk Downloads keessatti kuufame & Koodiin koppii ta'eera!"
    override val purchaseWalletLabel = "Boorsaa Bittaa"
    override val etbWalletRoleSubtitle = "Baasuu & Jijjiirraa"
    override val purchaseWalletSubtitle = "Guutuu qofa • Tap-Tap & Sadarkaa"
    override val purchaseWalletRechargeOnlyNote = "Guutiinsi hundinuu Tap-Tap fi Sadarkaa VIP bituuf Boorsaa Bittaa keessatti kuufama."
    override fun insufficientPurchaseWalletError(availableFormatted: String) =
        "Hafteen Boorsaa Bittaa gahaa miti ($availableFormatted). Maaloo Boorsaa Bittaa guuti."
    override fun insufficientPurchaseWalletForLevelError(neededFormatted: String, availableFormatted: String) =
        "Hafteen Boorsaa Bittaa gahaa miti ($availableFormatted). $neededFormatted barbaachisa — maaloo Boorsaa Bittaa guuti."
    override val inviterCodeCopiedToast = "Koodiin Afeerraa koppii ta'eera!"
    override val invitedBySomeoneTitle = "Namni Si Afeeree? Kennaa Ergiif"
    override val invitedBySomeoneSubtitle = "Yeroo tokko qofa: Maqaa fi Bilbila isaanii arguu fi Koodii Kennaa 1 uumuuf Koodii Afeerraa galchi."
    override val giftOneTimeOnlyBadge = "Yeroo 1 Qofa"
    override val giftOneTimeLockedNote = "Cufameera: Namni afeerrame Koodii Kennaa yeroo 1 qofa uumuu danda'a. Koodii kana aferaakeef ergi."
    override val inviterVerifiedBadge = "AFEERAAN MIRKANAA'E"
    override val inviterNameLabel: (String) -> String = { name -> "Maqaa Afeeraa: $name" }
    override val inviterPhoneLabel: (String) -> String = { phone -> "Bilbila Afeeraa: $phone" }
    override val generatedGiftCodeHeader = "KOODII KENNAA AFEERAA KEETIIF UUMAME"
    override val shareGiftCodeInstruction: (String, Int) -> String = { name, coins ->
        "Koodii Kennaa kana Telegramiin ykn miidiyaa hawaasaatiin $name tiif ergi, +$coins Saantima GOAT akka argatu!"
    }
    override val sendToInviterCta = "Afeeraaf Ergi"
    override val pasteInviterCodeLabel = "Koodii Afeerraa Galchi (GOAT-INV-...)"
    override val verifyInviterGenerateGiftCta = "Afeeraa Mirkaneessi & Koodii Kennaa Uumi"
    override val redeemGiftBoxTitle = "Sanduuqa Kennaa / Boonasii"
    override val redeemGiftBoxSubtitle: (Int) -> String = { coins ->
        "Koodii Kennaa hiriyyaa kee irraa Telegramiin argatte galchiitii +$coins Saantima GOAT (yeroo tokko) fudhadhu."
    }
    override val claimedGiftCountBadge: (Int) -> String = { count -> "$count Fudhatame" }
    override val pasteGiftBonusCodeLabel = "Koodii Boonasii Kennaa Galchi (GOAT-GIFT-...)"
    override val claimGiftBonusCta: (Int) -> String = { coins -> "+$coins Saantima GOAT Fudhadhu" }
    override val approveWithAdminCodeTitle = "Koodii Mirkaneessaa Siistamaatiin Mirkaneessi"
    override val approveCodeCta = "Mirkaneessi"

    override val gamesTitle = "Taphoota GOAT"
    override val tasksHubTitle = "Hojii fi Sadarkaa"
    override val tabDailyTasks = "Hojii Guyyaa"
    override val tabVipLevels = "Sadarkaa VIP"
    override val dailyCheckInTitle = "Galmee Guyyaa"
    override val claimCta = "Fudhadhu"
    override val claimedLabel = "Fudhatame"
    override val dailyMissionsTitle = "Hojiiwwan Guyyaa"
    override val currentLevelLabel = "Sadarkaa Ammaa"
    override val unlockedBadge = "Banameera"
    override val activeBadge = "Hojii Irra"
    override val lockedBadge = "Cufameera"
    override val buyLevelLocalCta: (String) -> String = { amount -> "$amount n Ol Guddisi" }
    override val coinOnlyPlatformRule = "Maallaqa Naannoo Qofa: Sadarkaan Jalqabaa bilisa. Sadarkaa 1–10 maallaqa naannootiin qofa bitama."
    override val needMoreCoinsHint: (String) -> String = { currency -> "Maallaqa dabalataa barbaaddaa? Boorsaa keessatti $currency guuti." }

    override val leaderboardTitle = "Sadarkaa Dorgommii"
    override val filterAllTime = "Yeroo Hunda"
    override val filterWeekly = "Torban"
    override val filterToday = "Har'a"
    override val yourRankLabel = "Sadarkaa Kee"

    override val buyTapTapTitle = "Tap-Tap Biti"
    override val buyTapTapCta = "Tap-Tap Biti"
    override val buyTapTapModalTitle = "Maallaqa Naannootiin Tap-Tap Biti"

    override val settingsTitle = "Qindaa'ina"
    override val profileSection = "Eenyummaa"
    override val saveCta = "Olkaa'i"
    override val languageSection = "Afaan"
    override val languageDescription = "Afaan barbaaddu filadhu"
    override val appearanceSection = "Mul'ata"
    override val darkModeLabel = "Haala Dukkanaa"
    override val soundFeedbackLabel = "Sagalee Tuqaa Gaachanaa"
    override val soundFeedbackSub = "Yeroo gaachana tuqxu sagalee gaarii fi saantimaa"
    override val tapSoundToggleDesc: (Boolean) -> String = { enabled ->
        if (enabled) "Sagaleen tuqaa banaa dha. Cufuuf tuqi." else "Sagaleen tuqaa cufaa dha. Banuuf tuqi."
    }
    override val notificationsSection = "Beeksisoota"
    override val allowNotificationsCta = "Beeksisa Hayyami"
    override val appUpdatesSection = "Haaromsuu Appii"
    override val checkUpdatesCta = "Haaromsuu Sakatta'i"
    override val downloadUpdateApkCta = "Buusi fi Fe'i"
    override val logoutCta = "Ba'i"
    override val accountSecuritySectionTitle = "Nageenya Herregaa fi Passkey"
    override val devicePasskeyRecoveryTitle = "Deebisuu Passkey Bilbilaa"
    override val statusActiveLabel = "Banaa"
    override val statusOffLabel = "Cufaa"
    override val changePasswordCta = "Jecha Iccitii Jijjiiri"

    override val authRegisterTitle = "Herrega GOAT Uumi"
    override val authLoginTitle = "Baga Nagaan Deebite"
    override val authTabRegister = "Galmaa'i"
    override val authTabLogin = "Seeni"
    override val authRegisterCta = "Galmaa'i"
    override val authLoginCta = "Seeni"
    override val authPhoneLabel = "Lakkoofsa Bilbilaa"
    override val authPasswordLabel = "Jecha Iccitii"
    override val authConfirmPasswordLabel = "Jecha Iccitii Mirkaneessi"
    override val authRememberMeLabel = "Na yaadadhu"
    override val authForgotPasswordCta = "Jecha iccitii irraanfatte?"
    override val authSwitchToLoginPrompt = "Herrega qabdaa? Seeni"
    override val authSwitchToRegisterPrompt = "Fayyadamaa haaraa? Herrega uumi"
    override val understoodCta = "Hubadheera"
    override val createAccountCta = "Herrega Uumi"

    override val rechargeNowTab = "Amma Guuti"
    override val withdrawNowTab = "Amma Baasi"
    override val walletSubTabPending = "Eegaa Jira"
    override val walletSubTabHistory = "Seenaa"
    override val noPendingRechargesTitle = "Guutuun Eegaa Jiru Hin Jiru"
    override val noPendingRechargesSub = "Guutuun Koodii Mirkaneessaa Siistamaa eegu hundi asitti mul'ata."
    override val noRechargeHistoryTitle = "Seenaan Guutuu Hin Jiru"
    override val noRechargeHistorySub = "Seenaan guutuu kee hundi fuula kana keessatti qofa tarreeffama."
    override val noPendingWithdrawalsTitle = "Baasuun Eegaa Jiru Hin Jiru"
    override val noPendingWithdrawalsSub = "Baasuun mirkaneessa gibiraa ykn Koodii Mirkaneessaa Siistamaa eegu asitti mul'ata."
    override val noWithdrawalHistoryTitle = "Seenaan Baasuu Hin Jiru"
    override val noWithdrawalHistorySub = "Seenaan baasuu kee hundi fuula kana keessatti qofa tarreeffama."
}

object TigrinyaStrings : AppStrings by EnglishStrings {
    override val tagline = "ጠውቕ • ሳንቲም ረኸብ • ኣውጽእ"

    override val navTap = "ጠውቕ"
    override val navGames = "ጸወታ"
    override val navTasks = "ዕማም"
    override val navWallet = "ቦርሳ"
    override val navLeaderboard = "ደረጃ"
    override val navSettings = "ምቅናዕ"
    override val backContentDesc = "ተመለስ"

    override val coinBalance = "ሚዛን ሳንቲም"
    override val currencyWalletLabel = "ቦርሳ ገንዘብ"
    override val coinsUnit = "ሳንቲም"
    override val coinSingular = "ሳንቲም"
    override val tapsRuleBadge: (Int) -> String = { coinsPer50 -> "200 ጠውቕ = $coinsPer50 ሳንቲም" }
    override val tapToEarnHint = "ሳንቲም GOAT ጠውቕ"
    override val tapsToNextCoin: (Int) -> String = { rem -> "ናብ ቀጻሊ ሳንቲም $rem ጠውቕ ተሪፉ" }
    override val coinEarnedBanner: (Int) -> String = { c -> "+$c ሳንቲም ረኺብካ!" }
    override val todayTapsLabel = "ናይ ሎሚ ጠውቕ"
    override val lifetimeCoinsLabel = "ጠቕላላ ሳንቲም"
    override val dailyGoalLabel = "ዕለታዊ ሸቶ"
    override val conversionRateNote: (String) -> String = { rate -> "1 ሳንቲም GOAT = $rate" }
    override val levelBadgeShort: (Int) -> String = { lv -> if (lv == 0) "ጀማሪ" else "GOAT $lv" }

    override val countryRegionSection = "ሃገርን ገንዘብን"
    override val selectCountryTitle = "ሃገርን ገንዘብን ምረጽ"
    override val localCountryMethodsTab: (String) -> String = { country -> "ባንክታት $country" }
    override val universalMethodsTab = "ዓለምለኻዊ ክፍሊት"

    override val walletTitle = "ቦርሳ GOAT"
    override val walletTabRecharge = "ምምላእ"
    override val walletTabTransfer = "ምልኣኽ"
    override val walletTabExchange = "ምቕያር"
    override val walletTabWithdraw = "ምውጻእ"
    override val walletTabGift = "ህያብ"
    override val transferMoneyTitle = "ምልኣኽ ሳንቲም VIP"
    override val transferSendMoneyTab = "ሳንቲም ስደድ"
    override val transferReceiveMoneyTab = "ተቐበል"
    override val transferHistoryTab = "ታሪኽ"
    override val transferGenerateCodeCta = "ኮድ ምልኣኽ ፍጠር"
    override val transferReceiveMoneyCta = "ሳንቲም ተቐበል"
    override val transferStatusPending = "ኣብ ምጽባይ"
    override val transferStatusReceived = "ተቐቢሉ"
    override val transferStatusExpired = "ግዚኡ ሓሊፉ"
    override val transferStatusRefunded = "ተመሊሱ"
    override val transferImportantWarningTitle = "ኣገዳሲ መጠንቀቕታ ምልኣኽ"
    override val transferImportantWarningBody = "ኮድ ቅድሚ ምፍጣርካ ቁጽሪ ስልኪ ተቐባሊን መጠን ገንዘብን ብትኽክል ኣረጋግጽ። ጌጋ ስልኪ ወይ መጠን እንተኣእቲኻ፡ ወይ ኣብ 24 ሰዓት እንተዘይተወሲዱ ኮዱ ይወድቕ ገንዘቡ ድማ ይባኽን።"
    override val transferConfirmDialogTitle = "ቁጽሪ ስልክን መጠንን ኣረጋግጽ"
    override val transferConfirmGenerateCta = "ኣረጋግጽ & ፍጠር"
    override val transferReceiveWarningTitle = "መጠንቀቕታ ስልክን 24 ሰዓትን"
    override val availableCoinsLabel = "ዘሎ ሳንቲም"
    override val availableCashLabel: (String) -> String = { cur -> "ቦርሳ $cur" }
    override val savedAccountsTitle = "ዝተዓቀቡ ሕሳባት"
    override val selectWithdrawMethodTitle: (String) -> String = { cur -> "$cur ናብ ባንክ ኣውጽእ" }
    override val selectRechargeMethodTitle: (String) -> String = { cur -> "$cur ናብ ቦርሳኻ ምላእ" }
    override val withdrawMustExchangeBanner: (String) -> String = { cur -> "ምውጻእ ካብ ቦርሳ $cur ጥራይ እዩ። ቅድሚ ምውጻእካ ሳንቲም GOAT ↔ $cur ቀይር።" }
    override val rechargeMustExchangeBanner: (String) -> String = { cur -> "ዝመላእካዮ $cur ኩሉ ኣብ ቦርሳ ዕድጊ ይእከብ — ንTap-Tapን ደረጃታት VIPን ጥራይ ይውዕል።" }
    override val goToExchangeCta = "ሕጂ ቀይር"
    override val walletHistoryTitle = "ታሪኽ ቦርሳ"
    override val noHistoryYet = "ክሳብ ሕጂ ዝኾነ ንጥፈት የለን"
    override val viewHistoryCta = "ታሪኽ"
    override val backToWalletCta = "ቦርሳ"
    override val comingSoonBadge = "ቀልጢፉ ይመጽእ"
    override val availableNowBadge = "ሕጂ ኣሎ"
    override val exchangeTitle = "ምቕያር ገንዘብ GOAT"
    override val sellCoinsMode: (String) -> String = { cur -> "ሳንቲም → $cur" }
    override val buyCoinsMode: (String) -> String = { cur -> "$cur → ሳንቲም" }
    override val amountToConvertLabel = "ዝቕየር መጠን"
    override val youReceivePreviewLabel = "እትረኽቦ መጠን"
    override val executeExchangeCta = "ሕጂ ቀይር"
    override val confirmWithdrawalCta = "ምውጻእ ሕተት"
    override val cancelCta = "ሰርዝ"
    override val doneCta = "ተወዲኡ"
    override val txTypeRecharge = "ምምላእ"
    override val txTypeWithdrawal = "ምውጻእ"
    override val txTypeGiftBonus = "ቦነስ ህያብ ዕድመ"

    override val rechargeRuleHeader = "ሕጊ ምምላእ"
    override val duplicateTransactionRefError = "እዚ ኮድ FT / Transaction ID ቅድም ተጠቒምካሉ ኢኻ። ነፍሲ ወከፍ ኮድ FT ሓደ ግዜ ጥራይ እዩ ዝሰርሕ።"
    override val rechargeRuleTitle: (String) -> String = { minAmt -> "ዝተሓተ ምምላእ፡ $minAmt" }
    override val rechargeRuleDetail: (String, Int) -> String = { minAmt, coins ->
        "ዝተሓተ ምምላእ $minAmt (ዋጋ $coins ሳንቲም GOAT) ብCBE እዩ። ሕሳብ ንምርካብ ብቴሌግራም ኣገልግሎት ዓማዊል ተወከስ፣ ኮድ FT ኣእቱ እሞ ብናይ ሲስተም መረጋገጺ ኮድ ኣረጋግጽ።"
    }
    override val exchangeRuleHeader = "ሕጊ ምቕያር"
    override val exchangeRuleTitle: (String, Int) -> String = { rate, taps -> "ዋጋ፡ 1 ሳንቲም GOAT = $rate • $taps ጠውቕ = 1 ሳንቲም" }
    override val exchangeRuleDetail: (String, String, String) -> String = { cur, minTap, maxTap ->
        "ቅድሚ ምውጻእካ ሳንቲም GOAT ናብ $cur ቀይር፣ ወይ $cur ናብ ሳንቲም GOATን Tap-Tap ($minTap–$maxTap)ን ቀይር። ብነጻን ብቕጽበትን ይፍጸም።"
    }
    override val withdrawalRuleHeader = "ሕጊ ምውጻእ"
    override val withdrawalRuleTitle: (String) -> String = { minAmt -> "ዝተሓተ ምውጻእ፡ $minAmt" }
    override val withdrawalRuleDetail: (String, String, String, String) -> String = { minAmt, coinsFmt, tapsFmt, cur ->
        "ዝተሓተ ምውጻእ $minAmt ($coinsFmt ሳንቲም GOAT / $tapsFmt ጠውቕ) እዩ። ቅድም ናብ $cur ቀይር እሞ ብTelebirr, CBE, Dashen Bank ወይ Coop ኣውጽእ።"
    }
    override val giftRuleHeader = "ሕጊ ዕድመን ህያብን"
    override val giftRuleTitle: (Int) -> String = { coins -> "ቦነስ ዕድመ፡ +$coins ሳንቲም GOAT (ሓደ ግዜ)" }
    override val giftRuleDetail: (Int) -> String = { coins ->
        "ሊንክ APKን ኮድ ዓዳሚኻን ኣካፍል። ዝዓደምካዮ ዓርክኻ ኮድካ ምስ ኣእተወ ስምካን ስልክኻን ይርኢ እሞ ኮድ ህያብ ይፈጥረልካ። ነቲ ኮድ ብቴሌግራም ምስ ሰደደልካ ኣብዚ ኣእቲኻ +$coins ሳንቲም GOAT ረኸብ።"
    }

    override val inviteShareCardTitle = "ኣዕሩኽ ዓድም & ሊንክ APK ኣካፍል"
    override val inviteShareCardSubtitle = "ኮድ ዓዳሚኻ ኣካፍል ብነፍሲ ወከፍ ዓርኪ +5 GOAT ሳንቲም ረኸብ"
    override val inviteBonusCoinsBadge: (Int) -> String = { coins -> "+$coins ሳንቲም" }
    override val personalInviterCodeLabel = "ናይ ብሕቲ ኮድ ዓዳሚኻ"
    override val encodedInviterSummary: (String, String) -> String = { name, phone -> "ተኻቲቱ፡ $name • $phone" }
    override val officialApkDownloadReadyNote = "ወግዓዊ ምውራድ GOAT APK • ምስ እተካፍል ይለኣኽ"
    override val copyCodeCta = "ኮድ ቅዳሕ"
    override val shareApkAndCodeCta = "APK & ኮድ ኣካፍል"
    override val copyApkAndCodeCta = "APK & ኮድ ቅዳሕ"
    override val apkSavedAndCodeCopiedToast = "GOAT.apk ኣብ Downloads ተዓቂቡ ኮድ ዓዳሚ እውን ተቐዲሑ!"
    override val purchaseWalletLabel = "ቦርሳ ዕድጊ"
    override val etbWalletRoleSubtitle = "ምውጻእን ምቕያርን"
    override val purchaseWalletSubtitle = "ብምምላእ ጥራይ • Tap-Tap & ደረጃታት"
    override val purchaseWalletRechargeOnlyNote = "ኩሉ ምምላእ ገንዘብ ንTap-Tap ከምኡውን VIP ደረጃታት ኣብ ቦርሳ ዕድጊ ይእከብ።"
    override fun insufficientPurchaseWalletError(availableFormatted: String) =
        "እኹል ቀሪ ቦርሳ ዕድጊ የለን ($availableFormatted)። በጃኻ ቦርሳ ዕድጊኻ ምላእ።"
    override fun insufficientPurchaseWalletForLevelError(neededFormatted: String, availableFormatted: String) =
        "እኹል ቀሪ ቦርሳ ዕድጊ የለን ($availableFormatted)። $neededFormatted የድሊ — በጃኻ ቦርሳ ዕድጊኻ ምላእ።"
    override val inviterCodeCopiedToast = "ኮድ ዓዳሚ ተቐዲሑ!"
    override val invitedBySomeoneTitle = "ብሰብ ተዓዲምካ? ህያብ ስደደሉ"
    override val invitedBySomeoneSubtitle = "ሓደ ግዜ ጥራይ፡ ስሙን ስልኩን ንምርኣይን 1 ኮድ ህያብ ንምፍጣርን ኮድ ዓዳሚ ኣእቱ።"
    override val giftOneTimeOnlyBadge = "1 ግዜ ጥራይ"
    override val giftOneTimeLockedNote = "ተዓጽዩ፡ ዝተዓደመ ሰብ ንዓዳሚኡ ኮድ ህያብ ክፈጥር ዝኽእል 1 ግዜ ጥራይ እዩ። ነዚ ኮድ ንዓዳሚኻ ስደደሉ።"
    override val inviterVerifiedBadge = "ዓዳሚ ተረጋጊጹ"
    override val inviterNameLabel: (String) -> String = { name -> "ስም ዓዳሚ፡ $name" }
    override val inviterPhoneLabel: (String) -> String = { phone -> "ስልኪ ዓዳሚ፡ $phone" }
    override val generatedGiftCodeHeader = "ንዓዳሚኻ ዝተፈጥረ ኮድ ህያብ"
    override val shareGiftCodeInstruction: (String, Int) -> String = { name, coins ->
        "ነዚ ኮድ ህያብ ን$name ብቴሌግራም ወይ ማሕበራዊ ሚድያ ስደደሉ፤ +$coins ሳንቲም GOAT ንኽረክብ!"
    }
    override val sendToInviterCta = "ንዓዳሚ ስደድ"
    override val pasteInviterCodeLabel = "ኮድ ዓዳሚ ኣእቱ (GOAT-INV-...)"
    override val verifyInviterGenerateGiftCta = "ዓዳሚ ኣረጋግጽ & ኮድ ህያብ ፍጠር"
    override val redeemGiftBoxTitle = "ሳንዱቕ ህያብ / ቦነስ"
    override val redeemGiftBoxSubtitle: (Int) -> String = { coins ->
        "ካብ ዝዓደምካዮ ዓርክኻ ብቴሌግራም ዝተላእከልካ ኮድ ህያብ ኣእቲኻ +$coins ሳንቲም GOAT ተቐበል።"
    }
    override val claimedGiftCountBadge: (Int) -> String = { count -> "$count ተቐቢልካ" }
    override val pasteGiftBonusCodeLabel = "ኮድ ቦነስ ህያብ ኣእቱ (GOAT-GIFT-...)"
    override val claimGiftBonusCta: (Int) -> String = { coins -> "+$coins ሳንቲም GOAT ተቐበል" }
    override val approveWithAdminCodeTitle = "ብናይ ሲስተም መረጋገጺ ኮድ ኣጽድቕ"
    override val approveCodeCta = "ኣጽድቕ"

    override val gamesTitle = "ጸወታታት GOAT"
    override val tasksHubTitle = "ዕማማትን ደረጃታትን"
    override val tabDailyTasks = "ዕለታዊ ዕማም"
    override val tabVipLevels = "ደረጃታት VIP"
    override val dailyCheckInTitle = "ዕለታዊ ምዝገባ"
    override val claimCta = "ተቐበል"
    override val claimedLabel = "ተቐቢልካ"
    override val dailyMissionsTitle = "ዕለታዊ ዕማማት"
    override val currentLevelLabel = "ናይ ሕጂ ደረጃ"
    override val unlockedBadge = "ተኸፊቱ"
    override val activeBadge = "ንጡፍ"
    override val lockedBadge = "ተዓጽዩ"
    override val buyLevelLocalCta: (String) -> String = { amount -> "ብ$amount ኣዕቢ" }
    override val coinOnlyPlatformRule = "ብገንዘብ ዓድኻ ጥራይ፡ ጀማሪ ደረጃ ብነጻ እዩ። ደረጃ 1–10 ብገንዘብ ዓድኻ ጥራይ ይግዛእ።"
    override val needMoreCoinsHint: (String) -> String = { currency -> "ተወሳኺ ገንዘብ የድልየካ? ኣብ ቦርሳ $currency ምላእ።" }

    override val leaderboardTitle = "ሰንጠረዥ ደረጃ"
    override val filterAllTime = "ኩሉ ግዜ"
    override val filterWeekly = "ሰሙናዊ"
    override val filterToday = "ሎሚ"
    override val yourRankLabel = "ደረጃኻ"

    override val buyTapTapTitle = "Tap-Tap ግዛእ"
    override val buyTapTapCta = "Tap-Tap ግዛእ"
    override val buyTapTapModalTitle = "ብገንዘብ ዓድኻ Tap-Tap ግዛእ"

    override val settingsTitle = "ምቅናዕ"
    override val profileSection = "ፕሮፋይል"
    override val saveCta = "ዓቅብ"
    override val languageSection = "ቋንቋ"
    override val languageDescription = "እትደልዮ ቋንቋ ምረጽ"
    override val appearanceSection = "ትርኢት"
    override val darkModeLabel = "ጸሊም ገጽ"
    override val soundFeedbackLabel = "ድምጺ ንክኪ ዋልታ"
    override val soundFeedbackSub = "ዋልታ ክትንክፍ ከለኻን ሳንቲም ክትረክብ ከለኻን ድምጺ"
    override val tapSoundToggleDesc: (Boolean) -> String = { enabled ->
        if (enabled) "ድምጺ ንክኪ ዋልታ ወሊዑ ኣሎ። ንምጥፋእ ጠውቕ።" else "ድምጺ ንክኪ ዋልታ ጠፊኡ ኣሎ። ንምውላዕ ጠውቕ።"
    }
    override val notificationsSection = "መፍለጢታት"
    override val allowNotificationsCta = "መፍለጢ ፍቐድ"
    override val appUpdatesSection = "ምዕባለ ኣፕ"
    override val checkUpdatesCta = "ሓድሽ ምዕባለ ፍተሽ"
    override val downloadUpdateApkCta = "ኣውርድን ጸዓንን"
    override val logoutCta = "ውጻእ"
    override val accountSecuritySectionTitle = "ድሕነት ኣካውንትን Passkeyን"
    override val devicePasskeyRecoveryTitle = "ምምላስ ብPasskey መሳርሒ"
    override val statusActiveLabel = "ንጡፍ"
    override val statusOffLabel = "ጥፉእ"
    override val changePasswordCta = "መሕለፊ ቃል ቀይር"

    override val authRegisterTitle = "ኣካውንት GOAT ፍጠር"
    override val authLoginTitle = "እንቋዕ ብደሓን መጻእካ"
    override val authTabRegister = "ተመዝገብ"
    override val authTabLogin = "እቶ"
    override val authRegisterCta = "ተመዝገብ"
    override val authLoginCta = "እቶ"
    override val authPhoneLabel = "ቁጽሪ ስልኪ"
    override val authPasswordLabel = "መሕለፊ ቃል"
    override val authConfirmPasswordLabel = "መሕለፊ ቃል ኣረጋግጽ"
    override val authRememberMeLabel = "ዘክረኒ"
    override val authForgotPasswordCta = "መሕለፊ ቃል ረሲዕካ?"
    override val authSwitchToLoginPrompt = "ኣካውንት ኣለካ? እቶ"
    override val authSwitchToRegisterPrompt = "ሓድሽ ተጠቃሚ? ኣካውንት ፍጠር"
    override val understoodCta = "ተረዲኡኒ"
    override val createAccountCta = "ኣካውንት ፍጠር"

    override val rechargeNowTab = "ሕጂ ምላእ"
    override val withdrawNowTab = "ሕጂ ኣውጽእ"
    override val walletSubTabPending = "ኣብ ምጽባይ"
    override val walletSubTabHistory = "ታሪኽ"
    override val noPendingRechargesTitle = "ኣብ ምጽባይ ዘሎ ምምላእ የለን"
    override val noPendingRechargesSub = "ናይ ሲስተም መረጋገጺ ኮድ ዝጽበ ምምላእ ኩሉ ኣብዚ ይርአ።"
    override val noRechargeHistoryTitle = "ታሪኽ ምምላእ የለን"
    override val noRechargeHistorySub = "ኩሉ ዝሰደድካዮን ዝጸደቐን ምምላእ ኣብዚ ገጽ ጥራይ ይዝርዘር።"
    override val noPendingWithdrawalsTitle = "ኣብ ምጽባይ ዘሎ ምውጻእ የለን"
    override val noPendingWithdrawalsSub = "መረጋገጺ ግብሪ ወይ ናይ ሲስተም መረጋገጺ ኮድ ዝጽበ ምውጻእ ኣብዚ ይርአ።"
    override val noWithdrawalHistoryTitle = "ታሪኽ ምውጻእ የለን"
    override val noWithdrawalHistorySub = "ኩሉ ዝሰደድካዮን ዝጸደቐን ምውጻእ ኣብዚ ገጽ ጥራይ ይዝርዘር።"
}

object SomaliStrings : AppStrings by EnglishStrings {
    override val tagline = "Taabo • Kasbo Qadaadiic • La Bax"

    override val navTap = "Taabo"
    override val navGames = "Ciyaaro"
    override val navTasks = "Hawlo"
    override val navWallet = "Boorso"
    override val navLeaderboard = "Kala Sarrayn"
    override val navSettings = "Dejinta"
    override val backContentDesc = "Dib u noqo"

    override val coinBalance = "Hadhaaga Qadaadiicda"
    override val currencyWalletLabel = "Boorsada Lacagta"
    override val coinsUnit = "Qadaadiic"
    override val coinSingular = "Qadaadiic"
    override val tapsRuleBadge: (Int) -> String = { coinsPer50 -> "200 Taabasho = $coinsPer50 Qadaadiic" }
    override val tapToEarnHint = "TAABO SI AAD U KASBATO GOAT"
    override val tapsToNextCoin: (Int) -> String = { rem -> "$rem taabasho ayaa ka hadhay" }
    override val coinEarnedBanner: (Int) -> String = { c -> "+$c Qadaadiic ayaad heshay!" }
    override val todayTapsLabel = "Taabashada Maanta"
    override val lifetimeCoinsLabel = "Wadarta Qadaadiicda"
    override val dailyGoalLabel = "Yoolka Maalinlaha"
    override val conversionRateNote: (String) -> String = { rate -> "1 GOAT Coin = $rate" }
    override val levelBadgeShort: (Int) -> String = { lv -> if (lv == 0) "Bilow" else "GOAT $lv" }

    override val countryRegionSection = "Waddanka & Lacagta"
    override val selectCountryTitle = "Dooro Waddanka & Lacagta"
    override val localCountryMethodsTab: (String) -> String = { country -> "Bangiyada $country" }
    override val universalMethodsTab = "Hababka Caalamiga ah"

    override val walletTitle = "Boorsada GOAT"
    override val walletTabRecharge = "Ku Shub"
    override val walletTabTransfer = "Dir"
    override val walletTabExchange = "Sarif"
    override val walletTabWithdraw = "La Bax"
    override val walletTabGift = "Hadiyad"
    override val transferMoneyTitle = "Xawaaladda Qadaadiicda VIP"
    override val transferSendMoneyTab = "Dir Qadaadiic"
    override val transferReceiveMoneyTab = "Hel"
    override val transferHistoryTab = "Taariikh"
    override val transferGenerateCodeCta = "Samee Koodka Dirista"
    override val transferReceiveMoneyCta = "Hel Qadaadiic"
    override val transferStatusPending = "Sugaya"
    override val transferStatusReceived = "La Helay"
    override val transferStatusExpired = "Dhacay"
    override val transferStatusRefunded = "La Celiyay"
    override val transferImportantWarningTitle = "Digniin Muhiim ah oo Xawaaladda"
    override val transferImportantWarningBody = "Hubi lambarka taleefanka diiwaangashan ee qaataha iyo qaddarka lacagta ka hor intaadan koodka samayn. Haddii lambarka ama qaddarku khaldan yahay, ama aan lagu qaadan 24 saac gudahood, koodku wuu dhacayaa lacagtuna way lumi doontaa."
    override val transferConfirmDialogTitle = "Xaqiiji Lambarka & Qaddarka"
    override val transferConfirmGenerateCta = "Xaqiiji & Samee"
    override val transferReceiveWarningTitle = "Digniinta Lambarka & 24 Saac"
    override val availableCoinsLabel = "Qadaadiicda Diyaarka ah"
    override val availableCashLabel: (String) -> String = { cur -> "Boorsada $cur" }
    override val savedAccountsTitle = "Koontooyinka Kaydsan"
    override val selectWithdrawMethodTitle: (String) -> String = { cur -> "Ka La Bax $cur Bangi" }
    override val selectRechargeMethodTitle: (String) -> String = { cur -> "Ku Shub $cur Boorsadaada" }
    override val withdrawMustExchangeBanner: (String) -> String = { cur -> "Lacag la bixidda waxaa laga bixiyaa Boorsada $cur oo keliya. U sarif qadaadiicda ↔ $cur marka hore." }
    override val rechargeMustExchangeBanner: (String) -> String = { cur -> "$cur kasta oo lagu shubo wuxuu ku ururaa Boorsada Iibsiga — waxaa loo isticmaalaa Tap-Tap iyo Heerarka VIP oo keliya." }
    override val goToExchangeCta = "Hadda Sarif"
    override val walletHistoryTitle = "Taariikhda Boorsada"
    override val noHistoryYet = "Weli wax dhaqdhaqaaq ah ma jiro"
    override val viewHistoryCta = "Taariikh"
    override val backToWalletCta = "Boorso"
    override val comingSoonBadge = "Dhawaan imanaya"
    override val availableNowBadge = "Hadda Diyaar"
    override val exchangeTitle = "Sarifka Lacagta GOAT"
    override val sellCoinsMode: (String) -> String = { cur -> "Qadaadiic → $cur" }
    override val buyCoinsMode: (String) -> String = { cur -> "$cur → Qadaadiic" }
    override val amountToConvertLabel = "Qaddarka la Sarifayo"
    override val youReceivePreviewLabel = "Waxaad Heli Doontaa"
    override val executeExchangeCta = "Hadda Sarif"
    override val confirmWithdrawalCta = "Codso Lacag La Bixitaan"
    override val cancelCta = "Jooji"
    override val doneCta = "Dhammaaday"
    override val txTypeRecharge = "Ku Shubid"
    override val txTypeWithdrawal = "La Bixitaan"
    override val txTypeGiftBonus = "Gunnada Hadiyadda Casuumaadda"

    override val rechargeRuleHeader = "Xeerka Ku Shubidda"
    override val duplicateTransactionRefError = "Koodkan FT / Transaction ID horay ayaa loo isticmaalay. Kood kasta oo FT ah hal mar kaliya ayaa la isticmaali karaa."
    override val rechargeRuleTitle: (String) -> String = { minAmt -> "Ku Shubidda Ugu Yar: $minAmt" }
    override val rechargeRuleDetail: (String, Int) -> String = { minAmt, coins ->
        "Ku shubidda ugu yar waa $minAmt (qiimaha $coins GOAT Coins) iyadoo loo marayo CBE. Kala xiriir Adeegga Macaamiisha Telegram, geli FT Code iyo rasiidka, kuna ansixi System Verification Code."
    }
    override val exchangeRuleHeader = "Xeerka Sarifka"
    override val exchangeRuleTitle: (String, Int) -> String = { rate, taps -> "Qiimaha: 1 GOAT Coin = $rate • $taps Taabasho = 1 Coin" }
    override val exchangeRuleDetail: (String, String, String) -> String = { cur, minTap, maxTap ->
        "U sarif qadaadiicda GOAT lacagta $cur ka hor intaadan la bixin, ama $cur ku beddelo Qadaadiic iyo Tap-Tap ($minTap–$maxTap). Sarifku waa degdeg bilaa khidmad ah."
    }
    override val withdrawalRuleHeader = "Xeerka Lacag La Bixidda"
    override val withdrawalRuleTitle: (String) -> String = { minAmt -> "La Bixidda Ugu Yar: $minAmt" }
    override val withdrawalRuleDetail: (String, String, String, String) -> String = { minAmt, coinsFmt, tapsFmt, cur ->
        "La bixidda ugu yar waa $minAmt ($coinsFmt GOAT Coins / $tapsFmt Taabasho). Marka hore u sarif $cur, kadibna kala bax Telebirr, CBE, Dashen Bank, ama Coop."
    }
    override val giftRuleHeader = "Xeerka Casuumaadda & Hadiyadda"
    override val giftRuleTitle: (Int) -> String = { coins -> "Gunnada Casuumaadda: +$coins GOAT Coins (Hal Mar)" }
    override val giftRuleDetail: (Int) -> String = { coins ->
        "La wadaag linkiga APK iyo Koodkaaga Casuumaadda. Marka saaxiibkaa geliyo koodkaaga wuxuu arkaa Magacaaga iyo Taleefankaaga wuxuuna kuu sameeyaa Kood Hadiyad ah. Koodkaas oo Telegram laguugu soo diray halkan geli si aad u hesho +$coins GOAT Coins."
    }

    override val inviteShareCardTitle = "Casuun Saaxiibo & La Wadaag APK"
    override val inviteShareCardSubtitle = "La wadaag Koodkaaga Casuumaadda oo kasbo +5 GOAT Coins saaxiibkiiba"
    override val inviteBonusCoinsBadge: (Int) -> String = { coins -> "+$coins Qadaadiic" }
    override val personalInviterCodeLabel = "KOODKAAGA CASUUMAADDA"
    override val encodedInviterSummary: (String, String) -> String = { name, phone -> "Ku jira: $name • $phone" }
    override val officialApkDownloadReadyNote = "Soo Dejinta Rasmiga ah ee GOAT APK • Way la socotaa wadaagga"
    override val copyCodeCta = "Koobi Koodka"
    override val shareApkAndCodeCta = "Wadaag APK & Koodka"
    override val copyApkAndCodeCta = "Koobi APK & Koodka"
    override val apkSavedAndCodeCopiedToast = "GOAT.apk waxaa lagu kaydiyay Downloads & Koodka waa la koobiyay!"
    override val purchaseWalletLabel = "Boorsada Iibsiga"
    override val etbWalletRoleSubtitle = "La Bax & Sarif"
    override val purchaseWalletSubtitle = "Ku-shubid kaliya • Tap-Tap & Heerarka"
    override val purchaseWalletRechargeOnlyNote = "Ku-shubid kasta waxay ku ururtaa Boorsada Iibsiga ee Tap-Tap & Heerarka VIP."
    override fun insufficientPurchaseWalletError(availableFormatted: String) =
        "Haraaga Boorsada Iibsiga kuma filna ($availableFormatted). Fadlan ku shub Boorsada Iibsiga."
    override fun insufficientPurchaseWalletForLevelError(neededFormatted: String, availableFormatted: String) =
        "Haraaga Boorsada Iibsiga kuma filna ($availableFormatted). Waxaa loo baahan yahay $neededFormatted — fadlan ku shub Boorsada Iibsiga."
    override val inviterCodeCopiedToast = "Koodka Casuumaadda waa la koobiyay!"
    override val invitedBySomeoneTitle = "Qof Ma Ku Casuumay? U Dir Hadiyad"
    override val invitedBySomeoneSubtitle = "Hal mar kaliya: Geli Koodkooda Casuumaadda si aad u abuurto 1 Kood Hadiyad ah oo aad u dirto."
    override val giftOneTimeOnlyBadge = "Hal Mar Kaliya"
    override val giftOneTimeLockedNote = "Waa la xidhay: Qofka la casuumay wuxuu abuuri karaa 1 Kood Hadiyad ah kaliya. U dir koodkan qofkii ku casuumay."
    override val inviterVerifiedBadge = "CASUUMAHA WAA LA XAQIIJIYAY"
    override val inviterNameLabel: (String) -> String = { name -> "Magaca Casuumaha: $name" }
    override val inviterPhoneLabel: (String) -> String = { phone -> "Taleefanka Casuumaha: $phone" }
    override val generatedGiftCodeHeader = "KOODKA HADIYADDA EE CASUUMAHAAGA"
    override val shareGiftCodeInstruction: (String, Int) -> String = { name, coins ->
        "U dir Koodkan Hadiyadda $name adigoo adeegsanaya Telegram ama baraha bulshada si uu u helo +$coins GOAT Coins!"
    }
    override val sendToInviterCta = "U Dir Casuumaha"
    override val pasteInviterCodeLabel = "Geli Koodka Casuumaadda (GOAT-INV-...)"
    override val verifyInviterGenerateGiftCta = "Xaqiiji Casuumaha & Abuur Kood Hadiyad"
    override val redeemGiftBoxTitle = "Sanduuqa Hadiyadda / Gunnada"
    override val redeemGiftBoxSubtitle: (Int) -> String = { coins ->
        "Geli Koodka Hadiyadda ee uu saaxiibkaa kuugu soo diray Telegram si aad u hesho +$coins GOAT Coins (hal mar qofkiiba)."
    }
    override val claimedGiftCountBadge: (Int) -> String = { count -> "$count La Qaatay" }
    override val pasteGiftBonusCodeLabel = "Geli Koodka Hadiyadda (GOAT-GIFT-...)"
    override val claimGiftBonusCta: (Int) -> String = { coins -> "Qaado +$coins GOAT Coins" }
    override val approveWithAdminCodeTitle = "Ku Ansixi System Verification Code"
    override val approveCodeCta = "Ansixi"

    override val gamesTitle = "Ciyaaraha GOAT"
    override val tasksHubTitle = "Hawlaha & Heerarka"
    override val tabDailyTasks = "Hawlaha Maanta"
    override val tabVipLevels = "Heerarka VIP"
    override val dailyCheckInTitle = "Isdiiwaangelinta Maanta"
    override val claimCta = "Qaado"
    override val claimedLabel = "La Qaatay"
    override val dailyMissionsTitle = "Hawlaha Maalinlaha"
    override val currentLevelLabel = "Heerka Hadda"
    override val unlockedBadge = "Furan"
    override val activeBadge = "Shaqaynaya"
    override val lockedBadge = "Xidhan"
    override val buyLevelLocalCta: (String) -> String = { amount -> "Ku Iibso $amount" }
    override val coinOnlyPlatformRule = "Lacagta Maxalliga ah Kaliya: Heerka Bilowga waa bilaash. Heerarka 1–10 waxaa lagu iibsadaa lacagta maxalliga ah oo kaliya."
    override val needMoreCoinsHint: (String) -> String = { currency -> "Lacag dheeraad ah ma u baahan tahay? Ku shub $currency boorsada." }

    override val leaderboardTitle = "Kala Sarraynta"
    override val filterAllTime = "Weligii"
    override val filterWeekly = "Toddobaadkan"
    override val filterToday = "Maanta"
    override val yourRankLabel = "Darajadaada"

    override val buyTapTapTitle = "Iibso Tap-Tap"
    override val buyTapTapCta = "Iibso Tap-Tap"
    override val buyTapTapModalTitle = "Iibso Tap-Tap"

    override val settingsTitle = "Dejinta"
    override val profileSection = "Xogta Shaqsiga"
    override val saveCta = "Kaydi"
    override val languageSection = "Luqadda"
    override val languageDescription = "Dooro luqadda aad rabto"
    override val appearanceSection = "Muuqaalka"
    override val darkModeLabel = "Habka Madow"
    override val soundFeedbackLabel = "Codka Taabashada Gaashaanka"
    override val soundFeedbackSub = "Codka gaashaanka iyo qadaadiicda mar kasta oo la taabto"
    override val tapSoundToggleDesc: (Boolean) -> String = { enabled ->
        if (enabled) "Codka taabashada wuu shidan yahay. Taabo si aad u aamusiso." else "Codka taabashada wuu dansan yahay. Taabo si aad u shiddo."
    }
    override val notificationsSection = "Ogeysiisyada"
    override val allowNotificationsCta = "Oggolow Ogeysiisyada"
    override val appUpdatesSection = "Cusboonaysiinta App-ka"
    override val checkUpdatesCta = "Hubi Cusboonaysiinta"
    override val downloadUpdateApkCta = "Soo Deji & Rakib"
    override val logoutCta = "Ka Bax"
    override val accountSecuritySectionTitle = "Amniga Koontada & Passkey"
    override val devicePasskeyRecoveryTitle = "Soo Celinta Passkey-ga Qalabka"
    override val statusActiveLabel = "Shaqaynaya"
    override val statusOffLabel = "Damsan"
    override val changePasswordCta = "Beddel Eraysirka"

    override val authRegisterTitle = "Samee Koontada GOAT"
    override val authLoginTitle = "Ku Soo Dhawoow GOAT"
    override val authTabRegister = "Isdiiwaangeli"
    override val authTabLogin = "Gal"
    override val authRegisterCta = "Isdiiwaangeli"
    override val authLoginCta = "Gal"
    override val authPhoneLabel = "Lambarka Taleefanka"
    override val authPasswordLabel = "Eraysirka"
    override val authConfirmPasswordLabel = "Xaqiiji Eraysirka"
    override val authRememberMeLabel = "I xasuuso"
    override val authForgotPasswordCta = "Eraysirka ma ilowday?"
    override val authSwitchToLoginPrompt = "Koonto ma leedahay? Gal"
    override val authSwitchToRegisterPrompt = "Isticmaale cusub? Samee koonto"
    override val understoodCta = "Waan fahmay"
    override val createAccountCta = "Samee Koonto"

    override val rechargeNowTab = "Ku Shub Hadda"
    override val withdrawNowTab = "La Bax Hadda"
    override val walletSubTabPending = "Sugaya"
    override val walletSubTabHistory = "Taariikh"
    override val noPendingRechargesTitle = "Ku Shubid Sugaysa Ma Jirto"
    override val noPendingRechargesSub = "Ku shubid kasta oo sugaysa System Verification Code waxay ka muuqan doontaa halkan."
    override val noRechargeHistoryTitle = "Taariikh Ku Shubid Ma Jirto"
    override val noRechargeHistorySub = "Dhammaan ku shubiddaada waxaa lagu qori doonaa boggan gudihiisa kaliya."
    override val noPendingWithdrawalsTitle = "La Bixitaan Sugaya Ma Jiro"
    override val noPendingWithdrawalsSub = "La bixitaan kasta oo sugaya caddaynta canshuurta ama System Verification Code halkan ayuu ka muuqan doonaa."
    override val noWithdrawalHistoryTitle = "Taariikh La Bixitaan Ma Jirto"
    override val noWithdrawalHistorySub = "Dhammaan la bixitaankaaga waxaa lagu qori doonaa boggan gudihiisa kaliya."
}
