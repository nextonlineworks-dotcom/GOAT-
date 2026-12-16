export const GOAT_CONFIG = {
  TAPS_PER_COIN: 200,
  USD_PER_COIN: 0.08,
  MIN_RECHARGE_COINS_EQUIV: 50,
  MIN_WITHDRAWAL_COINS: 5000,
  MIN_WITHDRAWAL_TAPS: 1_000_000,
  TAP_PURCHASE_TAPS_PER_COIN_VALUE: 250,
  TAP_PURCHASE_PACKAGE_COIN_UNITS: [50, 100, 200, 300, 500, 1000, 1500, 2500, 5000],
  WITHDRAWAL_TAX_RATE: 0.12,
  SUPPORT_TELEGRAM_URL: "https://t.me/GOATSupportOfficial",
};

export const COUNTRIES = [
  { isoCode: "ET", flag: "🇪🇹", name: "Ethiopia", currencyCode: "ETB", currencySymbol: "ETB", currencyPerCoin: 10.0, decimalPlaces: 0, rechargePresets: [500, 1000, 5000, 10000] },
  { isoCode: "US", flag: "🇺🇸", name: "United States", currencyCode: "USD", currencySymbol: "$", currencyPerCoin: 0.08, decimalPlaces: 2, rechargePresets: [4, 10, 25, 50] },
  { isoCode: "KE", flag: "🇰🇪", name: "Kenya", currencyCode: "KES", currencySymbol: "KES", currencyPerCoin: 10.0, decimalPlaces: 0, rechargePresets: [500, 1000, 5000, 10000] },
  { isoCode: "NG", flag: "🇳🇬", name: "Nigeria", currencyCode: "NGN", currencySymbol: "₦", currencyPerCoin: 120.0, decimalPlaces: 0, rechargePresets: [6000, 12000, 60000, 120000] },
  { isoCode: "GB", flag: "🇬🇧", name: "United Kingdom", currencyCode: "GBP", currencySymbol: "£", currencyPerCoin: 0.06, decimalPlaces: 2, rechargePresets: [3, 6, 15, 30] },
  { isoCode: "EU", flag: "🇪🇺", name: "Eurozone", currencyCode: "EUR", currencySymbol: "€", currencyPerCoin: 0.07, decimalPlaces: 2, rechargePresets: [3.5, 7, 17.5, 35] },
  { isoCode: "AE", flag: "🇦🇪", name: "UAE", currencyCode: "AED", currencySymbol: "AED", currencyPerCoin: 0.3, decimalPlaces: 2, rechargePresets: [15, 30, 75, 150] },
  { isoCode: "SA", flag: "🇸🇦", name: "Saudi Arabia", currencyCode: "SAR", currencySymbol: "SAR", currencyPerCoin: 0.3, decimalPlaces: 2, rechargePresets: [15, 30, 75, 150] },
  { isoCode: "ZA", flag: "🇿🇦", name: "South Africa", currencyCode: "ZAR", currencySymbol: "R", currencyPerCoin: 1.5, decimalPlaces: 2, rechargePresets: [75, 150, 375, 750] },
  { isoCode: "IN", flag: "🇮🇳", name: "India", currencyCode: "INR", currencySymbol: "₹", currencyPerCoin: 7.0, decimalPlaces: 0, rechargePresets: [350, 700, 3500, 7000] },
  { isoCode: "CA", flag: "🇨🇦", name: "Canada", currencyCode: "CAD", currencySymbol: "C$", currencyPerCoin: 0.11, decimalPlaces: 2, rechargePresets: [5.5, 11, 27.5, 55] },
];

export function countryByIso(iso) {
  return COUNTRIES.find((c) => c.isoCode === iso) || COUNTRIES[0];
}

export function formatLocalAmount(country, amount) {
  const safe = Number(amount) || 0;
  const formatted = safe.toLocaleString("en-US", {
    minimumFractionDigits: country.decimalPlaces,
    maximumFractionDigits: country.decimalPlaces,
  });
  if (["USD", "GBP", "EUR", "NGN", "INR", "ZAR", "CAD"].includes(country.currencyCode)) {
    return `${country.currencySymbol}${formatted}`;
  }
  return `${formatted} ${country.currencyCode}`;
}

export function usdToLocal(country, usd) {
  return (usd / GOAT_CONFIG.USD_PER_COIN) * country.currencyPerCoin;
}

export function localToUsd(country, local) {
  return (local / country.currencyPerCoin) * GOAT_CONFIG.USD_PER_COIN;
}

