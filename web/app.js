import {
  VerificationCodeEngine,
  InviteGiftCodeEngine,
  VipTransferCodeEngine,
  PasswordSecurity,
} from "./crypto-engines.js";
import {
  GOAT_CONFIG,
  COUNTRIES,
  countryByIso,
  formatLocalAmount,
  usdToLocal,
  localToUsd,
  VIP_LEVELS,
  DAILY_CHECK_IN_REWARDS,
  DAILY_TASKS,
  WITHDRAWAL_PROVIDERS,
  RECHARGE_PROVIDERS,
  WHEEL_SLICES,
  buildTopLeaderboardPeers,
} from "./goat-data.js";

const STORAGE_KEY = "goat_web_state_v1";

function esc(str) {
  return String(str ?? "")
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;")
    .replace(/"/g, "&quot;")
    .replace(/'/g, "&#39;");
}

function formatWhole(n) {
  return Math.round(Number(n) || 0).toLocaleString("en-US");
}

function dayKeyNow() {
  const d = new Date();
  return `${d.getUTCFullYear()}-${String(d.getUTCMonth() + 1).padStart(2, "0")}-${String(d.getUTCDate()).padStart(2, "0")}`;
}

function playTone(enabled, type) {
  if (!enabled) return;
  try {
    const AudioCtx = window.AudioContext || window.webkitAudioContext;
    if (!AudioCtx) return;
    if (!window.__goatAudioCtx) window.__goatAudioCtx = new AudioCtx();
    const ctx = window.__goatAudioCtx;
    if (ctx.state === "suspended") ctx.resume();
    const osc = ctx.createOscillator();
    const gain = ctx.createGain();
    osc.connect(gain);
    gain.connect(ctx.destination);
    const now = ctx.currentTime;
    if (type === "tap") {
      osc.type = "sine";
      osc.frequency.setValueAtTime(520, now);
      osc.frequency.exponentialRampToValueAtTime(780, now + 0.045);
      gain.gain.setValueAtTime(0.06, now);
      gain.gain.exponentialRampToValueAtTime(0.001, now + 0.055);
      osc.start(now);
      osc.stop(now + 0.06);
    } else if (type === "coin") {
      osc.type = "triangle";
      osc.frequency.setValueAtTime(660, now);
      osc.frequency.setValueAtTime(990, now + 0.07);
      gain.gain.setValueAtTime(0.09, now);
      gain.gain.exponentialRampToValueAtTime(0.001, now + 0.22);
      osc.start(now);
      osc.stop(now + 0.24);
    } else if (type === "win") {
      osc.type = "triangle";
      osc.frequency.setValueAtTime(523, now);
      osc.frequency.setValueAtTime(659, now + 0.08);
      osc.frequency.setValueAtTime(784, now + 0.16);
      osc.frequency.setValueAtTime(1046, now + 0.24);
      gain.gain.setValueAtTime(0.1, now);
      gain.gain.exponentialRampToValueAtTime(0.001, now + 0.45);
      osc.start(now);
      osc.stop(now + 0.46);
    } else {
      osc.type = "sawtooth";
      osc.frequency.setValueAtTime(220, now);
      osc.frequency.linearRampToValueAtTime(140, now + 0.18);
      gain.gain.setValueAtTime(0.06, now);
      gain.gain.exponentialRampToValueAtTime(0.001, now + 0.2);
      osc.start(now);
      osc.stop(now + 0.22);
    }
  } catch {
    // ignore audio blocks
  }
}

function defaultAccount(name, phone, passwordHash, countryIso = "ET") {
  return {
    phone,
    phoneKey: VerificationCodeEngine.normalizePhone(phone),
    name: name || "GOAT Member",
    passwordHash,
    countryIso,
    coinBalance: 0,
    localCashUsd: 0,
    purchaseWalletUsd: 0,
    totalLifetimeCoins: 0,
    totalTaps: 0,
    tapProgress: 0,
    dailyTaps: 0,
    dailyGamesPlayed: 0,
    dailyExchangesDone: 0,
    dailyResetKey: dayKeyNow(),
    currentLevel: 0,
    streakDays: 0,
    lastCheckInKey: "",
    claimedTasks: [],
    purchasedBoostKeys: [],
    usedVerificationCodes: [],
    usedGiftCodes: [],
    boundInviterInfo: null,
    generatedGiftCode: "",
    inviterCopyCount: 1,
    transactions: [],
    transfers: [],
  };
}

function loadStore() {
  try {
    const raw = localStorage.getItem(STORAGE_KEY);
    if (raw) {
      const parsed = JSON.parse(raw);
      return {
        theme: parsed.theme === "light" ? "light" : "dark",
        language: parsed.language === "am" ? "am" : "en",
        soundEnabled: parsed.soundEnabled !== false,
        countryIso: parsed.countryIso || "ET",
        sessionPhoneKey: parsed.sessionPhoneKey || null,
        isAdmin: Boolean(parsed.isAdmin),
        activeTab: parsed.activeTab || "tap",
        walletSubTab: parsed.walletSubTab || "recharge",
        authTab: parsed.authTab || "register",
        accounts: parsed.accounts && typeof parsed.accounts === "object" ? parsed.accounts : {},
      };
    }
  } catch {
    // ignore storage errors
  }
  return {
    theme: "dark",
    language: "en",
    soundEnabled: true,
    countryIso: "ET",
    sessionPhoneKey: null,
    isAdmin: false,
    activeTab: "tap",
    walletSubTab: "recharge",
    authTab: "register",
    accounts: {},
  };
}

const state = loadStore();
let releaseInfo = {
  ok: false,
  tagName: "latest",
  version: "1.0",
  sizeBytes: 0,
  downloadUrl: "/GOAT.apk",
  directGithubApkUrl: "https://github.com/medrockonlineworks-cyber/GOAT/releases/latest/download/GOAT.apk",
  githubReleasesUrl: "https://github.com/medrockonlineworks-cyber/GOAT/releases",
  guidePdfUrl: "/GOAT_APK_Complete_Guide.pdf",
};
let activeModal = null;
let wheelState = { rotation: 0, spinning: false, stake: 5, lastPreset: 5, lastOutcome: null };
let generatedInviterCodeCache = "";
let adminGeneratedCode = null;
let rechargeDraft = { amount: "500", ftRef: "", senderName: "", receiptName: "" };
let withdrawDraft = { providerId: "telebirr", holder: "", account: "", amount: "50000" };
let exchangeDraft = { direction: "COINS_TO_LOCAL", amount: "100" };
let giftDraft = { inviterInput: "", giftRedeemInput: "" };
let transferDraft = { mode: "send", recipientPhone: "", coins: "10", claimCode: "" };

function saveStore() {
  try {
    localStorage.setItem(STORAGE_KEY, JSON.stringify(state));
  } catch {
    // ignore quota issues
  }
}

function getCurrentAccount() {
  if (!state.sessionPhoneKey) return null;
  const acct = state.accounts[state.sessionPhoneKey];
  if (!acct) return null;
  const today = dayKeyNow();
  if (acct.dailyResetKey !== today) {
    acct.dailyResetKey = today;
    acct.dailyTaps = 0;
    acct.dailyGamesPlayed = 0;
    acct.dailyExchangesDone = 0;
    acct.claimedTasks = [];
    saveStore();
  }
  return acct;
}

function showToast(msg, ok = true) {
  const root = document.getElementById("toast-root");
  if (!root) return;
  const el = document.createElement("div");
  el.className = `toast ${ok ? "ok" : "err"}`;
  el.textContent = msg;
  root.appendChild(el);
  setTimeout(() => {
    el.remove();
  }, 3600);
}

async function copyText(text, label = "Copied") {
  try {
    await navigator.clipboard.writeText(text);
    showToast(`${label} copied!`, true);
  } catch {
    showToast("Copy failed — please select and copy manually.", false);
  }
}

function applyTheme() {
  document.documentElement.setAttribute("data-theme", state.theme);
}

async function fetchReleaseMetadata() {
  try {
    const resp = await fetch("/api/release");
    if (resp.ok) {
      const data = await resp.json();
      releaseInfo = { ...releaseInfo, ...data };
      renderReleaseBadges();
    }
  } catch {
    // offline / local preview fallback
  }
}

function formatApkSize(bytes) {
  const b = Number(bytes) || 0;
  if (b <= 0) return "Android APK";
  return `${(b / (1024 * 1024)).toFixed(1)} MB`;
}

function renderReleaseBadges() {
  document.querySelectorAll("[data-apk-meta]").forEach((el) => {
    const ver = releaseInfo.tagName && releaseInfo.tagName !== "latest" ? releaseInfo.tagName : "Latest";
    const size = formatApkSize(releaseInfo.sizeBytes);
    el.textContent = `${ver} • ${size}`;
  });
}

// =========================================================================
// Modal System (APK Download Guide, Boost Packages, Admin Code Modal)
// =========================================================================
function openApkModal() {
  activeModal = "apk";
  renderModal();
}

function openBoostModal() {
  activeModal = "boosts";
  renderModal();
}

function closeModal() {
  activeModal = null;
  renderModal();
}

function renderModal() {
  const root = document.getElementById("modal-root");
  if (!root) return;
  if (!activeModal) {
    root.innerHTML = "";
    return;
  }

  if (activeModal === "apk") {
    const sizeText = formatApkSize(releaseInfo.sizeBytes);
    const verText = releaseInfo.tagName && releaseInfo.tagName !== "latest" ? releaseInfo.tagName : "Latest Release";
    root.innerHTML = `
      <div class="modal-backdrop" id="modal-backdrop">
        <div class="modal-sheet">
          <div class="row-between">
            <h2 class="section-title">Download Official GOAT.apk</h2>
            <button class="btn btn-outline btn-sm" id="close-modal-btn">Close</button>
          </div>
          <div class="hero-badge">Verified Android Package • ${esc(verText)} (${esc(sizeText)})</div>
          <p class="muted">
            Use GOAT on your phone via the native Android APK or continue using the full GOAT Web App right here in your browser.
            Both use the exact same cryptographic Inviter Codes, Gift Bonus Codes, VIP Transfer Codes, and Admin Verification Codes.
          </p>
          <a class="btn btn-gold btn-block" href="/GOAT.apk" download="GOAT.apk">
            ⬇ Download GOAT.apk Now
          </a>
          <div class="grid-2">
            <a class="btn btn-outline btn-sm" href="${esc(releaseInfo.githubReleasesUrl)}" target="_blank" rel="noopener">
              GitHub Releases Mirror
            </a>
            <a class="btn btn-outline btn-sm" href="/GOAT_APK_Complete_Guide.pdf" target="_blank" rel="noopener">
              📄 Open Guide PDF
            </a>
          </div>
          <div class="card">
            <div style="font-weight:800;margin-bottom:6px;">How to Install on Android</div>
            <ol class="muted" style="margin:0;padding-left:18px;display:flex;flex-direction:column;gap:5px;">
              <li>Tap <strong>Download GOAT.apk Now</strong> above.</li>
              <li>Open the downloaded <code>GOAT.apk</code> file from your browser Downloads or notification bar.</li>
              <li>If prompted, tap <strong>Settings → Allow from this source</strong>, then tap <strong>Install</strong>.</li>
            </ol>
          </div>
        </div>
      </div>
    `;
  } else if (activeModal === "boosts") {
    const acct = getCurrentAccount();
    if (!acct) {
      activeModal = null;
      root.innerHTML = "";
      return;
    }
    const country = countryByIso(acct.countryIso);
    const levelSpec = VIP_LEVELS[acct.currentLevel] || VIP_LEVELS[0];
    const purchaseLocal = usdToLocal(country, acct.purchaseWalletUsd);
    const itemsHtml = GOAT_CONFIG.TAP_PURCHASE_PACKAGE_COIN_UNITS.map((units) => {
      const priceLocal = units * country.currencyPerCoin;
      const tapsAdded = units * GOAT_CONFIG.TAP_PURCHASE_TAPS_PER_COIN_VALUE;
      const coinsYield = Math.floor(tapsAdded / 200) * levelSpec.coinsPer200Taps;
      const pkgKey = `tap_pkg_L${acct.currentLevel}_C${units}`;
      const bought = acct.purchasedBoostKeys.includes(pkgKey);
      const canBuy = !bought && purchaseLocal + 0.001 >= priceLocal;
      return `
        <div class="card" style="padding:12px;display:flex;justify-content:space-between;align-items:center;gap:10px;">
          <div>
            <div style="font-weight:800;">+${formatWhole(tapsAdded)} Taps</div>
            <div class="muted" style="font-size:0.78rem;">Yield at ${esc(levelSpec.name)} (${levelSpec.coinsPer200Taps}x): ~${formatWhole(coinsYield)} Coins</div>
          </div>
          <button class="btn btn-sm ${bought ? "btn-outline" : "btn-gold"}" data-buy-boost="${units}" ${canBuy ? "" : "disabled"}>
            ${bought ? "Purchased ✓" : esc(formatLocalAmount(country, priceLocal))}
          </button>
        </div>
      `;
    }).join("");

    root.innerHTML = `
      <div class="modal-backdrop" id="modal-backdrop">
        <div class="modal-sheet">
          <div class="row-between">
            <h2 class="section-title">Tap-Tap Boost Packages</h2>
            <button class="btn btn-outline btn-sm" id="close-modal-btn">Close</button>
          </div>
          <div class="alert-info">
            <strong>Purchase Wallet:</strong> ${esc(formatLocalAmount(country, purchaseLocal))}
            &nbsp;•&nbsp; Active Tier: <strong>${esc(levelSpec.name)} (${levelSpec.coinsPer200Taps}x)</strong><br/>
            Each package can be purchased once per VIP level. Upgrading VIP unlocks all 9 packages fresh!
          </div>
          <div style="display:flex;flex-direction:column;gap:8px;">
            ${itemsHtml}
          </div>
        </div>
      </div>
    `;
  }

  document.getElementById("modal-backdrop")?.addEventListener("click", (e) => {
    if (e.target.id === "modal-backdrop") closeModal();
  });
  document.getElementById("close-modal-btn")?.addEventListener("click", closeModal);
  root.querySelectorAll("[data-buy-boost]").forEach((btn) => {
    btn.addEventListener("click", () => {
      const units = Number(btn.getAttribute("data-buy-boost"));
      buyTapBoostPackage(units);
    });
  });
}

// =========================================================================
// Actions
// =========================================================================
async function handleRegister(name, phone, password, confirmPassword) {
  const country = countryByIso(state.countryIso);
  if (!PasswordSecurity.isValidPhone(phone, country.isoCode)) {
    return showToast("Enter a valid phone number (e.g. 09/+2519 or 07/+2517).", false);
  }
  if (await PasswordSecurity.isReservedAdminPhone(phone)) {
    return showToast("This phone number is reserved. Switch to Log In.", false);
  }
  if (password.length < 6 || password.length > 128) {
    return showToast("Password must be 6–128 characters.", false);
  }
  if (password !== confirmPassword) {
    return showToast("Passwords do not match.", false);
  }
  const phoneKey = VerificationCodeEngine.normalizePhone(phone);
  if (state.accounts[phoneKey]) {
    return showToast("Account already exists for this phone. Please Log In.", false);
  }
  const passwordHash = await PasswordSecurity.hashPassword(password);
  state.accounts[phoneKey] = defaultAccount(name.trim() || "GOAT Member", phone.trim(), passwordHash, country.isoCode);
  state.sessionPhoneKey = phoneKey;
  state.isAdmin = false;
  state.activeTab = "tap";
  saveStore();
  generatedInviterCodeCache = "";
  showToast("Welcome to GOAT! Account created.", true);
  render();
}

async function handleLogin(phone, password) {
  let isAdminPhone = await PasswordSecurity.isReservedAdminPhone(phone);
  let adminValid = false;
  if (isAdminPhone) {
    try {
      const resp = await fetch("/api/crypto/verify-admin", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ phone, password }),
      });
      if (resp.ok) {
        const res = await resp.json();
        adminValid = Boolean(res.ok);
      } else {
        adminValid = await PasswordSecurity.verifyAdminCredentials(phone, password);
      }
    } catch {
      adminValid = await PasswordSecurity.verifyAdminCredentials(phone, password);
    }

    if (!adminValid) {
      return showToast("Invalid Admin credentials.", false);
    }
    const adminKey = VerificationCodeEngine.normalizePhone(phone);
    if (!state.accounts[adminKey]) {
      state.accounts[adminKey] = defaultAccount("GOAT Admin", phone.trim(), "", state.countryIso);
    }
    state.sessionPhoneKey = adminKey;
    state.isAdmin = true;
    state.activeTab = "admin";
    saveStore();
    showToast("Admin session authenticated.", true);
    render();
    return;
  }

  const phoneKey = VerificationCodeEngine.normalizePhone(phone);
  const acct = state.accounts[phoneKey];
  if (!acct) {
    return showToast("No account found for this phone on this browser. Register first.", false);
  }
  const ok = await PasswordSecurity.verifyPassword(password, acct.passwordHash);
  if (!ok) {
    return showToast("Incorrect password.", false);
  }
  state.sessionPhoneKey = phoneKey;
  state.isAdmin = false;
  state.activeTab = "tap";
  saveStore();
  generatedInviterCodeCache = "";
  showToast(`Welcome back, ${acct.name}!`, true);
  render();
}

