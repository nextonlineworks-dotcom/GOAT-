package com.example.auth

import android.util.Base64
import java.security.MessageDigest
import java.security.NoSuchAlgorithmException
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

object PasswordSecurity {
    private const val PRIMARY_ALGORITHM = "PBKDF2WithHmacSHA256"
    private const val FALLBACK_ALGORITHM = "PBKDF2WithHmacSHA1"
    private const val ITERATIONS = 100_000
    private const val KEY_LENGTH_BITS = 256
    private const val SALT_BYTES = 16
    private const val MIN_PASSWORD_LENGTH = 6
    private const val MAX_PASSWORD_LENGTH = 128

    /**
     * Normalizes a phone number by retaining only digits and an optional leading '+'
     * so formatting differences (spaces, dashes, parentheses) match consistently.
     */
    fun normalizePhone(rawPhone: String): String {
        val trimmed = rawPhone.trim()
        val hasPlus = trimmed.startsWith("+")
        val digits = trimmed.filter { it.isDigit() }
        return if (hasPlus && digits.isNotEmpty()) "+$digits" else digits
    }

    /**
     * Canonical normalized form used when comparing login vs registered phone numbers,
     * allowing users to switch seamlessly between local (09.../07...) and international (+2519.../+2517...) forms.
     */
    fun phoneMatchKey(rawPhone: String): String {
        val canonical = VerificationCodeEngine.normalizePhone(rawPhone)
        return canonical.ifBlank { rawPhone.filter { it.isDigit() } }
    }

    /**
     * Validates a phone number for registration/login.
     * In Ethiopia (`ET`), accepts both Ethio Telecom (`09...`, `+2519...`, `2519...`, `9...`)
     * and Safaricom Ethiopia (`07...`, `+2517...`, `2517...`, `7...`) mobile numbers.
     */
    fun isValidPhone(rawPhone: String, countryIso: String? = null): Boolean {
        if (isReservedAdminPhone(rawPhone)) return true
        val digits = rawPhone.filter { it.isDigit() }
        if (countryIso.equals("ET", ignoreCase = true)) {
            return isValidEthiopiaMobileDigits(digits)
        }
        return digits.length in 9..15
    }

    private fun isValidEthiopiaMobileDigits(digits: String): Boolean {
        return when {
            digits.length == 10 && (digits.startsWith("09") || digits.startsWith("07")) -> true
            digits.length == 9 && (digits.startsWith("9") || digits.startsWith("7")) -> true
            digits.length == 12 && (digits.startsWith("2519") || digits.startsWith("2517")) -> true
            digits.length == 13 && (digits.startsWith("25109") || digits.startsWith("25107")) -> true
            else -> false
        }
    }

    fun isValidPassword(rawPassword: String): Boolean {
        return rawPassword.length in MIN_PASSWORD_LENGTH..MAX_PASSWORD_LENGTH
    }

    private const val RECOVERY_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"

    /**
     * Generates a cryptographically strong, unambiguous short-time recovery password
     * (default 8 characters) using [SecureRandom].
     */
    fun generateShortTimeRecoveryPassword(length: Int = 8): String {
        val safeLength = length.coerceIn(6, 16)
        val random = SecureRandom()
        val chars = CharArray(safeLength) {
            RECOVERY_ALPHABET[random.nextInt(RECOVERY_ALPHABET.length)]
        }
        return String(chars)
    }

    fun hashPassword(password: String): String {
        val salt = ByteArray(SALT_BYTES)
        SecureRandom().nextBytes(salt)
        val (algorithm, derived) = deriveKey(password.toCharArray(), salt, ITERATIONS, KEY_LENGTH_BITS, null)
        val saltB64 = Base64.encodeToString(salt, Base64.NO_WRAP)
        val hashB64 = Base64.encodeToString(derived, Base64.NO_WRAP)
        return "$algorithm:$ITERATIONS:$saltB64:$hashB64"
    }

    fun verifyPassword(password: String, storedRecord: String): Boolean {
        val parts = storedRecord.split(":")
        if (parts.size != 4) return false
        val algorithm = parts[0]
        val iterations = parts[1].toIntOrNull() ?: return false
        if (iterations < 10_000 || iterations > 500_000) return false
        val salt = runCatching { Base64.decode(parts[2], Base64.NO_WRAP) }.getOrNull() ?: return false
        val expectedHash = runCatching { Base64.decode(parts[3], Base64.NO_WRAP) }.getOrNull() ?: return false

        val (_, candidateHash) = deriveKey(
            passwordChars = password.toCharArray(),
            salt = salt,
            iterations = iterations,
            keyLengthBits = expectedHash.size * 8,
            preferredAlgorithm = algorithm,
        )
        return MessageDigest.isEqual(candidateHash, expectedHash)
    }

    private const val ADMIN_PHONE_SALT = "GOAT_ADMIN_PHONE_SALT_V1:"
    private const val ADMIN_PHONE_SHA256_HEX =
        "0682337ae6f18b42454bb412c26cc3929495a183adc9073043663b0697e3c341"
    private const val ADMIN_PASSWORD_PBKDF2_RECORD =
        "PBKDF2WithHmacSHA1:100000:MHoO5xbd9Sw0/BaPjW1Gtg==:27dYZ8MvokFGf6GUMQo/BESi+NaVyBbo4jVYOilQpc4="

    /**
     * Checks whether [rawPhone] matches the reserved Admin phone number
     * (accepts local `09...`, `+2519...`, `2519...`, or `9...` forms) using constant-time digest comparison.
     */
    fun isReservedAdminPhone(rawPhone: String): Boolean {
        val canonical = VerificationCodeEngine.normalizePhone(rawPhone)
        if (canonical.isBlank() || canonical == "ALL") return false
        val actualDigest = MessageDigest.getInstance("SHA-256")
            .digest((ADMIN_PHONE_SALT + canonical).toByteArray(Charsets.UTF_8))
        val expectedDigest = hexToBytes(ADMIN_PHONE_SHA256_HEX)
        return MessageDigest.isEqual(actualDigest, expectedDigest)
    }

    /**
     * Verifies both the reserved Admin phone number and Admin password using constant-time PBKDF2 verification.
     */
    fun verifyAdminCredentials(rawPhone: String, rawPassword: String): Boolean {
        if (!isReservedAdminPhone(rawPhone)) return false
        return verifyPassword(rawPassword, ADMIN_PASSWORD_PBKDF2_RECORD)
    }

    private fun hexToBytes(hex: String): ByteArray {
        val len = hex.length
        val out = ByteArray(len / 2)
        var i = 0
        while (i < len) {
            out[i / 2] = ((Character.digit(hex[i], 16) shl 4) + Character.digit(hex[i + 1], 16)).toByte()
            i += 2
        }
        return out
    }

    private fun deriveKey(
        passwordChars: CharArray,
        salt: ByteArray,
        iterations: Int,
        keyLengthBits: Int,
        preferredAlgorithm: String?,
    ): Pair<String, ByteArray> {
        val spec = PBEKeySpec(passwordChars, salt, iterations, keyLengthBits)
        return try {
            val algo = preferredAlgorithm ?: PRIMARY_ALGORITHM
            val factory = try {
                SecretKeyFactory.getInstance(algo)
            } catch (_: NoSuchAlgorithmException) {
                SecretKeyFactory.getInstance(FALLBACK_ALGORITHM)
            }
            val effectiveAlgo = factory.algorithm
            effectiveAlgo to factory.generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
            passwordChars.fill('\u0000')
        }
    }
}
