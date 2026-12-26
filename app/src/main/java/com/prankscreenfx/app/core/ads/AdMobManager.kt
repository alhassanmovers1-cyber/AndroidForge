package com.prankscreenfx.app.core.ads

import android.app.Activity
import android.content.Context
import com.google.android.gms.ads.MobileAds
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

/**
 * Coordinates Google Mobile Ads initialization strictly after consent requirements are satisfied.
 */
class AdMobManager(
    context: Context,
    val consentManager: ConsentManager = ConsentManager(context)
) {
    private val appContext = context.applicationContext

    private val _isInitialized = MutableStateFlow(false)
    val isInitialized: StateFlow<Boolean> = _isInitialized.asStateFlow()

    private val _lastAdError = MutableStateFlow<String?>(null)
    val lastAdError: StateFlow<String?> = _lastAdError.asStateFlow()

    val interstitialManager = InterstitialAdManager(appContext)
    val rewardedManager = RewardedAdManager(appContext)

    suspend fun initializeAfterConsent(activity: Activity) {
        if (_isInitialized.value) return
        consentManager.requestConsentAndShowFormIfRequired(activity)
            .onFailure { _lastAdError.value = it.message }

        if (!consentManager.canRequestAds) {
            return
        }

        withContext(Dispatchers.Main) {
            MobileAds.initialize(appContext) {
                _isInitialized.value = true
                _lastAdError.value = null
            }
        }
    }

    fun reportAdError(message: String) {
        _lastAdError.value = message
    }
}