function handleLogout() {
  state.sessionPhoneKey = null;
  state.isAdmin = false;
  generatedInviterCodeCache = "";
  saveStore();
  render();
}

function performTap(clientX, clientY) {
  const acct = getCurrentAccount();
  if (!acct) return;
  const levelSpec = VIP_LEVELS[acct.currentLevel] || VIP_LEVELS[0];
  acct.totalTaps += 1;
  acct.dailyTaps += 1;
  acct.tapProgress += 1;

  let minted = false;
  if (acct.tapProgress >= GOAT_CONFIG.TAPS_PER_COIN) {
    acct.tapProgress -= GOAT_CONFIG.TAPS_PER_COIN;
    acct.coinBalance += levelSpec.coinsPer200Taps;
    acct.totalLifetimeCoins += levelSpec.coinsPer200Taps;
    minted = true;
  }
  saveStore();
  playTone(state.soundEnabled, minted ? "coin" : "tap");

  // Incremental DOM update for ultra-smooth tapping without rebuilding the whole page
  const ringEl = document.getElementById("tap-ring-circle");
  const progLabel = document.getElementById("tap-prog-label");
  const balEl = document.getElementById("tap-coin-balance");
  const totalTapsEl = document.getElementById("tap-total-count");
  if (ringEl && progLabel && balEl && totalTapsEl) {
    const circ = 2 * Math.PI * 112;
    ringEl.style.strokeDashoffset = String(circ * (1 - acct.tapProgress / GOAT_CONFIG.TAPS_PER_COIN));
    progLabel.textContent = `${acct.tapProgress} / ${GOAT_CONFIG.TAPS_PER_COIN}`;
    balEl.textContent = formatWhole(acct.coinBalance);
    totalTapsEl.textContent = formatWhole(acct.totalTaps);
  }

  const wrap = document.getElementById("tap-ring-wrap");
  if (wrap) {
    const f = document.createElement("span");
    f.className = "tap-float";
    f.textContent = minted ? `+${levelSpec.coinsPer200Taps} Coin!` : "+1";
    const rect = wrap.getBoundingClientRect();
    const x = clientX ? clientX - rect.left : rect.width / 2;
    const y = clientY ? clientY - rect.top : rect.height / 2;
    f.style.left = `${Math.max(20, Math.min(rect.width - 40, x))}px`;
    f.style.top = `${Math.max(20, Math.min(rect.height - 20, y))}px`;
    wrap.appendChild(f);
    setTimeout(() => f.remove(), 650);
  }

  if (minted) {
    showToast(`+ ${levelSpec.coinsPer200Taps} GOAT Coin minted!`, true);
  }
}

function buyTapBoostPackage(units) {
  const acct = getCurrentAccount();
  if (!acct) return;
  const country = countryByIso(acct.countryIso);
  const priceLocal = units * country.currencyPerCoin;
  const priceUsd = localToUsd(country, priceLocal);
  const pkgKey = `tap_pkg_L${acct.currentLevel}_C${units}`;
  if (acct.purchasedBoostKeys.includes(pkgKey)) {
    return showToast("Package already purchased at this VIP level.", false);
  }
  if (acct.purchaseWalletUsd + 0.0001 < priceUsd) {
    return showToast("Insufficient Purchase Wallet balance. Recharge via CBE first.", false);
  }
  const tapsAdded = units * GOAT_CONFIG.TAP_PURCHASE_TAPS_PER_COIN_VALUE;
  const levelSpec = VIP_LEVELS[acct.currentLevel] || VIP_LEVELS[0];
  const combinedProgress = acct.tapProgress + tapsAdded;
  const mintedCycles = Math.floor(combinedProgress / GOAT_CONFIG.TAPS_PER_COIN);
  const newCoins = mintedCycles * levelSpec.coinsPer200Taps;

  acct.purchaseWalletUsd = Math.max(0, acct.purchaseWalletUsd - priceUsd);
  acct.totalTaps += tapsAdded;
  acct.dailyTaps += tapsAdded;
  acct.tapProgress = combinedProgress % GOAT_CONFIG.TAPS_PER_COIN;
  acct.coinBalance += newCoins;
  acct.totalLifetimeCoins += newCoins;
  acct.purchasedBoostKeys.push(pkgKey);
  acct.transactions.unshift({
    id: Date.now(),
    type: "TAP_BOOST",
    title: `Tap-Tap Boost (+${formatWhole(tapsAdded)} Taps)`,
    amountLocal: priceLocal,
    currencyCode: country.currencyCode,
    status: "APPROVED",
    reference: pkgKey,
    createdAt: Date.now(),
  });
  saveStore();
  playTone(state.soundEnabled, "win");
  showToast(`Boost unlocked: +${formatWhole(tapsAdded)} Taps & +${formatWhole(newCoins)} Coins!`, true);
  closeModal();
  render();
}

