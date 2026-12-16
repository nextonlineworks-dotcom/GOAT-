package com.example.domain

import androidx.compose.ui.graphics.Color
import com.example.localization.AppLanguage
import com.example.localization.AppStrings

object BirrTapConfig {
    const val TAPS_PER_COIN: Int = 200
    const val USD_PER_COIN: Double = 0.08 // Canonical anchor: 1 GOAT Coin = $0.08 USD (= 10 ETB in Ethiopia)
    const val MIN_RECHARGE_COINS_EQUIV: Int = 50 // 500 ETB minimum recharge
    const val MIN_WITHDRAWAL_TAPS: Long = 1_000_000L // 5,000 coins * 200 taps per coin (= 50,000 ETB)
    const val MIN_WITHDRAWAL_COINS: Int = 5_000 // 5,000 coins * 10 ETB = 50,000 ETB minimum withdrawal
    const val DEFAULT_MIN_WITHDRAWAL_COINS: Int = MIN_WITHDRAWAL_COINS
    const val TAP_PURCHASE_TAPS_PER_COIN_VALUE: Long = 250L // 10 ETB (1 coin unit) -> 250 taps; 500 ETB -> 12,500 taps
    const val MIN_TAP_PURCHASE_COIN_UNITS: Int = 50 // 500 ETB minimum Tap-Tap purchase
    const val MAX_TAP_PURCHASE_COIN_UNITS: Int = 5_000 // 50,000 ETB maximum Tap-Tap purchase
    val TAP_PURCHASE_PACKAGE_COIN_UNITS: List<Int> = listOf(
        50,     // 500 ETB    -> 12,500 Taps
        100,    // 1,000 ETB  -> 25,000 Taps
        200,    // 2,000 ETB  -> 50,000 Taps
        300,    // 3,000 ETB  -> 75,000 Taps
        500,    // 5,000 ETB  -> 125,000 Taps
        1_000,  // 10,000 ETB -> 250,000 Taps
        1_500,  // 15,000 ETB -> 375,000 Taps
        2_500,  // 25,000 ETB -> 625,000 Taps
        5_000,  // 50,000 ETB -> 1,250,000 Taps
    )
    const val DAILY_TAP_GOAL: Int = 250
    const val WITHDRAWAL_TAX_RATE: Double = 0.12 // 12% withdrawal tax paid before admin code verification

    fun tapPurchasePackageKey(level: Int, packageCoinUnits: Int): String =
        "tap_pkg_L${level}_C${packageCoinUnits}"

    fun calculateWithdrawalTax(withdrawalLocalAmount: Double): Double =
        kotlin.math.round(kotlin.math.abs(withdrawalLocalAmount) * WITHDRAWAL_TAX_RATE * 100.0) / 100.0
}

enum class PaymentCategory {
    LOCAL_COUNTRY,
    UNIVERSAL_GLOBAL,
}

enum class PayoutInputType {
    BANK_ACCOUNT,
    MOBILE_PHONE,
    EMAIL,
    CRYPTO_TRC20,
    CARD_NUMBER,
    IBAN_OR_SWIFT,
}

enum class ProcessingTier {
    INSTANT,
    BANK_HOURS,
    INTERNATIONAL,
}

data class PaymentProvider(
    val id: String,
    val shortCode: String,
    val nameEn: String,
    val nameAm: String,
    val countryIso: String, // "GLOBAL" for universal methods, or ISO code like "ET", "KE", "US", etc.
    val category: PaymentCategory,
    val inputType: PayoutInputType,
    val brandColor: Color,
    val minCoinsEquivalent: Int = BirrTapConfig.DEFAULT_MIN_WITHDRAWAL_COINS,
    val processingTier: ProcessingTier,
    val placeholder: String,
) {
    fun localizedName(language: AppLanguage): String =
        if (language == AppLanguage.AMHARIC) nameAm else nameEn

    fun processingLabel(strings: AppStrings): String = when (processingTier) {
        ProcessingTier.INSTANT -> strings.instantProcessing
        ProcessingTier.BANK_HOURS -> strings.fastBankTransfer
        ProcessingTier.INTERNATIONAL -> strings.internationalTransfer
    }
}

object PaymentCatalog {

