package com.prankscreenfx.app.core.ads

import android.app.Activity
import android.content.Context
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Optional Rewarded Video manager for unlocking additional visual themes.
 * IMPORTANT: For production monetized entitlements, pair with AdMob Server-Side Verification (SSV)
 * callbacks rather than trusting client-side reward claims alone.
 */
class RewardedAdManager(private val context: Context) {
    private var rewardedAd: RewardedAd? = null
    private var isLoading = false
    private var lastFailedAtMs = 0L

    private val _isReady = MutableStateFlow(false)
    val isReady: StateFlow<Boolean> = _isReady.asStateFlow()

    fun preload(enabledByConfig: Boolean, isOnline: Boolean) {
        val unitId = AdMobConfig.rewardedAdUnitId
        if (!enabledByConfig || !isOnline || isLoading || rewardedAd != null) return
        if (!AdMobConfig.isUnitIdConfigured(unitId)) return
        if (System.currentTimeMillis() - lastFailedAtMs < RETRY_BACKOFF_MS) return

        isLoading = true
        RewardedAd.load(
            context,
            unitId,
            AdRequest.Builder().build(),
            object : RewardedAdLoadCallback() {
                override fun onAdLoaded(ad: RewardedAd) {
                    rewardedAd = ad
                    isLoading = false
                    _isReady.value = true
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    rewardedAd = null
                    isLoading = false
                    _isReady.value = false
                    lastFailedAtMs = System.currentTimeMillis()
                }
            }
        )
    }

    fun showOptionalReward(
        activity: Activity,
        onRewardEarned: () -> Unit,
        onUnavailable: (String) -> Unit
    ) {
        val ad = rewardedAd
        if (ad == null) {
            onUnavailable("Rewarded video is currently unavailable. Try again shortly.")
            return
        }

        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                rewardedAd = null
                _isReady.value = false
            }

            override fun onAdFailedToShowFullScreenContent(error: AdError) {
                rewardedAd = null
                _isReady.value = false
                lastFailedAtMs = System.currentTimeMillis()
                onUnavailable(error.message)
            }
        }
        ad.show(activity) {
            onRewardEarned()
        }
    }

    companion object {
        private const val RETRY_BACKOFF_MS = 60_000L
    }
}