function spinFortuneWheel() {
  const acct = getCurrentAccount();
  if (!acct || wheelState.spinning) return;
  const stake = Math.floor(Number(wheelState.stake) || 0);
  if (stake <= 0) return showToast("Enter a valid stake in GOAT Coins.", false);
  if (acct.coinBalance < stake) return showToast("Insufficient GOAT Coins for this stake.", false);

  acct.coinBalance -= stake;
  acct.dailyGamesPlayed += 1;
  saveStore();

  // Weighted random slice pick matching Android weights
  const totalWeight = WHEEL_SLICES.reduce((sum, s) => sum + s.weight, 0);
  let roll = Math.random() * totalWeight;
  let pickedIndex = 0;
  for (let i = 0; i < WHEEL_SLICES.length; i++) {
    roll -= WHEEL_SLICES[i].weight;
    if (roll <= 0) {
      pickedIndex = i;
      break;
    }
  }
  const slice = WHEEL_SLICES[pickedIndex];
  const sweep = 360 / WHEEL_SLICES.length;
  // Center of wedge at pickedIndex relative to pointer at top (-90deg)
  const targetMod = (360 - (pickedIndex * sweep + sweep / 2)) % 360;
  const currentMod = ((wheelState.rotation % 360) + 360) % 360;
  const delta = ((targetMod - currentMod + 360) % 360) + 360 * 6;
  const targetRotation = wheelState.rotation + delta;

  wheelState.spinning = true;
  wheelState.lastOutcome = null;
  render();

  const startRot = wheelState.rotation;
  const startTs = performance.now();
  const durationMs = 4200;

  function step(now) {
    const t = Math.min(1, (now - startTs) / durationMs);
    const eased = 1 - Math.pow(1 - t, 3.2);
    wheelState.rotation = startRot + delta * eased;
    drawWheelCanvas();
    if (t < 1) {
      requestAnimationFrame(step);
    } else {
      wheelState.rotation = targetRotation;
      wheelState.spinning = false;
      const vipBoost = acct.currentLevel * 0.1;
      const effectiveMult = slice.isLoss ? slice.mult : slice.mult + vipBoost;
      const payout = Math.round(stake * effectiveMult);
      if (payout > 0) {
        acct.coinBalance += payout;
        acct.totalLifetimeCoins += payout;
      }
      acct.transactions.unshift({
        id: Date.now(),
        type: "GAME",
        title: `Fortune Wheel (${slice.label})`,
        amountCoins: payout - stake,
        status: "APPROVED",
        reference: `STAKE-${stake}`,
        createdAt: Date.now(),
      });
      saveStore();
      wheelState.lastOutcome = { stake, payout, label: slice.label };
      playTone(state.soundEnabled, payout > stake ? "win" : "lose");
      showToast(
        payout > stake
          ? `Won ${formatWhole(payout)} GOAT Coins (${slice.label})!`
          : payout > 0
            ? `Returned ${formatWhole(payout)} Coins (${slice.label})`
            : `Landed on 0x LOSE (-${formatWhole(stake)} Coins)`,
        payout > 0,
      );
      render();
    }
  }
  requestAnimationFrame(step);
}

function drawWheelCanvas() {
  const canvas = document.getElementById("fortune-wheel-canvas");
  if (!canvas) return;
  const ctx = canvas.getContext("2d");
  const size = canvas.width;
  const cx = size / 2;
  const cy = size / 2;
  const r = size / 2 - 12;
  ctx.clearRect(0, 0, size, size);

  // Outer gold ring
  ctx.beginPath();
  ctx.arc(cx, cy, r + 6, 0, Math.PI * 2);
  ctx.fillStyle = "#FFC212";
  ctx.fill();

  const sweepRad = (Math.PI * 2) / WHEEL_SLICES.length;
  const rotRad = (wheelState.rotation * Math.PI) / 180;

  WHEEL_SLICES.forEach((slice, idx) => {
    const start = -Math.PI / 2 + rotRad + idx * sweepRad;
    const end = start + sweepRad;
    ctx.beginPath();
    ctx.moveTo(cx, cy);
    ctx.arc(cx, cy, r, start, end);
    ctx.closePath();
    ctx.fillStyle = slice.color;
    ctx.fill();
    ctx.strokeStyle = "rgba(255,255,255,0.28)";
    ctx.lineWidth = 2;
    ctx.stroke();

    const mid = start + sweepRad / 2;
    const tx = cx + Math.cos(mid) * (r * 0.65);
    const ty = cy + Math.sin(mid) * (r * 0.65);
    ctx.save();
    ctx.translate(tx, ty);
    ctx.rotate(mid + Math.PI / 2);
    ctx.fillStyle = "#FFFFFF";
    ctx.font = "700 13px 'Plus Jakarta Sans', sans-serif";
    ctx.textAlign = "center";
    ctx.textBaseline = "middle";
    ctx.fillText(slice.label, 0, 0);
    ctx.restore();
  });

  // Hub
  ctx.beginPath();
  ctx.arc(cx, cy, 28, 0, Math.PI * 2);
  ctx.fillStyle = "#101824";
  ctx.fill();
  ctx.lineWidth = 4;
  ctx.strokeStyle = "#FFC212";
  ctx.stroke();

  ctx.fillStyle = "#FFC212";
  ctx.font = "800 11px 'Space Grotesk', sans-serif";
  ctx.textAlign = "center";
  ctx.textBaseline = "middle";
  ctx.fillText("GOAT", cx, cy);
}

function claimDailyCheckIn() {
  const acct = getCurrentAccount();
  if (!acct) return;
  const today = dayKeyNow();
  if (acct.lastCheckInKey === today) {
    return showToast("Today's check-in reward is already claimed!", false);
  }
  const dayIdx = acct.streakDays % 7;
  const bonus = DAILY_CHECK_IN_REWARDS[dayIdx];
  acct.streakDays += 1;
  acct.lastCheckInKey = today;
  acct.coinBalance += bonus;
  acct.totalLifetimeCoins += bonus;
  saveStore();
  playTone(state.soundEnabled, "coin");
  showToast(`Day ${dayIdx + 1} Check-In claimed: +${bonus} GOAT Coins!`, true);
  render();
}

function claimDailyMission(taskId) {
  const acct = getCurrentAccount();
  if (!acct) return;
  const task = DAILY_TASKS.find((t) => t.id === taskId);
  if (!task || acct.claimedTasks.includes(taskId)) return;
  const currentVal =
    task.type === "DAILY_TAPS"
      ? acct.dailyTaps
      : task.type === "PLAY_GAME"
        ? acct.dailyGamesPlayed
        : acct.dailyExchangesDone;
  if (currentVal < task.targetValue) {
    return showToast("Mission target not reached yet.", false);
  }
  acct.claimedTasks.push(taskId);
  acct.coinBalance += task.baseCoins;
  acct.totalLifetimeCoins += task.baseCoins;
  saveStore();
  playTone(state.soundEnabled, "coin");
  showToast(`Mission complete: +${task.baseCoins} GOAT Coins!`, true);
  render();
}

function upgradeVipLevel(targetLevel) {
  const acct = getCurrentAccount();
  if (!acct) return;
  if (targetLevel <= acct.currentLevel) return;
  const spec = VIP_LEVELS[targetLevel];
  if (!spec) return;
  const country = countryByIso(acct.countryIso);
  const priceLocal = (spec.priceEtbBase / 10) * country.currencyPerCoin;
  const priceUsd = localToUsd(country, priceLocal);
  if (acct.purchaseWalletUsd + 0.0001 < priceUsd) {
    return showToast(`Need ${formatLocalAmount(country, priceLocal)} in Purchase Wallet.`, false);
  }
  acct.purchaseWalletUsd = Math.max(0, acct.purchaseWalletUsd - priceUsd);
  acct.currentLevel = targetLevel;
  saveStore();
  playTone(state.soundEnabled, "win");
  showToast(`Upgraded to ${spec.name} (${spec.coinsPer200Taps}x Tap-Tap)!`, true);
  render();
}

// =========================================================================
// Wallet Operations
// =========================================================================
function submitRecharge() {
  const acct = getCurrentAccount();
  if (!acct) return;
  const country = countryByIso(acct.countryIso);
  const amount = Number(rechargeDraft.amount);
  const minLocal = country.currencyPerCoin * GOAT_CONFIG.MIN_RECHARGE_COINS_EQUIV;
  if (!Number.isFinite(amount) || amount < minLocal) {
    return showToast(`Minimum CBE recharge is ${formatLocalAmount(country, minLocal)}.`, false);
  }
  const refNorm = VerificationCodeEngine.normalizeReference(rechargeDraft.ftRef);
  if (refNorm.length < 6) {
    return showToast("Enter a valid CBE Bank Reference / FT Code (at least 6 chars).", false);
  }
  const tx = {
    id: Date.now(),
    type: "RECHARGE",
    provider: "Commercial Bank of Ethiopia (CBE)",
    amountLocal: amount,
    amountUsd: localToUsd(country, amount),
    currencyCode: country.currencyCode,
    reference: rechargeDraft.ftRef.trim(),
    senderName: rechargeDraft.senderName.trim() || acct.name,
    status: "PENDING",
    createdAt: Date.now(),
  };
  acct.transactions.unshift(tx);
  rechargeDraft.ftRef = "";
  saveStore();
  showToast("CBE Recharge submitted to Pending! Enter your verification code to approve.", true);
  render();
}

async function approvePendingTxWithCode(txId, rawCode) {
  const acct = getCurrentAccount();
  if (!acct) return;
  const tx = acct.transactions.find((t) => t.id === txId && t.status === "PENDING");
  if (!tx) return showToast("Pending transaction not found.", false);

  const usedSet = new Set(acct.usedVerificationCodes || []);
  const res = await VerificationCodeEngine.verifyCodeForCandidates({
    enteredCode: rawCode,
    candidatePhones: [acct.phone, acct.phoneKey],
    candidateAmounts: [tx.amountLocal],
    candidateReferences: [tx.reference],
    usedCodes: usedSet,
  });

  if (res.status === "InvalidFormat") return showToast("Enter a valid 10-character code (XXXXX-XXXXX).", false);
  if (res.status === "AlreadyUsed") return showToast("This verification code was already used.", false);
  if (res.status === "Expired") return showToast("This verification code has expired.", false);
  if (res.status !== "Valid") return showToast("Code does not match phone, amount, or FT reference.", false);

  tx.status = "APPROVED";
  acct.usedVerificationCodes.push(res.canonicalCode);
  if (tx.type === "RECHARGE") {
    acct.purchaseWalletUsd += tx.amountUsd;
    showToast("Recharge approved! Purchase Wallet credited.", true);
  } else {
    showToast("Withdrawal verification approved & queued for payout.", true);
  }
  playTone(state.soundEnabled, "win");
  saveStore();
  render();
}