    // Universal Global Payment Methods available in EVERY country
    val universalProviders: List<PaymentProvider> = listOf(
        PaymentProvider(
            id = "visa_mc",
            shortCode = "CARD",
            nameEn = "Visa / Mastercard",
            nameAm = "ቪዛ / ማስተርካርድ (Card)",
            countryIso = "GLOBAL",
            category = PaymentCategory.UNIVERSAL_GLOBAL,
            inputType = PayoutInputType.CARD_NUMBER,
            brandColor = Color(0xFF1A1F71),
            minCoinsEquivalent = 5,
            processingTier = ProcessingTier.INSTANT,
            placeholder = "4532 •••• •••• 1234",
        ),
        PaymentProvider(
            id = "paypal",
            shortCode = "PP",
            nameEn = "PayPal",
            nameAm = "ፔይፓል (PayPal)",
            countryIso = "GLOBAL",
            category = PaymentCategory.UNIVERSAL_GLOBAL,
            inputType = PayoutInputType.EMAIL,
            brandColor = Color(0xFF0070BA),
            minCoinsEquivalent = 5,
            processingTier = ProcessingTier.INSTANT,
            placeholder = "you@email.com",
        ),
        PaymentProvider(
            id = "wise",
            shortCode = "WSE",
            nameEn = "Wise (Global Transfer)",
            nameAm = "ዋይዝ (Wise)",
            countryIso = "GLOBAL",
            category = PaymentCategory.UNIVERSAL_GLOBAL,
            inputType = PayoutInputType.EMAIL,
            brandColor = Color(0xFF00B9FF),
            minCoinsEquivalent = 5,
            processingTier = ProcessingTier.INTERNATIONAL,
            placeholder = "you@email.com",
        ),
        PaymentProvider(
            id = "payoneer",
            shortCode = "PYN",
            nameEn = "Payoneer",
            nameAm = "ፔዮኒር (Payoneer)",
            countryIso = "GLOBAL",
            category = PaymentCategory.UNIVERSAL_GLOBAL,
            inputType = PayoutInputType.EMAIL,
            brandColor = Color(0xFFFF4800),
            minCoinsEquivalent = 10,
            processingTier = ProcessingTier.INTERNATIONAL,
            placeholder = "you@email.com",
        ),
        PaymentProvider(
            id = "skrill",
            shortCode = "SKR",
            nameEn = "Skrill Wallet",
            nameAm = "ስክሪል (Skrill)",
            countryIso = "GLOBAL",
            category = PaymentCategory.UNIVERSAL_GLOBAL,
            inputType = PayoutInputType.EMAIL,
            brandColor = Color(0xFF811E68),
            minCoinsEquivalent = 5,
            processingTier = ProcessingTier.INSTANT,
            placeholder = "you@email.com",
        ),
        PaymentProvider(
            id = "google_apple_pay",
            shortCode = "PAY",
            nameEn = "Google Pay / Apple Pay",
            nameAm = "ጉግል ፔይ / አፕል ፔይ",
            countryIso = "GLOBAL",
            category = PaymentCategory.UNIVERSAL_GLOBAL,
            inputType = PayoutInputType.EMAIL,
            brandColor = Color(0xFF202124),
            minCoinsEquivalent = 5,
            processingTier = ProcessingTier.INSTANT,
            placeholder = "wallet@email.com",
        ),
        PaymentProvider(
            id = "binance_pay",
            shortCode = "BNB",
            nameEn = "Binance Pay",
            nameAm = "ባይናንስ ፔይ (Binance)",
            countryIso = "GLOBAL",
            category = PaymentCategory.UNIVERSAL_GLOBAL,
            inputType = PayoutInputType.EMAIL,
            brandColor = Color(0xFFF3BA2F),
            minCoinsEquivalent = 5,
            processingTier = ProcessingTier.INSTANT,
            placeholder = "Binance ID or Email",
        ),
        PaymentProvider(
            id = "usdt",
            shortCode = "USDT",
            nameEn = "USDT (TRC-20)",
            nameAm = "ዩኤስዲቲ (TRC-20)",
            countryIso = "GLOBAL",
            category = PaymentCategory.UNIVERSAL_GLOBAL,
            inputType = PayoutInputType.CRYPTO_TRC20,
            brandColor = Color(0xFF26A17B),
            minCoinsEquivalent = 10,
            processingTier = ProcessingTier.INSTANT,
            placeholder = "TXyz... (34 chars)",
        ),
        PaymentProvider(
            id = "swift_wire",
            shortCode = "SWFT",
            nameEn = "SWIFT International Wire",
            nameAm = "ዓለም አቀፍ የባንክ ዝውውር (SWIFT)",
            countryIso = "GLOBAL",
            category = PaymentCategory.UNIVERSAL_GLOBAL,
            inputType = PayoutInputType.IBAN_OR_SWIFT,
            brandColor = Color(0xFF37474F),
            minCoinsEquivalent = 20,
            processingTier = ProcessingTier.INTERNATIONAL,
            placeholder = "IBAN / SWIFT BIC + Account",
        ),
    )

