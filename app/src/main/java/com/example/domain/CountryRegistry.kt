package com.example.domain

import android.content.Context
import android.telephony.TelephonyManager
import com.example.localization.AppLanguage
import java.util.Locale
import java.util.TimeZone

data class SupportedCountry(
    val isoCode: String,
    val flagEmoji: String,
    val nameEn: String,
    val nameAm: String,
    val currencyCode: String,
    val currencySymbol: String,
    val currencyPerCoin: Double, // Value of 1 GOAT Coin in this country's currency
    val rechargePresetsLocal: List<Double>,
    val decimalPlaces: Int = 0,
) {
    fun localizedName(language: AppLanguage): String =
        if (language == AppLanguage.AMHARIC) nameAm else nameEn

    val minRechargeLocal: Double
        get() = currencyPerCoin * BirrTapConfig.MIN_RECHARGE_COINS_EQUIV

    val minWithdrawalLocal: Double
        get() = currencyPerCoin * BirrTapConfig.MIN_WITHDRAWAL_COINS

    val minTapPurchaseLocal: Double
        get() = currencyPerCoin * BirrTapConfig.MIN_TAP_PURCHASE_COIN_UNITS

    val maxTapPurchaseLocal: Double
        get() = currencyPerCoin * BirrTapConfig.MAX_TAP_PURCHASE_COIN_UNITS

    val tapPurchasePresetsLocal: List<Double>
        get() = BirrTapConfig.TAP_PURCHASE_PACKAGE_COIN_UNITS.map { it * currencyPerCoin }

    fun resolveTapPurchasePackageCoinUnits(localAmount: Double): Int? {
        if (localAmount <= 0.0 || currencyPerCoin <= 0.0) return null
        return BirrTapConfig.TAP_PURCHASE_PACKAGE_COIN_UNITS.firstOrNull { units ->
            kotlin.math.abs((units * currencyPerCoin) - localAmount) < 0.02
        }
    }

    fun calculatePurchasedTaps(localAmount: Double): Long {
        if (localAmount <= 0.0 || currencyPerCoin <= 0.0) return 0L
        return kotlin.math.round((localAmount / currencyPerCoin) * BirrTapConfig.TAP_PURCHASE_TAPS_PER_COIN_VALUE)
            .toLong()
            .coerceAtLeast(0L)
    }

    val minCashTransactionLocal: Double
        get() = minRechargeLocal

    /**
     * Converts a canonical USD wallet balance into this country's local currency.
     * Anchor: 1 GOAT Coin = $0.08 USD = currencyPerCoin local units.
     */
    fun usdToLocal(usdAmount: Double): Double =
        (usdAmount / BirrTapConfig.USD_PER_COIN) * currencyPerCoin

    /**
     * Converts an amount in this country's local currency into canonical USD for safe storage.
     */
    fun localToUsd(localAmount: Double): Double =
        (localAmount / currencyPerCoin) * BirrTapConfig.USD_PER_COIN

    fun formatAmount(amount: Double): String {
        val pattern = if (decimalPlaces > 0) "%,.${decimalPlaces}f" else "%,.0f"
        val formatted = String.format(Locale.US, pattern, amount)
        return when (currencyCode) {
            "USD", "GBP", "EUR", "NGN", "INR", "ZAR", "CAD" -> "$currencySymbol$formatted"
            else -> "$formatted $currencyCode"
        }
    }

    fun formatRatePerCoin(): String = formatAmount(currencyPerCoin)
}

