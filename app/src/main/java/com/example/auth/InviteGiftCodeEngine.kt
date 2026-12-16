package com.example.auth

import com.example.domain.LeaderboardLeagueData
import java.security.MessageDigest
import java.util.Base64
import java.util.Locale

data class DecodedInviterInfo(
    val inviterName: String,
    val inviterPhone: String,
    val normalizedInviterPhone: String,
    val inviterRank: Int = LeaderboardLeagueData.ELITE_TOP_COUNT + 1,
    val inviterCopyCount: Int = 1,
    val assignedInviteeRank: Int = LeaderboardLeagueData.ELITE_TOP_COUNT + 2,
)

sealed interface InviterCodeDecodeResult {
    data class Valid(val info: DecodedInviterInfo) : InviterCodeDecodeResult
    data object InvalidFormat : InviterCodeDecodeResult
    data object SelfInviteNotAllowed : InviterCodeDecodeResult
}

data class DecodedGiftBonus(
    val canonicalDedupeKey: String,
    val targetInviterPhoneKey: String,
    val inviteePhoneKey: String,
    val inviteeName: String,
)

sealed interface GiftBonusVerifyResult {
    data class Valid(val bonus: DecodedGiftBonus) : GiftBonusVerifyResult
    data object InvalidFormat : GiftBonusVerifyResult
    data object NotForThisAccount : GiftBonusVerifyResult
    data object SelfReferralNotAllowed : GiftBonusVerifyResult
    data object AlreadyRedeemed : GiftBonusVerifyResult
}

/**
 * Offline cryptographic Invitation & 5-Coin Gift Bonus engine.
 *
 * 1. Inviter Code (`GOAT-INV-...`):
 *    Encodes the inviter's Name and Phone Number + 4-byte SHA-256 integrity MAC.
 *    When an invited user enters this code, GOAT verifies the MAC, displays the inviter's
 *    Name and Phone Number, and generates a one-time Gift Bonus Code bound to BOTH
 *    the inviter's phone and the invited user's phone.
 *
 * 2. Gift Bonus Code (`GOAT-GIFT-...`):
 *    Sent by the invited user back to their inviter (via Telegram or any social media).
 *    When the inviter enters it in their Gift / Bonus box, GOAT verifies the 6-byte SHA-256
 *    signature, confirms it was issued specifically for this inviter's phone, and grants
 *    +5 GOAT Coins strictly once per invited user.
 */
object InviteGiftCodeEngine {
    const val INVITE_BONUS_COINS: Int = 5
    const val APK_DOWNLOAD_URL: String = "https://goat.nextonlineworks.workers.dev/"

    private const val INVITER_PREFIX = "GOAT-INV-"
    private const val GIFT_PREFIX = "GOAT-GIFT-"
    private const val INVITE_CRYPTO_SALT = "GOAT_INVITE_GIFT_2026_V1"
    private const val INVITER_MAC_BYTES = 4
    private const val GIFT_MAC_BYTES = 6

    private val urlEncoder: Base64.Encoder = Base64.getUrlEncoder().withoutPadding()
    private val urlDecoder: Base64.Decoder = Base64.getUrlDecoder()
    private val inviterCodeRegex = Regex("GOAT-INV-[A-Za-z0-9_-]+", RegexOption.IGNORE_CASE)
    private val giftCodeRegex = Regex("GOAT-GIFT-[A-Za-z0-9_-]+", RegexOption.IGNORE_CASE)

    /**
     * Extracts strictly the `GOAT-INV-...` code from pasted text (or returns cleaned input
     * if the user is still typing manually).
     */
    fun extractInviterCode(raw: String): String {
        val match = inviterCodeRegex.find(raw)
        if (match != null) return match.value
        return raw.replace("`", "")
    }

    /**
     * Extracts strictly the `GOAT-GIFT-...` code from pasted text (or returns cleaned input
     * if the user is still typing manually).
     */
    fun extractGiftCode(raw: String): String {
        val match = giftCodeRegex.find(raw)
        if (match != null) return match.value
        return raw.replace("`", "")
    }