    // Country-Specific Local Banks & Transfer Methods
    private val localProvidersByCountry: Map<String, List<PaymentProvider>> = mapOf(
        "ET" to listOf(
            PaymentProvider("cbe", "CBE", "Commercial Bank of Ethiopia", "የኢትዮጵያ ንግድ ባንክ (CBE)", "ET", PaymentCategory.LOCAL_COUNTRY, PayoutInputType.BANK_ACCOUNT, Color(0xFF6B2D8B), 5, ProcessingTier.BANK_HOURS, "1000123456789"),
            PaymentProvider("telebirr", "TB", "Telebirr", "ቴሌብር (Telebirr)", "ET", PaymentCategory.LOCAL_COUNTRY, PayoutInputType.MOBILE_PHONE, Color(0xFF009FE3), 5, ProcessingTier.INSTANT, "0911234567"),
            PaymentProvider("awash", "AWB", "Awash Bank", "አዋሽ ባንክ", "ET", PaymentCategory.LOCAL_COUNTRY, PayoutInputType.BANK_ACCOUNT, Color(0xFF1A4B8C), 5, ProcessingTier.BANK_HOURS, "01320123456700"),
            PaymentProvider("boa", "BoA", "Bank of Abyssinia", "አቢሲኒያ ባንክ", "ET", PaymentCategory.LOCAL_COUNTRY, PayoutInputType.BANK_ACCOUNT, Color(0xFFC88A12), 5, ProcessingTier.BANK_HOURS, "102345678"),
            PaymentProvider("dashen", "DSH", "Dashen Bank", "ዳሽን ባንክ", "ET", PaymentCategory.LOCAL_COUNTRY, PayoutInputType.BANK_ACCOUNT, Color(0xFF1F3C88), 5, ProcessingTier.BANK_HOURS, "5012345678011"),
            PaymentProvider("cbebirr", "CB", "CBE Birr", "ሲቢኢ ብር (CBE Birr)", "ET", PaymentCategory.LOCAL_COUNTRY, PayoutInputType.MOBILE_PHONE, Color(0xFF7B3294), 5, ProcessingTier.INSTANT, "0911234567"),
            PaymentProvider("mpesa_et", "MP", "M-Pesa Ethiopia", "ኤም-ፔሳ ኢትዮጵያ", "ET", PaymentCategory.LOCAL_COUNTRY, PayoutInputType.MOBILE_PHONE, Color(0xFF1DB954), 5, ProcessingTier.INSTANT, "0712345678"),
            PaymentProvider("coop", "COOP", "Cooperative Bank of Oromia", "የኦሮሚያ ኅብረት ሥራ ባንክ", "ET", PaymentCategory.LOCAL_COUNTRY, PayoutInputType.BANK_ACCOUNT, Color(0xFF0094D4), 5, ProcessingTier.BANK_HOURS, "1000012345678"),
            PaymentProvider("amole", "AML", "Amole Wallet", "አሞሌ (Amole)", "ET", PaymentCategory.LOCAL_COUNTRY, PayoutInputType.MOBILE_PHONE, Color(0xFF28559A), 5, ProcessingTier.INSTANT, "0911234567"),
            PaymentProvider("chapa", "CHP", "Chapa Pay", "ቻፓ (Chapa)", "ET", PaymentCategory.LOCAL_COUNTRY, PayoutInputType.EMAIL, Color(0xFF3E9C35), 5, ProcessingTier.INSTANT, "name@example.com"),
            PaymentProvider("wegagen", "WGB", "Wegagen Bank", "ወጋገን ባንክ", "ET", PaymentCategory.LOCAL_COUNTRY, PayoutInputType.BANK_ACCOUNT, Color(0xFFD95B16), 5, ProcessingTier.BANK_HOURS, "004567891012"),
            PaymentProvider("hibret", "HBT", "Hibret Bank", "ኅብረት ባንክ", "ET", PaymentCategory.LOCAL_COUNTRY, PayoutInputType.BANK_ACCOUNT, Color(0xFF007F7F), 5, ProcessingTier.BANK_HOURS, "108012345678"),
            PaymentProvider("zemen", "ZMN", "Zemen Bank", "ዘመን ባንክ", "ET", PaymentCategory.LOCAL_COUNTRY, PayoutInputType.BANK_ACCOUNT, Color(0xFFB71C1C), 5, ProcessingTier.BANK_HOURS, "1032410012345011"),
            PaymentProvider("nib", "NIB", "Nib International Bank", "ንብ ኢንተርናሽናል ባንክ", "ET", PaymentCategory.LOCAL_COUNTRY, PayoutInputType.BANK_ACCOUNT, Color(0xFF8C5319), 5, ProcessingTier.BANK_HOURS, "7000012345678"),
            PaymentProvider("abay", "ABY", "Abay Bank", "አባይ ባንክ", "ET", PaymentCategory.LOCAL_COUNTRY, PayoutInputType.BANK_ACCOUNT, Color(0xFF0B6E4F), 5, ProcessingTier.BANK_HOURS, "1234567890123"),
        ),
        "KE" to listOf(
            PaymentProvider("mpesa_ke", "MP", "M-Pesa Kenya", "ኤም-ፔሳ ኬንያ", "KE", PaymentCategory.LOCAL_COUNTRY, PayoutInputType.MOBILE_PHONE, Color(0xFF1DB954), 5, ProcessingTier.INSTANT, "0712345678"),
            PaymentProvider("equity_ke", "EQT", "Equity Bank Kenya", "ኢኩዊቲ ባንክ ኬንያ", "KE", PaymentCategory.LOCAL_COUNTRY, PayoutInputType.BANK_ACCOUNT, Color(0xFF8C2D19), 5, ProcessingTier.BANK_HOURS, "0123456789012"),
            PaymentProvider("kcb_ke", "KCB", "KCB Bank Kenya", "ኬሲቢ ባንክ ኬንያ", "KE", PaymentCategory.LOCAL_COUNTRY, PayoutInputType.BANK_ACCOUNT, Color(0xFF2E7D32), 5, ProcessingTier.BANK_HOURS, "1123456789"),
            PaymentProvider("coop_ke", "COOP", "Co-operative Bank Kenya", "ኮኦፕሬቲቭ ባንክ ኬንያ", "KE", PaymentCategory.LOCAL_COUNTRY, PayoutInputType.BANK_ACCOUNT, Color(0xFF00695C), 5, ProcessingTier.BANK_HOURS, "01100123456700"),
            PaymentProvider("airtel_ke", "AIR", "Airtel Money Kenya", "ኤርቴል ገንዘብ ኬንያ", "KE", PaymentCategory.LOCAL_COUNTRY, PayoutInputType.MOBILE_PHONE, Color(0xFFD32F2F), 5, ProcessingTier.INSTANT, "0733123456"),
        ),
        "NG" to listOf(
            PaymentProvider("opay_ng", "OPAY", "OPay Nigeria", "ኦፔይ (OPay)", "NG", PaymentCategory.LOCAL_COUNTRY, PayoutInputType.MOBILE_PHONE, Color(0xFF00B876), 5, ProcessingTier.INSTANT, "08012345678"),
            PaymentProvider("gtbank_ng", "GTB", "GTBank (Guaranty Trust)", "ጂቲ ባንክ (GTBank)", "NG", PaymentCategory.LOCAL_COUNTRY, PayoutInputType.BANK_ACCOUNT, Color(0xFFD84315), 5, ProcessingTier.BANK_HOURS, "0123456789"),
            PaymentProvider("access_ng", "ACC", "Access Bank Nigeria", "አክሰስ ባንክ", "NG", PaymentCategory.LOCAL_COUNTRY, PayoutInputType.BANK_ACCOUNT, Color(0xFF1565C0), 5, ProcessingTier.BANK_HOURS, "0012345678"),
            PaymentProvider("zenith_ng", "ZEN", "Zenith Bank", "ዘኒት ባንክ", "NG", PaymentCategory.LOCAL_COUNTRY, PayoutInputType.BANK_ACCOUNT, Color(0xFFC62828), 5, ProcessingTier.BANK_HOURS, "2012345678"),
            PaymentProvider("kuda_ng", "KUD", "Kuda Microfinance Bank", "ኩዳ ባንክ (Kuda)", "NG", PaymentCategory.LOCAL_COUNTRY, PayoutInputType.BANK_ACCOUNT, Color(0xFF4A148C), 5, ProcessingTier.INSTANT, "2001234567"),
        ),
        "US" to listOf(
            PaymentProvider("zelle_us", "ZLL", "Zelle Instant Transfer", "ዜሌ (Zelle)", "US", PaymentCategory.LOCAL_COUNTRY, PayoutInputType.EMAIL, Color(0xFF6D1ED4), 5, ProcessingTier.INSTANT, "you@email.com"),
            PaymentProvider("cashapp_us", "CASH", "Cash App", "ካሽ አፕ (Cash App)", "US", PaymentCategory.LOCAL_COUNTRY, PayoutInputType.EMAIL, Color(0xFF00D632), 5, ProcessingTier.INSTANT, "you@email.com"),
            PaymentProvider("chase_us", "CHS", "JPMorgan Chase (ACH)", "ቼዝ ባንክ (Chase)", "US", PaymentCategory.LOCAL_COUNTRY, PayoutInputType.BANK_ACCOUNT, Color(0xFF117ACA), 5, ProcessingTier.BANK_HOURS, "123456789012"),
            PaymentProvider("bofa_us", "BOA", "Bank of America (ACH)", "ባንክ ኦፍ አሜሪካ", "US", PaymentCategory.LOCAL_COUNTRY, PayoutInputType.BANK_ACCOUNT, Color(0xFFD32F2F), 5, ProcessingTier.BANK_HOURS, "001234567890"),
            PaymentProvider("wells_us", "WFB", "Wells Fargo (ACH)", "ዌልስ ፋርጎ ባንክ", "US", PaymentCategory.LOCAL_COUNTRY, PayoutInputType.BANK_ACCOUNT, Color(0xFFB71C1C), 5, ProcessingTier.BANK_HOURS, "9876543210"),
        ),
        "GB" to listOf(
            PaymentProvider("barclays_gb", "BAR", "Barclays UK (Faster Payments)", "ባርክሌይስ ባንክ (UK)", "GB", PaymentCategory.LOCAL_COUNTRY, PayoutInputType.BANK_ACCOUNT, Color(0xFF00AEEF), 5, ProcessingTier.INSTANT, "20123412345678"),
            PaymentProvider("hsbc_gb", "HSBC", "HSBC UK", "ኤችኤስቢሲ ባንክ (UK)", "GB", PaymentCategory.LOCAL_COUNTRY, PayoutInputType.BANK_ACCOUNT, Color(0xFFDB0011), 5, ProcessingTier.BANK_HOURS, "40123412345678"),
            PaymentProvider("lloyds_gb", "LLY", "Lloyds Bank", "ሎይድስ ባንክ", "GB", PaymentCategory.LOCAL_COUNTRY, PayoutInputType.BANK_ACCOUNT, Color(0xFF006A4D), 5, ProcessingTier.BANK_HOURS, "30123412345678"),
            PaymentProvider("monzo_gb", "MNZ", "Monzo UK", "ሞንዞ (Monzo)", "GB", PaymentCategory.LOCAL_COUNTRY, PayoutInputType.BANK_ACCOUNT, Color(0xFFFF4F5E), 5, ProcessingTier.INSTANT, "04000412345678"),
            PaymentProvider("revolut_gb", "REV", "Revolut UK", "ሪቮሉት (Revolut)", "GB", PaymentCategory.LOCAL_COUNTRY, PayoutInputType.EMAIL, Color(0xFF191C1F), 5, ProcessingTier.INSTANT, "you@email.com"),
        ),
        "EU" to listOf(
            PaymentProvider("sepa_eu", "SEPA", "SEPA Instant Bank Transfer", "ሴፓ የባንክ ዝውውር (SEPA)", "EU", PaymentCategory.LOCAL_COUNTRY, PayoutInputType.IBAN_OR_SWIFT, Color(0xFF003399), 5, ProcessingTier.INSTANT, "DE89370400440532013000"),
            PaymentProvider("deutsche_eu", "DB", "Deutsche Bank", "ዶይቸ ባንክ", "EU", PaymentCategory.LOCAL_COUNTRY, PayoutInputType.IBAN_OR_SWIFT, Color(0xFF0018A8), 5, ProcessingTier.BANK_HOURS, "DE44500105175407324931"),
            PaymentProvider("bnp_eu", "BNP", "BNP Paribas", "ቢኤንፒ ፓሪባስ", "EU", PaymentCategory.LOCAL_COUNTRY, PayoutInputType.IBAN_OR_SWIFT, Color(0xFF00915A), 5, ProcessingTier.BANK_HOURS, "FR7630006000011234567890189"),
            PaymentProvider("revolut_eu", "REV", "Revolut EU", "ሪቮሉት አውሮፓ", "EU", PaymentCategory.LOCAL_COUNTRY, PayoutInputType.EMAIL, Color(0xFF191C1F), 5, ProcessingTier.INSTANT, "you@email.com"),
            PaymentProvider("n26_eu", "N26", "N26 Digital Bank", "ኤን26 ባንክ (N26)", "EU", PaymentCategory.LOCAL_COUNTRY, PayoutInputType.IBAN_OR_SWIFT, Color(0xFF36A18B), 5, ProcessingTier.INSTANT, "DE12100110012621234567"),
        ),
        "AE" to listOf(
            PaymentProvider("enbd_ae", "ENBD", "Emirates NBD", "ኤሚሬትስ ኤንቢዲ ባንክ", "AE", PaymentCategory.LOCAL_COUNTRY, PayoutInputType.IBAN_OR_SWIFT, Color(0xFF072447), 5, ProcessingTier.BANK_HOURS, "AE070331234567890123456"),
            PaymentProvider("fab_ae", "FAB", "First Abu Dhabi Bank (FAB)", "ፈርስት አቡዳቢ ባንክ", "AE", PaymentCategory.LOCAL_COUNTRY, PayoutInputType.IBAN_OR_SWIFT, Color(0xFF0033A0), 5, ProcessingTier.BANK_HOURS, "AE260211000000230064016"),
            PaymentProvider("adcb_ae", "ADCB", "Abu Dhabi Commercial Bank", "አቡዳቢ ንግድ ባንክ", "AE", PaymentCategory.LOCAL_COUNTRY, PayoutInputType.IBAN_OR_SWIFT, Color(0xFFC8102E), 5, ProcessingTier.BANK_HOURS, "AE460030010203040506070"),
            PaymentProvider("eand_ae", "e&", "e& money UAE", "ኢ-ኤንድ መኒ (e& money)", "AE", PaymentCategory.LOCAL_COUNTRY, PayoutInputType.MOBILE_PHONE, Color(0xFFE00800), 5, ProcessingTier.INSTANT, "+971501234567"),
        ),
        "SA" to listOf(
            PaymentProvider("alrajhi_sa", "ARB", "Al Rajhi Bank", "አል ራጂ ባንክ", "SA", PaymentCategory.LOCAL_COUNTRY, PayoutInputType.IBAN_OR_SWIFT, Color(0xFF005EB8), 5, ProcessingTier.BANK_HOURS, "SA0380000000608010167519"),
            PaymentProvider("snb_sa", "SNB", "Saudi National Bank (SNB)", "የሳውዲ ብሔራዊ ባንክ", "SA", PaymentCategory.LOCAL_COUNTRY, PayoutInputType.IBAN_OR_SWIFT, Color(0xFF006C35), 5, ProcessingTier.BANK_HOURS, "SA4420000001234567891234"),
            PaymentProvider("stcpay_sa", "STC", "STC Pay", "ኤስቲሲ ፔይ (STC Pay)", "SA", PaymentCategory.LOCAL_COUNTRY, PayoutInputType.MOBILE_PHONE, Color(0xFF4F008C), 5, ProcessingTier.INSTANT, "+966501234567"),
            PaymentProvider("riyad_sa", "RYB", "Riyad Bank", "ሪያድ ባንክ", "SA", PaymentCategory.LOCAL_COUNTRY, PayoutInputType.IBAN_OR_SWIFT, Color(0xFF1A4B8C), 5, ProcessingTier.BANK_HOURS, "SA1520000001234567891234"),
        ),
        "ZA" to listOf(
            PaymentProvider("fnb_za", "FNB", "First National Bank (FNB)", "ኤፍኤንቢ ባንክ (FNB)", "ZA", PaymentCategory.LOCAL_COUNTRY, PayoutInputType.BANK_ACCOUNT, Color(0xFF009999), 5, ProcessingTier.BANK_HOURS, "62123456789"),
            PaymentProvider("std_za", "SBSA", "Standard Bank SA", "ስታንዳርድ ባንክ", "ZA", PaymentCategory.LOCAL_COUNTRY, PayoutInputType.BANK_ACCOUNT, Color(0xFF0033A1), 5, ProcessingTier.BANK_HOURS, "0123456789"),
            PaymentProvider("capitec_za", "CAP", "Capitec Bank", "ካፒቴክ ባንክ", "ZA", PaymentCategory.LOCAL_COUNTRY, PayoutInputType.BANK_ACCOUNT, Color(0xFF004B87), 5, ProcessingTier.INSTANT, "1412345678"),
            PaymentProvider("absa_za", "ABSA", "Absa Bank South Africa", "አብሳ ባንክ", "ZA", PaymentCategory.LOCAL_COUNTRY, PayoutInputType.BANK_ACCOUNT, Color(0xFFAF144B), 5, ProcessingTier.BANK_HOURS, "4012345678"),
        ),
        "IN" to listOf(
            PaymentProvider("upi_in", "UPI", "UPI (GPay / PhonePe / Paytm)", "ዩፒአይ ፈጣን ክፍያ (UPI)", "IN", PaymentCategory.LOCAL_COUNTRY, PayoutInputType.EMAIL, Color(0xFF5F259F), 5, ProcessingTier.INSTANT, "name@upi"),
            PaymentProvider("sbi_in", "SBI", "State Bank of India (SBI)", "ስቴት ባንክ ኦፍ ኢንዲያ", "IN", PaymentCategory.LOCAL_COUNTRY, PayoutInputType.BANK_ACCOUNT, Color(0xFF1C4E9C), 5, ProcessingTier.BANK_HOURS, "20123456789"),
            PaymentProvider("hdfc_in", "HDFC", "HDFC Bank", "ኤችዲኤፍሲ ባንክ", "IN", PaymentCategory.LOCAL_COUNTRY, PayoutInputType.BANK_ACCOUNT, Color(0xFF004C8F), 5, ProcessingTier.BANK_HOURS, "50100123456789"),
            PaymentProvider("icici_in", "ICIC", "ICICI Bank", "አይሲአይሲአይ ባንክ", "IN", PaymentCategory.LOCAL_COUNTRY, PayoutInputType.BANK_ACCOUNT, Color(0xFFB02A30), 5, ProcessingTier.BANK_HOURS, "000405123456"),
        ),
        "CA" to listOf(
            PaymentProvider("interac_ca", "INT", "Interac e-Transfer", "ኢንተራክ (Interac)", "CA", PaymentCategory.LOCAL_COUNTRY, PayoutInputType.EMAIL, Color(0xFFF5B700), 5, ProcessingTier.INSTANT, "you@email.com"),
            PaymentProvider("rbc_ca", "RBC", "RBC Royal Bank", "አርቢሲ ሮያል ባንክ", "CA", PaymentCategory.LOCAL_COUNTRY, PayoutInputType.BANK_ACCOUNT, Color(0xFF005DAA), 5, ProcessingTier.BANK_HOURS, "003123456789"),
            PaymentProvider("td_ca", "TD", "TD Canada Trust", "ቲዲ ካናዳ ባንክ", "CA", PaymentCategory.LOCAL_COUNTRY, PayoutInputType.BANK_ACCOUNT, Color(0xFF008A00), 5, ProcessingTier.BANK_HOURS, "004123456789"),
            PaymentProvider("scotia_ca", "BNS", "Scotiabank", "ስኮሻ ባንክ", "CA", PaymentCategory.LOCAL_COUNTRY, PayoutInputType.BANK_ACCOUNT, Color(0xFFEC111A), 5, ProcessingTier.BANK_HOURS, "002123456789"),
        ),
    )

