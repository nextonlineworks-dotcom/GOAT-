package com.example.localization

/**
 * Detailed global localizations (Arabic, French, Swahili)
 * covering Navigation, Tap Arena, Wallet (Recharge, Exchange, Withdraw, Gift & Rules),
 * Games, Tasks/Levels, Leaderboard, Auth, and Settings.
 */
object ArabicStrings : AppStrings by EnglishStrings {
    override val tagline = "انقر • اربح العملات • اسحب"

    override val navTap = "انقر"
    override val navGames = "ألعاب"
    override val navTasks = "المهام"
    override val navWallet = "المحفظة"
    override val navLeaderboard = "المتصدرين"
    override val navSettings = "الإعدادات"
    override val backContentDesc = "رجوع"

    override val coinBalance = "رصيد العملات"
    override val currencyWalletLabel = "محفظة النقد"
    override val coinsUnit = "عملة"
    override val coinSingular = "عملة"
    override val tapsRuleBadge: (Int) -> String = { coinsPer50 -> "200 نقرة = $coinsPer50 عملات" }
    override val tapToEarnHint = "انقر لربح عملات GOAT"
    override val tapsToNextCoin: (Int) -> String = { rem -> "متبقي $rem نقرة للعملة التالية" }
    override val coinEarnedBanner: (Int) -> String = { c -> "+$c عملة جديدة!" }
    override val todayTapsLabel = "نقرات اليوم"
    override val lifetimeCoinsLabel = "إجمالي العملات"
    override val dailyGoalLabel = "الهدف اليومي"
    override val conversionRateNote: (String) -> String = { rate -> "1 عملة GOAT = $rate" }
    override val levelBadgeShort: (Int) -> String = { lv -> if (lv == 0) "مبتدئ" else "GOAT $lv" }

    override val countryRegionSection = "الدولة والعملة المحلية"
    override val selectCountryTitle = "اختر الدولة والعملة"
    override val localCountryMethodsTab: (String) -> String = { country -> "بنوك $country" }
    override val universalMethodsTab = "طرق الدفع العالمية"

    override val walletTitle = "محفظة GOAT"
    override val walletTabRecharge = "شحن"
    override val walletTabTransfer = "إرسال"
    override val walletTabExchange = "تحويل"
    override val walletTabWithdraw = "سحب"
    override val walletTabGift = "هدية"
    override val transferMoneyTitle = "تحويل عملات VIP"
    override val transferSendMoneyTab = "إرسال عملات"
    override val transferReceiveMoneyTab = "استلام"
    override val transferHistoryTab = "السجل"
    override val transferGenerateCodeCta = "إنشاء رمز التحويل"
    override val transferReceiveMoneyCta = "استلام العملات"
    override val transferStatusPending = "قيد الانتظار"
    override val transferStatusReceived = "تم الاستلام"
    override val transferStatusExpired = "منتهي الصلاحية"
    override val transferStatusRefunded = "تم الاسترداد"
    override val transferImportantWarningTitle = "تحذير هام للتحويل"
    override val transferImportantWarningBody = "تحقق جيداً من رقم الهاتف المسجل للمستلم والمبلغ الصحيح قبل إنشاء الرمز. إذا أدخلت رقماً أو مبلغاً خاطئاً، أو لم يستلم المستلم المبلغ خلال 24 ساعة، ستنتهي صلاحية الرمز وسيضيع المبلغ."
    override val transferConfirmDialogTitle = "تأكيد رقم الهاتف والمبلغ"
    override val transferConfirmGenerateCta = "تأكيد وإنشاء"
    override val transferReceiveWarningTitle = "تحذير الهاتف ومدة 24 ساعة"
    override val availableCoinsLabel = "العملات المتاحة"
    override val availableCashLabel: (String) -> String = { cur -> "محفظة $cur" }
    override val savedAccountsTitle = "الحسابات المحفوظة"
    override val selectWithdrawMethodTitle: (String) -> String = { cur -> "سحب $cur إلى البنك" }
    override val selectRechargeMethodTitle: (String) -> String = { cur -> "شحن $cur إلى محفظتك" }
    override val withdrawMustExchangeBanner: (String) -> String = { cur -> "تُدفع عمليات السحب من محفظة $cur فقط. يمكنك تحويل عملات GOAT ↔ $cur في أي وقت قبل السحب." }
    override val rechargeMustExchangeBanner: (String) -> String = { cur -> "يتراكم كل رصيد شحن $cur في محفظة الشراء — وتُستخدم حصرياً لشراء Tap-Tap ومستويات VIP." }
    override val goToExchangeCta = "تحويل الآن"
    override val walletHistoryTitle = "سجل المعاملات"
    override val noHistoryYet = "لا توجد معاملات بعد"
    override val viewHistoryCta = "السجل"
    override val backToWalletCta = "المحفظة"
    override val comingSoonBadge = "قريباً"
    override val availableNowBadge = "متاح الآن"
    override val exchangeTitle = "صرف عملات GOAT"
    override val sellCoinsMode: (String) -> String = { cur -> "عملات → $cur" }
    override val buyCoinsMode: (String) -> String = { cur -> "$cur → عملات" }
    override val amountToConvertLabel = "المبلغ المراد تحويله"
    override val youReceivePreviewLabel = "ستحصل على"
    override val executeExchangeCta = "تحويل الآن"
    override val confirmWithdrawalCta = "طلب سحب"
    override val cancelCta = "إلغاء"
    override val doneCta = "تم"
    override val txTypeRecharge = "شحن رصيد"
    override val txTypeWithdrawal = "سحب رصيد"
    override val txTypeGiftBonus = "مكافأة هدية الدعوة"