    /**
     * Computes a realistic rank for an invited user strictly after their inviter's rank,
     * offset silently by how many times the inviter has copied/shared their inviter code.
     */
    fun computeInvitedUserRank(
        inviterRank: Int,
        inviterCopyCount: Int,
    ): Int {
        val minPostEliteRank = LeaderboardLeagueData.ELITE_TOP_COUNT + 1
        val safeInviterRank = inviterRank.coerceAtLeast(minPostEliteRank)
        val safeCopyOffset = inviterCopyCount.coerceAtLeast(1)
        return safeInviterRank + safeCopyOffset
    }

    fun generateInviterCode(
        inviterName: String,
        inviterPhone: String,
        inviterRank: Int = LeaderboardLeagueData.ELITE_TOP_COUNT + 1,
        copyCount: Int = 1,
    ): String {
        val cleanName = sanitizeField(inviterName, maxLen = 24).ifEmpty { "GOAT Member" }
        val cleanPhone = inviterPhone.trim().replace("|", "").take(20)
        if (VerificationCodeEngine.normalizePhone(cleanPhone).isEmpty()) return ""

        val safeRank = inviterRank.coerceAtLeast(LeaderboardLeagueData.ELITE_TOP_COUNT + 1)
        val safeCopy = copyCount.coerceAtLeast(1)
        val payload = "$cleanName|$cleanPhone|$safeRank|$safeCopy"
        val payloadBytes = payload.toByteArray(Charsets.UTF_8)
        val mac = computeMac(domain = "INV_V1", payload = payload, byteLength = INVITER_MAC_BYTES)
        val combined = ByteArray(payloadBytes.size + mac.size)
        System.arraycopy(payloadBytes, 0, combined, 0, payloadBytes.size)
        System.arraycopy(mac, 0, combined, payloadBytes.size, mac.size)
        return INVITER_PREFIX + urlEncoder.encodeToString(combined)
    }

    fun decodeInviterCode(
        rawCode: String,
        currentUserPhone: String,
    ): InviterCodeDecodeResult {
        val extracted = extractInviterCode(rawCode)
        val trimmed = extracted.trim().replace(" ", "").replace("\n", "").replace("\r", "")
        if (!trimmed.startsWith(INVITER_PREFIX, ignoreCase = true)) {
            return InviterCodeDecodeResult.InvalidFormat
        }
        val encodedBody = trimmed.substring(INVITER_PREFIX.length)
        if (encodedBody.length < 8) return InviterCodeDecodeResult.InvalidFormat

        val bytes = runCatching { urlDecoder.decode(encodedBody) }.getOrNull()
            ?: return InviterCodeDecodeResult.InvalidFormat
        if (bytes.size <= INVITER_MAC_BYTES + 3) return InviterCodeDecodeResult.InvalidFormat

        val payloadSize = bytes.size - INVITER_MAC_BYTES
        val payloadBytes = bytes.copyOfRange(0, payloadSize)
        val providedMac = bytes.copyOfRange(payloadSize, bytes.size)
        val payload = String(payloadBytes, Charsets.UTF_8)

        val expectedMac = computeMac(domain = "INV_V1", payload = payload, byteLength = INVITER_MAC_BYTES)
        if (!MessageDigest.isEqual(providedMac, expectedMac)) {
            return InviterCodeDecodeResult.InvalidFormat
        }

        val parts = payload.split('|')
        val minPostEliteRank = LeaderboardLeagueData.ELITE_TOP_COUNT + 1
        val inviterName: String
        val inviterPhone: String
        val inviterRank: Int
        val inviterCopyCount: Int
        when (parts.size) {
            4 -> {
                inviterName = parts[0].trim()
                inviterPhone = parts[1].trim()
                inviterRank = parts[2].trim().toIntOrNull()?.coerceAtLeast(minPostEliteRank) ?: minPostEliteRank
                inviterCopyCount = parts[3].trim().toIntOrNull()?.coerceAtLeast(1) ?: 1
            }
            2 -> {
                // Backward compatibility with legacy v1 inviter codes (name|phone)
                inviterName = parts[0].trim()
                inviterPhone = parts[1].trim()
                inviterRank = minPostEliteRank
                inviterCopyCount = 1
            }
            else -> return InviterCodeDecodeResult.InvalidFormat
        }

        val normInviterPhone = VerificationCodeEngine.normalizePhone(inviterPhone)
        if (inviterName.isEmpty() || normInviterPhone.isEmpty() || normInviterPhone == "ALL") {
            return InviterCodeDecodeResult.InvalidFormat
        }

        val normCurrentPhone = VerificationCodeEngine.normalizePhone(currentUserPhone)
        if (normCurrentPhone.isNotEmpty() && normCurrentPhone == normInviterPhone) {
            return InviterCodeDecodeResult.SelfInviteNotAllowed
        }

        val assignedInviteeRank = computeInvitedUserRank(
            inviterRank = inviterRank,
            inviterCopyCount = inviterCopyCount,
        )

        return InviterCodeDecodeResult.Valid(
            DecodedInviterInfo(
                inviterName = inviterName,
                inviterPhone = inviterPhone,
                normalizedInviterPhone = normInviterPhone,
                inviterRank = inviterRank,
                inviterCopyCount = inviterCopyCount,
                assignedInviteeRank = assignedInviteeRank,
            ),
        )
    }

