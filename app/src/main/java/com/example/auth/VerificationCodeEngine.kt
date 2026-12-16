package com.example.auth

import java.math.BigInteger
import java.security.MessageDigest
import java.util.Locale

sealed interface VerificationResult {
    data class Valid(val canonicalCode: String) : VerificationResult
    data object InvalidFormat : VerificationResult
    data object AlreadyUsed : VerificationResult
    data object Expired : VerificationResult
    data object Mismatch : VerificationResult
}

data class GeneratedCodeOutput(
    val code: String,
    val normalizedPhone: String,
    val normalizedAmount: String,
    val normalizedRef: String,
    val expiryEpochSeconds: Long,
)

/**
 * Deterministic, tamper-proof offline cryptographic verification code engine.
 *
 * Format: `XXXXX-XXXXX` (10 Base36 uppercase characters)
 * - First 5 chars (`expiryBase36`): Expiry timestamp in minutes since Jan 1, 2026 UTC (1767225600), Base36 zero-padded.
 * - Last 5 chars (`sigBase36`): SHA-256(`$normPhone:$normAmount:$normRef:$expiryMinutesSinceEpoch:$APP_VERIFICATION_SALT`)
 *   taken modulo 36^5 (60,466,176), Base36 zero-padded to 5 chars.
 */
object VerificationCodeEngine {
    const val EPOCH_SECONDS: Long = 1_767_225_600L // Jan 1, 2026 00:00:00 UTC
    const val MODULUS: Long = 60_466_176L // 36^5
    const val APP_VERIFICATION_SALT: String = "GOAT_VERIFY_SALT_2026_V1"
    const val CLOCK_SKEW_GRACE_SECONDS: Long = 120L // 2-minute tolerance for offline device clock drift

    private val MODULUS_BIG: BigInteger = BigInteger.valueOf(MODULUS)
    private val COUNTRY_PREFIXES = listOf(
        "251", "254", "256", "255", "234", "233", "971", "966", "27", "20", "91", "44", "1",
    )

    private val AMBIGUOUS_CHAR_GROUPS: Map<Char, List<Char>> = mapOf(
        '0' to listOf('0', 'O'),
        'O' to listOf('O', '0'),
        '1' to listOf('1', 'I', 'L'),
        'I' to listOf('I', '1', 'L'),
        'L' to listOf('L', '1', 'I'),
        '2' to listOf('2', 'Z'),
        'Z' to listOf('Z', '2'),
        '5' to listOf('5', 'S'),
        'S' to listOf('S', '5'),
        '8' to listOf('8', 'B'),
        'B' to listOf('B', '8'),
        '6' to listOf('6', 'G'),
        'G' to listOf('G', '6'),
    )

    fun normalizePhone(rawPhone: String): String {
        val trimmed = rawPhone.trim().uppercase(Locale.US)
        if (trimmed == "ALL") return "ALL"
        var digits = trimmed.filter { it.isDigit() }
        if (digits.isEmpty()) return ""
        for (prefix in COUNTRY_PREFIXES) {
            if (digits.startsWith(prefix) && digits.length - prefix.length >= 9) {
                digits = digits.removePrefix(prefix)
                break
            }
        }
        digits = digits.trimStart('0')
        return digits.ifEmpty { "0" }
    }

    fun normalizeAmount(rawAmount: String): String {
        val cleaned = rawAmount.trim().replace(",", "").replace(" ", "")
        val parsed = cleaned.toDoubleOrNull() ?: return cleaned
        return if (parsed % 1.0 == 0.0) {
            parsed.toLong().toString()
        } else {
            String.format(Locale.US, "%.2f", parsed).trimEnd('0').trimEnd('.')
        }
    }

    fun normalizeAmount(amount: Double): String {
        val absVal = kotlin.math.abs(amount)
        return if (kotlin.math.abs(absVal - absVal.toLong().toDouble()) < 0.0005) {
            absVal.toLong().toString()
        } else {
            String.format(Locale.US, "%.2f", absVal).trimEnd('0').trimEnd('.')
        }
    }

    /**
     * Canonical alphanumeric normalization for bank FT codes and GOAT transaction numbers
     * (e.g., `FT-26119-ABC12`, `FT 26119 ABC12`, and `FT26119ABC12` all produce `FT26119ABC12`).
     */
    fun normalizeReference(rawRef: String): String {
        return rawRef.trim().filter { it.isLetterOrDigit() }.uppercase(Locale.US)
    }

    fun rechargeReferenceLockKey(rawRef: String): String {
        val norm = normalizeReference(rawRef)
        return if (norm.isEmpty()) "" else "RECHARGE_FT_REF:$norm"
    }

    fun withdrawalTaxReferenceLockKey(rawRef: String): String {
        val norm = normalizeReference(rawRef)
        return if (norm.isEmpty()) "" else "WITHDRAW_TAX_FT_REF:$norm"
    }