    fun localProvidersForCountry(isoCode: String): List<PaymentProvider> =
        localProvidersByCountry[CountryRegistry.normalizeIso(isoCode)]
            ?: localProvidersByCountry["ET"].orEmpty()

    val allProviders: List<PaymentProvider> =
        localProvidersByCountry.values.flatten() + universalProviders

    fun findById(id: String): PaymentProvider? = allProviders.firstOrNull { it.id == id }

    // Recharge is exclusively available via Commercial Bank of Ethiopia (CBE); all others show "Coming Soon".
    const val ACTIVE_RECHARGE_PROVIDER_ID: String = "cbe"

    fun isRechargeProviderAvailable(providerId: String): Boolean =
        providerId == ACTIVE_RECHARGE_PROVIDER_ID

    fun defaultRechargeProvider(): PaymentProvider =
        findById(ACTIVE_RECHARGE_PROVIDER_ID) ?: localProvidersForCountry("ET").first()

    /**
     * Returns local recharge banks with CBE pinned first as the active deposit channel,
     * followed by the remaining local banks marked as Coming Soon.
     */
    fun rechargeLocalProvidersForCountry(isoCode: String): List<PaymentProvider> {
        val cbe = defaultRechargeProvider()
        val countryLocal = localProvidersForCountry(isoCode).filterNot { it.id == ACTIVE_RECHARGE_PROVIDER_ID }
        return listOf(cbe) + countryLocal
    }