    fun generateGiftCodeForInviter(
        inviterPhone: String,
        inviteeName: String,
        inviteePhone: String,
    ): String {
        val inviterKey = VerificationCodeEngine.normalizePhone(inviterPhone)
        val inviteeKey = VerificationCodeEngine.normalizePhone(inviteePhone)
        if (inviterKey.isEmpty() || inviteeKey.isEmpty() || inviterKey == "ALL" || inviteeKey == "ALL") {
            return ""
        }
        if (inviterKey == inviteeKey) return ""

        val cleanInviteeName = sanitizeField(inviteeName, maxLen = 20).ifEmpty { "GOAT Friend" }
        val payload = "$inviterKey|$inviteeKey|$cleanInviteeName"
        val payloadBytes = payload.toByteArray(Charsets.UTF_8)
        val mac = computeMac(domain = "GIFT_V1", payload = payload, byteLength = GIFT_MAC_BYTES)
        val combined = ByteArray(payloadBytes.size + mac.size)
        System.arraycopy(payloadBytes, 0, combined, 0, payloadBytes.size)
        System.arraycopy(mac, 0, combined, payloadBytes.size, mac.size)
        return GIFT_PREFIX + urlEncoder.encodeToString(combined)
    }

    fun verifyGiftBonusCode(
        rawCode: String,
        redeemerPhone: String,
        alreadyUsedCodes: Set<String>,
    ): GiftBonusVerifyResult {
        val extracted = extractGiftCode(rawCode)
        val trimmed = extracted.trim().replace(" ", "").replace("\n", "").replace("\r", "")
        if (!trimmed.startsWith(GIFT_PREFIX, ignoreCase = true)) {
            return GiftBonusVerifyResult.InvalidFormat
        }
        val encodedBody = trimmed.substring(GIFT_PREFIX.length)
        if (encodedBody.length < 10) return GiftBonusVerifyResult.InvalidFormat

        val bytes = runCatching { urlDecoder.decode(encodedBody) }.getOrNull()
            ?: return GiftBonusVerifyResult.InvalidFormat
        if (bytes.size <= GIFT_MAC_BYTES + 5) return GiftBonusVerifyResult.InvalidFormat

        val payloadSize = bytes.size - GIFT_MAC_BYTES
        val payloadBytes = bytes.copyOfRange(0, payloadSize)
        val providedMac = bytes.copyOfRange(payloadSize, bytes.size)
        val payload = String(payloadBytes, Charsets.UTF_8)

        val expectedMac = computeMac(domain = "GIFT_V1", payload = payload, byteLength = GIFT_MAC_BYTES)
        if (!MessageDigest.isEqual(providedMac, expectedMac)) {
            return GiftBonusVerifyResult.InvalidFormat
        }

        val parts = payload.split('|')
        if (parts.size != 3) return GiftBonusVerifyResult.InvalidFormat
        val targetInviterKey = parts[0].trim()
        val inviteeKey = parts[1].trim()
        val inviteeName = parts[2].trim().ifEmpty { "GOAT Friend" }

        if (targetInviterKey.isEmpty() || inviteeKey.isEmpty()) {
            return GiftBonusVerifyResult.InvalidFormat
        }
        if (targetInviterKey == inviteeKey) {
            return GiftBonusVerifyResult.SelfReferralNotAllowed
        }

        val normRedeemerKey = VerificationCodeEngine.normalizePhone(redeemerPhone)
        if (normRedeemerKey.isEmpty() || normRedeemerKey != targetInviterKey) {
            return GiftBonusVerifyResult.NotForThisAccount
        }

        val dedupeKey = canonicalGiftDedupeKey(inviteeKey)
        if (dedupeKey in alreadyUsedCodes) {
            return GiftBonusVerifyResult.AlreadyRedeemed
        }

        return GiftBonusVerifyResult.Valid(
            DecodedGiftBonus(
                canonicalDedupeKey = dedupeKey,
                targetInviterPhoneKey = targetInviterKey,
                inviteePhoneKey = inviteeKey,
                inviteeName = inviteeName,
            ),
        )
    }