    override val rechargeRuleHeader = "قاعدة الشحن"
    override val duplicateTransactionRefError = "تم استخدام رمز FT / رقم المعاملة هذا مسبقاً. يمكن استخدام كل رمز FT أو رقم معاملة مرة واحدة فقط."
    override val rechargeRuleTitle: (String) -> String = { minAmt -> "الحد الأدنى للشحن: $minAmt" }
    override val rechargeRuleDetail: (String, Int) -> String = { minAmt, coins ->
        "الحد الأدنى للإيداع هو $minAmt (بقيمة $coins عملة GOAT) عبر CBE. تواصل مع خدمة العملاء على تيليجرام للحصول على الحساب، ارفع رمز FT والإيصال، واعتمد عبر رمز التحقق من النظام."
    }
    override val exchangeRuleHeader = "قاعدة التحويل"
    override val exchangeRuleTitle: (String, Int) -> String = { rate, taps -> "السعر: 1 عملة GOAT = $rate • $taps نقرة = 1 عملة" }
    override val exchangeRuleDetail: (String, String, String) -> String = { cur, minTap, maxTap ->
        "حوّل عملات GOAT إلى $cur قبل السحب، أو بدّل $cur المشحون إلى عملات GOAT وحزم Tap-Tap ($minTap–$maxTap). التحويل فوري بدون رسوم."
    }
    override val withdrawalRuleHeader = "قاعدة السحب"
    override val withdrawalRuleTitle: (String) -> String = { minAmt -> "الحد الأدنى للسحب: $minAmt" }
    override val withdrawalRuleDetail: (String, String, String, String) -> String = { minAmt, coinsFmt, tapsFmt, cur ->
        "الحد الأدنى للسحب هو $minAmt ($coinsFmt عملة GOAT / $tapsFmt نقرة). حوّل العملات إلى $cur أولاً ثم اسحب عبر Telebirr أو CBE أو Dashen Bank أو Coop."
    }
    override val giftRuleHeader = "قاعدة الدعوة ومكافأة الهدية"
    override val giftRuleTitle: (Int) -> String = { coins -> "مكافأة الدعوة: +$coins عملات GOAT (مرة واحدة)" }
    override val giftRuleDetail: (Int) -> String = { coins ->
        "شارك رابط تحميل التطبيق ورمز الدعوة الخاص بك. عندما يدخل صديقك رمزك يظهر له اسمك وهاتفك ويُنشئ لك رمز هدية فريد. يرسل لك الرمز عبر تيليجرام لتسترد +$coins عملات GOAT مرة واحدة لكل صديق."
    }

    override val inviteShareCardTitle = "ادعُ أصدقاءك وشارك رابط APK"
    override val inviteShareCardSubtitle = "شارك رمز الدعوة الخاص بك واربح +5 عملات GOAT لكل صديق"
    override val inviteBonusCoinsBadge: (Int) -> String = { coins -> "+$coins عملات" }
    override val personalInviterCodeLabel = "رمز الدعوة الشخصي الخاص بك"
    override val encodedInviterSummary: (String, String) -> String = { name, phone -> "البيانات: $name • $phone" }
    override val officialApkDownloadReadyNote = "تحميل GOAT APK الرسمي • يُرفق تلقائياً عند المشاركة"
    override val copyCodeCta = "نسخ الرمز"
    override val shareApkAndCodeCta = "مشاركة APK والرمز"
    override val copyApkAndCodeCta = "نسخ APK والرمز"
    override val apkSavedAndCodeCopiedToast = "تم حفظ GOAT.apk في التنزيلات ونسخ رمز الدعوة!"
    override val purchaseWalletLabel = "محفظة الشراء"
    override val etbWalletRoleSubtitle = "للسحب والصرف"
    override val purchaseWalletSubtitle = "بالشحن فقط • Tap-Tap والمستويات"
    override val purchaseWalletRechargeOnlyNote = "تتراكم جميع عمليات الشحن في محفظة الشراء لشراء Tap-Tap ومستويات VIP."
    override fun insufficientPurchaseWalletError(availableFormatted: String) =
        "رصيد محفظة الشراء غير كافٍ ($availableFormatted). يرجى شحن محفظة الشراء."
    override fun insufficientPurchaseWalletForLevelError(neededFormatted: String, availableFormatted: String) =
        "رصيد محفظة الشراء غير كافٍ ($availableFormatted). المطلوب $neededFormatted — يرجى شحن محفظة الشراء."
    override val inviterCodeCopiedToast = "تم نسخ رمز الدعوة!"
    override val invitedBySomeoneTitle = "دعاك صديق؟ أرسل له هدية"
    override val invitedBySomeoneSubtitle = "مرة واحدة فقط: أدخل رمز الدعوة لرؤية اسمه وهاتفه وإنشاء رمز هدية واحد لإرساله إليه."
    override val giftOneTimeOnlyBadge = "مرة واحدة فقط"
    override val giftOneTimeLockedNote = "مقفل: يمكن للشخص المدعو إنشاء رمز هدية مرة واحدة فقط لإرساله إلى الداعي."
    override val inviterVerifiedBadge = "تم التحقق من الداعي"
    override val inviterNameLabel: (String) -> String = { name -> "اسم الداعي: $name" }
    override val inviterPhoneLabel: (String) -> String = { phone -> "هاتف الداعي: $phone" }
    override val generatedGiftCodeHeader = "رمز الهدية المُنشأ لداعيك"
    override val shareGiftCodeInstruction: (String, Int) -> String = { name, coins ->
        "أرسل رمز الهدية هذا إلى $name عبر تيليجرام أو أي تطبيق تواصل ليحصل على +$coins عملات GOAT!"
    }
    override val sendToInviterCta = "إرسال إلى الداعي"
    override val pasteInviterCodeLabel = "الصق رمز الدعوة (GOAT-INV-...)"
    override val verifyInviterGenerateGiftCta = "تحقق من الداعي وأنشئ رمز الهدية"
    override val redeemGiftBoxTitle = "صندوق الهدية / المكافأة"
    override val redeemGiftBoxSubtitle: (Int) -> String = { coins ->
        "أدخل رمز الهدية الذي أرسله لك صديقك عبر تيليجرام للحصول على +$coins عملات GOAT (مرة واحدة لكل صديق)."
    }
    override val claimedGiftCountBadge: (Int) -> String = { count -> "تم استلام $count" }
    override val pasteGiftBonusCodeLabel = "الصق رمز مكافأة الهدية (GOAT-GIFT-...)"
    override val claimGiftBonusCta: (Int) -> String = { coins -> "احصل على +$coins عملات GOAT" }
    override val approveWithAdminCodeTitle = "اعتماد برمز التحقق من النظام"
    override val approveCodeCta = "اعتماد"