function submitExchange() {
  const acct = getCurrentAccount();
  if (!acct) return;
  const country = countryByIso(acct.countryIso);
  const raw = Number(exchangeDraft.amount);
  if (!Number.isFinite(raw) || raw <= 0) return showToast("Enter a valid amount to exchange.", false);

  if (exchangeDraft.direction === "COINS_TO_LOCAL") {
    const coins = Math.floor(raw);
    if (coins <= 0 || coins > acct.coinBalance) return showToast("Insufficient GOAT Coins.", false);
    const localOut = coins * country.currencyPerCoin;
    acct.coinBalance -= coins;
    acct.localCashUsd += localToUsd(country, localOut);
    acct.dailyExchangesDone += 1;
    acct.transactions.unshift({
      id: Date.now(),
      type: "EXCHANGE",
      title: `Exchanged ${formatWhole(coins)} Coins → ${formatLocalAmount(country, localOut)}`,
      status: "APPROVED",
      createdAt: Date.now(),
    });
    saveStore();
    playTone(state.soundEnabled, "coin");
    showToast(`Converted ${formatWhole(coins)} Coins into ${formatLocalAmount(country, localOut)}!`, true);
  } else {
    const maxLocal = usdToLocal(country, acct.localCashUsd);
    if (raw > maxLocal + 0.01) return showToast("Insufficient Local Wallet balance.", false);
    const coinsOut = Math.floor(raw / country.currencyPerCoin);
    if (coinsOut < 1) return showToast("Amount too small for 1 GOAT Coin.", false);
    const actualLocal = coinsOut * country.currencyPerCoin;
    acct.localCashUsd = Math.max(0, acct.localCashUsd - localToUsd(country, actualLocal));
    acct.coinBalance += coinsOut;
    acct.dailyExchangesDone += 1;
    acct.transactions.unshift({
      id: Date.now(),
      type: "EXCHANGE",
      title: `Exchanged ${formatLocalAmount(country, actualLocal)} → ${formatWhole(coinsOut)} Coins`,
      status: "APPROVED",
      createdAt: Date.now(),
    });
    saveStore();
    playTone(state.soundEnabled, "coin");
    showToast(`Converted into +${formatWhole(coinsOut)} GOAT Coins!`, true);
  }
  render();
}

function submitWithdrawal() {
  const acct = getCurrentAccount();
  if (!acct) return;
  const country = countryByIso(acct.countryIso);
  const amount = Number(withdrawDraft.amount);
  const minLocal = country.currencyPerCoin * GOAT_CONFIG.MIN_WITHDRAWAL_COINS;
  const availLocal = usdToLocal(country, acct.localCashUsd);
  if (!Number.isFinite(amount) || amount < minLocal) {
    return showToast(`Minimum withdrawal is ${formatLocalAmount(country, minLocal)}.`, false);
  }
  if (amount > availLocal + 0.01) {
    return showToast("Insufficient Local Cash Wallet balance. Exchange Coins first.", false);
  }
  if (!withdrawDraft.holder.trim() || withdrawDraft.account.trim().length < 6) {
    return showToast("Enter Account Holder Name and Account / Mobile Number.", false);
  }
  const prov = WITHDRAWAL_PROVIDERS.find((p) => p.id === withdrawDraft.providerId) || WITHDRAWAL_PROVIDERS[0];
  const ref = `WD-${prov.shortCode}-${String(Date.now()).slice(-6)}`;
  acct.localCashUsd = Math.max(0, acct.localCashUsd - localToUsd(country, amount));
  acct.transactions.unshift({
    id: Date.now(),
    type: "WITHDRAW",
    provider: prov.name,
    amountLocal: amount,
    amountUsd: localToUsd(country, amount),
    currencyCode: country.currencyCode,
    reference: ref,
    accountMasked: withdrawDraft.account.trim(),
    holderName: withdrawDraft.holder.trim(),
    status: "PENDING",
    createdAt: Date.now(),
  });
  saveStore();
  showToast(`Withdrawal submitted (${ref}) — processing in 0–72 hours.`, true);
  render();
}

async function handleVerifyInviterCode() {
  const acct = getCurrentAccount();
  if (!acct) return;
  const res = await InviteGiftCodeEngine.decodeInviterCode(giftDraft.inviterInput, acct.phone);
  if (res.status === "SelfInviteNotAllowed") {
    return showToast("You cannot use your own Inviter Code.", false);
  }
  if (res.status !== "Valid") {
    return showToast("Invalid Inviter Code format or signature.", false);
  }
  if (acct.generatedGiftCode) {
    return showToast("One-time Gift Code already generated for this account.", false);
  }
  const giftCode = await InviteGiftCodeEngine.generateGiftCodeForInviter(
    res.info.inviterPhone,
    acct.name,
    acct.phone,
  );
  if (!giftCode) return showToast("Could not generate Gift Code.", false);
  acct.boundInviterInfo = res.info;
  acct.generatedGiftCode = giftCode;
  saveStore();
  playTone(state.soundEnabled, "coin");
  showToast(`Verified inviter ${res.info.inviterName}! Send back your Gift Code.`, true);
  render();
}

async function handleRedeemGiftCode() {
  const acct = getCurrentAccount();
  if (!acct) return;
  const used = new Set(acct.usedGiftCodes || []);
  const res = await InviteGiftCodeEngine.verifyGiftBonusCode(giftDraft.giftRedeemInput, acct.phone, used);
  if (res.status === "NotForThisAccount") {
    return showToast("This Gift Code belongs to a different inviter phone.", false);
  }
  if (res.status === "SelfReferralNotAllowed") {
    return showToast("Self-referral is not allowed.", false);
  }
  if (res.status === "AlreadyRedeemed") {
    return showToast("Bonus from this invited friend was already claimed.", false);
  }
  if (res.status !== "Valid") {
    return showToast("Invalid Gift Bonus Code.", false);
  }
  acct.usedGiftCodes.push(res.bonus.canonicalDedupeKey);
  acct.coinBalance += InviteGiftCodeEngine.INVITE_BONUS_COINS;
  acct.totalLifetimeCoins += InviteGiftCodeEngine.INVITE_BONUS_COINS;
  acct.transactions.unshift({
    id: Date.now(),
    type: "GIFT",
    title: `Gift Bonus from ${res.bonus.inviteeName}`,
    amountCoins: InviteGiftCodeEngine.INVITE_BONUS_COINS,
    status: "APPROVED",
    createdAt: Date.now(),
  });
  giftDraft.giftRedeemInput = "";
  saveStore();
  playTone(state.soundEnabled, "win");
  showToast(`Claimed +${InviteGiftCodeEngine.INVITE_BONUS_COINS} GOAT Coins Gift Bonus!`, true);
  render();
}

async function handleCreateVipTransfer() {
  const acct = getCurrentAccount();
  if (!acct) return;
  if (acct.currentLevel < 1) {
    return showToast("VIP Transfers unlock at GOAT 1 or higher.", false);
  }
  const coins = Math.floor(Number(transferDraft.coins) || 0);
  if (coins < 1 || coins > acct.coinBalance) {
    return showToast("Enter a valid coin amount within your GOAT Coin balance.", false);
  }
  const res = await VipTransferCodeEngine.generateTransferCode({
    senderPhone: acct.phone,
    recipientPhone: transferDraft.recipientPhone,
    amountLocal: coins,
    currencyCode: "COINS",
    amountUsd: coins * GOAT_CONFIG.USD_PER_COIN,
  });
  if (!res) {
    return showToast("Enter a valid recipient phone number (not your own).", false);
  }
  acct.coinBalance -= coins;
  acct.transfers.unshift({
    ...res,
    coins,
    status: "OUTGOING_PENDING",
  });
  transferDraft.recipientPhone = "";
  saveStore();
  playTone(state.soundEnabled, "coin");
  showToast(`VIP Transfer Code created for ${formatWhole(coins)} GOAT Coins!`, true);
  render();
}

async function handleClaimVipTransfer() {
  const acct = getCurrentAccount();
  if (!acct) return;
  const decoded = await VipTransferCodeEngine.decodeTransferCode(transferDraft.claimCode);
  if (decoded.status !== "Valid") {
    return showToast("Invalid or tampered GOAT-TX transfer code.", false);
  }
  const data = decoded.data;
  if (Date.now() > data.expiresAtMs) {
    return showToast("This VIP transfer code has expired (24h limit).", false);
  }
  if (data.recipientPhoneKey !== acct.phoneKey) {
    return showToast("This transfer code is locked to a different recipient phone.", false);
  }
  const alreadyClaimed = acct.transfers.some((t) => t.codeHash === data.codeHash);
  if (alreadyClaimed) {
    return showToast("You already claimed this VIP transfer code.", false);
  }
  const coins = Math.round(data.amountLocal);
  acct.coinBalance += coins;
  acct.totalLifetimeCoins += coins;
  acct.transfers.unshift({
    transactionId: data.transactionId,
    codeHash: data.codeHash,
    coins,
    senderPhoneKey: data.senderPhoneKey,
    status: "CLAIMED",
    createdAtMs: data.createdAtMs,
  });
  transferDraft.claimCode = "";
  saveStore();
  playTone(state.soundEnabled, "win");
  showToast(`Claimed +${formatWhole(coins)} GOAT Coins via VIP Transfer!`, true);
  render();
}

async function handleAdminGenerateCode(phone, amount, reference, expiryMinutes) {
  const res = await VerificationCodeEngine.generateCode(phone, amount, reference, expiryMinutes);
  adminGeneratedCode = res;
  showToast(`Generated verification code: ${res.code}`, true);
  render();
}

// =========================================================================
// Rendering
// =========================================================================
function render() {
  applyTheme();
  const root = document.getElementById("app");
  if (!root) return;

  const acct = getCurrentAccount();
  const levelSpec = acct ? (VIP_LEVELS[acct.currentLevel] || VIP_LEVELS[0]) : VIP_LEVELS[0];

  const topbarHtml = `
    <header class="topbar">
      <div class="topbar-inner">
        <div class="brand-group">
          <img src="/goat-logo.svg" alt="GOAT Logo" class="brand-logo" />
          <div>
            <div class="brand-title">
              GOAT
              <span class="vip-pill">${state.isAdmin ? "ADMIN" : esc(levelSpec.name)}</span>
            </div>
            <div style="font-size:0.72rem;color:var(--text-muted);" data-apk-meta>
              ${releaseInfo.tagName !== "latest" ? esc(releaseInfo.tagName) : "Latest"} • ${esc(formatApkSize(releaseInfo.sizeBytes))}
            </div>
          </div>
        </div>
        <div class="topbar-actions">
          <a class="apk-cta-btn" href="/GOAT.apk" download="GOAT.apk">
            ⬇ Get GOAT.apk
          </a>
          <button class="chip-btn" id="open-apk-info-btn">Install Guide</button>
          <button class="chip-btn" id="toggle-theme-btn" title="Toggle Dark/Light Theme">
            ${state.theme === "dark" ? "☀️ Light" : "🌙 Dark"}
          </button>
        </div>
      </div>
    </header>
  `;

  let bodyHtml = "";
  if (!acct) {
    bodyHtml = renderAuthAndPortal();
  } else {
    bodyHtml = renderAppWorkspace(acct);
  }

  root.innerHTML = `
    <div class="shell">
      ${topbarHtml}
      ${bodyHtml}
      <a class="floating-tg" href="${GOAT_CONFIG.SUPPORT_TELEGRAM_URL}" target="_blank" rel="noopener" title="Customer Service on Telegram">
        ✈
      </a>
    </div>
  `;

  bindEvents();
  if (acct && state.activeTab === "games") {
    drawWheelCanvas();
  }
  renderModal();
}

