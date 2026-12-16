# GOAT Bank Logos (Recharge & Withdraw)

Upload your bank logo images directly into this `bank-logos/` folder on GitHub.

## Supported File Names
Use the bank's ID as the filename with `.png`, `.jpg`, `.jpeg`, or `.webp` (PNG with transparent background works best):

### Active Recharge Bank
- `cbe.png` — Commercial Bank of Ethiopia (CBE)

### Active Withdrawal Channels
- `telebirr.png` — Telebirr
- `cbe.png` — Commercial Bank of Ethiopia (CBE)
- `dashen.png` — Dashen Bank
- `coop.png` — Cooperative Bank of Oromia (Coop)

### Other Local Banks (Coming Soon for Recharge)
- `awash.png` — Awash Bank
- `boa.png` — Bank of Abyssinia
- `cbebirr.png` — CBE Birr
- `mpesa_et.png` — M-Pesa Ethiopia
- `amole.png` — Amole Wallet
- `chapa.png` — Chapa Pay
- `wegagen.png` — Wegagen Bank
- `hibret.png` — Hibret Bank
- `zemen.png` — Zemen Bank
- `nib.png` — Nib International Bank
- `abay.png` — Abay Bank

## How It Works
1. **Live Sync:** Once uploaded to `bank-logos/` in the repository, the GOAT app automatically fetches and caches the logos on launch.
2. **Offline APK Bundling:** Every GitHub Actions APK build also packages all images in `bank-logos/` directly inside the APK so they display instantly even offline.
3. **Recommended Size:** Square `256x256` or `512x512` PNG/JPG under 500 KB.