export const VIP_LEVELS = [
  { level: 0, name: "Starter", badgeColor: "#78909C", priceEtbBase: 0, coinsPer200Taps: 1, rewardMultiplier: 1.0, dailySpins: 5, perk: "1x Tap-Tap • 200 Taps = 1 Coin" },
  { level: 1, name: "GOAT 1", badgeColor: "#CD7F32", priceEtbBase: 1000, coinsPer200Taps: 2, rewardMultiplier: 1.25, dailySpins: 7, perk: "2x Tap-Tap • 200 Taps = 2 Coins" },
  { level: 2, name: "GOAT 2", badgeColor: "#B0BEC5", priceEtbBase: 3500, coinsPer200Taps: 4, rewardMultiplier: 1.5, dailySpins: 9, perk: "4x Tap-Tap • 200 Taps = 4 Coins" },
  { level: 3, name: "GOAT 3", badgeColor: "#F5B700", priceEtbBase: 7000, coinsPer200Taps: 6, rewardMultiplier: 1.75, dailySpins: 11, perk: "6x Tap-Tap • 200 Taps = 6 Coins" },
  { level: 4, name: "GOAT 4", badgeColor: "#00B876", priceEtbBase: 15000, coinsPer200Taps: 10, rewardMultiplier: 2.0, dailySpins: 13, perk: "10x Tap-Tap • 200 Taps = 10 Coins" },
  { level: 5, name: "GOAT 5", badgeColor: "#009FE3", priceEtbBase: 25000, coinsPer200Taps: 15, rewardMultiplier: 2.25, dailySpins: 15, perk: "15x Tap-Tap • 200 Taps = 15 Coins" },
  { level: 6, name: "GOAT 6", badgeColor: "#E0484A", priceEtbBase: 50000, coinsPer200Taps: 25, rewardMultiplier: 2.5, dailySpins: 18, perk: "25x Tap-Tap • 200 Taps = 25 Coins" },
  { level: 7, name: "GOAT 7", badgeColor: "#9C27B0", priceEtbBase: 75000, coinsPer200Taps: 35, rewardMultiplier: 2.75, dailySpins: 20, perk: "35x Tap-Tap • 200 Taps = 35 Coins" },
  { level: 8, name: "GOAT 8", badgeColor: "#26A69A", priceEtbBase: 100000, coinsPer200Taps: 50, rewardMultiplier: 3.0, dailySpins: 24, perk: "50x Tap-Tap • 200 Taps = 50 Coins" },
  { level: 9, name: "GOAT 9", badgeColor: "#42A5F5", priceEtbBase: 150000, coinsPer200Taps: 70, rewardMultiplier: 3.5, dailySpins: 28, perk: "70x Tap-Tap • 200 Taps = 70 Coins" },
  { level: 10, name: "GOAT 10", badgeColor: "#FFB300", priceEtbBase: 200000, coinsPer200Taps: 100, rewardMultiplier: 4.0, dailySpins: 35, perk: "100x Tap-Tap • 200 Taps = 100 Coins" },
];

export const DAILY_CHECK_IN_REWARDS = [1, 1, 2, 2, 3, 4, 5];

export const DAILY_TASKS = [
  { id: "daily_taps_2000", type: "DAILY_TAPS", title: "Reach 2,000 Taps", desc: "Reach 2,000 taps today to claim 1 bonus coin", baseCoins: 1, targetValue: 2000 },
  { id: "daily_taps_5000", type: "DAILY_TAPS", title: "Reach 5,000 Taps", desc: "Reach 5,000 taps today to claim 2 bonus coins", baseCoins: 2, targetValue: 5000 },
  { id: "daily_taps_10000", type: "DAILY_TAPS", title: "Reach 10,000 Taps", desc: "Reach 10,000 taps today to claim 5 bonus coins", baseCoins: 5, targetValue: 10000 },
  { id: "daily_taps_25000", type: "DAILY_TAPS", title: "Reach 25,000 Taps", desc: "Reach 25,000 taps today to claim 12 bonus coins", baseCoins: 12, targetValue: 25000 },
  { id: "daily_taps_50000", type: "DAILY_TAPS", title: "Reach 50,000 Taps", desc: "Reach 50,000 taps today to claim 25 bonus coins", baseCoins: 25, targetValue: 50000 },
  { id: "daily_taps_100000", type: "DAILY_TAPS", title: "Reach 100,000 Taps", desc: "Reach 100,000 taps today to claim 50 bonus coins", baseCoins: 50, targetValue: 100000 },
  { id: "daily_play_games_5", type: "PLAY_GAME", title: "Play 5 Mini-Game Rounds", desc: "Complete 5 rounds of Fortune Bet Wheel today", baseCoins: 2, targetValue: 5 },
  { id: "daily_exchange_1", type: "EXCHANGE_COINS", title: "Complete 1 Wallet Exchange", desc: "Exchange GOAT Coins with local currency in Wallet today", baseCoins: 2, targetValue: 1 },
];

