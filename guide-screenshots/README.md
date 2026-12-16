# GOAT PDF Guide Screenshots (GitHub Upload)

Upload your custom GOAT app screenshots directly into this `guide-screenshots/` folder on GitHub to show them inside the in-app **GOAT Complete Guide (PDF)**.

Any screenshot slot you do **not** upload here automatically falls back to a live screenshot captured directly from the GOAT APK.

## Supported File Names (All 11 Guide Screens)
Upload `.png`, `.jpg`, `.jpeg`, or `.webp` images using any of the names below (case-insensitive):

| PDF Guide Section | Primary File Name | Accepted Aliases |
| :--- | :--- | :--- |
| **1. Registration** | `register.png` | `auth.png`, `registration.png`, `signup.png` |
| **2. Tap-Tap Arena** | `tap.png` | `tap_arena.png`, `taptap.png`, `tap_tap.png` |
| **3. Fortune Bet Wheel (Games)** | `games.png` | `wheel.png`, `fortune_wheel.png`, `spin.png` |
| **4. Daily Tasks & 7-Day Check-In** | `daily_tasks.png` | `tasks.png`, `checkin.png`, `missions.png` |
| **5. Purchase VIP Levels** | `vip_levels.png` | `vip.png`, `levels.png`, `purchase_level.png`, `upgrade.png` |
| **6. Share APK & Inviter Code** | `gift_share.png` | `share_apk.png`, `invite.png`, `share.png` |
| **7. Send & Receive Gift Code** | `gift_redeem.png` | `gift.png`, `redeem_gift.png`, `send_receive_gift.png` |
| **8. How to Exchange** | `exchange.png` | `wallet_exchange.png`, `swap.png` |
| **9. How to Transfer (VIP)** | `transfer.png` | `wallet_transfer.png`, `vip_transfer.png` |
| **10. How to Recharge (CBE)** | `recharge.png` | `wallet_recharge.png`, `cbe_recharge.png`, `deposit.png` |
| **11. How to Withdraw** | `withdraw.png` | `wallet_withdraw.png`, `withdrawal.png`, `cashout.png` |

## Optional Language-Specific Screenshots
To show a different screenshot for a specific language, append `_<lang>` before the extension:
- `_en` (English), `_am` (Amharic), `_om` (Afan Oromo), `_ti` (Tigrinya), `_so` (Somali), `_ar` (Arabic), `_fr` (French), `_sw` (Swahili)
- Example: `recharge_am.png` is used when the PDF is viewed in Amharic, while `recharge.png` is used for all other languages.

## Optional Pre-Annotated Screenshots (Your Own Arrows)
By default, GOAT automatically draws numbered step-by-step callout arrows on top of every screenshot.
If you upload a screenshot that **already has your own arrows drawn on it**, add `_annotated` or `_arrows` to the filename (for example, `recharge_annotated.png` or `register_am_annotated.png`) and the PDF will display your image cleanly without adding duplicate arrows.

## How It Works
1. **Live Sync:** Once uploaded to `guide-screenshots/` on GitHub, the GOAT app automatically downloads and caches the screenshots the next time the PDF Guide is opened (or immediately when tapping the **Refresh** icon in the PDF viewer).
2. **Offline APK Bundling:** Every GitHub Actions APK build also bundles all images from `guide-screenshots/` into the APK so they display instantly offline.
3. **Recommended Size:** Portrait phone screenshot (around `720x1280` to `1080x2340`) PNG or JPG under 4 MB.
