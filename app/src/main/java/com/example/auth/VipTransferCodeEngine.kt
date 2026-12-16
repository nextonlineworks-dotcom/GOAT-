package com.example.auth

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import java.util.Locale
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec
import kotlin.math.roundToLong

data class GeneratedTransferCodeData(
    val transactionId: String,
    val transferCode: String,
    val codeHash: String,
    val senderPhone: String,
    val senderPhoneKey: String,
    val recipientPhone: String,
    val recipientPhoneKey: String,
    val amountLocal: Double,
    val currencyCode: String,
    val amountUsd: Double,
    val createdAtMs: Long,
    val expiresAtMs: Long,
)

data class DecodedTransferCode(
    val transactionId: String,
    val canonicalCode: String,
    val codeHash: String,
    val senderPhoneKey: String,
    val recipientPhoneKey: String,
    val amountLocal: Double,
    val currencyCode: String,
    val amountUsd: Double,
    val createdAtMs: Long,
    val expiresAtMs: Long,
)

sealed interface TransferCodeDecodeResult {
    data class Valid(val data: DecodedTransferCode) : TransferCodeDecodeResult
    data object InvalidFormat : TransferCodeDecodeResult
    data object TamperedSignature : TransferCodeDecodeResult
}

/**
 * Cryptographic VIP Wallet Money Transfer code engine.
 *
 * Security design:
 * - Generates cryptographically random transaction IDs using [SecureRandom].
 * - Binds sender phone, recipient phone, exact amount (micro-cents), currency,
 *   creation timestamp, and exact 24-hour expiration timestamp into a compact binary payload.
 * - Authenticates the payload with an HMAC-SHA256 tag (10 bytes / 80 bits) verified in
 *   constant time via [MessageDigest.isEqual].
 * - Computes a full SHA-256 hex digest (`codeHash`) for indexed single-use deduplication
 *   and audit logging without exposing raw transfer codes in audit trails.
 */
object VipTransferCodeEngine {
    const val TRANSFER_EXPIRY_MS: Long = 24L * 60L * 60L * 1000L
    const val TRANSFER_EXPIRY_SEC: Long = 24L * 60L * 60L
    const val MIN_TRANSFER_USD: Double = 0.01
    const val TRANSFER_CURRENCY_COINS: String = "COINS"
    const val MIN_TRANSFER_COINS: Int = 1

    private const val CODE_PREFIX = "GOAT-TX-"
    private const val HMAC_ALGO = "HmacSHA256"
    private const val HMAC_DOMAIN_KEY = "GOAT_VIP_WALLET_TRANSFER_HMAC_2026_V1"
    private const val MAC_BYTES = 10

    private val secureRandom = SecureRandom()
    private val urlEncoder: Base64.Encoder = Base64.getUrlEncoder().withoutPadding()
    private val urlDecoder: Base64.Decoder = Base64.getUrlDecoder()
    private val codeRegex = Regex("GOAT-TX-[A-Za-z0-9_-]+", RegexOption.IGNORE_CASE)

    fun resolveTransferCoins(amountLocal: Double, currencyCode: String, amountUsd: Double): Int {
        return if (currencyCode.equals(TRANSFER_CURRENCY_COINS, ignoreCase = true)) {
            kotlin.math.round(amountLocal).toInt().coerceAtLeast(0)
        } else {
            kotlin.math.round(amountUsd / com.example.domain.BirrTapConfig.USD_PER_COIN).toInt().coerceAtLeast(0)
        }
    }

    fun formatCoinsAmount(coins: Int): String {
        val safe = coins.coerceAtLeast(0)
        val whole = String.format(Locale.US, "%,d", safe)
        return if (safe == 1) "$whole GOAT Coin" else "$whole GOAT Coins"
    }

    /**
     * Extracts strictly the `GOAT-TX-...` token if pasted inside a shared chat message,
     * or returns cleaned input while the user is typing manually.
     */
    fun extractTransferCode(raw: String): String {
        val match = codeRegex.find(raw)
        if (match != null) return match.value
        return raw.replace("`", "")
    }

