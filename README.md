# Kanchay: 3D marble shooter for Android

Zuma-style shooter: aim, shoot, match three or more colors before the chain reaches the hole.
Endless procedural levels, tokens, a shop with 5 launchers and 2 power-ups, daily rewards.
The game is one offline HTML file with its own small WebGL 3D renderer (`app/src/main/assets/game/index.html`),
wrapped in a native app with AdMob (rewarded "continue" + an interstitial every 3rd level) and Google's consent form.

Package `com.kanchay.game`, minSdk 26, targetSdk 36 (required by Google Play).

## Try it first (no ads setup needed)
1. Put this whole folder in a **private** GitHub repo (upload the *contents*, including the hidden `.github` folder).
2. **Actions > Build Android > Run workflow**, then download `kanchay-debug-apk` and install the `.apk`.
   The debug build shows Google's test ads.

## Earn from it
1. AdMob: **Apps > Add app > Android**, name it Kanchay. Create two ad units: **Rewarded** and **Interstitial**.
2. Put the IDs in `gradle.properties` (`ADMOB_APP_ID`, `ADMOB_REWARDED_ID`, `ADMOB_INTERSTITIAL_ID`).
   The release build refuses to run while they are empty.
3. Create a signing key once (keep it safe, you cannot replace it): see the key workflow from earlier, or
   `keytool -genkeypair -v -keystore release.jks -alias kanchay -keyalg RSA -keysize 2048 -validity 10000`
4. Repo **Settings > Secrets and variables > Actions**: secrets `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`;
   variables `ADMOB_APP_ID`, `ADMOB_REWARDED_ID`, `ADMOB_INTERSTITIAL_ID`.
5. Run the workflow again and download `kanchay-release` (`.apk` for APKPure/Aptoide/Uptodown, `.aab` for Google Play).

## Store listing
- Icon `store-assets/icon-512.png`, feature graphic `store-assets/feature-graphic-1024x500.png`, 2+ screenshots from your phone.
- Privacy policy: upload `privacy-policy.html` to your website (for example `logsgen.com/kanchay-privacy.html`) and use that link.
- Play Console: Ads = Yes, advertising ID = Yes, not directed to children, no account needed (no deletion page required).

## Tuning (in `index.html`)
- `cfgFor(L)`: colors, marble count, speed and path wobble per level.
- `D` marble spacing, `SHOT_V` shot speed, `CLOSE_V` how fast gaps close.
- Native: `AdsManager.onLevelDone` controls how often the interstitial appears.

## Tokens, shop and launchers
- Tokens are earned by popping marbles, clearing levels, a daily reward (7-day streak) and by watching a rewarded ad (+25, max 5 a day).
- Launchers: Brass (free), Sapphire Sling 150 (faster shots), Emerald Seer 300 (aim guide always on),
  Amethyst Prism 500 (every 5th shot is a rainbow marble), Ruby Blaster 900 (every 7th shot is a bomb).
- Power-ups: Slow time 40, Push back 60.
- Edit prices and rewards at the top of `index.html` (`SHOOTERS`, `POWERS`, `DAILY`, `AD_TOKENS`, `AD_DAILY_MAX`).
- Tokens are earned in the game only. Selling tokens for real money needs Google Play Billing, which is not included.
