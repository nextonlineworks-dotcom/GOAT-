import test from "node:test";
import assert from "node:assert/strict";
import { existsSync } from "node:fs";
import {
  VerificationCodeEngine,
  InviteGiftCodeEngine,
  VipTransferCodeEngine,
  PasswordSecurity,
} from "../web/crypto-engines.js";
import worker, { isReservedAdminPhone } from "../worker/index.js";

test("web build output contains all required static assets and guide PDF", () => {
  const required = [
    "web-dist/index.html",
    "web-dist/styles.css",
    "web-dist/app.js",
    "web-dist/crypto-engines.js",
    "web-dist/goat-data.js",
    "web-dist/goat-logo.svg",
    "web-dist/manifest.webmanifest",
    "web-dist/GOAT_APK_Complete_Guide.pdf",
  ];
  for (const relPath of required) {
    assert.equal(existsSync(relPath), true, `Expected built asset missing: ${relPath}`);
  }
});

test("VerificationCodeEngine generates and verifies cross-compatible XXXXX-XXXXX codes", async () => {
  const nowSec = 1770000000;
  const generated = await VerificationCodeEngine.generateCode(
    "+251911223344",
    "500",
    "FT-26119-ABC12",
    60,
    nowSec,
  );
  assert.match(generated.code, /^[0-9A-Z]{5}-[0-9A-Z]{5}$/);

  const verifyOk = await VerificationCodeEngine.verifyCodeForCandidates({
    enteredCode: generated.code,
    candidatePhones: ["0911223344"],
    candidateAmounts: [500],
    candidateReferences: ["FT 26119 ABC12"],
    usedCodes: new Set(),
    nowSeconds: nowSec + 60,
  });
  assert.equal(verifyOk.status, "Valid");

  const verifyWrongAmt = await VerificationCodeEngine.verifyCodeForCandidates({
    enteredCode: generated.code,
    candidatePhones: ["0911223344"],
    candidateAmounts: [600],
    candidateReferences: ["FT26119ABC12"],
    usedCodes: new Set(),
    nowSeconds: nowSec + 60,
  });
  assert.equal(verifyWrongAmt.status, "Mismatch");
});

test("InviteGiftCodeEngine round-trips GOAT-INV and GOAT-GIFT codes", async () => {
  const invCode = await InviteGiftCodeEngine.generateInviterCode("Abebe", "0911223344", 1001, 2);
  assert.ok(invCode.startsWith("GOAT-INV-"));

  const decodedInv = await InviteGiftCodeEngine.decodeInviterCode(invCode, "0922334455");
  assert.equal(decodedInv.status, "Valid");
  assert.equal(decodedInv.info.inviterName, "Abebe");
  assert.equal(decodedInv.info.normalizedInviterPhone, "911223344");

  const selfDecode = await InviteGiftCodeEngine.decodeInviterCode(invCode, "+251911223344");
  assert.equal(selfDecode.status, "SelfInviteNotAllowed");

  const giftCode = await InviteGiftCodeEngine.generateGiftCodeForInviter(
    decodedInv.info.inviterPhone,
    "Bekele",
    "0922334455",
  );
  assert.ok(giftCode.startsWith("GOAT-GIFT-"));

  const giftVerified = await InviteGiftCodeEngine.verifyGiftBonusCode(giftCode, "0911223344", new Set());
  assert.equal(giftVerified.status, "Valid");
  assert.equal(giftVerified.bonus.inviteeName, "Bekele");
});

test("VipTransferCodeEngine signs and verifies GOAT-TX transfer codes", async () => {
  const nowMs = 1770000000000;
  const tx = await VipTransferCodeEngine.generateTransferCode({
    senderPhone: "0911223344",
    recipientPhone: "0922334455",
    amountLocal: 25,
    currencyCode: "COINS",
    amountUsd: 2.0,
    nowMs,
  });
  assert.ok(tx && tx.transferCode.startsWith("GOAT-TX-"));

  const decoded = await VipTransferCodeEngine.decodeTransferCode(tx.transferCode);
  assert.equal(decoded.status, "Valid");
  assert.equal(decoded.data.senderPhoneKey, "911223344");
  assert.equal(decoded.data.recipientPhoneKey, "922334455");
  assert.equal(decoded.data.amountLocal, 25);
});

test("PasswordSecurity & Worker recognize reserved Admin phone variants", async () => {
  assert.equal(await PasswordSecurity.isReservedAdminPhone("0926193920"), true);
  assert.equal(await PasswordSecurity.isReservedAdminPhone("+251926193920"), true);
  assert.equal(await PasswordSecurity.isReservedAdminPhone("0911223344"), false);
  assert.equal(await isReservedAdminPhone("0926193920"), true);

  const healthResp = await worker.fetch(new Request("https://goat.example.com/api/health"), {});
  assert.equal(healthResp.status, 200);
  const json = await healthResp.json();
  assert.equal(json.ok, true);
});