function renderAuthAndPortal() {
  const isReg = state.authTab === "register";
  const countryOptions = COUNTRIES.map(
    (c) => `<option value="${esc(c.isoCode)}" ${c.isoCode === state.countryIso ? "selected" : ""}>${c.flag} ${esc(c.name)} (${esc(c.currencyCode)})</option>`,
  ).join("");

  return `
    <main class="workspace">
      <div class="main-col" style="max-width:540px;">
        <section class="apk-portal-hero">
          <div class="hero-top">
            <span class="hero-badge">Web App + Android APK Dual Platform</span>
            <a class="chip-btn" href="/GOAT_APK_Complete_Guide.pdf" target="_blank" rel="noopener">📄 PDF Guide</a>
          </div>
          <h1 style="margin:0;font-family:'Space Grotesk',sans-serif;font-size:1.55rem;line-height:1.2;">
            Play GOAT Online or Download <span style="color:var(--gold);">GOAT.apk</span>
          </h1>
          <p class="muted" style="margin:0;">
            Use GOAT directly on this hosted website from any phone or computer, or install the official Android APK app.
            Inviter codes, Gift Bonus codes (+5 Coins), VIP transfers, and Verification codes work identically across both!
          </p>
          <div class="hero-actions">
            <a class="btn btn-gold" href="/GOAT.apk" download="GOAT.apk">
              ⬇ Download GOAT.apk (Android)
            </a>
            <button class="btn btn-outline" id="apk-details-hero-btn">
              Install Instructions
            </button>
          </div>
        </section>

        <section class="card card-gold">
          <div class="segmented" style="margin-bottom:14px;">
            <button class="seg-btn ${isReg ? "active" : ""}" id="auth-tab-register">Create Account</button>
            <button class="seg-btn ${!isReg ? "active" : ""}" id="auth-tab-login">Log In / Admin</button>
          </div>
          <form id="auth-form" style="display:flex;flex-direction:column;gap:12px;">
            ${isReg ? `
              <div class="field">
                <label>Full Name (Optional)</label>
                <input class="input" id="auth-name" placeholder="Abebe Bikila" />
              </div>
              <div class="field">
                <label>Country & Currency</label>
                <select class="input" id="auth-country">${countryOptions}</select>
              </div>
            ` : ""}
            <div class="field">
              <label>Phone Number (Ethio Telecom 09 / Safaricom 07)</label>
              <input class="input" id="auth-phone" placeholder="0912345678" required />
            </div>
            <div class="field">
              <label>Password (6–128 characters)</label>
              <input class="input" id="auth-pass" type="password" placeholder="••••••••" required />
            </div>
            ${isReg ? `
              <div class="field">
                <label>Confirm Password</label>
                <input class="input" id="auth-confirm" type="password" placeholder="••••••••" required />
              </div>
            ` : ""}
            <button type="submit" class="btn btn-gold btn-block">
              ${isReg ? "Register & Enter GOAT Web App" : "Log In to GOAT"}
            </button>
          </form>
        </section>
      </div>
    </main>
  `;
}

function renderAppWorkspace(acct) {
  const navItems = [
    { id: "tap", icon: "⚡", label: "Tap" },
    { id: "games", icon: "🎡", label: "Games" },
    { id: "tasks", icon: "🏆", label: "Tasks" },
    { id: "ranks", icon: "📊", label: "Ranks" },
    { id: "wallet", icon: "💳", label: "Wallet" },
  ];

  const railItems = [
    ...navItems,
    { id: "settings", icon: "⚙️", label: "Settings" },
    ...(state.isAdmin ? [{ id: "admin", icon: "🛡️", label: "Admin Console" }] : []),
  ];

  let viewHtml = "";
  if (state.activeTab === "tap") viewHtml = renderTapTab(acct);
  else if (state.activeTab === "games") viewHtml = renderGamesTab(acct);
  else if (state.activeTab === "tasks") viewHtml = renderTasksTab(acct);
  else if (state.activeTab === "ranks") viewHtml = renderRanksTab(acct);
  else if (state.activeTab === "wallet") viewHtml = renderWalletTab(acct);
  else if (state.activeTab === "settings") viewHtml = renderSettingsTab(acct);
  else if (state.activeTab === "admin" && state.isAdmin) viewHtml = renderAdminTab();
  else viewHtml = renderTapTab(acct);

  return `
    <div class="workspace">
      <aside class="nav-rail">
        ${railItems
          .map(
            (n) => `
          <button class="rail-btn ${state.activeTab === n.id ? "active" : ""}" data-nav-tab="${n.id}">
            <span>${n.icon}</span>
            <span>${esc(n.label)}</span>
          </button>
        `,
          )
          .join("")}
        <div class="card" style="margin-top:8px;padding:12px;">
          <div style="font-size:0.78rem;font-weight:800;margin-bottom:6px;">Prefer the Android App?</div>
          <a class="btn btn-gold btn-sm btn-block" href="/GOAT.apk" download="GOAT.apk">⬇ Download GOAT.apk</a>
        </div>
      </aside>
      <main class="main-col">
        ${viewHtml}
      </main>
    </div>
    <nav class="bottom-nav">
      ${navItems
        .map(
          (n) => `
        <button class="bnav-btn ${state.activeTab === n.id ? "active" : ""}" data-nav-tab="${n.id}">
          <span style="font-size:1.15rem;">${n.icon}</span>
          <span>${esc(n.label)}</span>
        </button>
      `,
        )
        .join("")}
    </nav>
  `;
}

function renderTapTab(acct) {
  const country = countryByIso(acct.countryIso);
  const levelSpec = VIP_LEVELS[acct.currentLevel] || VIP_LEVELS[0];
  const localVal = acct.coinBalance * country.currencyPerCoin;
  const circ = 2 * Math.PI * 112;
  const offset = circ * (1 - acct.tapProgress / GOAT_CONFIG.TAPS_PER_COIN);

  return `
    <div class="row-between">
      <div>
        <h1 class="section-title">Welcome, ${esc(acct.name)}</h1>
        <div class="muted">${esc(levelSpec.perk)}</div>
      </div>
      <div style="display:flex;gap:8px;">
        <button class="chip-btn" id="open-settings-quick">⚙️ Settings</button>
        ${state.isAdmin ? `<button class="chip-btn" id="open-admin-quick" style="border-color:var(--gold);color:var(--gold-text);">🛡️ Admin</button>` : ""}
      </div>
    </div>

    <div class="grid-2">
      <div class="card card-gold">
        <div class="muted" style="font-size:0.76rem;font-weight:700;">GOAT COINS</div>
        <div style="font-size:1.6rem;font-weight:800;color:var(--gold);" id="tap-coin-balance">${formatWhole(acct.coinBalance)}</div>
        <div class="muted" style="font-size:0.76rem;">≈ ${esc(formatLocalAmount(country, localVal))}</div>
      </div>
      <div class="card card-emerald">
        <div class="muted" style="font-size:0.76rem;font-weight:700;">TOTAL TAPS</div>
        <div style="font-size:1.6rem;font-weight:800;color:var(--emerald);" id="tap-total-count">${formatWhole(acct.totalTaps)}</div>
        <div class="muted" style="font-size:0.76rem;">Today: ${formatWhole(acct.dailyTaps)} taps</div>
      </div>
    </div>

    <div class="card tap-arena-box">
      <div class="row-between" style="width:100%;">
        <span class="vip-pill">${esc(levelSpec.name)} • ${levelSpec.coinsPer200Taps}x per 200 taps</span>
        <span class="mono" style="font-weight:800;color:var(--gold-text);" id="tap-prog-label">${acct.tapProgress} / ${GOAT_CONFIG.TAPS_PER_COIN}</span>
      </div>
      <div class="tap-ring-wrap" id="tap-ring-wrap">
        <svg class="tap-ring-svg" viewBox="0 0 248 248">
          <circle cx="124" cy="124" r="112" fill="none" stroke="var(--outline-subtle)" stroke-width="11" />
          <circle id="tap-ring-circle" cx="124" cy="124" r="112" fill="none" stroke="var(--gold)" stroke-width="11" stroke-linecap="round" stroke-dasharray="${circ}" stroke-dashoffset="${offset}" />
        </svg>
        <button class="tap-shield-btn" id="tap-shield-btn" aria-label="Tap to earn GOAT Coins">
          <img src="/goat-logo.svg" alt="GOAT Shield" />
          <span style="font-size:0.84rem;font-weight:800;color:var(--gold);">TAP SHIELD</span>
        </button>
      </div>
      <div class="hero-actions" style="width:100%;">
        <button class="btn btn-gold" style="flex:1;" id="open-boosts-btn">⚡ Buy Tap-Tap Boosts</button>
        <a class="btn btn-outline" href="/GOAT.apk" download="GOAT.apk">⬇ Android APK</a>
      </div>
    </div>
  `;
}

function renderGamesTab(acct) {
  const levelSpec = VIP_LEVELS[acct.currentLevel] || VIP_LEVELS[0];
  const vipBoost = (acct.currentLevel * 0.1).toFixed(1);
  return `
    <div class="row-between">
      <div>
        <h1 class="section-title">Fortune Bet Wheel</h1>
        <div class="muted">Spin with GOAT Coins • Win up to 5x (+${vipBoost}x VIP Bonus)</div>
      </div>
      <span class="vip-pill">${formatWhole(acct.coinBalance)} Coins</span>
    </div>

    <div class="card card-gold">
      <div class="field" style="margin-bottom:10px;">
        <label>Bet Stake (GOAT Coins) — Tap preset again to add</label>
        <input class="input mono" id="wheel-stake-input" type="number" min="1" value="${esc(wheelState.stake)}" ${wheelState.spinning ? "disabled" : ""} />
      </div>
      <div style="display:flex;gap:6px;flex-wrap:wrap;margin-bottom:14px;">
        ${[1, 5, 10, 25, 50]
          .map(
            (p) => `<button class="chip-btn" data-wheel-preset="${p}" ${wheelState.spinning ? "disabled" : ""}>+${p}</button>`,
          )
          .join("")}
        <button class="chip-btn" data-wheel-max ${wheelState.spinning ? "disabled" : ""}>MAX</button>
      </div>
      <div class="wheel-stage">
        <div class="wheel-pointer"></div>
        <canvas id="fortune-wheel-canvas" width="286" height="286"></canvas>
      </div>
      ${wheelState.lastOutcome ? `
        <div class="alert-info" style="margin-top:12px;text-align:center;">
          Result: <strong>${esc(wheelState.lastOutcome.label)}</strong> •
          Staked ${formatWhole(wheelState.lastOutcome.stake)} → Payout <strong>${formatWhole(wheelState.lastOutcome.payout)} GOAT Coins</strong>
        </div>
      ` : ""}
      <button class="btn btn-gold btn-block" style="margin-top:14px;" id="spin-wheel-btn" ${wheelState.spinning ? "disabled" : ""}>
        ${wheelState.spinning ? "🎡 Spinning..." : `🎡 Spin Wheel (${formatWhole(wheelState.stake)} Coins)`}
      </button>
      <div class="muted" style="margin-top:8px;font-size:0.78rem;">
        Active level: ${esc(levelSpec.name)} • 0x LOSE slices always pay 0x.
      </div>
    </div>
  `;
}