    override val gamesTitle = "ألعاب GOAT"
    override val tasksHubTitle = "المهام والمستويات"
    override val tabDailyTasks = "المهام اليومية"
    override val tabVipLevels = "مستويات VIP"
    override val dailyCheckInTitle = "تسجيل الدخول اليومي"
    override val claimCta = "استلام"
    override val claimedLabel = "تم الاستلام"
    override val dailyMissionsTitle = "المهام اليومية"
    override val currentLevelLabel = "المستوى الحالي"
    override val unlockedBadge = "مفتوح"
    override val activeBadge = "نشط"
    override val lockedBadge = "مقفل"
    override val buyLevelLocalCta: (String) -> String = { amount -> "ترقية مقابل $amount" }
    override val coinOnlyPlatformRule = "بالعملة المحلية فقط: المستوى المبتدئ مجاني، والمستويات 1–10 تُشترى بالعملة المحلية فقط."
    override val needMoreCoinsHint: (String) -> String = { currency -> "تحتاج رصيداً إضافياً؟ قم بشحن $currency في المحفظة." }

    override val leaderboardTitle = "قائمة المتصدرين"
    override val filterAllTime = "الكل"
    override val filterWeekly = "أسبوعي"
    override val filterToday = "اليوم"
    override val yourRankLabel = "ترتيبك"

    override val buyTapTapTitle = "شراء Tap-Tap"
    override val buyTapTapCta = "شراء Tap-Tap"
    override val buyTapTapModalTitle = "شراء حزمة Tap-Tap"

    override val settingsTitle = "الإعدادات"
    override val profileSection = "الملف الشخصي"
    override val saveCta = "حفظ"
    override val languageSection = "اللغة"
    override val languageDescription = "اختر لغة التطبيق المفضلة"
    override val appearanceSection = "المظهر"
    override val darkModeLabel = "الوضع الداكن"
    override val soundFeedbackLabel = "صوت النقر على الدرع"
    override val soundFeedbackSub = "صوت نقر ذهبي ورنين العملة عند كل نقرة"
    override val tapSoundToggleDesc: (Boolean) -> String = { enabled ->
        if (enabled) "صوت النقر مفعّل. انقر لكتم الصوت." else "صوت النقر مكتوم. انقر للتشغيل."
    }
    override val notificationsSection = "الإشعارات"
    override val allowNotificationsCta = "السماح بالإشعارات"
    override val appUpdatesSection = "تحديثات التطبيق"
    override val checkUpdatesCta = "التحقق من التحديثات"
    override val downloadUpdateApkCta = "تنزيل وتثبيت التحديث"
    override val logoutCta = "تسجيل الخروج"
    override val accountSecuritySectionTitle = "أمان الحساب ومفتاح المرور"
    override val devicePasskeyRecoveryTitle = "استرداد بمفتاح الجهاز (Passkey)"
    override val statusActiveLabel = "مفعّل"
    override val statusOffLabel = "متوقف"
    override val changePasswordCta = "تغيير كلمة المرور"

    override val authRegisterTitle = "إنشاء حساب GOAT"
    override val authLoginTitle = "مرحباً بعودتك إلى GOAT"
    override val authTabRegister = "إنشاء حساب"
    override val authTabLogin = "تسجيل الدخول"
    override val authRegisterCta = "إنشاء حساب"
    override val authLoginCta = "تسجيل الدخول"
    override val authPhoneLabel = "رقم الهاتف"
    override val authPasswordLabel = "كلمة المرور"
    override val authConfirmPasswordLabel = "تأكيد كلمة المرور"
    override val authRememberMeLabel = "تذكرني"
    override val authForgotPasswordCta = "نسيت كلمة المرور؟"
    override val authSwitchToLoginPrompt = "لديك حساب بالفعل؟ تسجيل الدخول"
    override val authSwitchToRegisterPrompt = "مستخدم جديد؟ إنشاء حساب"
    override val understoodCta = "مفهوم"
    override val createAccountCta = "إنشاء حساب"

    override val rechargeNowTab = "اشحن الآن"
    override val withdrawNowTab = "اسحب الآن"
    override val walletSubTabPending = "قيد الانتظار"
    override val walletSubTabHistory = "السجل"
    override val noPendingRechargesTitle = "لا توجد عمليات شحن معلقة"
    override val noPendingRechargesSub = "ستظهر هنا أي عملية شحن بانتظار رمز التحقق من النظام."
    override val noRechargeHistoryTitle = "لا يوجد سجل شحن بعد"
    override val noRechargeHistorySub = "سيتم عرض جميع عمليات الشحن الخاصة بك داخل هذه الصفحة فقط."
    override val noPendingWithdrawalsTitle = "لا توجد عمليات سحب معلقة"
    override val noPendingWithdrawalsSub = "ستظهر هنا أي عملية سحب بانتظار إثبات الضريبة أو رمز التحقق من النظام."
    override val noWithdrawalHistoryTitle = "لا يوجد سجل سحب بعد"
    override val noWithdrawalHistorySub = "سيتم عرض جميع عمليات السحب الخاصة بك داخل هذه الصفحة فقط."
}

object FrenchStrings : AppStrings by EnglishStrings {
    override val tagline = "Tapez • Gagnez • Retirez"

    override val navTap = "Taper"
    override val navGames = "Jeux"
    override val navTasks = "Tâches"
    override val navWallet = "Portefeuille"
    override val navLeaderboard = "Classement"
    override val navSettings = "Paramètres"
    override val backContentDesc = "Retour"

    override val coinBalance = "Solde de Pièces"
    override val currencyWalletLabel = "Portefeuille Cash"
    override val coinsUnit = "Pièces"
    override val coinSingular = "Pièce"
    override val tapsRuleBadge: (Int) -> String = { coinsPer50 -> "200 Taps = $coinsPer50 ${if (coinsPer50 == 1) "Pièce" else "Pièces"}" }
    override val tapToEarnHint = "TAPEZ LA PIÈCE"
    override val tapsToNextCoin: (Int) -> String = { rem -> "$rem taps avant la prochaine pièce" }
    override val coinEarnedBanner: (Int) -> String = { c -> "+$c Pièces Gagnées !" }
    override val todayTapsLabel = "Taps d'aujourd'hui"
    override val lifetimeCoinsLabel = "Total des Pièces"
    override val dailyGoalLabel = "Objectif Quotidien"
    override val conversionRateNote: (String) -> String = { rate -> "1 Pièce GOAT = $rate" }
    override val levelBadgeShort: (Int) -> String = { lv -> if (lv == 0) "Débutant" else "GOAT $lv" }

    override val countryRegionSection = "Pays et Devise Locale"
    override val selectCountryTitle = "Choisir le Pays et la Devise"
    override val localCountryMethodsTab: (String) -> String = { country -> "Banques ($country)" }
    override val universalMethodsTab = "Méthodes Mondiales"

