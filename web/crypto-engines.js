/**
 * Cross-compatible GOAT cryptographic engines implemented using standard Web Crypto API.
 * Produces byte-for-byte identical outputs to the Kotlin implementations in app/src/main/java/com/example/auth/.
 */

const textEncoder = new TextEncoder();
const textDecoder = new TextDecoder();

export const EPOCH_SECONDS = 1767225600; // Jan 1, 2026 00:00:00 UTC
export const MODULUS = 60466176n; // 36^5
export const APP_VERIFICATION_SALT = "GOAT_VERIFY_SALT_2026_V1";
export const CLOCK_SKEW_GRACE_SECONDS = 120;

const COUNTRY_PREFIXES = [
  "251", "254", "256", "255", "234", "233", "971", "966", "27", "20", "91", "44", "1",
];

const AMBIGUOUS_CHAR_GROUPS = {
  "0": ["0", "O"],
  "O": ["O", "0"],
  "1": ["1", "I", "L"],
  "I": ["I", "1", "L"],
  "L": ["L", "1", "I"],
  "2": ["2", "Z"],
  "Z": ["Z", "2"],
  "5": ["5", "S"],
  "S": ["S", "5"],
  "8": ["8", "B"],
  "B": ["B", "8"],
  "6": ["6", "G"],
  "G": ["G", "6"],
};