export const WITHDRAWAL_PROVIDERS = [
  { id: "telebirr", shortCode: "TB", name: "Telebirr", badgeColor: "#009FE3", tier: "Instant • 15 min", placeholder: "0911234567" },
  { id: "cbe", shortCode: "CBE", name: "Commercial Bank of Ethiopia", badgeColor: "#6B2D8B", tier: "1 - 24 hours", placeholder: "1000123456789" },
  { id: "dashen", shortCode: "DSH", name: "Dashen Bank", badgeColor: "#1F3C88", tier: "1 - 24 hours", placeholder: "5012345678011" },
  { id: "coop", shortCode: "COOP", name: "Cooperative Bank of Oromia", badgeColor: "#0094D4", tier: "1 - 24 hours", placeholder: "1000012345678" },
];

export const RECHARGE_PROVIDERS = [
  { id: "cbe", shortCode: "CBE", name: "Commercial Bank of Ethiopia (CBE)", badgeColor: "#6B2D8B", available: true },
  { id: "telebirr", shortCode: "TB", name: "Telebirr", badgeColor: "#009FE3", available: false },
  { id: "awash", shortCode: "AWB", name: "Awash Bank", badgeColor: "#1A4B8C", available: false },
  { id: "dashen", shortCode: "DSH", name: "Dashen Bank", badgeColor: "#1F3C88", available: false },
  { id: "coop", shortCode: "COOP", name: "Cooperative Bank of Oromia", badgeColor: "#0094D4", available: false },
];

export const WHEEL_SLICES = [
  { label: "0x LOSE", mult: 0.0, color: "#B71C1C", isLoss: true, weight: 22 },
  { label: "2x", mult: 2.0, color: "#00895A", isLoss: false, weight: 14 },
  { label: "0x LOSE", mult: 0.0, color: "#2B343D", isLoss: true, weight: 20 },
  { label: "1.5x", mult: 1.5, color: "#1F3C88", isLoss: false, weight: 18 },
  { label: "0x LOSE", mult: 0.0, color: "#C62828", isLoss: true, weight: 12 },
  { label: "3x", mult: 3.0, color: "#D98B00", isLoss: false, weight: 6 },
  { label: "0.5x", mult: 0.5, color: "#5E35B1", isLoss: true, weight: 6 },
  { label: "5x", mult: 5.0, color: "#00B876", isLoss: false, weight: 2 },
];

const FIRST_NAMES = [
  "Dawit", "Selamawit", "Bereket", "Tigist", "Yohannes", "Hanna", "Natnael", "Meron",
  "Rediet", "Abebe", "Rahel", "Elias", "Bethlehem", "Samuel", "Kidist", "Henok",
  "Mekdes", "Biniam", "Tsion", "Abel", "Hiwot", "Mikias", "Kalkidan", "Nahom",
  "Mahlet", "Eyob", "Saron", "Yonas", "Eyerusalem", "Daniel", "Helen", "Mulugeta",
  "Fikirte", "Robel", "Liya", "Teshome", "Betelhem", "Girma", "Genet", "Kaleb",
];

const LAST_NAMES = [
  "Mekonnen", "Tadesse", "Tesfaye", "Hailu", "Alemu", "Girma", "Bekele", "Kebede",
  "Solomon", "Desta", "Worku", "Assefa", "Mengistu", "Fikadu", "Abera", "Tefera",
  "Getachew", "Hailemariam", "Wondimu", "Berhanu", "Zewdu", "Shiferaw", "Kassa",
  "Belay", "Negash", "Tsegaye", "Yilma", "Bogale", "Lemma",
];

const FLAG_POOL = ["🇪🇹", "🇪🇹", "🇪🇹", "🇪🇹", "🇰🇪", "🇳🇬", "🇦🇪", "🇸🇦", "🇺🇸", "🇬🇧", "🇪🇺", "🇿🇦", "🇨🇦"];

export function buildTopLeaderboardPeers(nowMs = Date.now()) {
  const daysElapsed = Math.max(0, Math.floor((nowMs - 1767225600000) / 86400000));
  const subDayProgress = Math.max(0, ((nowMs % 86400000) / 86400000));
  const peers = [];
  for (let i = 0; i < 10; i++) {
    const rank = i + 1;
    const progress = 1 - (rank - 1) / 999;
    const curved = Math.pow(progress, 3.15);
    const day0Coins = Math.round(100 + 199900 * curved);
    const dailyRate = 0.015 + 0.015 * ((rank * 7) % 11) / 10;
    const coins = Math.round(day0Coins * (1 + dailyRate * (daysElapsed + subDayProgress)));
    const first = FIRST_NAMES[(i * 7 + 3) % FIRST_NAMES.length];
    const last = LAST_NAMES[(i * 11 + 5) % LAST_NAMES.length];
    peers.push({
      rank,
      name: `${first} ${last}`,
      flag: FLAG_POOL[i % FLAG_POOL.length],
      level: rank <= 3 ? 10 : Math.max(5, 10 - Math.floor(rank / 2)),
      coins,
    });
  }
  return peers;
}