    override val walletTitle = "Portefeuille GOAT"
    override val walletTabRecharge = "Recharger"
    override val walletTabTransfer = "Transférer"
    override val walletTabExchange = "Échanger"
    override val walletTabWithdraw = "Retirer"
    override val walletTabGift = "Cadeau"
    override val transferMoneyTitle = "Transfert de Pièces VIP"
    override val transferSendMoneyTab = "Envoyer"
    override val transferReceiveMoneyTab = "Recevoir"
    override val transferHistoryTab = "Historique"
    override val transferGenerateCodeCta = "Générer le Code"
    override val transferReceiveMoneyCta = "Recevoir les Pièces"
    override val transferStatusPending = "En attente"
    override val transferStatusReceived = "Reçu"
    override val transferStatusExpired = "Expiré"
    override val transferStatusRefunded = "Remboursé"
    override val transferImportantWarningTitle = "Avertissement Important"
    override val transferImportantWarningBody = "Vérifiez attentivement le numéro de téléphone enregistré du destinataire et le montant exact. En cas d'erreur de numéro ou de montant, ou si le bénéficiaire ne réclame pas sous 24 heures, le code expirera et l'argent sera perdu."
    override val transferConfirmDialogTitle = "Vérifier le Numéro et le Montant"
    override val transferConfirmGenerateCta = "Confirmer et Générer"
    override val transferReceiveWarningTitle = "Avertissement Téléphone & 24h"
    override val availableCoinsLabel = "Pièces Disponibles"
    override val availableCashLabel: (String) -> String = { cur -> "Solde $cur" }
    override val savedAccountsTitle = "Comptes Enregistrés"
    override val selectWithdrawMethodTitle: (String) -> String = { cur -> "Retirer $cur vers Banque" }
    override val selectRechargeMethodTitle: (String) -> String = { cur -> "Recharger $cur dans votre Portefeuille" }
    override val withdrawMustExchangeBanner: (String) -> String = { cur -> "Les retraits proviennent uniquement du Solde $cur. Échangez Pièces GOAT ↔ $cur avant de retirer." }
    override val rechargeMustExchangeBanner: (String) -> String = { cur -> "Toutes les recharges $cur s'accumulent dans votre Portefeuille d'Achat — réservé aux Tap-Tap et Niveaux VIP." }
    override val goToExchangeCta = "Échanger"
    override val walletHistoryTitle = "Historique"
    override val noHistoryYet = "Aucune transaction"
    override val viewHistoryCta = "Historique"
    override val backToWalletCta = "Portefeuille"
    override val comingSoonBadge = "Bientôt"
    override val availableNowBadge = "Disponible"
    override val exchangeTitle = "Échange de Devise GOAT"
    override val sellCoinsMode: (String) -> String = { cur -> "Pièces → $cur" }
    override val buyCoinsMode: (String) -> String = { cur -> "$cur → Pièces" }
    override val amountToConvertLabel = "Montant à Échanger"
    override val youReceivePreviewLabel = "Vous Recevrez"
    override val executeExchangeCta = "Échanger Maintenant"
    override val confirmWithdrawalCta = "Demander le Retrait"
    override val cancelCta = "Annuler"
    override val doneCta = "Terminé"
    override val txTypeRecharge = "Recharge"
    override val txTypeWithdrawal = "Retrait"
    override val txTypeGiftBonus = "Bonus Cadeau d'Invitation"

    override val rechargeRuleHeader = "Règle de Recharge"
    override val duplicateTransactionRefError = "Ce code FT / ID de transaction a déjà été utilisé. Chaque code FT ou ID ne peut être utilisé qu'une seule fois."
    override val rechargeRuleTitle: (String) -> String = { minAmt -> "Recharge Minimum : $minAmt" }
    override val rechargeRuleDetail: (String, Int) -> String = { minAmt, coins ->
        "Le dépôt minimum est de $minAmt (valeur $coins Pièces GOAT) via CBE. Contactez le support sur Telegram pour le compte, envoyez votre code FT et reçu, puis validez avec votre Code de Vérification Système."
    }
    override val exchangeRuleHeader = "Règle d'Échange"
    override val exchangeRuleTitle: (String, Int) -> String = { rate, taps -> "Taux : 1 Pièce GOAT = $rate • $taps Taps = 1 Pièce" }
    override val exchangeRuleDetail: (String, String, String) -> String = { cur, minTap, maxTap ->
        "Échangez vos Pièces GOAT en $cur avant un retrait, ou convertissez vos $cur en Pièces GOAT et Boosts Tap-Tap ($minTap–$maxTap). Échange instantané sans frais."
    }
    override val withdrawalRuleHeader = "Règle de Retrait"
    override val withdrawalRuleTitle: (String) -> String = { minAmt -> "Retrait Minimum : $minAmt" }
    override val withdrawalRuleDetail: (String, String, String, String) -> String = { minAmt, coinsFmt, tapsFmt, cur ->
        "Le retrait minimum est de $minAmt ($coinsFmt Pièces GOAT / $tapsFmt Taps). Échangez vos pièces en $cur puis retirez via Telebirr, CBE, Dashen Bank ou Coop."
    }
    override val giftRuleHeader = "Règle d'Invitation & Bonus Cadeau"
    override val giftRuleTitle: (Int) -> String = { coins -> "Bonus d'Invitation : +$coins Pièces GOAT (Une Fois)" }
    override val giftRuleDetail: (Int) -> String = { coins ->
        "Partagez votre lien APK et Code Parrain. Quand votre ami saisit votre code, GOAT affiche votre Nom et Téléphone et génère un Code Cadeau unique. Votre ami vous l'envoie via Telegram pour débloquer +$coins Pièces GOAT une fois par ami."
    }

