package com.prankscreenfx.app.core.ads

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.LoadAdError

/**
 * Displays a banner ad strictly on the Home screen when online, consented, and enabled by Remote Config.
 * Never rendered during an active prank or countdown.
 */
@Composable
fun HomeBannerAd(
    isOnline: Boolean,
    enabledByConfig: Boolean,
    canRequestAds: Boolean,
    onLoadFailed: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val unitId = AdMobConfig.bannerAdUnitId
    if (!isOnline || !enabledByConfig || !canRequestAds || !AdMobConfig.isUnitIdConfigured(unitId)) {
        return
    }

    val context = LocalContext.current
    val adView = remember(unitId) {
        AdView(context).apply {
            setAdSize(AdSize.BANNER)
            adUnitId = unitId
            adListener = object : AdListener() {
                override fun onAdFailedToLoad(error: LoadAdError) {
                    onLoadFailed(error.message)
                }
            }
        }
    }

    DisposableEffect(adView) {
        adView.loadAd(AdRequest.Builder().build())
        onDispose { adView.destroy() }
    }

    AndroidView(
        factory = { adView },
        modifier = modifier.fillMaxWidth()
    )
}
