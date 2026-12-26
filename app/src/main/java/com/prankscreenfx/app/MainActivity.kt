package com.prankscreenfx.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.prankscreenfx.app.core.ads.AdMobManager
import com.prankscreenfx.app.core.audio.SoundPlayer
import com.prankscreenfx.app.core.haptics.HapticHelper
import com.prankscreenfx.app.data.model.AppGateError
import com.prankscreenfx.app.ui.AppViewModel
import com.prankscreenfx.app.ui.screens.EffectPlayerScreen
import com.prankscreenfx.app.ui.screens.ErrorGateScreen
import com.prankscreenfx.app.ui.screens.HomeScreen
import com.prankscreenfx.app.ui.screens.SettingsScreen
import com.prankscreenfx.app.ui.screens.SplashScreen
import com.prankscreenfx.app.ui.theme.PrankScreenFXTheme

class MainActivity : ComponentActivity() {

    private lateinit var viewModel: AppViewModel
    private lateinit var adMobManager: AdMobManager
    private lateinit var soundPlayer: SoundPlayer
    private lateinit var hapticHelper: HapticHelper

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val app = application as PrankScreenFXApp
        soundPlayer = SoundPlayer(this)
        hapticHelper = HapticHelper(this)
        adMobManager = AdMobManager(this)
        viewModel = AppViewModel(
            networkManager = app.networkManager,
            firebaseRepository = app.firebaseRepository,
            assetRepository = app.assetRepository,
            adMobManager = adMobManager,
            onEmergencyStopAudio = { soundPlayer.stop() }
        )

        app.networkManager.startMonitoring { isOnline ->
            if (!isOnline) {
                runOnUiThread { soundPlayer.stop() }
            }
        }
        viewModel.runStartupSequence(this)

        setContent {
            PrankScreenFXTheme {
                val state by viewModel.uiState.collectAsStateWithLifecycle()
                val navController = rememberNavController()

                val gateError = state.gateError
                if (gateError != null) {
                    ErrorGateScreen(
                        error = gateError,
                        onRetry = {
                            if (gateError is AppGateError.AssetDownloadFailure && state.activeEffect != null) {
                                viewModel.openEffect(state.activeEffect!!)
                            } else {
                                viewModel.runStartupSequence(this@MainActivity)
                            }
                        },
                        onBackHome = if (gateError is AppGateError.AssetDownloadFailure) {
                            { viewModel.closeEffect(this@MainActivity) }
                        } else null
                    )
                } else if (!state.isReady) {
                    SplashScreen(currentStep = state.startupStep)
                } else if (state.activeEffect != null) {
                    EffectPlayerScreen(
                        effect = state.activeEffect!!,
                        assets = state.activeAssets,
                        isLoading = state.isLoadingEffectAssets,
                        downloadProgress = state.assetDownloadProgress,
                        preferences = state.preferences,
                        soundPlayer = soundPlayer,
                        hapticHelper = hapticHelper,
                        onPlaybackStateChanged = { viewModel.setEffectPlaying(it) },
                        onCountdownStateChanged = { viewModel.setCountdownActive(it) },
                        onUpdatePrefs = { viewModel.updatePreferences(it) },
                        onExit = { viewModel.closeEffect(this@MainActivity) }
                    )
                } else {
                    NavHost(navController = navController, startDestination = "home") {
                        composable("home") {
                            HomeScreen(
                                state = state,
                                canRequestAds = adMobManager.consentManager.canRequestAds,
                                onSearchChange = viewModel::updateSearchQuery,
                                onSelectCategory = viewModel::selectCategory,
                                onToggleFavorite = viewModel::toggleFavorite,
                                onSelectEffect = { viewModel.openEffect(it) },
                                onOpenSettings = { navController.navigate("settings") },
                                onAdLoadFailed = { adMobManager.reportAdError(it) }
                            )
                        }
                        composable("settings") {
                            SettingsScreen(
                                state = state,
                                consentManager = adMobManager.consentManager,
                                rewardedAdManager = adMobManager.rewardedManager,
                                activity = this@MainActivity,
                                onUpdatePrefs = viewModel::updatePreferences,
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.recheckOnResume(this)
    }

    override fun onDestroy() {
        val app = application as PrankScreenFXApp
        app.networkManager.stopMonitoring()
        viewModel.clearSession()
        super.onDestroy()
    }
}