    override val inviteShareCardTitle = "Inviter des Amis & Partager l'APK"
    override val inviteShareCardSubtitle = "Partagez votre Code Parrain et gagnez +5 GOAT Coins par ami"
    override val inviteBonusCoinsBadge: (Int) -> String = { coins -> "+$coins Pièces" }
    override val personalInviterCodeLabel = "VOTRE CODE PARRAIN PERSONNEL"
    override val encodedInviterSummary: (String, String) -> String = { name, phone -> "Encodé : $name • $phone" }
    override val officialApkDownloadReadyNote = "Téléchargement Officiel GOAT APK • Inclus lors du partage"
    override val copyCodeCta = "Copier"
    override val shareApkAndCodeCta = "Partager APK & Code"
    override val copyApkAndCodeCta = "Copier APK & Code"
    override val apkSavedAndCodeCopiedToast = "GOAT.apk enregistré dans Téléchargements & Code copié !"
    override val purchaseWalletLabel = "Portefeuille d'Achat"
    override val etbWalletRoleSubtitle = "Retrait & Échange"
    override val purchaseWalletSubtitle = "Recharge uniquement • Tap-Tap & Niveaux"
    override val purchaseWalletRechargeOnlyNote = "Toutes les recharges s'accumulent dans votre Portefeuille d'Achat pour Tap-Tap et les Niveaux VIP."
    override fun insufficientPurchaseWalletError(availableFormatted: String) =
        "Solde du Portefeuille d'Achat insuffisant ($availableFormatted). Veuillez recharger votre Portefeuille d'Achat."
    override fun insufficientPurchaseWalletForLevelError(neededFormatted: String, availableFormatted: String) =
        "Solde du Portefeuille d'Achat insuffisant ($availableFormatted). $neededFormatted requis — veuillez recharger votre Portefeuille d'Achat."
    override val inviterCodeCopiedToast = "Code Parrain copié !"
    override val invitedBySomeoneTitle = "Invité par un Ami ? Envoyez un Cadeau"
    override val invitedBySomeoneSubtitle = "Une seule fois : saisissez son Code Parrain pour générer 1 Code Cadeau à lui envoyer."
    override val giftOneTimeOnlyBadge = "1 Fois Seulement"
    override val giftOneTimeLockedNote = "Verrouillé : chaque utilisateur invité ne peut générer un Code Cadeau qu'une seule fois pour son parrain."
    override val inviterVerifiedBadge = "PARRAIN VÉRIFIÉ"
    override val inviterNameLabel: (String) -> String = { name -> "Nom du Parrain : $name" }
    override val inviterPhoneLabel: (String) -> String = { phone -> "Téléphone du Parrain : $phone" }
    override val generatedGiftCodeHeader = "CODE CADEAU GÉNÉRÉ POUR VOTRE PARRAIN"
    override val shareGiftCodeInstruction: (String, Int) -> String = { name, coins ->
        "Partagez ce Code Cadeau à $name via Telegram ou les réseaux sociaux pour qu'il reçoive +$coins Pièces GOAT !"
    }
    override val sendToInviterCta = "Envoyer au Parrain"
    override val pasteInviterCodeLabel = "Coller le Code Parrain (GOAT-INV-...)"
    override val verifyInviterGenerateGiftCta = "Vérifier et Générer le Code Cadeau"
    override val redeemGiftBoxTitle = "Boîte Cadeau / Bonus"
    override val redeemGiftBoxSubtitle: (Int) -> String = { coins ->
        "Saisissez le Code Cadeau reçu de votre ami via Telegram pour gagner +$coins Pièces GOAT (1 fois par ami)."
    }
    override val claimedGiftCountBadge: (Int) -> String = { count -> "$count Réclamés" }
    override val pasteGiftBonusCodeLabel = "Coller le Code Cadeau (GOAT-GIFT-...)"
    override val claimGiftBonusCta: (Int) -> String = { coins -> "Réclamer +$coins Pièces GOAT" }
    override val approveWithAdminCodeTitle = "Valider avec Code de Vérification Système"
    override val approveCodeCta = "Valider"

    override val gamesTitle = "Jeux GOAT"
    override val tasksHubTitle = "Tâches & Niveaux"
    override val tabDailyTasks = "Tâches du Jour"
    override val tabVipLevels = "Niveaux VIP"
    override val dailyCheckInTitle = "Connexion Quotidienne"
    override val claimCta = "Réclamer"
    override val claimedLabel = "Réclamé"
    override val dailyMissionsTitle = "Missions Quotidiennes"
    override val currentLevelLabel = "Niveau Actuel"
    override val unlockedBadge = "Débloqué"
    override val activeBadge = "Actif"
    override val lockedBadge = "Verrouillé"
    override val buyLevelLocalCta: (String) -> String = { amount -> "Débloquer pour $amount" }
    override val coinOnlyPlatformRule = "Devise locale uniquement : le niveau Débutant est gratuit ; les niveaux 1–10 s'achètent uniquement en devise locale."
    override val needMoreCoinsHint: (String) -> String = { currency -> "Besoin de fonds ? Rechargez $currency dans le Portefeuille." }

    override val leaderboardTitle = "Classement"
    override val filterAllTime = "Tout"
    override val filterWeekly = "Semaine"
    override val filterToday = "Aujourd'hui"
    override val yourRankLabel = "Votre Rang"

    override val buyTapTapTitle = "Acheter Tap-Tap"
    override val buyTapTapCta = "Acheter Tap-Tap"
    override val buyTapTapModalTitle = "Acheter un Boost Tap-Tap"

    override val settingsTitle = "Paramètres"
    override val profileSection = "Profil"
    override val saveCta = "Enregistrer"
    override val languageSection = "Langue"
    override val languageDescription = "Choisissez votre langue préférée"
    override val appearanceSection = "Apparence"
    override val darkModeLabel = "Mode Sombre"
    override val soundFeedbackLabel = "Son du Bouclier"
    override val soundFeedbackSub = "Son cristallin et carillon de pièce à chaque appui"
    override val tapSoundToggleDesc: (Boolean) -> String = { enabled ->
        if (enabled) "Son du bouclier activé. Appuyez pour couper." else "Son du bouclier coupé. Appuyez pour activer."
    }
    override val notificationsSection = "Notifications"
    override val allowNotificationsCta = "Autoriser les Notifications"
    override val appUpdatesSection = "Mises à Jour"
    override val checkUpdatesCta = "Vérifier les Mises à Jour"
    override val downloadUpdateApkCta = "Télécharger & Installer"
    override val logoutCta = "Déconnexion"
    override val accountSecuritySectionTitle = "Sécurité du Compte & Passkey"
    override val devicePasskeyRecoveryTitle = "Récupération par Passkey"
    override val statusActiveLabel = "Actif"
    override val statusOffLabel = "Désactivé"
    override val changePasswordCta = "Changer le Mot de Passe"