    // Withdrawal payout channels are strictly Telebirr, CBE, Dashen Bank, and Cooperative Bank of Oromia (Coop).
    val withdrawalProviderIds: List<String> = listOf("telebirr", "cbe", "dashen", "coop")

    val withdrawalProviders: List<PaymentProvider> =
        withdrawalProviderIds.mapNotNull { id -> findById(id) }

    fun isWithdrawalProviderAllowed(providerId: String): Boolean =
        providerId in withdrawalProviderIds

    fun validateIdentifier(provider: PaymentProvider, rawInput: String): Boolean {
        val cleaned = rawInput.trim().replace(" ", "").replace("-", "")
        return when (provider.inputType) {
            PayoutInputType.BANK_ACCOUNT -> cleaned.length in 8..20 && cleaned.all { it.isDigit() }
            PayoutInputType.MOBILE_PHONE -> {
                val digitsOnly = cleaned.removePrefix("+")
                digitsOnly.length in 9..15 && digitsOnly.all { it.isDigit() }
            }
            PayoutInputType.EMAIL -> {
                val emailRegex = Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+(\\.[A-Za-z]{2,})?$")
                emailRegex.matches(rawInput.trim()) && rawInput.trim().contains("@")
            }
            PayoutInputType.CRYPTO_TRC20 -> {
                cleaned.startsWith("T") && cleaned.length == 34 && cleaned.all { it.isLetterOrDigit() }
            }
            PayoutInputType.CARD_NUMBER -> {
                cleaned.length in 13..19 && cleaned.all { it.isDigit() }
            }
            PayoutInputType.IBAN_OR_SWIFT -> {
                cleaned.length in 10..34 && cleaned.all { it.isLetterOrDigit() }
            }
        }
    }