function renderTasksTab(acct) {
  const country = countryByIso(acct.countryIso);
  const today = dayKeyNow();
  const checkedToday = acct.lastCheckInKey === today;
  const activeDayIdx = acct.streakDays % 7;

  const streakHtml = DAILY_CHECK_IN_REWARDS.map((coins, i) => {
    const isClaimed = i < activeDayIdx || (checkedToday && i === activeDayIdx - 1);
    const isNext = !checkedToday && i === activeDayIdx;
    return `
      <div class="streak-day ${isClaimed ? "claimed" : isNext ? "next" : ""}">
        <div>D${i + 1}</div>
        <div style="font-size:0.84rem;">+${coins}</div>
      </div>
    `;
  }).join("");

  const missionsHtml = DAILY_TASKS.map((t) => {
    const claimed = acct.claimedTasks.includes(t.id);
    const cur =
      t.type === "DAILY_TAPS"
        ? acct.dailyTaps
        : t.type === "PLAY_GAME"
          ? acct.dailyGamesPlayed
          : acct.dailyExchangesDone;
    const pct = Math.min(100, Math.round((cur / t.targetValue) * 100));
    const ready = !claimed && cur >= t.targetValue;
    return `
      <div class="card" style="padding:12px;">
        <div class="row-between" style="margin-bottom:6px;">
          <div>
            <div style="font-weight:800;">${esc(t.title)}</div>
            <div class="muted" style="font-size:0.76rem;">${formatWhole(Math.min(cur, t.targetValue))} / ${formatWhole(t.targetValue)}</div>
          </div>
          <button class="btn btn-sm ${claimed ? "btn-outline" : ready ? "btn-emerald" : "btn-gold"}" data-claim-task="${t.id}" ${ready ? "" : "disabled"}>
            ${claimed ? "Claimed ✓" : `+${t.baseCoins} Coins`}
          </button>
        </div>
        <div class="progress-track"><div class="progress-fill" style="width:${pct}%;"></div></div>
      </div>
    `;
  }).join("");

  const purchaseLocal = usdToLocal(country, acct.purchaseWalletUsd);
  const vipsHtml = VIP_LEVELS.slice(1).map((v) => {
    const priceLocal = (v.priceEtbBase / 10) * country.currencyPerCoin;
    const unlocked = acct.currentLevel >= v.level;
    const canUpgrade = !unlocked && purchaseLocal + 0.001 >= priceLocal;
    return `
      <div class="card" style="padding:12px;">
        <div class="row-between">
          <div>
            <div style="font-weight:800;color:${esc(v.badgeColor)};">${esc(v.name)} (${v.coinsPer200Taps}x Tap-Tap)</div>
            <div class="muted" style="font-size:0.78rem;">200 Taps = ${v.coinsPer200Taps} Coins • ${v.dailySpins} daily spins</div>
          </div>
          <button class="btn btn-sm ${unlocked ? "btn-outline" : "btn-gold"}" data-upgrade-vip="${v.level}" ${canUpgrade ? "" : "disabled"}>
            ${unlocked ? "Unlocked ✓" : esc(formatLocalAmount(country, priceLocal))}
          </button>
        </div>
      </div>
    `;
  }).join("");

  return `
    <h1 class="section-title">Daily Tasks & VIP Levels</h1>
    <div class="card card-gold">
      <div class="row-between" style="margin-bottom:10px;">
        <div>
          <div style="font-weight:800;">7-Day Check-In Streak</div>
          <div class="muted" style="font-size:0.78rem;">Current streak: ${acct.streakDays} day(s)</div>
        </div>
        <button class="btn btn-sm btn-gold" id="claim-checkin-btn" ${checkedToday ? "disabled" : ""}>
          ${checkedToday ? "Claimed Today ✓" : `Claim +${DAILY_CHECK_IN_REWARDS[activeDayIdx]} Coins`}
        </button>
      </div>
      <div class="streak-row">${streakHtml}</div>
    </div>

    <div style="font-weight:800;margin-top:4px;">Daily Missions</div>
    ${missionsHtml}

    <div class="row-between" style="margin-top:6px;">
      <div style="font-weight:800;">VIP Upgrades (Paid from Purchase Wallet)</div>
      <span class="vip-pill">Purchase: ${esc(formatLocalAmount(country, purchaseLocal))}</span>
    </div>
    ${vipsHtml}
  `;
}

function renderRanksTab(acct) {
  const country = countryByIso(acct.countryIso);
  const peers = buildTopLeaderboardPeers();
  const listHtml = peers
    .map((p) => {
      const medal = p.rank === 1 ? "🥇" : p.rank === 2 ? "🥈" : p.rank === 3 ? "🥉" : `#${p.rank}`;
      const localWorth = p.coins * country.currencyPerCoin;
      return `
        <div class="card" style="padding:12px;">
          <div class="row-between">
            <div style="display:flex;align-items:center;gap:10px;">
              <strong style="min-width:30px;">${medal}</strong>
              <div>
                <div style="font-weight:800;">${p.flag} ${esc(p.name)}</div>
                <div class="muted" style="font-size:0.76rem;">GOAT ${p.level}</div>
              </div>
            </div>
            <div style="text-align:right;">
              <div style="font-weight:800;color:var(--gold);">${formatWhole(p.coins)} Coins</div>
              <div class="muted" style="font-size:0.75rem;">${esc(formatLocalAmount(country, localWorth))}</div>
            </div>
          </div>
        </div>
      `;
    })
    .join("");

  return `
    <h1 class="section-title">Top 10 Global Earners</h1>
    <div class="card card-emerald">
      <div class="row-between">
        <div>
          <div style="font-weight:800;">Your Account: ${esc(acct.name)}</div>
          <div class="muted" style="font-size:0.78rem;">Lifetime Earnings</div>
        </div>
        <div style="font-weight:800;color:var(--emerald);">${formatWhole(acct.totalLifetimeCoins)} GOAT Coins</div>
      </div>
    </div>
    ${listHtml}
  `;
}