    override val authRegisterTitle = "Créer Votre Compte GOAT"
    override val authLoginTitle = "Bon Retour sur GOAT"
    override val authTabRegister = "S'inscrire"
    override val authTabLogin = "Se Connecter"
    override val authRegisterCta = "S'inscrire"
    override val authLoginCta = "Se Connecter"
    override val authPhoneLabel = "Numéro de Téléphone"
    override val authPasswordLabel = "Mot de Passe"
    override val authConfirmPasswordLabel = "Confirmer le Mot de Passe"
    override val authRememberMeLabel = "Se souvenir de moi"
    override val authForgotPasswordCta = "Mot de passe oublié ?"
    override val authSwitchToLoginPrompt = "Déjà un compte ? Se Connecter"
    override val authSwitchToRegisterPrompt = "Nouveau ? Créer un compte"
    override val understoodCta = "Compris"
    override val createAccountCta = "Créer un Compte"

    override val rechargeNowTab = "Recharger"
    override val withdrawNowTab = "Retirer"
    override val walletSubTabPending = "En Attente"
    override val walletSubTabHistory = "Historique"
    override val noPendingRechargesTitle = "Aucune Recharge en Attente"
    override val noPendingRechargesSub = "Toute recharge en attente de Code de Vérification Système apparaîtra ici."
    override val noRechargeHistoryTitle = "Aucun Historique de Recharge"
    override val noRechargeHistorySub = "Toutes vos recharges soumises et validées s'afficheront dans cette page."
    override val noPendingWithdrawalsTitle = "Aucun Retrait en Attente"
    override val noPendingWithdrawalsSub = "Tout retrait en attente de preuve fiscale ou de Code de Vérification Système apparaîtra ici."
    override val noWithdrawalHistoryTitle = "Aucun Historique de Retrait"
    override val noWithdrawalHistorySub = "Tous vos retraits soumis et approuvés s'afficheront dans cette page."
}

object SwahiliStrings : AppStrings by EnglishStrings {
    override val tagline = "Gonga • Pata Sarafu • Toa Pesa"

    override val navTap = "Gonga"
    override val navGames = "Michezo"
    override val navTasks = "Kazi"
    override val navWallet = "Pochi"
    override val navLeaderboard = "Orodha"
    override val navSettings = "Mipangilio"
    override val backContentDesc = "Rudi nyuma"

    override val coinBalance = "Salio la Sarafu"
    override val currencyWalletLabel = "Pochi ya Fedha"
    override val coinsUnit = "Sarafu"
    override val coinSingular = "Sarafu"
    override val tapsRuleBadge: (Int) -> String = { coinsPer50 -> "Gonga 200 = Sarafu $coinsPer50" }
    override val tapToEarnHint = "GONGA SARAFU YA GOAT"
    override val tapsToNextCoin: (Int) -> String = { rem -> "Bado gonga $rem kupata sarafu" }
    override val coinEarnedBanner: (Int) -> String = { c -> "+$c Sarafu Umepata!" }
    override val todayTapsLabel = "Gonga za Leo"
    override val lifetimeCoinsLabel = "Jumla ya Sarafu"
    override val dailyGoalLabel = "Lengo la Siku"
    override val conversionRateNote: (String) -> String = { rate -> "Sarafu 1 ya GOAT = $rate" }
    override val levelBadgeShort: (Int) -> String = { lv -> if (lv == 0) "Mwanzo" else "GOAT $lv" }

    override val countryRegionSection = "Nchi na Sarafu"
    override val selectCountryTitle = "Chagua Nchi na Sarafu"
    override val localCountryMethodsTab: (String) -> String = { country -> "Benki za $country" }
    override val universalMethodsTab = "Njia za Kimataifa"

    override val walletTitle = "Pochi ya GOAT"
    override val walletTabRecharge = "Weka Pesa"
    override val walletTabTransfer = "Hamisha"
    override val walletTabExchange = "Badilisha"
    override val walletTabWithdraw = "Toa Pesa"
    override val walletTabGift = "Zawadi"
    override val transferMoneyTitle = "Uhamisho wa Sarafu VIP"
    override val transferSendMoneyTab = "Tuma Sarafu"
    override val transferReceiveMoneyTab = "Pokea"
    override val transferHistoryTab = "Historia"
    override val transferGenerateCodeCta = "Tengeneza Msimbo"
    override val transferReceiveMoneyCta = "Pokea Sarafu"
    override val transferStatusPending = "Inasubiri"
    override val transferStatusReceived = "Imepokelewa"
    override val transferStatusExpired = "Imeisha Muda"
    override val transferStatusRefunded = "Imerudishwa"
    override val transferImportantWarningTitle = "Onyo Muhimu la Uhamisho"
    override val transferImportantWarningBody = "Hakikisha nambari sahihi ya simu ya mpokeaji na kiasi cha pesa kabla ya kutengeneza msimbo. Ukiweka nambari au kiasi kisicho sahihi, au mpokeaji asipopokea ndani ya saa 24, msimbo utaisha muda na pesa itapotea."
    override val transferConfirmDialogTitle = "Thibitisha Nambari na Kiasi"
    override val transferConfirmGenerateCta = "Thibitisha & Tengeneza"
    override val transferReceiveWarningTitle = "Onyo la Nambari & Saa 24"
    override val availableCoinsLabel = "Sarafu Zilizopo"
    override val availableCashLabel: (String) -> String = { cur -> "Pochi ya $cur" }
    override val savedAccountsTitle = "Akaunti Zilizohifadhiwa"
    override val selectWithdrawMethodTitle: (String) -> String = { cur -> "Toa $cur kwenda Benki" }
    override val selectRechargeMethodTitle: (String) -> String = { cur -> "Weka $cur kwenye Pochi Yako" }
    override val withdrawMustExchangeBanner: (String) -> String = { cur -> "Kutoa pesa ni kutoka Pochi ya $cur pekee. Badilisha Sarafu za GOAT ↔ $cur kabla ya kutoa." }
    override val rechargeMustExchangeBanner: (String) -> String = { cur -> "Kila $cur unayoweka inajilimbikiza kwenye Pochi ya Ununuzi — kwa ajili ya Tap-Tap na Ngazi za VIP pekee." }
    override val goToExchangeCta = "Badilisha Sasa"
    override val walletHistoryTitle = "Historia ya Pochi"
    override val noHistoryYet = "Hakuna miamala bado"
    override val viewHistoryCta = "Historia"
    override val backToWalletCta = "Pochi"
    override val comingSoonBadge = "Inakuja Hivi Karibuni"
    override val availableNowBadge = "Inapatikana"
    override val exchangeTitle = "Ubadilishaji wa Sarafu GOAT"
    override val sellCoinsMode: (String) -> String = { cur -> "Sarafu → $cur" }
    override val buyCoinsMode: (String) -> String = { cur -> "$cur → Sarafu" }
    override val amountToConvertLabel = "Kiasi cha Kubadilisha"
    override val youReceivePreviewLabel = "Utapokea"
    override val executeExchangeCta = "Badilisha Sasa"
    override val confirmWithdrawalCta = "Omba Kutoa Pesa"
    override val cancelCta = "Ghairi"
    override val doneCta = "Imekamilika"
    override val txTypeRecharge = "Kuweka Pesa"
    override val txTypeWithdrawal = "Kutoa Pesa"
    override val txTypeGiftBonus = "Bonasi ya Zawadi ya Mwaliko"