function bytesToBase64Url(bytes) {
  let binary = "";
  for (let i = 0; i < bytes.length; i++) {
    binary += String.fromCharCode(bytes[i]);
  }
  return btoa(binary).replace(/\+/g, "-").replace(/\//g, "_").replace(/=+$/g, "");
}

function base64UrlToBytes(b64Url) {
  let b64 = String(b64Url || "").replace(/-/g, "+").replace(/_/g, "/");
  while (b64.length % 4 !== 0) b64 += "=";
  const binary = atob(b64);
  const out = new Uint8Array(binary.length);
  for (let i = 0; i < binary.length; i++) {
    out[i] = binary.charCodeAt(i);
  }
  return out;
}

function bytesToHex(bytes) {
  let s = "";
  for (let i = 0; i < bytes.length; i++) {
    s += bytes[i].toString(16).padStart(2, "0");
  }
  return s;
}

function hexToBytes(hex) {
  const out = new Uint8Array(hex.length / 2);
  for (let i = 0; i < out.length; i++) {
    out[i] = parseInt(hex.slice(i * 2, i * 2 + 2), 16);
  }
  return out;
}

function constantTimeEqual(a, b) {
  if (!a || !b || a.length !== b.length) return false;
  let diff = 0;
  for (let i = 0; i < a.length; i++) diff |= a[i] ^ b[i];
  return diff === 0;
}

async function sha256Bytes(input) {
  const bytes = typeof input === "string" ? textEncoder.encode(input) : input;
  return new Uint8Array(await crypto.subtle.digest("SHA-256", bytes));
}

function encodeBase36Padded5(value) {
  const safe = BigInt(value) % MODULUS;
  const normalized = safe < 0n ? safe + MODULUS : safe;
  return normalized.toString(36).toUpperCase().padStart(5, "0").slice(-5);
}

function bigIntFromUnsignedBytes(bytes) {
  let val = 0n;
  for (let i = 0; i < bytes.length; i++) {
    val = (val << 8n) + BigInt(bytes[i]);
  }
  return val;
}

function buildAmbiguousVariants(token, maxVariants = 32) {
  const upper = String(token || "").toUpperCase();
  let results = [""];
  for (let idx = 0; idx < upper.length; idx++) {
    const ch = upper[idx];
    const alts = AMBIGUOUS_CHAR_GROUPS[ch] || [ch];
    const next = [];
    for (const prefix of results) {
      for (const alt of alts) {
        if (next.length < maxVariants) {
          next.push(prefix + alt);
        }
      }
      if (next.length >= maxVariants) break;
    }
    results = next;
  }
  if (!results.includes(upper)) results.unshift(upper);
  return results;
}

// =========================================================================
// 1. VerificationCodeEngine (XXXXX-XXXXX)
// =========================================================================
export const VerificationCodeEngine = {
  normalizePhone(rawPhone) {
    const trimmed = String(rawPhone || "").trim().toUpperCase();
    if (trimmed === "ALL") return "ALL";
    let digits = trimmed.replace(/\D+/g, "");
    if (!digits) return "";
    for (const prefix of COUNTRY_PREFIXES) {
      if (digits.startsWith(prefix) && digits.length - prefix.length >= 9) {
        digits = digits.slice(prefix.length);
        break;
      }
    }
    digits = digits.replace(/^0+/, "");
    return digits || "0";
  },

  normalizeAmount(rawAmount) {
    if (typeof rawAmount === "number") {
      const absVal = Math.abs(rawAmount);
      if (Math.abs(absVal - Math.trunc(absVal)) < 0.0005) {
        return String(Math.trunc(absVal));
      }
      return absVal.toFixed(2).replace(/0+$/, "").replace(/\.$/, "");
    }
    const cleaned = String(rawAmount || "").trim().replace(/,/g, "").replace(/\s+/g, "");
    const parsed = Number(cleaned);
    if (!Number.isFinite(parsed)) return cleaned;
    if (parsed % 1 === 0) return String(Math.trunc(parsed));
    return parsed.toFixed(2).replace(/0+$/, "").replace(/\.$/, "");
  },

  normalizeReference(rawRef) {
    return String(rawRef || "").trim().replace(/[^A-Za-z0-9]/g, "").toUpperCase();
  },

  async computeSignatureBase36(normPhone, normAmount, normRef, expiryMinutesSinceEpoch) {
    const payload = `${normPhone}:${normAmount}:${normRef}:${expiryMinutesSinceEpoch}:${APP_VERIFICATION_SALT}`;
    const digest = await sha256Bytes(payload);
    const value = bigIntFromUnsignedBytes(digest) % MODULUS;
    return encodeBase36Padded5(value);
  },

  async generateCode(phone, amount, reference, expiryMinutesFromNow = 1440, nowSeconds = Math.floor(Date.now() / 1000)) {
    const normPhone = this.normalizePhone(phone);
    const normAmount = this.normalizeAmount(amount);
    const normRef = this.normalizeReference(reference);
    const safeDurationMin = Math.max(1, Math.min(525600, Math.floor(Number(expiryMinutesFromNow) || 60)));
    const expiryEpochSec = nowSeconds + safeDurationMin * 60;
    const expiryMinutesSinceEpoch = Math.max(0, Math.floor((expiryEpochSec - EPOCH_SECONDS) / 60));

    const expiryBase36 = encodeBase36Padded5(expiryMinutesSinceEpoch);
    const sigBase36 = await this.computeSignatureBase36(normPhone, normAmount, normRef, expiryMinutesSinceEpoch);
    return {
      code: `${expiryBase36}-${sigBase36}`,
      normalizedPhone: normPhone,
      normalizedAmount: normAmount,
      normalizedRef: normRef,
      expiryEpochSeconds: EPOCH_SECONDS + expiryMinutesSinceEpoch * 60,
    };
  },

  async verifyCodeForCandidates({
    enteredCode,
    candidatePhones,
    candidateAmounts,
    candidateReferences,
    usedCodes = new Set(),
    nowSeconds = Math.floor(Date.now() / 1000),
  }) {
    const rawClean = String(enteredCode || "").trim().toUpperCase().replace(/[-\s]/g, "");
    if (rawClean.length !== 10 || !/^[A-Z0-9]{10}$/.test(rawClean)) {
      return { status: "InvalidFormat" };
    }
    const positiveAmounts = (candidateAmounts || []).filter((a) => Number(a) > 0);
    if (positiveAmounts.length === 0) return { status: "Mismatch" };

    const enteredExpiry = rawClean.slice(0, 5);
    const enteredSig = rawClean.slice(5, 10);

    const phoneSet = new Set();
    for (const rawP of candidatePhones || []) {
      const norm = this.normalizePhone(rawP);
      if (norm) phoneSet.add(norm);
      const digitsOnly = String(rawP || "").replace(/\D+/g, "");
      if (digitsOnly) {
        phoneSet.add(digitsOnly);
        const trimmedZero = digitsOnly.replace(/^0+/, "");
        if (trimmedZero) phoneSet.add(trimmedZero);
      }
    }
    phoneSet.add("ALL");

    const amountSet = new Set();
    for (const amt of positiveAmounts) {
      amountSet.add(this.normalizeAmount(amt));
      amountSet.add(String(Math.round(Math.abs(amt))));
    }

    const refSet = new Set();
    for (const r of candidateReferences || []) {
      const nr = this.normalizeReference(r);
      if (nr) refSet.add(nr);
    }
    if (refSet.size === 0) return { status: "Mismatch" };

    const expiryCandidates = buildAmbiguousVariants(enteredExpiry, 24);
    const sigCandidates = new Set(buildAmbiguousVariants(enteredSig, 32));

    let matchedExpiredCode = null;
    let matchedUsedCode = null;

    for (const expCand of expiryCandidates) {
      if (!/^[0-9A-Z]{5}$/.test(expCand)) continue;
      const expMinutes = parseInt(expCand, 36);
      if (!Number.isFinite(expMinutes)) continue;
      const expEpochSec = EPOCH_SECONDS + expMinutes * 60;

      for (const p of phoneSet) {
        for (const a of amountSet) {
          for (const r of refSet) {
            const expectedSig = await this.computeSignatureBase36(p, a, r, expMinutes);
            if (sigCandidates.has(expectedSig)) {
              const canonicalCode = `${expCand}-${expectedSig}`;
              if (usedCodes.has(canonicalCode)) {
                matchedUsedCode = canonicalCode;
              } else if (nowSeconds > expEpochSec + CLOCK_SKEW_GRACE_SECONDS) {
                matchedExpiredCode = canonicalCode;
              } else {
                return { status: "Valid", canonicalCode };
              }
            }
          }
        }
      }
    }

    if (matchedUsedCode) return { status: "AlreadyUsed" };
    if (matchedExpiredCode) return { status: "Expired" };
    return { status: "Mismatch" };
  },
};

// =========================================================================
// 2. InviteGiftCodeEngine (GOAT-INV-... & GOAT-GIFT-...)
// =========================================================================
const INVITE_CRYPTO_SALT = "GOAT_INVITE_GIFT_2026_V1";
const INVITER_PREFIX = "GOAT-INV-";
const GIFT_PREFIX = "GOAT-GIFT-";
const INVITER_MAC_BYTES = 4;
const GIFT_MAC_BYTES = 6;
const ELITE_TOP_COUNT = 1000;

async function computeInviteMac(domain, payload, byteLength) {
  const digest = await sha256Bytes(`${domain}:${payload}:${INVITE_CRYPTO_SALT}`);
  return digest.slice(0, byteLength);
}

export const InviteGiftCodeEngine = {
  INVITE_BONUS_COINS: 5,

  extractInviterCode(raw) {
    const match = String(raw || "").match(/GOAT-INV-[A-Za-z0-9_-]+/i);
    return match ? match[0] : String(raw || "").replace(/`/g, "");
  },

  extractGiftCode(raw) {
    const match = String(raw || "").match(/GOAT-GIFT-[A-Za-z0-9_-]+/i);
    return match ? match[0] : String(raw || "").replace(/`/g, "");
  },

  async generateInviterCode(inviterName, inviterPhone, inviterRank = ELITE_TOP_COUNT + 1, copyCount = 1) {
    const cleanName = String(inviterName || "").trim().replace(/[|\n\r]/g, " ").slice(0, 24).trim() || "GOAT Member";
    const cleanPhone = String(inviterPhone || "").trim().replace(/\|/g, "").slice(0, 20);
    if (!VerificationCodeEngine.normalizePhone(cleanPhone)) return "";

    const safeRank = Math.max(ELITE_TOP_COUNT + 1, Math.floor(inviterRank || ELITE_TOP_COUNT + 1));
    const safeCopy = Math.max(1, Math.floor(copyCount || 1));
    const payload = `${cleanName}|${cleanPhone}|${safeRank}|${safeCopy}`;
    const payloadBytes = textEncoder.encode(payload);
    const mac = await computeInviteMac("INV_V1", payload, INVITER_MAC_BYTES);
    const combined = new Uint8Array(payloadBytes.length + mac.length);
    combined.set(payloadBytes, 0);
    combined.set(mac, payloadBytes.length);
    return INVITER_PREFIX + bytesToBase64Url(combined);
  },

  async decodeInviterCode(rawCode, currentUserPhone) {
    const trimmed = this.extractInviterCode(rawCode).trim().replace(/\s+/g, "");
    if (!trimmed.toUpperCase().startsWith(INVITER_PREFIX)) {
      return { status: "InvalidFormat" };
    }
    const encodedBody = trimmed.slice(INVITER_PREFIX.length);
    if (encodedBody.length < 8) return { status: "InvalidFormat" };

    let bytes;
    try {
      bytes = base64UrlToBytes(encodedBody);
    } catch {
      return { status: "InvalidFormat" };
    }
    if (bytes.length <= INVITER_MAC_BYTES + 3) return { status: "InvalidFormat" };

    const payloadSize = bytes.length - INVITER_MAC_BYTES;
    const payloadBytes = bytes.slice(0, payloadSize);
    const providedMac = bytes.slice(payloadSize);
    const payload = textDecoder.decode(payloadBytes);
    const expectedMac = await computeInviteMac("INV_V1", payload, INVITER_MAC_BYTES);
    if (!constantTimeEqual(providedMac, expectedMac)) return { status: "InvalidFormat" };

    const parts = payload.split("|");
    let inviterName, inviterPhone, inviterRank = ELITE_TOP_COUNT + 1, inviterCopyCount = 1;
    if (parts.length === 4) {
      inviterName = parts[0].trim();
      inviterPhone = parts[1].trim();
      inviterRank = Math.max(ELITE_TOP_COUNT + 1, parseInt(parts[2], 10) || (ELITE_TOP_COUNT + 1));
      inviterCopyCount = Math.max(1, parseInt(parts[3], 10) || 1);
    } else if (parts.length === 2) {
      inviterName = parts[0].trim();
      inviterPhone = parts[1].trim();
    } else {
      return { status: "InvalidFormat" };
    }

    const normInviterPhone = VerificationCodeEngine.normalizePhone(inviterPhone);
    if (!inviterName || !normInviterPhone || normInviterPhone === "ALL") {
      return { status: "InvalidFormat" };
    }
    const normCurrentPhone = VerificationCodeEngine.normalizePhone(currentUserPhone);
    if (normCurrentPhone && normCurrentPhone === normInviterPhone) {
      return { status: "SelfInviteNotAllowed" };
    }

    return {
      status: "Valid",
      info: {
        inviterName,
        inviterPhone,
        normalizedInviterPhone: normInviterPhone,
        inviterRank,
        inviterCopyCount,
        assignedInviteeRank: inviterRank + inviterCopyCount,
      },
    };
  },

  async generateGiftCodeForInviter(inviterPhone, inviteeName, inviteePhone) {
    const inviterKey = VerificationCodeEngine.normalizePhone(inviterPhone);
    const inviteeKey = VerificationCodeEngine.normalizePhone(inviteePhone);
    if (!inviterKey || !inviteeKey || inviterKey === "ALL" || inviteeKey === "ALL" || inviterKey === inviteeKey) {
      return "";
    }
    const cleanInviteeName = String(inviteeName || "").trim().replace(/[|\n\r]/g, " ").slice(0, 20).trim() || "GOAT Friend";
    const payload = `${inviterKey}|${inviteeKey}|${cleanInviteeName}`;
    const payloadBytes = textEncoder.encode(payload);
    const mac = await computeInviteMac("GIFT_V1", payload, GIFT_MAC_BYTES);
    const combined = new Uint8Array(payloadBytes.length + mac.length);
    combined.set(payloadBytes, 0);
    combined.set(mac, payloadBytes.length);
    return GIFT_PREFIX + bytesToBase64Url(combined);
  },

  async verifyGiftBonusCode(rawCode, redeemerPhone, alreadyUsedCodes = new Set()) {
    const trimmed = this.extractGiftCode(rawCode).trim().replace(/\s+/g, "");
    if (!trimmed.toUpperCase().startsWith(GIFT_PREFIX)) {
      return { status: "InvalidFormat" };
    }
    const encodedBody = trimmed.slice(GIFT_PREFIX.length);
    if (encodedBody.length < 10) return { status: "InvalidFormat" };

    let bytes;
    try {
      bytes = base64UrlToBytes(encodedBody);
    } catch {
      return { status: "InvalidFormat" };
    }
    if (bytes.length <= GIFT_MAC_BYTES + 5) return { status: "InvalidFormat" };

    const payloadSize = bytes.length - GIFT_MAC_BYTES;
    const payloadBytes = bytes.slice(0, payloadSize);
    const providedMac = bytes.slice(payloadSize);
    const payload = textDecoder.decode(payloadBytes);
    const expectedMac = await computeInviteMac("GIFT_V1", payload, GIFT_MAC_BYTES);
    if (!constantTimeEqual(providedMac, expectedMac)) return { status: "InvalidFormat" };

    const parts = payload.split("|");
    if (parts.length !== 3) return { status: "InvalidFormat" };
    const targetInviterPhoneKey = parts[0].trim();
    const inviteePhoneKey = parts[1].trim();
    const inviteeName = parts[2].trim() || "GOAT Friend";
    if (!targetInviterPhoneKey || !inviteePhoneKey) return { status: "InvalidFormat" };
    if (targetInviterPhoneKey === inviteePhoneKey) return { status: "SelfReferralNotAllowed" };

    const normRedeemerKey = VerificationCodeEngine.normalizePhone(redeemerPhone);
    if (!normRedeemerKey || normRedeemerKey !== targetInviterPhoneKey) {
      return { status: "NotForThisAccount" };
    }

    const canonicalDedupeKey = `INVITE_GIFT:${inviteePhoneKey.toUpperCase()}`;
    if (alreadyUsedCodes.has(canonicalDedupeKey)) {
      return { status: "AlreadyRedeemed" };
    }

    return {
      status: "Valid",
      bonus: {
        canonicalDedupeKey,
        targetInviterPhoneKey,
        inviteePhoneKey,
        inviteeName,
      },
    };
  },
};

// =========================================================================
// 3. VipTransferCodeEngine (GOAT-TX-...)
// =========================================================================
const TX_PREFIX = "GOAT-TX-";
const TX_HMAC_DOMAIN_KEY = "GOAT_VIP_WALLET_TRANSFER_HMAC_2026_V1";
const TX_MAC_BYTES = 10;
export const TRANSFER_EXPIRY_SEC = 24 * 60 * 60;
export const TRANSFER_EXPIRY_MS = TRANSFER_EXPIRY_SEC * 1000;

async function computeTransferHmac(payloadBytes) {
  const key = await crypto.subtle.importKey(
    "raw",
    textEncoder.encode(TX_HMAC_DOMAIN_KEY),
    { name: "HMAC", hash: "SHA-256" },
    false,
    ["sign"],
  );
  const sig = new Uint8Array(await crypto.subtle.sign("HMAC", key, payloadBytes));
  return sig.slice(0, TX_MAC_BYTES);
}

export const VipTransferCodeEngine = {
  extractTransferCode(raw) {
    const match = String(raw || "").match(/GOAT-TX-[A-Za-z0-9_-]+/i);
    return match ? match[0] : String(raw || "").replace(/`/g, "");
  },

  normalizePhoneKey(rawPhone) {
    const norm = VerificationCodeEngine.normalizePhone(rawPhone);
    return (!norm || norm === "ALL" || norm.length < 7) ? "" : norm;
  },

  async sha256Hex(input) {
    return bytesToHex(await sha256Bytes(input));
  },

  async generateTransferCode({
    senderPhone,
    recipientPhone,
    amountLocal,
    currencyCode = "COINS",
    amountUsd,
    nowMs = Date.now(),
  }) {
    const senderKey = this.normalizePhoneKey(senderPhone);
    const recipientKey = this.normalizePhoneKey(recipientPhone);
    if (!senderKey || !recipientKey || senderKey === recipientKey) return null;
    if (!Number.isFinite(amountLocal) || !Number.isFinite(amountUsd) || amountLocal <= 0 || amountUsd < 0.01) {
      return null;
    }
    const cleanCurrency = String(currencyCode || "COINS").trim().toUpperCase().replace(/[^A-Z]/g, "").slice(0, 5);
    if (cleanCurrency.length < 2) return null;

    const idBytes = new Uint8Array(6);
    crypto.getRandomValues(idBytes);
    const transactionId = "TXF-" + bytesToHex(idBytes).toUpperCase();

    const nonceBytes = new Uint8Array(6);
    crypto.getRandomValues(nonceBytes);
    const nonceHex = bytesToHex(nonceBytes);

    const localMicro = Math.round(amountLocal * 10000);
    const usdMicro = Math.round(amountUsd * 10000);
    if (localMicro <= 0 || usdMicro <= 0) return null;

    const createdAtSec = Math.floor(nowMs / 1000);
    const expiresAtSec = createdAtSec + TRANSFER_EXPIRY_SEC;

    const payload = [
      "V1",
      transactionId,
      senderKey,
      recipientKey,
      String(localMicro),
      cleanCurrency,
      String(usdMicro),
      String(createdAtSec),
      String(expiresAtSec),
      nonceHex,
    ].join("|");

    const payloadBytes = textEncoder.encode(payload);
    const mac = await computeTransferHmac(payloadBytes);
    const combined = new Uint8Array(payloadBytes.length + mac.length);
    combined.set(payloadBytes, 0);
    combined.set(mac, payloadBytes.length);

    const transferCode = TX_PREFIX + bytesToBase64Url(combined);
    const codeHash = await this.sha256Hex(transferCode);

    return {
      transactionId,
      transferCode,
      codeHash,
      senderPhone: String(senderPhone || "").trim(),
      senderPhoneKey: senderKey,
      recipientPhone: String(recipientPhone || "").trim(),
      recipientPhoneKey: recipientKey,
      amountLocal: localMicro / 10000,
      currencyCode: cleanCurrency,
      amountUsd: usdMicro / 10000,
      createdAtMs: createdAtSec * 1000,
      expiresAtMs: expiresAtSec * 1000,
    };
  },

  async decodeTransferCode(rawInput) {
    const extracted = this.extractTransferCode(rawInput).trim().replace(/\s+/g, "");
    if (!extracted.toUpperCase().startsWith(TX_PREFIX)) {
      return { status: "InvalidFormat" };
    }
    const body = extracted.slice(TX_PREFIX.length);
    if (body.length < 24) return { status: "InvalidFormat" };
    const canonicalCode = TX_PREFIX + body;

    let bytes;
    try {
      bytes = base64UrlToBytes(body);
    } catch {
      return { status: "InvalidFormat" };
    }
    if (bytes.length <= TX_MAC_BYTES + 16) return { status: "InvalidFormat" };

    const payloadLen = bytes.length - TX_MAC_BYTES;
    const payloadBytes = bytes.slice(0, payloadLen);
    const providedMac = bytes.slice(payloadLen);
    const expectedMac = await computeTransferHmac(payloadBytes);
    if (!constantTimeEqual(providedMac, expectedMac)) {
      return { status: "TamperedSignature" };
    }

    const parts = textDecoder.decode(payloadBytes).split("|");
    if (parts.length !== 10 || parts[0] !== "V1") return { status: "InvalidFormat" };

    const transactionId = parts[1].trim();
    const senderPhoneKey = parts[2].trim();
    const recipientPhoneKey = parts[3].trim();
    const localMicro = Number(parts[4]);
    const currencyCode = parts[5].trim().toUpperCase();
    const usdMicro = Number(parts[6]);
    const createdAtSec = Number(parts[7]);
    const expiresAtSec = Number(parts[8]);
    const nonceHex = parts[9].trim();

    if (!transactionId || !senderPhoneKey || !recipientPhoneKey || senderPhoneKey === recipientPhoneKey) {
      return { status: "InvalidFormat" };
    }
    if (!Number.isFinite(localMicro) || localMicro <= 0 || !Number.isFinite(usdMicro) || usdMicro <= 0) {
      return { status: "InvalidFormat" };
    }
    if (currencyCode.length < 2 || nonceHex.length < 8 || expiresAtSec !== createdAtSec + TRANSFER_EXPIRY_SEC) {
      return { status: "InvalidFormat" };
    }

    return {
      status: "Valid",
      data: {
        transactionId,
        canonicalCode,
        codeHash: await this.sha256Hex(canonicalCode),
        senderPhoneKey,
        recipientPhoneKey,
        amountLocal: localMicro / 10000,
        currencyCode,
        amountUsd: usdMicro / 10000,
        createdAtMs: createdAtSec * 1000,
        expiresAtMs: expiresAtSec * 1000,
      },
    };
  },
};

// =========================================================================
// 4. PasswordSecurity (User PBKDF2 + Admin Constant-Time Auth)
// =========================================================================
const ADMIN_PHONE_SALT = "GOAT_ADMIN_PHONE_SALT_V1:";
const ADMIN_PHONE_SHA256_HEX = "0682337ae6f18b42454bb412c26cc3929495a183adc9073043663b0697e3c341";
const ADMIN_PASSWORD_PBKDF2_RECORD =
  "PBKDF2WithHmacSHA1:100000:MHoO5xbd9Sw0/BaPjW1Gtg==:27dYZ8MvokFGf6GUMQo/BESi+NaVyBbo4jVYOilQpc4=";

export const PasswordSecurity = {
  isValidPhone(rawPhone, countryIso = "ET") {
    const digits = String(rawPhone || "").replace(/\D+/g, "");
    if (String(countryIso).toUpperCase() === "ET") {
      return (
        (digits.length === 10 && (digits.startsWith("09") || digits.startsWith("07"))) ||
        (digits.length === 9 && (digits.startsWith("9") || digits.startsWith("7"))) ||
        (digits.length === 12 && (digits.startsWith("2519") || digits.startsWith("2517"))) ||
        (digits.length === 13 && (digits.startsWith("25109") || digits.startsWith("25107")))
      );
    }
    return digits.length >= 9 && digits.length <= 15;
  },

  async isReservedAdminPhone(rawPhone) {
    const canonical = VerificationCodeEngine.normalizePhone(rawPhone);
    if (!canonical || canonical === "ALL") return false;
    const actual = await sha256Bytes(ADMIN_PHONE_SALT + canonical);
    const expected = hexToBytes(ADMIN_PHONE_SHA256_HEX);
    return constantTimeEqual(actual, expected);
  },

  async hashPassword(password) {
    const salt = new Uint8Array(16);
    crypto.getRandomValues(salt);
    const keyMaterial = await crypto.subtle.importKey(
      "raw",
      textEncoder.encode(String(password)),
      "PBKDF2",
      false,
      ["deriveBits"],
    );
    const bits = new Uint8Array(
      await crypto.subtle.deriveBits(
        { name: "PBKDF2", hash: "SHA-256", salt, iterations: 100000 },
        keyMaterial,
        256,
      ),
    );
    const b64 = (bytes) => btoa(String.fromCharCode(...bytes));
    return `PBKDF2WithHmacSHA256:100000:${b64(salt)}:${b64(bits)}`;
  },

  async verifyPassword(password, storedRecord) {
    const parts = String(storedRecord || "").split(":");
    if (parts.length !== 4) return false;
    const iterations = parseInt(parts[1], 10);
    if (!Number.isFinite(iterations) || iterations < 10000 || iterations > 500000) return false;
    const decodeB64 = (s) => {
      const bin = atob(s);
      const arr = new Uint8Array(bin.length);
      for (let i = 0; i < bin.length; i++) arr[i] = bin.charCodeAt(i);
      return arr;
    };
    const salt = decodeB64(parts[2]);
    const expected = decodeB64(parts[3]);
    const hashName = parts[0].includes("SHA256") ? "SHA-256" : "SHA-1";
    const keyMaterial = await crypto.subtle.importKey(
      "raw",
      textEncoder.encode(String(password || "")),
      "PBKDF2",
      false,
      ["deriveBits"],
    );
    const actual = new Uint8Array(
      await crypto.subtle.deriveBits(
        { name: "PBKDF2", hash: hashName, salt, iterations },
        keyMaterial,
        expected.length * 8,
      ),
    );
    return constantTimeEqual(actual, expected);
  },

  async verifyAdminCredentials(rawPhone, rawPassword) {
    if (!(await this.isReservedAdminPhone(rawPhone))) return false;
    return this.verifyPassword(rawPassword, ADMIN_PASSWORD_PBKDF2_RECORD);
  },
};