    /**
     * Normalizes a registered phone number into a canonical comparison key.
     * Reuses GOAT's [VerificationCodeEngine.normalizePhone] for consistent phone identity.
     */
    fun normalizePhoneKey(rawPhone: String): String {
        val norm = VerificationCodeEngine.normalizePhone(rawPhone)
        return if (norm == "ALL" || norm.length < 7) "" else norm
    }

    fun isValidRecipientPhone(rawPhone: String): Boolean {
        val trimmed = rawPhone.trim()
        val digitsOnly = trimmed.filter { it.isDigit() }
        if (digitsOnly.length !in 9..15) return false
        return normalizePhoneKey(trimmed).isNotEmpty()
    }

    fun sha256Hex(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(Locale.US, it) }
    }

    fun generateTransactionId(): String {
        val bytes = ByteArray(6)
        secureRandom.nextBytes(bytes)
        val hex = bytes.joinToString("") { "%02X".format(Locale.US, it) }
        return "TXF-$hex"
    }

    fun generateTransferCode(
        senderPhone: String,
        recipientPhone: String,
        amountLocal: Double,
        currencyCode: String,
        amountUsd: Double,
        nowMs: Long = System.currentTimeMillis(),
    ): GeneratedTransferCodeData? {
        val senderKey = normalizePhoneKey(senderPhone)
        val recipientKey = normalizePhoneKey(recipientPhone)
        if (senderKey.isEmpty() || recipientKey.isEmpty() || senderKey == recipientKey) return null
        if (!amountLocal.isFinite() || !amountUsd.isFinite() || amountLocal <= 0.0 || amountUsd < MIN_TRANSFER_USD) {
            return null
        }
        val cleanCurrency = currencyCode.trim().uppercase(Locale.US).filter { it.isLetter() }.take(5)
        if (cleanCurrency.length < 2) return null

        val txId = generateTransactionId()
        val nonceBytes = ByteArray(6)
        secureRandom.nextBytes(nonceBytes)
        val nonceHex = nonceBytes.joinToString("") { "%02x".format(Locale.US, it) }

        // Store integer micro-cents (x10,000) to avoid floating-point drift across currencies
        val localMicro = (amountLocal * 10_000.0).roundToLong()
        val usdMicro = (amountUsd * 10_000.0).roundToLong()
        if (localMicro <= 0L || usdMicro <= 0L) return null

        val createdAtSec = nowMs / 1_000L
        val expiresAtSec = createdAtSec + TRANSFER_EXPIRY_SEC
        val createdAtExactMs = createdAtSec * 1_000L
        val expiresAtExactMs = expiresAtSec * 1_000L

        val payload = listOf(
            "V1",
            txId,
            senderKey,
            recipientKey,
            localMicro.toString(),
            cleanCurrency,
            usdMicro.toString(),
            createdAtSec.toString(),
            expiresAtSec.toString(),
            nonceHex,
        ).joinToString("|")

        val payloadBytes = payload.toByteArray(Charsets.UTF_8)
        val mac = computeHmac(payloadBytes)
        val combined = ByteArray(payloadBytes.size + mac.size)
        System.arraycopy(payloadBytes, 0, combined, 0, payloadBytes.size)
        System.arraycopy(mac, 0, combined, payloadBytes.size, mac.size)

        val code = CODE_PREFIX + urlEncoder.encodeToString(combined)
        val hash = sha256Hex(code)

        return GeneratedTransferCodeData(
            transactionId = txId,
            transferCode = code,
            codeHash = hash,
            senderPhone = senderPhone.trim(),
            senderPhoneKey = senderKey,
            recipientPhone = recipientPhone.trim(),
            recipientPhoneKey = recipientKey,
            amountLocal = localMicro / 10_000.0,
            currencyCode = cleanCurrency,
            amountUsd = usdMicro / 10_000.0,
            createdAtMs = createdAtExactMs,
            expiresAtMs = expiresAtExactMs,
        )
    }

    fun decodeTransferCode(rawInput: String): TransferCodeDecodeResult {
        val extracted = extractTransferCode(rawInput)
            .trim()
            .replace(" ", "")
            .replace("\n", "")
            .replace("\r", "")
        if (!extracted.startsWith(CODE_PREFIX, ignoreCase = true)) {
            return TransferCodeDecodeResult.InvalidFormat
        }
        val body = extracted.substring(CODE_PREFIX.length)
        if (body.length < 24) return TransferCodeDecodeResult.InvalidFormat

        val canonicalCode = CODE_PREFIX + body
        val bytes = runCatching { urlDecoder.decode(body) }.getOrNull()
            ?: return TransferCodeDecodeResult.InvalidFormat
        if (bytes.size <= MAC_BYTES + 16) return TransferCodeDecodeResult.InvalidFormat

        val payloadLen = bytes.size - MAC_BYTES
        val payloadBytes = bytes.copyOfRange(0, payloadLen)
        val providedMac = bytes.copyOfRange(payloadLen, bytes.size)
        val expectedMac = computeHmac(payloadBytes)
        if (!MessageDigest.isEqual(providedMac, expectedMac)) {
            return TransferCodeDecodeResult.TamperedSignature
        }

        val payload = String(payloadBytes, Charsets.UTF_8)
        val parts = payload.split('|')
        if (parts.size != 10 || parts[0] != "V1") {
            return TransferCodeDecodeResult.InvalidFormat
        }

        val txId = parts[1].trim()
        val senderKey = parts[2].trim()
        val recipientKey = parts[3].trim()
        val localMicro = parts[4].toLongOrNull() ?: return TransferCodeDecodeResult.InvalidFormat
        val currencyCode = parts[5].trim().uppercase(Locale.US)
        val usdMicro = parts[6].toLongOrNull() ?: return TransferCodeDecodeResult.InvalidFormat
        val createdAtSec = parts[7].toLongOrNull() ?: return TransferCodeDecodeResult.InvalidFormat
        val expiresAtSec = parts[8].toLongOrNull() ?: return TransferCodeDecodeResult.InvalidFormat
        val nonceHex = parts[9].trim()

        if (txId.isEmpty() || senderKey.isEmpty() || recipientKey.isEmpty() || senderKey == recipientKey) {
            return TransferCodeDecodeResult.InvalidFormat
        }
        if (localMicro <= 0L || usdMicro <= 0L || currencyCode.length < 2 || nonceHex.length < 8) {
            return TransferCodeDecodeResult.InvalidFormat
        }
        if (expiresAtSec != createdAtSec + TRANSFER_EXPIRY_SEC) {
            return TransferCodeDecodeResult.InvalidFormat
        }

        return TransferCodeDecodeResult.Valid(
            DecodedTransferCode(
                transactionId = txId,
                canonicalCode = canonicalCode,
                codeHash = sha256Hex(canonicalCode),
                senderPhoneKey = senderKey,
                recipientPhoneKey = recipientKey,
                amountLocal = localMicro / 10_000.0,
                currencyCode = currencyCode,
                amountUsd = usdMicro / 10_000.0,
                createdAtMs = createdAtSec * 1_000L,
                expiresAtMs = expiresAtSec * 1_000L,
            ),
        )
    }

    fun buildTransferShareMessage(
        senderName: String,
        recipientPhone: String,
        formattedAmount: String,
        transferCode: String,
        transactionId: String,
    ): String = buildString {
        appendLine("GOAT VIP Coin Transfer")
        appendLine("Amount: $formattedAmount")
        appendLine("Recipient: $recipientPhone")
        appendLine("Ref: $transactionId")
        appendLine()
        appendLine("Transfer Code (tap code to copy, valid for 24 hours):")
        appendLine("`$transferCode`")
        appendLine()
        append("Open GOAT -> Wallet -> Transfer -> Receive to claim. (- $senderName)")
    }

    fun formatCountdown(remainingMs: Long): String {
        val safeSec = (remainingMs.coerceAtLeast(0L) / 1_000L)
        val hours = safeSec / 3_600L
        val minutes = (safeSec % 3_600L) / 60L
        val seconds = safeSec % 60L
        return String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)
    }

    private fun computeHmac(payloadBytes: ByteArray): ByteArray {
        val mac = Mac.getInstance(HMAC_ALGO)
        val keySpec = SecretKeySpec(HMAC_DOMAIN_KEY.toByteArray(Charsets.UTF_8), HMAC_ALGO)
        mac.init(keySpec)
        return mac.doFinal(payloadBytes).copyOfRange(0, MAC_BYTES)
    }
}