    override val rechargeRuleHeader = "Sheria ya Kuweka Pesa"
    override val duplicateTransactionRefError = "Kodi hii ya FT / Nambari ya Muamala tayari imetumika. Kila Kodi ya FT inaweza kutumika mara moja pekee."
    override val rechargeRuleTitle: (String) -> String = { minAmt -> "Kiwango cha Chini: $minAmt" }
    override val rechargeRuleDetail: (String, Int) -> String = { minAmt, coins ->
        "Kiwango cha chini cha kuweka pesa ni $minAmt (thamani ya Sarafu $coins za GOAT) kupitia CBE. Wasiliana na Huduma kwa Wateja Telegram, pakia FT Code na risiti, kisha thibitisha kwa Kodi ya Uthibitishaji wa Mfumo."
    }
    override val exchangeRuleHeader = "Sheria ya Ubadilishaji"
    override val exchangeRuleTitle: (String, Int) -> String = { rate, taps -> "Kiwango: Sarafu 1 = $rate • Gonga $taps = Sarafu 1" }
    override val exchangeRuleDetail: (String, String, String) -> String = { cur, minTap, maxTap ->
        "Badilisha Sarafu za GOAT kuwa $cur kabla ya kutoa pesa, au badilisha $cur kuwa Sarafu na Tap-Tap ($minTap–$maxTap). Papo hapo bila ada."
    }
    override val withdrawalRuleHeader = "Sheria ya Kutoa Pesa"
    override val withdrawalRuleTitle: (String) -> String = { minAmt -> "Kiwango cha Chini cha Kutoa: $minAmt" }
    override val withdrawalRuleDetail: (String, String, String, String) -> String = { minAmt, coinsFmt, tapsFmt, cur ->
        "Kiwango cha chini ni $minAmt (Sarafu $coinsFmt za GOAT / Gonga $tapsFmt). Badilisha kuwa $cur kwanza, toa kupitia Telebirr, CBE, Dashen Bank, au Coop."
    }
    override val giftRuleHeader = "Sheria ya Mwaliko na Zawadi"
    override val giftRuleTitle: (Int) -> String = { coins -> "Bonasi ya Mwaliko: +$coins Sarafu za GOAT (Mara Moja)" }
    override val giftRuleDetail: (Int) -> String = { coins ->
        "Shiriki kiungo cha APK na Kodi yako ya Mwaliko. Rafiki yako akiingiza kodi yako ataona Jina na Simu yako na kutengeneza Kodi ya Zawadi. Akikutumia kodi hiyo Telegram, iingize hapa upate +$coins Sarafu za GOAT mara moja."
    }

    override val inviteShareCardTitle = "Alika Marafiki & Shiriki APK"
    override val inviteShareCardSubtitle = "Shiriki Kodi yako ya Mwaliko na upate +5 GOAT Coins kwa kila rafiki"
    override val inviteBonusCoinsBadge: (Int) -> String = { coins -> "+$coins Sarafu" }
    override val personalInviterCodeLabel = "KODI YAKO YA MWALIKO"
    override val encodedInviterSummary: (String, String) -> String = { name, phone -> "Ndani: $name • $phone" }
    override val officialApkDownloadReadyNote = "Upakuaji Rasmi wa GOAT APK • Inajumuishwa unaposambaza"
    override val copyCodeCta = "Nakili Kodi"
    override val shareApkAndCodeCta = "Shiriki APK & Kodi"
    override val copyApkAndCodeCta = "Nakili APK & Kodi"
    override val apkSavedAndCodeCopiedToast = "GOAT.apk imehifadhiwa kwenye Downloads na Kodi imenakiliwa!"
    override val purchaseWalletLabel = "Pochi ya Ununuzi"
    override val etbWalletRoleSubtitle = "Toa & Badilisha"
    override val purchaseWalletSubtitle = "Kwa kuweka tu • Tap-Tap & Viwango"
    override val purchaseWalletRechargeOnlyNote = "Kila uwekaji pesa unakusanywa kwenye Pochi ya Ununuzi kwa Tap-Tap na Viwango vya VIP."
    override fun insufficientPurchaseWalletError(availableFormatted: String) =
        "Salio la Pochi ya Ununuzi halitoshi ($availableFormatted). Tafadhali jaza Pochi ya Ununuzi."
    override fun insufficientPurchaseWalletForLevelError(neededFormatted: String, availableFormatted: String) =
        "Salio la Pochi ya Ununuzi halitoshi ($availableFormatted). Unahitaji $neededFormatted — tafadhali jaza Pochi ya Ununuzi."
    override val inviterCodeCopiedToast = "Kodi ya Mwaliko imenakiliwa!"
    override val invitedBySomeoneTitle = "Umealikwa? Mtumie Zawadi"
    override val invitedBySomeoneSubtitle = "Mara moja pekee: ingiza Kodi ya Mwaliko kutengeneza Kodi 1 ya Zawadi ya kumtumia."
    override val giftOneTimeOnlyBadge = "Mara 1 Pekee"
    override val giftOneTimeLockedNote = "Imefungwa: mtu aliyealikwa anaweza kutengeneza Kodi ya Zawadi mara 1 pekee kwa mwalikaji wake."
    override val inviterVerifiedBadge = "MWALIKAJI AMETHIBITISHWA"
    override val inviterNameLabel: (String) -> String = { name -> "Jina la Mwalikaji: $name" }
    override val inviterPhoneLabel: (String) -> String = { phone -> "Simu ya Mwalikaji: $phone" }
    override val generatedGiftCodeHeader = "KODI YA ZAWADI KWA MWALIKAJI WAKO"
    override val shareGiftCodeInstruction: (String, Int) -> String = { name, coins ->
        "Tuma Kodi hii ya Zawadi kwa $name kupitia Telegram au mitandao ya kijamii ili apate +$coins Sarafu za GOAT!"
    }
    override val sendToInviterCta = "Tuma kwa Mwalikaji"
    override val pasteInviterCodeLabel = "Bandika Kodi ya Mwaliko (GOAT-INV-...)"
    override val verifyInviterGenerateGiftCta = "Thibitisha Mwalikaji & Tengeneza Kodi"
    override val redeemGiftBoxTitle = "Sanduku la Zawadi / Bonasi"
    override val redeemGiftBoxSubtitle: (Int) -> String = { coins ->
        "Ingiza Kodi ya Zawadi uliyopokea kutoka kwa rafiki yako Telegram kupata +$coins Sarafu za GOAT (mara moja kwa kila rafiki)."
    }
    override val claimedGiftCountBadge: (Int) -> String = { count -> "$count Zimepokelewa" }
    override val pasteGiftBonusCodeLabel = "Bandika Kodi ya Zawadi (GOAT-GIFT-...)"
    override val claimGiftBonusCta: (Int) -> String = { coins -> "Dai +$coins Sarafu za GOAT" }
    override val approveWithAdminCodeTitle = "Thibitisha kwa Kodi ya Uthibitishaji wa Mfumo"
    override val approveCodeCta = "Thibitisha"

