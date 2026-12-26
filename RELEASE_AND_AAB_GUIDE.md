# Release Build & Google Play AAB Publishing Guide

## 1. Generate a Release Keystore (Keep Secure & Backed Up)
```bash
keytool -genkey -v -keystore prankscreenfx-release.jks \
  -keyalg RSA -keysize 2048 -validity 10000 \
  -alias prankscreenfx
```
Never commit `.jks` files or passwords to Git.

## 2. Configure `local.properties` (Local or CI Secrets)
```properties
RELEASE_STORE_FILE=../prankscreenfx-release.jks
RELEASE_STORE_PASSWORD=YOUR_STORE_PASSWORD
RELEASE_KEY_ALIAS=prankscreenfx
RELEASE_KEY_PASSWORD=YOUR_KEY_PASSWORD

HEALTH_CHECK_URL=https://us-central1-YOUR_FIREBASE_PROJECT.cloudfunctions.net/health
ADMOB_APP_ID=YOUR_ADMOB_APP_ID
BANNER_AD_UNIT_ID=YOUR_BANNER_ID
INTERSTITIAL_AD_UNIT_ID=YOUR_INTERSTITIAL_ID
REWARDED_AD_UNIT_ID=YOUR_REWARDED_ID
```

## 3. Build Release APK & App Bundle (AAB)
```bash
# Signed Release APK (for sideload QA)
./gradlew assembleRelease

# Signed Google Play App Bundle (AAB)
./gradlew bundleRelease
# Output: app/build/outputs/bundle/release/app-release.aab
```

## 4. Google Play Console Checklist
- Enroll in **Play App Signing** and upload `app-release.aab`.
- Add the Play App Signing SHA-256 certificate to **Firebase Project Settings -> Android App -> App Check (Play Integrity)**.
- **Data Safety Disclosures:**
  - App interactions & crash diagnostics (Firebase / Crashlytics if enabled)
  - Device or other IDs (AdMob advertising ID & Firebase anonymous UID)
  - Data encrypted in transit: **Yes (HTTPS enforced via `network_security_config.xml`)**
  - Users can request data deletion: document anonymous session reset & contact email in privacy policy.
- Upload a **Privacy Policy URL** explaining online-only operation, Firebase Anonymous Auth, Google UMP consent, and AdMob.
- Configure **app-ads.txt** on the developer website domain linked in Play Console.
- Run **Internal Testing -> Closed Testing** track before promoting to Production.