    fun maskAccountNumber(rawAccount: String): String {
        val clean = rawAccount.trim()
        if (clean.length <= 4) return clean
        val visible = clean.take(4)
        val hiddenCount = (clean.length - 4).coerceIn(5, 10)
        return "$visible ${"*".repeat(hiddenCount)}"
    }

    fun generateCode(
        phone: String,
        amount: String,
        reference: String,
        expiryMinutesFromNow: Long,
        nowSeconds: Long = System.currentTimeMillis() / 1_000L,
    ): GeneratedCodeOutput {
        val normPhone = normalizePhone(phone)
        val normAmount = normalizeAmount(amount)
        val normRef = normalizeReference(reference)
        val safeDurationMin = expiryMinutesFromNow.coerceIn(1L, 525_600L)
        val expiryEpochSec = nowSeconds + safeDurationMin * 60L
        val expiryMinutesSinceEpoch = ((expiryEpochSec - EPOCH_SECONDS) / 60L).coerceAtLeast(0L)

        val expiryBase36 = encodeBase36Padded5(expiryMinutesSinceEpoch)
        val sigBase36 = computeSignatureBase36(
            normPhone = normPhone,
            normAmount = normAmount,
            normRef = normRef,
            expiryMinutesSinceEpoch = expiryMinutesSinceEpoch,
        )

        return GeneratedCodeOutput(
            code = "$expiryBase36-$sigBase36",
            normalizedPhone = normPhone,
            normalizedAmount = normAmount,
            normalizedRef = normRef,
            expiryEpochSeconds = EPOCH_SECONDS + expiryMinutesSinceEpoch * 60L,
        )
    }

    fun computeSignatureBase36(
        normPhone: String,
        normAmount: String,
        normRef: String,
        expiryMinutesSinceEpoch: Long,
    ): String {
        val payload = "$normPhone:$normAmount:$normRef:$expiryMinutesSinceEpoch:$APP_VERIFICATION_SALT"
        val digest = MessageDigest.getInstance("SHA-256").digest(payload.toByteArray(Charsets.UTF_8))
        val value = BigInteger(1, digest).mod(MODULUS_BIG).toLong()
        return encodeBase36Padded5(value)
    }

    fun verifyCode(
        enteredCode: String,
        userPhone: String,
        amount: Double,
        reference: String,
        usedCodes: Set<String>,
        nowSeconds: Long = System.currentTimeMillis() / 1_000L,
    ): VerificationResult {
        return verifyCodeForCandidates(
            enteredCode = enteredCode,
            candidatePhones = listOf(userPhone),
            amount = amount,
            candidateReferences = listOf(reference),
            usedCodes = usedCodes,
            nowSeconds = nowSeconds,
        )
    }

    /**
     * Verifies an offline admin-generated code against one or more candidate phone representations
     * and one or more candidate FT codes / transaction numbers for a given transaction amount.
     */
    fun verifyCodeForCandidates(
        enteredCode: String,
        candidatePhones: Collection<String>,
        amount: Double,
        candidateReferences: Collection<String>,
        usedCodes: Set<String>,
        nowSeconds: Long = System.currentTimeMillis() / 1_000L,
    ): VerificationResult {
        return verifyCodeForCandidates(
            enteredCode = enteredCode,
            candidatePhones = candidatePhones,
            candidateAmounts = listOf(amount),
            candidateReferences = candidateReferences,
            usedCodes = usedCodes,
            nowSeconds = nowSeconds,
        )
    }

    /**
     * Verifies an offline admin-generated code against one or more candidate phone representations,
     * one or more candidate amounts (e.g., withdrawal amount or 12% tax amount),
     * and one or more candidate FT codes / transaction numbers.
     */
    fun verifyCodeForCandidates(
        enteredCode: String,
        candidatePhones: Collection<String>,
        candidateAmounts: Collection<Double>,
        candidateReferences: Collection<String>,
        usedCodes: Set<String>,
        nowSeconds: Long = System.currentTimeMillis() / 1_000L,
    ): VerificationResult {
        val rawClean = enteredCode.trim().uppercase(Locale.US).replace("-", "").replace(" ", "")
        if (rawClean.length != 10 || !rawClean.all { it.isLetterOrDigit() }) {
            return VerificationResult.InvalidFormat
        }
        val positiveAmounts = candidateAmounts.filter { it > 0.0 }
        if (positiveAmounts.isEmpty()) {
            return VerificationResult.Mismatch
        }
        val enteredExpiry = rawClean.substring(0, 5)
        val enteredSig = rawClean.substring(5, 10)

        val phoneVariants = linkedSetOf<String>().apply {
            candidatePhones.forEach { addAll(buildPhoneVariants(it)) }
            add("ALL")
        }.toList()
        val amountVariants = linkedSetOf<String>().apply {
            positiveAmounts.forEach { addAll(buildAmountVariants(it)) }
        }.toList()
        val refVariants = linkedSetOf<String>().apply {
            candidateReferences.forEach { addAll(buildRefVariants(it)) }
        }.toList()

        if (refVariants.isEmpty()) {
            return VerificationResult.Mismatch
        }

        val expiryCandidates = buildAmbiguousVariants(enteredExpiry, maxVariants = 24)
        val sigCandidates = buildAmbiguousVariants(enteredSig, maxVariants = 32).toSet()

        var matchedExpiredCode: String? = null
        var matchedUsedCode: String? = null

        for (expCandidate in expiryCandidates) {
            val expMinutes = expCandidate.toLongOrNull(36) ?: continue
            val expEpochSec = EPOCH_SECONDS + expMinutes * 60L

            for (p in phoneVariants) {
                for (a in amountVariants) {
                    for (r in refVariants) {
                        val expectedSig = computeSignatureBase36(p, a, r, expMinutes)
                        if (expectedSig in sigCandidates) {
                            val canonical = "$expCandidate-$expectedSig"
                            if (canonical in usedCodes) {
                                matchedUsedCode = canonical
                                continue
                            }
                            if (nowSeconds > expEpochSec + CLOCK_SKEW_GRACE_SECONDS) {
                                matchedExpiredCode = canonical
                                continue
                            }
                            return VerificationResult.Valid(canonical)
                        }
                    }
                }
            }
        }

        return when {
            matchedUsedCode != null -> VerificationResult.AlreadyUsed
            matchedExpiredCode != null -> VerificationResult.Expired
            else -> VerificationResult.Mismatch
        }
    }

