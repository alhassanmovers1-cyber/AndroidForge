# Prank Screen FX — Native Android Project

**Package:** `com.prankscreenfx.app`  
**Stack:** Kotlin · Jetpack Compose · Material 3 · Firebase (Auth, Firestore, Storage, Remote Config, App Check) · Google Mobile Ads (AdMob) · Google UMP Consent SDK

## 1. Prerequisites
- Android Studio Ladybug (2024.2+) or newer
- JDK 17
- Android SDK 35 (minSdk 26)
- Firebase Project (Blaze plan for Cloud Functions `/health` endpoint)
- Google AdMob Account (for production ad unit IDs)

## 2. Firebase Setup
1. Create a Firebase project in the Firebase Console.
2. Register an Android app with package name **`com.prankscreenfx.app`**.
3. Download `google-services.json` and place it at `app/google-services.json` (replace `app/google-services.json.template` usage; never commit live secrets).
4. **Authentication:** Enable **Anonymous** sign-in provider.
5. **Cloud Firestore:** Create database and deploy `firebase/firestore.rules`.
   Seed collections matching `firebase/firebase-blueprint.json`:
   - `app_config/global`
   - `maintenance_status/current`
   - `effect_categories/*`
   - `effects/*`
   - `sound_assets/*`
   - `featured_content/*`
6. **Firebase Storage:** Upload textures/sounds/thumbnails under `/thumbnails/`, `/textures/`, `/sounds/`, and `/animations/`, then deploy `firebase/storage.rules`.
7. **Remote Config:** Create these parameters:
   - `maintenance_mode` (Boolean, default `false`)
   - `min_supported_version_code` (Number, default `1`)
   - `disabled_effect_ids` (String, comma-separated IDs, default `""`)
   - `featured_effect_ids` (String, default `"broken_glass,fire_screen,electric_screen"`)
   - `banner_ads_enabled` (Boolean, default `true`)
   - `interstitial_ads_enabled` (Boolean, default `true`)
   - `interstitial_cooldown_sec` (Number, default `90`)
   - `rewarded_themes_enabled` (Boolean, default `true`)
8. **Firebase App Check:**
   - Debug builds use `DebugAppCheckProviderFactory` (register printed debug token in Firebase Console -> App Check).
   - Release builds use `PlayIntegrityAppCheckProviderFactory` (link SHA-256 signing fingerprint in Play Console & Firebase).
9. **Backend Health Check Endpoint:**
   ```bash
   cd firebase/functions
   npm install
   firebase deploy --only functions:health
   ```
   Copy the deployed HTTPS URL into `local.properties`:
   ```properties
   HEALTH_CHECK_URL=https://us-central1-YOUR_PROJECT.cloudfunctions.net/health
   ```

## 3. AdMob Configuration
- **Debug builds** automatically use official Google test IDs (`ca-app-pub-3940256099942544/...`).
- **Release builds** read production placeholders from `local.properties` or CI secrets:
  ```properties
  ADMOB_APP_ID=YOUR_ADMOB_APP_ID
  BANNER_AD_UNIT_ID=YOUR_BANNER_ID
  INTERSTITIAL_AD_UNIT_ID=YOUR_INTERSTITIAL_ID
  REWARDED_AD_UNIT_ID=YOUR_REWARDED_ID
  ```
- Ads never show during an active prank or countdown timer.
- For monetized rewarded entitlements, configure AdMob **Server-Side Verification (SSV)** webhooks rather than trusting client-side reward callbacks alone.

## 4. Verification Test Matrix
Verify each scenario before publishing:
1. Internet connected -> Full 9-step startup succeeds and loads Home catalogue.
2. Wi-Fi disconnected -> Full-screen "Internet connection required" screen blocks access.
3. Mobile data disconnected (airplane mode) -> Blocks access; zero cached prank effects open.
4. Backend unavailable (invalid `HEALTH_CHECK_URL` or 503) -> Displays "Unable to connect to our servers" with Retry.
5. Firebase Auth failure (disable Anonymous Auth) -> Shows Auth Failure screen with Retry.
6. Storage download failure (invalid `storagePath`) -> Shows Asset Download Failure screen without crash.
7. AdMob test ads -> Banner appears strictly on Home; interstitial respects cooldown; rewarded unlocks theme.
8. Returning to app after losing connectivity -> `onResume` recheck stops active sound/effect immediately and locks UI.

## 5. Build Commands
```bash
# Run unit tests
./gradlew testDebugUnitTest

# Build Debug Test APK
./gradlew assembleDebug
# Output: app/build/outputs/apk/debug/app-debug.apk
```
