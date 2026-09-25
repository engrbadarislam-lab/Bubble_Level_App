# Bubble Level

Kotlin / Jetpack Compose spirit-level app.
`com.lw.bubble.level` · minSdk 24 · targetSdk 35 · AGP 8.6.1 · Gradle 8.9 · Kotlin 2.0.21

---

## BEFORE YOU RELEASE — the 5 things to change

1. **AdMob App ID** — `AndroidManifest.xml`, `com.google.android.gms.ads.APPLICATION_ID`.
   Currently the Google **test** app ID.
2. **Ad unit IDs** — `ads/AdIds.kt`, the five `PROD_*` constants.
   Test IDs are used automatically in debug; release builds use the PROD ones.
3. **Product IDs** — create them in Play Console (see below). The strings in
   `billing/BillingIds.kt` must match exactly.
4. **Support email + policy URLs** — `ui/common/AppLinks.kt` (`logicworms.com` placeholders).
5. **Launcher icon** — already matches the store icon; swap only if you rebrand.

---

## Play Console: products to create

**Monetise → Subscriptions → Create subscription**

| Field | Value |
|---|---|
| Product ID | `bubble_level_premium` |
| Name | Bubble Level Premium |

Add **three base plans to that same subscription**:

| Base plan ID | Type | Period | Offer |
|---|---|---|---|
| `weekly` | Auto-renewing | 1 week | Offer ID `freetrial` → 3-day free trial, new customers only |
| `monthly` | Auto-renewing | 1 month | — |
| `yearly` | Auto-renewing | 1 year | — |

**Monetise → In-app products → Create product**

| Field | Value |
|---|---|
| Product ID | `bubble_level_lifetime` |
| Type | One-time (non-consumable) |

The paywall reads whatever Play returns, so if you only create `weekly` at first,
it still works — it just shows one chip.

---

## Premium restrictions (enforced)

| Feature | Basic | Premium |
|---|---|---|
| Bubble Level | ✅ | ✅ |
| Ruler Mode | ✅ | ✅ |
| Keep the Screen On | ❌ | ✅ |
| Laser Level | ❌ | ✅ |
| Remove Ads | ❌ | ✅ |
| Vibrant Yellow theme | ❌ | ✅ |

Gated features are enforced in **two** places: the UI (lock icon + gate dialog) and
the consumer (`MainActivity` re-checks the entitlement before honouring
keep-screen-on, so an expired subscription can't leave the flag stuck on).

Locked feature → gate dialog with two paths:
- **Check out Premium** → paywall → Play Billing.
- **Try it out** → rewarded ad → 24h unlock. The reward is granted **only** from
  the genuine `onUserEarnedReward` callback; dismissing the ad early unlocks nothing.
  A timed unlock does *not* remove ads — only a real purchase does.

## Ads

All ad units use **Google's official test IDs** while `BuildConfig.DEBUG` is true.

| Format | Where |
|---|---|
| **App-open** | Return to foreground. Disarmed until the splash finishes, so a cold start never stacks two full-screen ads. |
| **Banner** | Bottom of Splash, Level, Menu, Records. Adaptive width. |
| **Interstitial** | After the splash; then on tool navigation with a **45s frequency cap**. |
| **Native** | Menu, below Remove Ads. Dark-themed template with explicit colours (native ads inherit the host theme — the classic bug is invisible black-on-dark body text). |
| **Rewarded** | The "watch ad → unlock 24h" path in the premium gate. |

`AdGate` is the single source of truth: when the user is premium, `adsEnabled` is
false and every surface renders/loads nothing. UMP consent runs before SDK init.

## Splash

Progress bar at the bottom with a banner beneath it. The bar has a **floor**
(2.2s, so it doesn't flash past and the banner has time to fill) and a **ceiling**
(6s, so a dead network can't trap the user). On completion: one interstitial, then
the level screen. Premium users get the splash without any ads.

## Language

10 languages: en, hi, es, pt, fr, de, ru, ar, in, tr. Arabic gets RTL automatically.

Picker in Menu → Language. Selecting one writes to `i18n/LocaleStore` and recreates
the Activity so every string re-resolves. The language lives in **SharedPreferences,
not DataStore**, because `attachBaseContext()` needs it synchronously — long before
a coroutine could finish reading DataStore. Any string missing from a translation
falls back to English automatically.

## Architecture

```
ads/       AdGate, AdIds, Consent, AppOpen/Interstitial/Rewarded managers, Banner, Native
billing/   BillingIds, BillingManager (Play Billing v7)
core/      LevelEngine, LevelReading            (sensor + math)
data/      SettingsRepository, Entitlements     (DataStore)
data/records/  Room DB for notes + tasks
i18n/      LocaleStore
ui/level, ui/ruler, ui/laser, ui/records, ui/menu, ui/splash, ui/common, ui/nav
```

## Build notes

- `gradle-wrapper.jar` isn't shipped (can't include binaries); Android Studio
  regenerates it on first Sync, or run `gradle wrapper --gradle-version 8.9`.
- Edge-to-edge: bars are transparent with light icons; every screen consumes
  insets via `Modifier.safeDrawingPadding()`. Laser is the deliberate exception
  (camera full-bleed, controls inset).
- `minifyEnabled` is false, but `proguard-rules.pro` already has the keeps for
  Ads / Billing / Room so turning it on won't silently break them.

---

## 16 KB page size (Play upload requirement)

Play rejects apps targeting SDK 35+ whose native `.so` libraries aren't 16 KB-aligned.
This app's only native code comes from CameraX.

- **CameraX pinned to 1.4.2.** 1.3.x ships `libimage_processing_util_jni.so` with 4 KB
  alignment; **1.4.0 is the first release that fixes it**. Do not drop below 1.4.x.
- `packaging { jniLibs { useLegacyPackaging = false } }` — keeps `.so` files uncompressed
  so AGP (8.5.1+; we're on 8.6.1) can 16 KB-align them.
- CameraX 1.4.x added stricter camera-availability checks that can throw where 1.3.4
  silently continued. `LaserScreen.CameraPreview` already wraps `bindToLifecycle` in
  `runCatching`, so an unavailable camera degrades instead of crashing.

Verify a build locally before uploading:

```
zipalign -c -P 16 -v 4 app-release.apk     # last line must read "Verification successful"
```

## Meta Audience Network mediation — NOT yet integrated

Deliberately deferred, because of the same 16 KB rule:

- Meta's SDK only became 16 KB-compliant at **FAN 6.20.0**.
- The adapter bundling it (`com.google.ads.mediation:facebook:6.21.0.0`) requires
  **Google Mobile Ads 24.7+**, but this project is on `play-services-ads:23.3.0`.
- Adding the GMA-23-compatible adapter (`6.17.0.0`, which bundles FAN 6.17) would
  fail Play's 16 KB check all over again.

**Upgrade path when you want Meta:** bump `play-services-ads` to 24.x, then add
`com.google.ads.mediation:facebook:6.21.0.0`. Also note two Meta limitations that
affect this app:

- Meta is **bidding-only** (waterfall was removed in 2021) — placement IDs are
  configured in the AdMob + Meta dashboards, not in code.
- Meta **does not support app-open ads**, and **does not support anchored adaptive
  banners** — which is what `BannerAd.kt` uses. Meta simply won't bid on those two
  surfaces; it will still bid on interstitial, rewarded and native.