    override val gamesTitle = "Michezo ya GOAT"
    override val tasksHubTitle = "Kazi na Ngazi"
    override val tabDailyTasks = "Kazi za Kila Siku"
    override val tabVipLevels = "Ngazi za VIP"
    override val dailyCheckInTitle = "Kuingia Kila Siku"
    override val claimCta = "Chukua"
    override val claimedLabel = "Imechukuliwa"
    override val dailyMissionsTitle = "Kazi za Leo"
    override val currentLevelLabel = "Ngazi ya Sasa"
    override val unlockedBadge = "Imefunguliwa"
    override val activeBadge = "Inatumika"
    override val lockedBadge = "Imefungwa"
    override val buyLevelLocalCta: (String) -> String = { amount -> "Panda Ngazi kwa $amount" }
    override val coinOnlyPlatformRule = "Fedha ya Ndani Pekee: Ngazi ya Mwanzo ni bure. Ngazi 1–10 hununuliwa kwa fedha ya ndani pekee."
    override val needMoreCoinsHint: (String) -> String = { currency -> "Unahitaji fedha zaidi? Weka $currency kwenye Pochi." }

    override val leaderboardTitle = "Orodha ya Washindi"
    override val filterAllTime = "Wakati Wote"
    override val filterWeekly = "Wiki Hii"
    override val filterToday = "Leo"
    override val yourRankLabel = "Nafasi Yako"

    override val buyTapTapTitle = "Nunua Tap-Tap"
    override val buyTapTapCta = "Nunua Tap-Tap"
    override val buyTapTapModalTitle = "Nunua Tap-Tap"

    override val settingsTitle = "Mipangilio"
    override val profileSection = "Wasifu"
    override val saveCta = "Hifadhi"
    override val languageSection = "Lugha"
    override val languageDescription = "Chagua lugha unayopendelea"
    override val appearanceSection = "Muonekano"
    override val darkModeLabel = "Hali ya Giza"
    override val soundFeedbackLabel = "Sauti ya Kugonga Ngao"
    override val soundFeedbackSub = "Sauti safi ya ngao na mlio wa sarafu kila unapogonga"
    override val tapSoundToggleDesc: (Boolean) -> String = { enabled ->
        if (enabled) "Sauti ya kugonga imewashwa. Gonga kunyamazisha." else "Sauti ya kugonga imezimwa. Gonga kuwasha."
    }
    override val notificationsSection = "Arifa"
    override val allowNotificationsCta = "Ruhusu Arifa"
    override val appUpdatesSection = "Masasisho ya App"
    override val checkUpdatesCta = "Angalia Masasisho"
    override val downloadUpdateApkCta = "Pakua na Sakinisha"
    override val logoutCta = "Toka"
    override val accountSecuritySectionTitle = "Usalama wa Akaunti & Passkey"
    override val devicePasskeyRecoveryTitle = "Urejeshaji kwa Passkey ya Kifaa"
    override val statusActiveLabel = "Imewashwa"
    override val statusOffLabel = "Imezimwa"
    override val changePasswordCta = "Badilisha Nenosiri"

    override val authRegisterTitle = "Fungua Akaunti ya GOAT"
    override val authLoginTitle = "Karibu Tena GOAT"
    override val authTabRegister = "Jisajili"
    override val authTabLogin = "Ingia"
    override val authRegisterCta = "Jisajili"
    override val authLoginCta = "Ingia"
    override val authPhoneLabel = "Nambari ya Simu"
    override val authPasswordLabel = "Nenosiri"
    override val authConfirmPasswordLabel = "Thibitisha Nenosiri"
    override val authRememberMeLabel = "Nikumbuke"
    override val authForgotPasswordCta = "Umesahau nenosiri?"
    override val authSwitchToLoginPrompt = "Una akaunti tayari? Ingia"
    override val authSwitchToRegisterPrompt = "Mtumiaji mpya? Fungua akaunti"
    override val understoodCta = "Nimeelewa"
    override val createAccountCta = "Fungua Akaunti"

    override val rechargeNowTab = "Weka Sasa"
    override val withdrawNowTab = "Toa Sasa"
    override val walletSubTabPending = "Inasubiri"
    override val walletSubTabHistory = "Historia"
    override val noPendingRechargesTitle = "Hakuna Maombi Yanayosubiri"
    override val noPendingRechargesSub = "Ombi lolote la kuweka pesa linalosubiri Kodi ya Uthibitishaji wa Mfumo litaonekana hapa."
    override val noRechargeHistoryTitle = "Hakuna Historia ya Kuweka Pesa"
    override val noRechargeHistorySub = "Miamala yako yote ya kuweka pesa itaorodheshwa ndani ya ukurasa huu pekee."
    override val noPendingWithdrawalsTitle = "Hakuna Kutoa Pesa Kunakosubiri"
    override val noPendingWithdrawalsSub = "Ombi lolote la kutoa pesa linalosubiri uthibitisho wa kodi au Kodi ya Uthibitishaji wa Mfumo litaonekana hapa."
    override val noWithdrawalHistoryTitle = "Hakuna Historia ya Kutoa Pesa"
    override val noWithdrawalHistorySub = "Miamala yako yote ya kutoa pesa itaorodheshwa ndani ya ukurasa huu pekee."
}