function renderWalletTab(acct) {
  const country = countryByIso(acct.countryIso);
  const localCash = usdToLocal(country, acct.localCashUsd);
  const purchaseCash = usdToLocal(country, acct.purchaseWalletUsd);
  const sub = state.walletSubTab || "recharge";

  let subHtml = "";
  if (sub === "recharge") {
    const minRech = country.currencyPerCoin * GOAT_CONFIG.MIN_RECHARGE_COINS_EQUIV;
    const pendingRecharges = acct.transactions.filter((t) => t.type === "RECHARGE" && t.status === "PENDING");
    subHtml = `
      <div class="card card-gold">
        <h3 style="margin:0 0 8px;">CBE Bank Recharge (Min ${esc(formatLocalAmount(country, minRech))})</h3>
        <div class="alert-info" style="margin-bottom:12px;">
          <strong>Deposit Account Security:</strong> Please contact Customer Service to get the active CBE deposit account number:<br/>
          <a href="${GOAT_CONFIG.SUPPORT_TELEGRAM_URL}" target="_blank" rel="noopener" style="color:var(--gold);font-weight:800;text-decoration:underline;">
            ${GOAT_CONFIG.SUPPORT_TELEGRAM_URL}
          </a>
        </div>
        <div style="display:flex;flex-direction:column;gap:8px;margin-bottom:12px;">
          ${RECHARGE_PROVIDERS.map(
            (p) => `
            <div class="row-between" style="padding:10px 12px;border-radius:12px;background:var(--surface);border:1px solid ${p.available ? "var(--gold)" : "var(--outline-subtle)"};">
              <strong style="font-size:0.88rem;">${esc(p.name)}</strong>
              <span class="status-pill ${p.available ? "status-approved" : "status-pending"}">${p.available ? "Active" : "Coming Soon"}</span>
            </div>
          `,
          ).join("")}
        </div>
        <div class="field" style="margin-bottom:10px;">
          <label>Amount Sent (${esc(country.currencyCode)})</label>
          <input class="input" id="rech-amount" type="number" value="${esc(rechargeDraft.amount)}" />
        </div>
        <div class="field" style="margin-bottom:10px;">
          <label>Bank Reference / FT Code</label>
          <input class="input mono" id="rech-ft" placeholder="FT26119ABC12" value="${esc(rechargeDraft.ftRef)}" />
        </div>
        <div class="field" style="margin-bottom:12px;">
          <label>Sender Name</label>
          <input class="input" id="rech-sender" placeholder="${esc(acct.name)}" value="${esc(rechargeDraft.senderName)}" />
        </div>
        <button class="btn btn-gold btn-block" id="submit-recharge-btn">Submit CBE Recharge</button>
      </div>
      ${pendingRecharges.length ? `
        <div class="card">
          <h3 style="margin:0 0 10px;">Pending Recharge Approval</h3>
          ${pendingRecharges
            .map(
              (tx) => `
            <div style="padding:10px;border-radius:12px;background:var(--surface);margin-bottom:8px;">
              <div class="row-between">
                <strong>${esc(formatLocalAmount(country, tx.amountLocal))}</strong>
                <span class="mono" style="font-size:0.78rem;color:var(--gold-text);">${esc(tx.reference)}</span>
              </div>
              <div style="display:flex;gap:8px;margin-top:8px;">
                <input class="input mono" style="flex:1;min-height:40px;" placeholder="XXXXX-XXXXX" data-code-input="${tx.id}" />
                <button class="btn btn-sm btn-emerald" data-approve-tx="${tx.id}">Approve</button>
              </div>
            </div>
          `,
            )
            .join("")}
        </div>
      ` : ""}
    `;
  } else if (sub === "exchange") {
    const isCoinsToLocal = exchangeDraft.direction === "COINS_TO_LOCAL";
    const preview = isCoinsToLocal
      ? formatLocalAmount(country, (Number(exchangeDraft.amount) || 0) * country.currencyPerCoin)
      : `${formatWhole(Math.floor((Number(exchangeDraft.amount) || 0) / country.currencyPerCoin))} GOAT Coins`;
    subHtml = `
      <div class="card card-emerald">
        <h3 style="margin:0 0 10px;">Instant Zero-Fee Exchange</h3>
        <div class="segmented" style="margin-bottom:12px;">
          <button class="seg-btn ${isCoinsToLocal ? "active" : ""}" id="ex-dir-c2l">Coins → ${esc(country.currencyCode)}</button>
          <button class="seg-btn ${!isCoinsToLocal ? "active" : ""}" id="ex-dir-l2c">${esc(country.currencyCode)} → Coins</button>
        </div>
        <div class="field" style="margin-bottom:10px;">
          <label>Amount (${isCoinsToLocal ? "GOAT Coins" : esc(country.currencyCode)})</label>
          <input class="input mono" id="ex-amount" type="number" value="${esc(exchangeDraft.amount)}" />
        </div>
        <div class="alert-info" style="margin-bottom:12px;">
          You receive: <strong>${esc(preview)}</strong> (1 GOAT Coin = ${esc(formatLocalAmount(country, country.currencyPerCoin))})
        </div>
        <button class="btn btn-emerald btn-block" id="submit-exchange-btn">Exchange Now (0% Fee)</button>
      </div>
    `;
  } else if (sub === "withdraw") {
    const minWd = country.currencyPerCoin * GOAT_CONFIG.MIN_WITHDRAWAL_COINS;
    const taxAmt = Math.round((Number(withdrawDraft.amount) || 0) * GOAT_CONFIG.WITHDRAWAL_TAX_RATE * 100) / 100;
    const provOptions = WITHDRAWAL_PROVIDERS.map(
      (p) => `<option value="${p.id}" ${p.id === withdrawDraft.providerId ? "selected" : ""}>${esc(p.name)} (${esc(p.tier)})</option>`,
    ).join("");
    const pendingWd = acct.transactions.filter((t) => t.type === "WITHDRAW");
    subHtml = `
      <div class="card card-emerald">
        <h3 style="margin:0 0 10px;">Withdraw (Min ${esc(formatLocalAmount(country, minWd))})</h3>
        <div class="field" style="margin-bottom:10px;">
          <label>Payout Channel (Telebirr, CBE, Dashen, Coop)</label>
          <select class="input" id="wd-provider">${provOptions}</select>
        </div>
        <div class="field" style="margin-bottom:10px;">
          <label>Full Name / Account Holder</label>
          <input class="input" id="wd-holder" value="${esc(withdrawDraft.holder)}" placeholder="Full Name" />
        </div>
        <div class="field" style="margin-bottom:10px;">
          <label>Mobile Money Phone or Bank Account Number</label>
          <input class="input mono" id="wd-account" value="${esc(withdrawDraft.account)}" placeholder="0911234567 / 1000..." />
        </div>
        <div class="field" style="margin-bottom:10px;">
          <label>Amount to Withdraw (${esc(country.currencyCode)})</label>
          <input class="input mono" id="wd-amount" type="number" value="${esc(withdrawDraft.amount)}" />
        </div>
        <div class="card" style="background:var(--emerald-bg);border-color:var(--emerald);padding:12px;margin-bottom:12px;">
          <div class="row-between">
            <span>Payout Amount</span>
            <strong>${esc(formatLocalAmount(country, Number(withdrawDraft.amount) || 0))}</strong>
          </div>
          <div class="row-between" style="margin-top:4px;font-size:0.86rem;">
            <span>12% Tax</span>
            <strong>= ${esc(formatLocalAmount(country, taxAmt))}</strong>
          </div>
        </div>
        <button class="btn btn-gold btn-block" id="submit-withdraw-btn">Request Withdrawal (0–72h)</button>
      </div>
      ${pendingWd.length ? `
        <div class="card">
          <h3 style="margin:0 0 10px;">Withdrawal Requests</h3>
          ${pendingWd
            .map(
              (tx) => `
            <div style="padding:10px;border-radius:12px;background:var(--surface);margin-bottom:8px;">
              <div class="row-between">
                <strong>${esc(tx.provider)} • ${esc(formatLocalAmount(country, tx.amountLocal))}</strong>
                <span class="status-pill ${tx.status === "APPROVED" ? "status-approved" : "status-pending"}">${esc(tx.status)}</span>
              </div>
              <div class="muted" style="font-size:0.75rem;">Ref: ${esc(tx.reference)}</div>
            </div>
          `,
            )
            .join("")}
        </div>
      ` : ""}
    `;
  } else if (sub === "transfer") {
    subHtml = `
      <div class="card card-purple">
        <h3 style="margin:0 0 6px;">VIP Coin Transfer (GOAT 1+)</h3>
        <div class="muted" style="margin-bottom:12px;">
          Fully cross-compatible with the Android APK! Send or receive signed <code>GOAT-TX-...</code> codes.
        </div>
        <div class="segmented" style="margin-bottom:12px;">
          <button class="seg-btn ${transferDraft.mode === "send" ? "active" : ""}" id="tr-mode-send">Send Coins</button>
          <button class="seg-btn ${transferDraft.mode === "claim" ? "active" : ""}" id="tr-mode-claim">Receive / Claim</button>
        </div>
        ${transferDraft.mode === "send" ? `
          <div class="field" style="margin-bottom:10px;">
            <label>Recipient Phone Number</label>
            <input class="input" id="tr-phone" value="${esc(transferDraft.recipientPhone)}" placeholder="0911223344" />
          </div>
          <div class="field" style="margin-bottom:12px;">
            <label>GOAT Coins to Send</label>
            <input class="input mono" id="tr-coins" type="number" min="1" value="${esc(transferDraft.coins)}" />
          </div>
          <button class="btn btn-gold btn-block" id="create-transfer-btn" ${acct.currentLevel < 1 ? "disabled" : ""}>
            ${acct.currentLevel < 1 ? "Upgrade to GOAT 1+ to Send" : "Generate GOAT-TX Transfer Code"}
          </button>
          ${acct.transfers.filter((t) => t.transferCode).map((t) => `
            <div style="margin-top:12px;">
              <div class="muted" style="font-size:0.76rem;margin-bottom:4px;">Ref ${esc(t.transactionId)} • ${formatWhole(t.coins)} Coins</div>
              <div class="code-box">${esc(t.transferCode)}</div>
              <button class="btn btn-outline btn-sm" style="margin-top:6px;" data-copy-text="${esc(t.transferCode)}">Copy Transfer Code</button>
            </div>
          `).join("")}
        ` : `
          <div class="field" style="margin-bottom:12px;">
            <label>Paste GOAT-TX Transfer Code</label>
            <textarea class="input mono" id="tr-claim-code" rows="3" placeholder="GOAT-TX-...">${esc(transferDraft.claimCode)}</textarea>
          </div>
          <button class="btn btn-emerald btn-block" id="claim-transfer-btn">Claim GOAT Coins</button>
        `}
      </div>
    `;
  } else {
    subHtml = `
      <div class="card card-gold">
        <h3 style="margin:0 0 6px;">Invite Friends & Earn +5 GOAT Coins</h3>
        <div class="muted" style="margin-bottom:10px;">Your personal Inviter Code works identically on both the Website and Android APK:</div>
        <div class="code-box" id="personal-inviter-code">${esc(generatedInviterCodeCache || "Generating...")}</div>
        <div class="grid-2" style="margin-top:10px;">
          <button class="btn btn-gold btn-sm" id="copy-inviter-code-btn">Copy Inviter Code</button>
          <a class="btn btn-outline btn-sm" href="/GOAT.apk" download="GOAT.apk">Share / Download APK</a>
        </div>
      </div>

      <div class="card card-emerald">
        <h3 style="margin:0 0 8px;">Invited by Someone? Send Them a Gift</h3>
        ${acct.generatedGiftCode ? `
          <div class="alert-info" style="margin-bottom:8px;">
            Inviter Verified: <strong>${esc(acct.boundInviterInfo?.inviterName || "Friend")}</strong>. Send this one-time Gift Code back to them:
          </div>
          <div class="code-box">${esc(acct.generatedGiftCode)}</div>
          <button class="btn btn-emerald btn-sm" style="margin-top:8px;" data-copy-text="${esc(acct.generatedGiftCode)}">Copy Gift Code</button>
        ` : `
          <div class="field" style="margin-bottom:10px;">
            <label>Paste Inviter Code (GOAT-INV-...)</label>
            <input class="input mono" id="gift-inviter-input" value="${esc(giftDraft.inviterInput)}" placeholder="GOAT-INV-..." />
          </div>
          <button class="btn btn-emerald btn-block" id="verify-inviter-btn">Verify Inviter & Generate Gift Code</button>
        `}
      </div>

      <div class="card">
        <h3 style="margin:0 0 8px;">Gift / Bonus Box (Claim +5 Coins)</h3>
        <div class="field" style="margin-bottom:10px;">
          <label>Paste Gift Bonus Code (GOAT-GIFT-...)</label>
          <input class="input mono" id="gift-redeem-input" value="${esc(giftDraft.giftRedeemInput)}" placeholder="GOAT-GIFT-..." />
        </div>
        <button class="btn btn-gold btn-block" id="redeem-gift-btn">Claim +5 GOAT Coins Bonus</button>
      </div>
    `;
  }

  return `
    <h1 class="section-title">Wallet</h1>
    <div class="grid-3">
      <div class="card card-gold" style="padding:12px;">
        <div class="muted" style="font-size:0.72rem;font-weight:800;">GOAT COINS</div>
        <div style="font-size:1.2rem;font-weight:800;color:var(--gold);">${formatWhole(acct.coinBalance)}</div>
      </div>
      <div class="card card-emerald" style="padding:12px;">
        <div class="muted" style="font-size:0.72rem;font-weight:800;">LOCAL WALLET</div>
        <div style="font-size:1.2rem;font-weight:800;color:var(--emerald);">${esc(formatLocalAmount(country, localCash))}</div>
      </div>
      <div class="card card-purple" style="padding:12px;">
        <div class="muted" style="font-size:0.72rem;font-weight:800;">PURCHASE WALLET</div>
        <div style="font-size:1.2rem;font-weight:800;color:var(--purple);">${esc(formatLocalAmount(country, purchaseCash))}</div>
      </div>
    </div>

    <div class="segmented">
      ${[
        ["recharge", "Recharge"],
        ["exchange", "Exchange"],
        ["withdraw", "Withdraw"],
        ["transfer", "Transfer"],
        ["gift", "Gift"],
      ]
        .map(
          ([id, lbl]) => `<button class="seg-btn ${sub === id ? "active" : ""}" data-wallet-sub="${id}">${lbl}</button>`,
        )
        .join("")}
    </div>

    ${subHtml}
  `;
}

function renderSettingsTab(acct) {
  const countryOptions = COUNTRIES.map(
    (c) => `<option value="${esc(c.isoCode)}" ${c.isoCode === acct.countryIso ? "selected" : ""}>${c.flag} ${esc(c.name)} (${esc(c.currencyCode)})</option>`,
  ).join("");

  return `
    <h1 class="section-title">Settings</h1>
    <div class="card card-gold">
      <h3 style="margin:0 0 6px;">Download GOAT Android App (.APK)</h3>
      <p class="muted" style="margin:0 0 10px;">
        Install the native Android APK on your phone anytime while keeping full compatibility with the hosted website.
      </p>
      <div class="hero-actions">
        <a class="btn btn-gold" href="/GOAT.apk" download="GOAT.apk">⬇ Download GOAT.apk</a>
        <a class="btn btn-outline" href="/GOAT_APK_Complete_Guide.pdf" target="_blank" rel="noopener">📄 Complete Guide PDF</a>
      </div>
    </div>

    <div class="card" style="display:flex;flex-direction:column;gap:12px;">
      <div class="field">
        <label>Country & Currency</label>
        <select class="input" id="settings-country">${countryOptions}</select>
      </div>
      <div class="row-between">
        <div>
          <strong>Tap & Win Sound Effects</strong>
          <div class="muted" style="font-size:0.78rem;">Web Audio feedback on taps, coins, and wheel wins</div>
        </div>
        <button class="chip-btn" id="toggle-sound-btn">${state.soundEnabled ? "🔊 ON" : "🔇 OFF"}</button>
      </div>
      ${state.isAdmin ? `
        <button class="btn btn-gold btn-block" id="settings-open-admin-btn">🛡️ Open Admin Verification Console</button>
      ` : ""}
      <button class="btn btn-crimson btn-block" id="logout-btn">Log Out (${esc(acct.phone)})</button>
    </div>
  `;
}