    fun validateTransactionReference(rawRef: String): Boolean {
        val trimmed = rawRef.trim()
        if (trimmed.length !in 6..42) return false
        val allowed = trimmed.all { it.isLetterOrDigit() || it == '-' || it == '_' || it == '/' || it == ' ' }
        val alnumCount = trimmed.count { it.isLetterOrDigit() }
        return allowed && alnumCount >= 6
    }

    fun depositAccountFor(provider: PaymentProvider): DepositAccountDetails {
        explicitDepositAccounts[provider.id]?.let { return it }
        val digitsSeed = (provider.id.hashCode().toLong() and 0x7FFFFFFFL)
        val suffix8 = (10_000_000L + (digitsSeed % 89_999_999L)).toString()
        val holder = "GOAT Digital Platform Ltd"
        return when (provider.inputType) {
            PayoutInputType.BANK_ACCOUNT -> DepositAccountDetails(
                accountHolderName = holder,
                accountNumber = "1000$suffix8",
                branchOrNetwork = "${provider.nameEn} • Corporate Settlement",
            )
            PayoutInputType.MOBILE_PHONE -> DepositAccountDetails(
                accountHolderName = holder,
                accountNumber = "+2547${suffix8.take(8)}",
                branchOrNetwork = "${provider.nameEn} • Merchant Deposit",
            )
            PayoutInputType.EMAIL -> DepositAccountDetails(
                accountHolderName = holder,
                accountNumber = "deposits.${provider.id}@goatplatform.app",
                branchOrNetwork = "${provider.nameEn} • Instant Pay",
            )
            PayoutInputType.CRYPTO_TRC20 -> DepositAccountDetails(
                accountHolderName = "GOAT Treasury Wallet",
                accountNumber = "TG7xK9mP4vQ2rL8wN5sB3cJ6hF1dY9aE2u",
                branchOrNetwork = "TRON Network (TRC-20 Only)",
            )
            PayoutInputType.CARD_NUMBER -> DepositAccountDetails(
                accountHolderName = holder,
                accountNumber = "GOAT-CARD-MERCHANT-${provider.shortCode}",
                branchOrNetwork = "Visa / Mastercard Deposit Gateway",
            )
            PayoutInputType.IBAN_OR_SWIFT -> DepositAccountDetails(
                accountHolderName = holder,
                accountNumber = "${provider.countryIso}44GOAT0001$suffix8",
                branchOrNetwork = "${provider.nameEn} • IBAN / SWIFT",
            )
        }
    }