    const val DEVICE_INVITE_GENERATION_LOCK_KEY: String = "INVITE_GIFT_GEN_LOCK:DEVICE"

    fun phoneInviteGenerationLockKey(inviteePhone: String): String {
        val norm = VerificationCodeEngine.normalizePhone(inviteePhone).trim().uppercase(Locale.US)
        return "INVITE_GIFT_GEN_LOCK:$norm"
    }

    fun canonicalGiftDedupeKey(inviteePhoneKey: String): String {
        return "INVITE_GIFT:${inviteePhoneKey.trim().uppercase(Locale.US)}"
    }

    fun buildInviteShareMessage(
        inviterName: String,
        inviterCode: String,
        useWebsiteLinkOnly: Boolean = false,
    ): String = buildString {
        appendLine("Join me on GOAT and earn GOAT Coins!")
        appendLine()
        if (useWebsiteLinkOnly) {
            appendLine("1. Download and install GOAT.apk from our official website:")
            appendLine(APK_DOWNLOAD_URL)
        } else {
            appendLine("1. Install the attached GOAT.apk file right here (or download anytime at $APK_DOWNLOAD_URL).")
        }
        appendLine()
        appendLine("2. Open Wallet -> Gift & Bonus and enter my Inviter Code (tap code to copy):")
        appendLine("`$inviterCode`")
        appendLine()
        appendLine("3. Send me back the Gift Code GOAT generates for you so I can unlock my +$INVITE_BONUS_COINS GOAT Coins bonus!")
        append("- Invited by $inviterName")
    }

    fun buildGiftCodeShareMessage(
        inviterName: String,
        inviteeName: String,
        giftCode: String,
    ): String = buildString {
        appendLine("Hi $inviterName! I joined GOAT using your invite.")
        appendLine("Here is your one-time +$INVITE_BONUS_COINS GOAT Coins Gift Bonus Code (tap code to copy):")
        appendLine()
        appendLine("`$giftCode`")
        appendLine()
        append("Open GOAT -> Wallet -> Gift & Bonus -> Redeem Gift Code to claim your $INVITE_BONUS_COINS coins! (- $inviteeName)")
    }

    private fun sanitizeField(raw: String, maxLen: Int): String {
        return raw.trim()
            .replace("|", "")
            .replace("\n", " ")
            .replace("\r", " ")
            .take(maxLen)
            .trim()
    }

    private fun computeMac(domain: String, payload: String, byteLength: Int): ByteArray {
        val input = "$domain:$payload:$INVITE_CRYPTO_SALT"
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return digest.copyOfRange(0, byteLength)
    }
}
