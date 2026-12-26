package com.prankscreenfx.app.core.ads

import android.app.Activity
import android.content.Context
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback

/**
 * Frequency-capped Interstitial manager.
 * Rules: Never show during active prank, never interrupt countdowns, never spam requests on failure.
 */
class InterstitialAdManager(private val context: Context) {
    private var interstitialAd: InterstitialAd? = null
    private var isLoading = false
    private var lastShownAtMs = 0L
    private var lastFailedAtMs = 0L

    fun preload(enabledByConfig: Boolean, isOnline: Boolean) {
        val unitId = AdMobConfig.interstitialAdUnitId
        if (!enabledByConfig || !isOnline || isLoading || interstitialAd != null) return
        if (!AdMobConfig.isUnitIdConfigured(unitId)) return
        if (System.currentTimeMillis() - lastFailedAtMs < RETRY_BACKOFF_MS) return

        isLoading = true
        InterstitialAd.load(
            context,
            unitId,
            AdRequest.Builder().build(),
            object : InterstitialAdLoadCallback() {
                override fun onAdLoaded(ad: InterstitialAd) {
                    interstitialAd = ad
                    isLoading = false
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    interstitialAd = null
                    isLoading = false
                    lastFailedAtMs = System.currentTimeMillis()
                }
            }
        )
    }

    fun showIfEligible(
        activity: Activity,
        cooldownSeconds: Int,
        isPrankActive: Boolean,
        isCountdownActive: Boolean,
        onComplete: () -> Unit
    ) {
        if (isPrankActive || isCountdownActive) {
            onComplete()
            return
        }
        val ad = interstitialAd
        val elapsedMs = System.currentTimeMillis() - lastShownAtMs
        if (ad == null || elapsedMs < cooldownSeconds * 1000L) {
            onComplete()
            return
        }

        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                interstitialAd = null
                lastShownAtMs = System.currentTimeMillis()
                onComplete()
            }

            override fun onAdFailedToShowFullScreenContent(error: AdError) {
                interstitialAd = null
                lastFailedAtMs = System.currentTimeMillis()
                onComplete()
            }
        }
        ad.show(activity)
    }

    companion object {
        private const val RETRY_BACKOFF_MS = 60_000L
    }
}