    private val explicitDepositAccounts: Map<String, DepositAccountDetails> = mapOf(
        // Ethiopia Local Banks & Mobile Money
        "cbe" to DepositAccountDetails("GOAT Digital Platform PLC", "1000548291734", "Addis Ababa Main Branch"),
        "telebirr" to DepositAccountDetails("GOAT Digital Platform PLC", "0911884422", "Telebirr SuperApp Merchant"),
        "awash" to DepositAccountDetails("GOAT Digital Platform PLC", "01320489125600", "Bole Medhanialem Branch"),
        "boa" to DepositAccountDetails("GOAT Digital Platform PLC", "108452916", "Abyssinia Head Office"),
        "dashen" to DepositAccountDetails("GOAT Digital Platform PLC", "5018923476011", "Dashen Addis Main Branch"),
        "cbebirr" to DepositAccountDetails("GOAT Digital Platform PLC", "0911884422", "CBE Birr Merchant Wallet"),
        "mpesa_et" to DepositAccountDetails("GOAT Digital Platform PLC", "0712884422", "M-Pesa Safaricom Ethiopia"),
        "coop" to DepositAccountDetails("GOAT Digital Platform PLC", "1000084521936", "Finfinne Corporate Branch"),
        "amole" to DepositAccountDetails("GOAT Digital Platform PLC", "0911884422", "Amole Merchant Wallet"),
        "chapa" to DepositAccountDetails("GOAT Digital Platform PLC", "deposits@goatplatform.et", "Chapa Merchant Pay"),
        "wegagen" to DepositAccountDetails("GOAT Digital Platform PLC", "004589231047", "Addis Ababa Main Branch"),
        "hibret" to DepositAccountDetails("GOAT Digital Platform PLC", "108045912834", "Hibret Tower Branch"),
        "zemen" to DepositAccountDetails("GOAT Digital Platform PLC", "1032410089452011", "Kazanchis Main Branch"),
        "nib" to DepositAccountDetails("GOAT Digital Platform PLC", "7000048291563", "Nib Head Office Branch"),
        "abay" to DepositAccountDetails("GOAT Digital Platform PLC", "1234890561278", "Bole Corporate Branch"),
        // Universal Global Providers
        "visa_mc" to DepositAccountDetails("GOAT Digital Platform Ltd", "GOAT-POS-45328841", "Visa / Mastercard Merchant Deposit"),
        "paypal" to DepositAccountDetails("GOAT Digital Platform Ltd", "deposits@goatplatform.app", "PayPal Instant Merchant"),
        "wise" to DepositAccountDetails("GOAT Digital Platform Ltd", "treasury@goatplatform.app", "Wise Multi-Currency Account"),
        "payoneer" to DepositAccountDetails("GOAT Digital Platform Ltd", "billing@goatplatform.app", "Payoneer Global Receiving"),
        "skrill" to DepositAccountDetails("GOAT Digital Platform Ltd", "skrill@goatplatform.app", "Skrill Instant Wallet"),
        "google_apple_pay" to DepositAccountDetails("GOAT Digital Platform Ltd", "pay@goatplatform.app", "Google Pay / Apple Pay"),
        "binance_pay" to DepositAccountDetails("GOAT Digital Platform Ltd", "GOAT-PAY-8841920", "Binance Pay ID (Zero Fee)"),
        "usdt" to DepositAccountDetails("GOAT Treasury Wallet", "TG7xK9mP4vQ2rL8wN5sB3cJ6hF1dY9aE2u", "TRON Network (TRC-20 Only)"),
        "swift_wire" to DepositAccountDetails("GOAT Digital Platform Ltd", "GB82WEST12345698765432", "SWIFT/BIC: GOATGB2L"),
        // Kenya
        "mpesa_ke" to DepositAccountDetails("GOAT Digital Kenya Ltd", "0712884422", "M-Pesa Paybill / Till 548291"),
        "airtel_ke" to DepositAccountDetails("GOAT Digital Kenya Ltd", "0733884422", "Airtel Money Kenya Merchant"),
        // Nigeria
        "opay_ng" to DepositAccountDetails("GOAT Digital Nigeria Ltd", "8012884422", "OPay Business Account"),
        // US / UK / EU / UAE / SA / IN / CA
        "zelle_us" to DepositAccountDetails("GOAT Digital Platform LLC", "zelle@goatplatform.app", "Zelle Instant US Transfer"),
        "cashapp_us" to DepositAccountDetails("GOAT Digital Platform LLC", "\$GOATDeposits", "Cash App Cashtag"),
        "upi_in" to DepositAccountDetails("GOAT Digital India", "goatdeposits@upi", "UPI Instant Transfer"),
        "interac_ca" to DepositAccountDetails("GOAT Digital Canada", "interac@goatplatform.app", "Interac e-Transfer Auto-Deposit"),
        "stcpay_sa" to DepositAccountDetails("GOAT Digital MENA", "+966508844221", "STC Pay Merchant"),
        "eand_ae" to DepositAccountDetails("GOAT Digital MENA", "+971508844221", "e& money UAE Merchant"),
    )
}

data class DepositAccountDetails(
    val accountHolderName: String,
    val accountNumber: String,
    val branchOrNetwork: String,
)

