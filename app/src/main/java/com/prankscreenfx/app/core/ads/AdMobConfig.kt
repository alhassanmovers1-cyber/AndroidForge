package com.prankscreenfx.app.core.ads

import com.prankscreenfx.app.BuildConfig

/**
 * Separates official Google TEST AdMob IDs from PRODUCTION placeholders.
 * Production builds read values from local.properties / CI secrets and never ship test IDs.
 */
object AdMobConfig {
    // Production placeholders documented for release builds:
    const val PRODUCTION_ADMOB_APP_ID_PLACEHOLDER = "YOUR_ADMOB_APP_ID"
    const val PRODUCTION_BANNER_PLACEHOLDER = "YOUR_BANNER_ID"
    const val PRODUCTION_INTERSTITIAL_PLACEHOLDER = "YOUR_INTERSTITIAL_ID"
    const val PRODUCTION_REWARDED_PLACEHOLDER = "YOUR_REWARDED_ID"

    // Official Google Mobile Ads TEST IDs (used exclusively during debug builds)
    private const val TEST_BANNER_ID = "ca-app-pub-3940256099942544/9214589741"
    private const val TEST_INTERSTITIAL_ID = "ca-app-pub-3940256099942544/1033173712"
    private const val TEST_REWARDED_ID = "ca-app-pub-3940256099942544/5224354917"

    val isTestMode: Boolean
        get() = BuildConfig.USE_TEST_ADS

    val bannerAdUnitId: String
        get() = if (isTestMode) TEST_BANNER_ID else BuildConfig.BANNER_AD_UNIT_ID

    val interstitialAdUnitId: String
        get() = if (isTestMode) TEST_INTERSTITIAL_ID else BuildConfig.INTERSTITIAL_AD_UNIT_ID

    val rewardedAdUnitId: String
        get() = if (isTestMode) TEST_REWARDED_ID else BuildConfig.REWARDED_AD_UNIT_ID

    fun isUnitIdConfigured(unitId: String): Boolean {
        return unitId.isNotBlank() && !unitId.startsWith("YOUR_")
    }
}