function renderAdminTab() {
  return `
    <h1 class="section-title">Admin Verification Console</h1>
    <div class="card card-gold">
      <div class="muted" style="margin-bottom:10px;">
        Generate cryptographic <code>XXXXX-XXXXX</code> codes that verify Recharge & Withdrawal requests identically in both the Android APK and GOAT Web App.
      </div>
      <div style="display:flex;flex-direction:column;gap:10px;">
        <div class="field">
          <label>User Phone Number (or ALL)</label>
          <input class="input" id="admin-phone" placeholder="0911223344" />
        </div>
        <div class="field">
          <label>Transaction Amount (Numeric, e.g. 500 or 50000)</label>
          <input class="input mono" id="admin-amount" type="number" placeholder="500" />
        </div>
        <div class="field">
          <label>Bank Reference / FT Code</label>
          <input class="input mono" id="admin-ref" placeholder="FT26119ABC12" />
        </div>
        <div class="field">
          <label>Expiry (Minutes)</label>
          <input class="input mono" id="admin-exp" type="number" value="1440" />
        </div>
        <button class="btn btn-gold btn-block" id="admin-gen-btn">Generate Verification Code</button>
      </div>
      ${adminGeneratedCode ? `
        <div style="margin-top:14px;">
          <div class="code-box" style="font-size:1.25rem;text-align:center;font-weight:800;">${esc(adminGeneratedCode.code)}</div>
          <div class="muted" style="margin-top:6px;font-size:0.76rem;text-align:center;">
            Phone Key: ${esc(adminGeneratedCode.normalizedPhone)} • Amount: ${esc(adminGeneratedCode.normalizedAmount)} • Ref: ${esc(adminGeneratedCode.normalizedRef)}
          </div>
          <button class="btn btn-outline btn-sm btn-block" style="margin-top:8px;" data-copy-text="${esc(adminGeneratedCode.code)}">Copy Code</button>
        </div>
      ` : ""}
    </div>
  `;
}

// =========================================================================
// Event Binding
// =========================================================================
function bindEvents() {
  document.getElementById("toggle-theme-btn")?.addEventListener("click", () => {
    state.theme = state.theme === "dark" ? "light" : "dark";
    saveStore();
    render();
  });

  document.getElementById("open-apk-info-btn")?.addEventListener("click", openApkModal);
  document.getElementById("apk-details-hero-btn")?.addEventListener("click", openApkModal);

  document.getElementById("auth-tab-register")?.addEventListener("click", () => {
    state.authTab = "register";
    saveStore();
    render();
  });
  document.getElementById("auth-tab-login")?.addEventListener("click", () => {
    state.authTab = "login";
    saveStore();
    render();
  });

  document.getElementById("auth-country")?.addEventListener("change", (e) => {
    state.countryIso = e.target.value;
    saveStore();
  });

  document.getElementById("auth-form")?.addEventListener("submit", async (e) => {
    e.preventDefault();
    const phone = document.getElementById("auth-phone")?.value || "";
    const pass = document.getElementById("auth-pass")?.value || "";
    if (state.authTab === "register") {
      const name = document.getElementById("auth-name")?.value || "";
      const confirm = document.getElementById("auth-confirm")?.value || "";
      await handleRegister(name, phone, pass, confirm);
    } else {
      await handleLogin(phone, pass);
    }
  });

  document.querySelectorAll("[data-nav-tab]").forEach((btn) => {
    btn.addEventListener("click", async () => {
      state.activeTab = btn.getAttribute("data-nav-tab");
      saveStore();
      if (state.activeTab === "wallet" && state.walletSubTab === "gift") {
        await refreshInviterCode();
      }
      render();
    });
  });

  document.getElementById("open-settings-quick")?.addEventListener("click", () => {
    state.activeTab = "settings";
    saveStore();
    render();
  });
  document.getElementById("open-admin-quick")?.addEventListener("click", () => {
    state.activeTab = "admin";
    saveStore();
    render();
  });
  document.getElementById("settings-open-admin-btn")?.addEventListener("click", () => {
    state.activeTab = "admin";
    saveStore();
    render();
  });

  document.getElementById("tap-shield-btn")?.addEventListener("click", (e) => {
    performTap(e.clientX, e.clientY);
  });
  document.getElementById("open-boosts-btn")?.addEventListener("click", openBoostModal);

  // Games tab
  document.getElementById("wheel-stake-input")?.addEventListener("input", (e) => {
    wheelState.stake = Math.max(1, Math.floor(Number(e.target.value) || 1));
    wheelState.lastPreset = null;
  });
  document.querySelectorAll("[data-wheel-preset]").forEach((btn) => {
    btn.addEventListener("click", () => {
      const val = Number(btn.getAttribute("data-wheel-preset"));
      if (wheelState.lastPreset === val) wheelState.stake += val;
      else wheelState.stake = val;
      wheelState.lastPreset = val;
      render();
    });
  });
  document.querySelector("[data-wheel-max]")?.addEventListener("click", () => {
    const acct = getCurrentAccount();
    if (acct) {
      wheelState.stake = Math.max(1, acct.coinBalance);
      wheelState.lastPreset = null;
      render();
    }
  });
  document.getElementById("spin-wheel-btn")?.addEventListener("click", spinFortuneWheel);

  // Tasks & VIP tab
  document.getElementById("claim-checkin-btn")?.addEventListener("click", claimDailyCheckIn);
  document.querySelectorAll("[data-claim-task]").forEach((btn) => {
    btn.addEventListener("click", () => claimDailyMission(btn.getAttribute("data-claim-task")));
  });
  document.querySelectorAll("[data-upgrade-vip]").forEach((btn) => {
    btn.addEventListener("click", () => upgradeVipLevel(Number(btn.getAttribute("data-upgrade-vip"))));
  });

  // Wallet sub-tabs
  document.querySelectorAll("[data-wallet-sub]").forEach((btn) => {
    btn.addEventListener("click", async () => {
      state.walletSubTab = btn.getAttribute("data-wallet-sub");
      saveStore();
      if (state.walletSubTab === "gift") await refreshInviterCode();
      render();
    });
  });

  document.getElementById("rech-amount")?.addEventListener("input", (e) => { rechargeDraft.amount = e.target.value; });
  document.getElementById("rech-ft")?.addEventListener("input", (e) => { rechargeDraft.ftRef = e.target.value; });
  document.getElementById("rech-sender")?.addEventListener("input", (e) => { rechargeDraft.senderName = e.target.value; });
  document.getElementById("submit-recharge-btn")?.addEventListener("click", submitRecharge);

  document.querySelectorAll("[data-approve-tx]").forEach((btn) => {
    btn.addEventListener("click", () => {
      const txId = Number(btn.getAttribute("data-approve-tx"));
      const codeInput = document.querySelector(`[data-code-input="${txId}"]`);
      approvePendingTxWithCode(txId, codeInput?.value || "");
    });
  });

  document.getElementById("ex-dir-c2l")?.addEventListener("click", () => {
    exchangeDraft.direction = "COINS_TO_LOCAL";
    render();
  });
  document.getElementById("ex-dir-l2c")?.addEventListener("click", () => {
    exchangeDraft.direction = "LOCAL_TO_COINS";
    render();
  });
  document.getElementById("ex-amount")?.addEventListener("input", (e) => {
    exchangeDraft.amount = e.target.value;
  });
  document.getElementById("submit-exchange-btn")?.addEventListener("click", submitExchange);

  document.getElementById("wd-provider")?.addEventListener("change", (e) => { withdrawDraft.providerId = e.target.value; });
  document.getElementById("wd-holder")?.addEventListener("input", (e) => { withdrawDraft.holder = e.target.value; });
  document.getElementById("wd-account")?.addEventListener("input", (e) => { withdrawDraft.account = e.target.value; });
  document.getElementById("wd-amount")?.addEventListener("input", (e) => {
    withdrawDraft.amount = e.target.value;
    render();
  });
  document.getElementById("submit-withdraw-btn")?.addEventListener("click", submitWithdrawal);

  document.getElementById("tr-mode-send")?.addEventListener("click", () => { transferDraft.mode = "send"; render(); });
  document.getElementById("tr-mode-claim")?.addEventListener("click", () => { transferDraft.mode = "claim"; render(); });
  document.getElementById("tr-phone")?.addEventListener("input", (e) => { transferDraft.recipientPhone = e.target.value; });
  document.getElementById("tr-coins")?.addEventListener("input", (e) => { transferDraft.coins = e.target.value; });
  document.getElementById("tr-claim-code")?.addEventListener("input", (e) => { transferDraft.claimCode = e.target.value; });
  document.getElementById("create-transfer-btn")?.addEventListener("click", handleCreateVipTransfer);
  document.getElementById("claim-transfer-btn")?.addEventListener("click", handleClaimVipTransfer);

  document.getElementById("copy-inviter-code-btn")?.addEventListener("click", async () => {
    await refreshInviterCode();
    if (generatedInviterCodeCache) copyText(generatedInviterCodeCache, "Inviter Code");
  });
  document.getElementById("gift-inviter-input")?.addEventListener("input", (e) => { giftDraft.inviterInput = e.target.value; });
  document.getElementById("gift-redeem-input")?.addEventListener("input", (e) => { giftDraft.giftRedeemInput = e.target.value; });
  document.getElementById("verify-inviter-btn")?.addEventListener("click", handleVerifyInviterCode);
  document.getElementById("redeem-gift-btn")?.addEventListener("click", handleRedeemGiftCode);

  document.getElementById("settings-country")?.addEventListener("change", (e) => {
    const acct = getCurrentAccount();
    if (acct) {
      acct.countryIso = e.target.value;
      saveStore();
      render();
    }
  });
  document.getElementById("toggle-sound-btn")?.addEventListener("click", () => {
    state.soundEnabled = !state.soundEnabled;
    saveStore();
    render();
  });
  document.getElementById("logout-btn")?.addEventListener("click", handleLogout);

  document.getElementById("admin-gen-btn")?.addEventListener("click", () => {
    const p = document.getElementById("admin-phone")?.value || "";
    const a = document.getElementById("admin-amount")?.value || "";
    const r = document.getElementById("admin-ref")?.value || "";
    const exp = Number(document.getElementById("admin-exp")?.value || 1440);
    handleAdminGenerateCode(p, a, r, exp);
  });

  document.querySelectorAll("[data-copy-text]").forEach((btn) => {
    btn.addEventListener("click", () => copyText(btn.getAttribute("data-copy-text")));
  });

  if (state.activeTab === "wallet" && state.walletSubTab === "gift" && !generatedInviterCodeCache) {
    refreshInviterCode().then(() => {
      const box = document.getElementById("personal-inviter-code");
      if (box && generatedInviterCodeCache) box.textContent = generatedInviterCodeCache;
    });
  }
}

async function refreshInviterCode() {
  const acct = getCurrentAccount();
  if (!acct) return;
  generatedInviterCodeCache = await InviteGiftCodeEngine.generateInviterCode(
    acct.name,
    acct.phone,
    1001,
    acct.inviterCopyCount || 1,
  );
}

render();
fetchReleaseMetadata();