    fun formatCodeInput(raw: String): String {
        val clean = raw.uppercase(Locale.US).filter { it.isLetterOrDigit() }.take(10)
        return if (clean.length > 5) {
            "${clean.substring(0, 5)}-${clean.substring(5)}"
        } else {
            clean
        }
    }

    private fun encodeBase36Padded5(value: Long): String {
        val positive = value.coerceAtLeast(0L)
        val encoded = positive.toString(36).uppercase(Locale.US)
        return encoded.padStart(5, '0').takeLast(5)
    }

    private fun buildPhoneVariants(rawPhone: String): List<String> {
        val digits = rawPhone.filter { it.isDigit() }
        val normalized = normalizePhone(rawPhone)
        val list = linkedSetOf<String>()
        if (normalized.isNotBlank()) list.add(normalized)
        if (digits.isNotBlank()) list.add(digits)
        if (digits.length > 9) list.add(digits.takeLast(9))
        if (digits.length > 10) list.add(digits.takeLast(10))
        list.add("ALL")
        return list.toList()
    }

    private fun buildAmountVariants(amount: Double): List<String> {
        val absVal = kotlin.math.abs(amount)
        val list = linkedSetOf<String>()
        list.add(normalizeAmount(absVal))
        list.add(String.format(Locale.US, "%.2f", absVal))
        list.add(String.format(Locale.US, "%.1f", absVal))
        list.add(kotlin.math.round(absVal).toLong().toString())
        return list.toList()
    }

    private fun buildRefVariants(rawRef: String): List<String> {
        val list = linkedSetOf<String>()
        val normAlphaNum = normalizeReference(rawRef)
        if (normAlphaNum.isNotBlank()) list.add(normAlphaNum)
        val spaceStripped = rawRef.trim().replace(" ", "").uppercase(Locale.US)
        if (spaceStripped.isNotBlank()) list.add(spaceStripped)
        val trimmedUpper = rawRef.trim().uppercase(Locale.US)
        if (trimmedUpper.isNotBlank()) list.add(trimmedUpper)
        return list.toList()
    }

    /**
     * Produces bounded typo-tolerant variations for visually ambiguous Base36 characters
     * (0/O, 1/I/L, 2/Z, 5/S, 8/B, 6/G), prioritizing exact match first.
     */
    private fun buildAmbiguousVariants(segment: String, maxVariants: Int): List<String> {
        val results = linkedSetOf(segment)
        val chars = segment.toCharArray()
        val ambiguousIndices = chars.indices.filter { AMBIGUOUS_CHAR_GROUPS.containsKey(chars[it]) }

        // 1-character substitutions
        for (idx in ambiguousIndices) {
            val alternatives = AMBIGUOUS_CHAR_GROUPS[chars[idx]].orEmpty()
            for (alt in alternatives) {
                if (results.size >= maxVariants) return results.toList()
                val copy = chars.copyOf()
                copy[idx] = alt
                results.add(String(copy))
            }
        }

        // 2-character substitutions if within budget
        for (i in ambiguousIndices.indices) {
            for (j in i + 1 until ambiguousIndices.size) {
                val idxA = ambiguousIndices[i]
                val idxB = ambiguousIndices[j]
                val altsA = AMBIGUOUS_CHAR_GROUPS[chars[idxA]].orEmpty()
                val altsB = AMBIGUOUS_CHAR_GROUPS[chars[idxB]].orEmpty()
                for (a in altsA) {
                    for (b in altsB) {
                        if (results.size >= maxVariants) return results.toList()
                        val copy = chars.copyOf()
                        copy[idxA] = a
                        copy[idxB] = b
                        results.add(String(copy))
                    }
                }
            }
        }
        return results.toList()
    }
}