object CountryRegistry {
    val countries: List<SupportedCountry> = listOf(
        SupportedCountry(
            isoCode = "ET",
            flagEmoji = "🇪🇹",
            nameEn = "Ethiopia",
            nameAm = "ኢትዮጵያ",
            currencyCode = "ETB",
            currencySymbol = "ETB",
            currencyPerCoin = 10.0,
            rechargePresetsLocal = listOf(500.0, 1000.0, 5000.0, 10000.0),
            decimalPlaces = 0,
        ),
        SupportedCountry(
            isoCode = "US",
            flagEmoji = "🇺🇸",
            nameEn = "United States",
            nameAm = "አሜሪካ (US)",
            currencyCode = "USD",
            currencySymbol = "$",
            currencyPerCoin = 0.08,
            rechargePresetsLocal = listOf(4.0, 10.0, 25.0, 50.0),
            decimalPlaces = 2,
        ),
        SupportedCountry(
            isoCode = "KE",
            flagEmoji = "🇰🇪",
            nameEn = "Kenya",
            nameAm = "ኬንያ",
            currencyCode = "KES",
            currencySymbol = "KES",
            currencyPerCoin = 10.0,
            rechargePresetsLocal = listOf(500.0, 1000.0, 5000.0, 10000.0),
            decimalPlaces = 0,
        ),
        SupportedCountry(
            isoCode = "NG",
            flagEmoji = "🇳🇬",
            nameEn = "Nigeria",
            nameAm = "ናይጄሪያ",
            currencyCode = "NGN",
            currencySymbol = "₦",
            currencyPerCoin = 120.0,
            rechargePresetsLocal = listOf(6000.0, 12000.0, 30000.0, 60000.0),
            decimalPlaces = 0,
        ),
        SupportedCountry(
            isoCode = "GB",
            flagEmoji = "🇬🇧",
            nameEn = "United Kingdom",
            nameAm = "እንግሊዝ (UK)",
            currencyCode = "GBP",
            currencySymbol = "£",
            currencyPerCoin = 0.06,
            rechargePresetsLocal = listOf(3.0, 10.0, 20.0, 50.0),
            decimalPlaces = 2,
        ),
        SupportedCountry(
            isoCode = "EU",
            flagEmoji = "🇪🇺",
            nameEn = "Europe (SEPA)",
            nameAm = "አውሮፓ (EU)",
            currencyCode = "EUR",
            currencySymbol = "€",
            currencyPerCoin = 0.07,
            rechargePresetsLocal = listOf(3.5, 10.0, 25.0, 50.0),
            decimalPlaces = 2,
        ),
        SupportedCountry(
            isoCode = "AE",
            flagEmoji = "🇦🇪",
            nameEn = "United Arab Emirates",
            nameAm = "የተባበሩት አረብ ኤምሬቶች",
            currencyCode = "AED",
            currencySymbol = "AED",
            currencyPerCoin = 0.30,
            rechargePresetsLocal = listOf(15.0, 30.0, 75.0, 150.0),
            decimalPlaces = 2,
        ),
        SupportedCountry(
            isoCode = "SA",
            flagEmoji = "🇸🇦",
            nameEn = "Saudi Arabia",
            nameAm = "ሳውዲ አረቢያ",
            currencyCode = "SAR",
            currencySymbol = "SAR",
            currencyPerCoin = 0.30,
            rechargePresetsLocal = listOf(15.0, 30.0, 75.0, 150.0),
            decimalPlaces = 2,
        ),
        SupportedCountry(
            isoCode = "ZA",
            flagEmoji = "🇿🇦",
            nameEn = "South Africa",
            nameAm = "ደቡብ አፍሪካ",
            currencyCode = "ZAR",
            currencySymbol = "R",
            currencyPerCoin = 1.50,
            rechargePresetsLocal = listOf(75.0, 150.0, 300.0, 750.0),
            decimalPlaces = 2,
        ),
        SupportedCountry(
            isoCode = "IN",
            flagEmoji = "🇮🇳",
            nameEn = "India",
            nameAm = "ሕንድ",
            currencyCode = "INR",
            currencySymbol = "₹",
            currencyPerCoin = 7.0,
            rechargePresetsLocal = listOf(350.0, 700.0, 1500.0, 3500.0),
            decimalPlaces = 0,
        ),
        SupportedCountry(
            isoCode = "CA",
            flagEmoji = "🇨🇦",
            nameEn = "Canada",
            nameAm = "ካናዳ",
            currencyCode = "CAD",
            currencySymbol = "CA$",
            currencyPerCoin = 0.11,
            rechargePresetsLocal = listOf(5.5, 15.0, 30.0, 60.0),
            decimalPlaces = 2,
        ),
    )

    private val euMembers = setOf(
        "DE", "FR", "IT", "ES", "NL", "BE", "AT", "IE", "PT", "FI", "GR", "LU", "SK", "SI", "EE", "LV", "LT", "CY", "MT", "HR"
    )

    fun byIso(iso: String?): SupportedCountry {
        val normalized = normalizeIso(iso)
        return countries.firstOrNull { it.isoCode == normalized } ?: countries.first()
    }

    fun normalizeIso(rawIso: String?): String {
        val upper = rawIso?.trim()?.uppercase(Locale.US).orEmpty()
        if (upper.isEmpty()) return "ET"
        if (upper in euMembers) return "EU"
        return if (countries.any { it.isoCode == upper }) upper else "US"
    }

    /**
     * Privacy-friendly, zero-permission country detection using SIM/Network ISO, Device Locale, and TimeZone.
     */
    fun detectDeviceCountryIso(context: Context): String {
        try {
            val tm = context.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager
            val networkIso = tm?.networkCountryIso?.trim()?.uppercase(Locale.US).orEmpty()
            if (networkIso.length == 2) return normalizeIso(networkIso)

            val simIso = tm?.simCountryIso?.trim()?.uppercase(Locale.US).orEmpty()
            if (simIso.length == 2) return normalizeIso(simIso)
        } catch (_: Exception) {
            // Fall through cleanly to TimeZone / Locale
        }

        val tz = TimeZone.getDefault().id
        val tzIso = when {
            tz.contains("Addis_Ababa", ignoreCase = true) -> "ET"
            tz.contains("Nairobi", ignoreCase = true) -> "KE"
            tz.contains("Lagos", ignoreCase = true) -> "NG"
            tz.contains("London", ignoreCase = true) -> "GB"
            tz.contains("Dubai", ignoreCase = true) -> "AE"
            tz.contains("Riyadh", ignoreCase = true) -> "SA"
            tz.contains("Johannesburg", ignoreCase = true) -> "ZA"
            tz.contains("Kolkata", ignoreCase = true) || tz.contains("Calcutta", ignoreCase = true) -> "IN"
            tz.contains("Toronto", ignoreCase = true) || tz.contains("Vancouver", ignoreCase = true) -> "CA"
            tz.startsWith("Europe/", ignoreCase = true) -> "EU"
            else -> null
        }
        if (tzIso != null) return tzIso

        val localeCountry = Locale.getDefault().country
        if (localeCountry.length == 2) return normalizeIso(localeCountry)
        return "ET"
    }
}
