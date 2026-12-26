package com.prankscreenfx.app.ui

import android.app.Activity
import android.graphics.Bitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.prankscreenfx.app.BuildConfig
import com.prankscreenfx.app.core.ads.AdMobManager
import com.prankscreenfx.app.core.assets.AssetRepository
import com.prankscreenfx.app.core.firebase.FirebaseRepository
import com.prankscreenfx.app.core.network.ConnectivityState
import com.prankscreenfx.app.core.network.NetworkManager
import com.prankscreenfx.app.data.model.AppConfig
import com.prankscreenfx.app.data.model.AppGateError
import com.prankscreenfx.app.data.model.EffectCategory
import com.prankscreenfx.app.data.model.FeaturedContent
import com.prankscreenfx.app.data.model.PrankEffect
import com.prankscreenfx.app.data.model.SoundAsset
import com.prankscreenfx.app.data.model.StartupStep
import com.prankscreenfx.app.data.model.UserPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LoadedEffectAssets(
    val effect: PrankEffect,
    val textureBitmaps: List<Bitmap>,
    val soundBytes: ByteArray?
)

data class MainUiState(
    val startupStep: StartupStep = StartupStep.SPLASH,
    val isReady: Boolean = false,
    val gateError: AppGateError? = null,
    val connectivityState: ConnectivityState = ConnectivityState.UNKNOWN,
    val latencyMs: Long? = null,
    val userId: String? = null,
    val appConfig: AppConfig = AppConfig(),
    val categories: List<EffectCategory> = emptyList(),
    val effects: List<PrankEffect> = emptyList(),
    val featuredContent: List<FeaturedContent> = emptyList(),
    val soundAssets: Map<String, SoundAsset> = emptyMap(),
    val preferences: UserPreferences = UserPreferences(),
    val searchQuery: String = "",
    val selectedCategoryId: String = "all",
    val activeEffect: PrankEffect? = null,
    val activeAssets: LoadedEffectAssets? = null,
    val isLoadingEffectAssets: Boolean = false,
    val assetDownloadProgress: Float = 0f,
    val isCountdownActive: Boolean = false,
    val isEffectPlaying: Boolean = false,
    val statusNotice: String? = null
)

class AppViewModel(
    private val networkManager: NetworkManager,
    private val firebaseRepository: FirebaseRepository,
    private val assetRepository: AssetRepository,
    private val adMobManager: AdMobManager,
    private val onEmergencyStopAudio: () -> Unit
) : ViewModel() {

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            networkManager.connectivityState.collect { connState ->
                _uiState.update { it.copy(connectivityState = connState) }
                if (connState == ConnectivityState.NO_INTERNET && _uiState.value.isReady) {
                    enforceOfflineLockout("Internet connection required")
                }
            }
        }
        viewModelScope.launch {
            networkManager.lastLatencyMs.collect { ms ->
                _uiState.update { it.copy(latencyMs = ms) }
            }
        }
        viewModelScope.launch {
            assetRepository.progress.collect { progress ->
                if (progress != null) {
                    _uiState.update { it.copy(assetDownloadProgress = progress.progress) }
                }
            }
        }
    }

    /**
     * Exact 9-step startup sequence required by specification.
     */
    fun runStartupSequence(activity: Activity) {
        viewModelScope.launch {
            _uiState.update { it.copy(gateError = null, isReady = false, startupStep = StartupStep.SPLASH) }

            // 2. Check internet availability
            _uiState.update { it.copy(startupStep = StartupStep.CHECKING_INTERNET) }
            if (!networkManager.hasValidatedInternet()) {
                _uiState.update {
                    it.copy(gateError = AppGateError.NoInternet())
                }
                return@launch
            }

            // 3. Authenticate anonymously with Firebase
            _uiState.update { it.copy(startupStep = StartupStep.AUTHENTICATING) }
            val user = runCatching { firebaseRepository.ensureAnonymousSession() }
                .getOrElse { ex ->
                    _uiState.update {
                        it.copy(gateError = AppGateError.AuthFailure(ex.message ?: "Anonymous authentication failed"))
                    }
                    return@launch
                }
            _uiState.update { it.copy(userId = user.uid) }

            // 4. Perform HTTPS backend health check
            _uiState.update { it.copy(startupStep = StartupStep.HEALTH_CHECK) }
            val health = networkManager.verifyBackendHealth()
            if (!health.healthy) {
                val error = if (!networkManager.hasValidatedInternet()) {
                    AppGateError.NoInternet()
                } else {
                    AppGateError.BackendUnavailable(health.errorMessage ?: "Unable to connect to our servers")
                }
                _uiState.update { it.copy(gateError = error) }
                return@launch
            }

            // 5. Fetch Remote Config & server config
            _uiState.update { it.copy(startupStep = StartupStep.FETCHING_REMOTE_CONFIG) }
            val remoteConfig = runCatching { firebaseRepository.fetchRemoteConfig() }.getOrElse {
                _uiState.update {
                    it.copy(gateError = AppGateError.BackendUnavailable("Failed to fetch remote configuration"))
                }
                return@launch
            }
            val serverConfig = runCatching { firebaseRepository.fetchAppConfig() }.getOrDefault(AppConfig())
            val maintenance = runCatching { firebaseRepository.fetchMaintenanceStatus() }.getOrNull()

            if (remoteConfig.maintenanceMode || health.maintenanceMode || maintenance?.maintenanceMode == true) {
                _uiState.update {
                    it.copy(
                        gateError = AppGateError.MaintenanceMode(
                            maintenance?.message ?: "Scheduled maintenance is in progress."
                        )
                    )
                }
                return@launch
            }

            val requiredMinVersion = maxOf(
                remoteConfig.minSupportedVersionCode,
                health.minSupportedVersionCode,
                serverConfig.minSupportedVersionCode
            )
            if (BuildConfig.VERSION_CODE < requiredMinVersion) {
                _uiState.update {
                    it.copy(
                        gateError = AppGateError.UnsupportedVersion(
                            minVersionCode = requiredMinVersion,
                            latestName = serverConfig.latestVersionName
                        )
                    )
                }
                return@launch
            }

            // 6. Fetch effects catalogue from Firestore (Source.SERVER)
            _uiState.update { it.copy(startupStep = StartupStep.FETCHING_CATALOGUE) }
            val categories = runCatching { firebaseRepository.fetchCategories() }.getOrDefault(emptyList())
            val effects = runCatching { firebaseRepository.fetchEffects(remoteConfig.disabledEffectIds) }
                .getOrElse {
                    _uiState.update {
                        it.copy(gateError = AppGateError.BackendUnavailable("Failed to load online effect catalogue"))
                    }
                    return@launch
                }
            val featured = runCatching { firebaseRepository.fetchFeaturedContent() }.getOrDefault(emptyList())
            val sounds = runCatching { firebaseRepository.fetchSoundAssets() }.getOrDefault(emptyMap())
            val prefs = runCatching { firebaseRepository.fetchUserPreferences(user.uid) }.getOrDefault(UserPreferences())

            // 7. Prepare required online config assets
            _uiState.update {
                it.copy(
                    startupStep = StartupStep.PREPARING_ASSETS,
                    appConfig = serverConfig.copy(
                        bannerEnabled = remoteConfig.bannerAdsEnabled,
                        interstitialEnabled = remoteConfig.interstitialAdsEnabled,
                        interstitialCooldownSeconds = remoteConfig.interstitialCooldownSeconds,
                        rewardedThemesEnabled = remoteConfig.rewardedThemesEnabled
                    ),
                    categories = categories,
                    effects = effects,
                    featuredContent = featured,
                    soundAssets = sounds,
                    preferences = prefs
                )
            }

            // 8. Initialize AdMob strictly after UMP consent handling
            _uiState.update { it.copy(startupStep = StartupStep.INITIALIZING_ADS) }
            adMobManager.initializeAfterConsent(activity)
            adMobManager.interstitialManager.preload(
                enabledByConfig = remoteConfig.interstitialAdsEnabled,
                isOnline = true
            )
            adMobManager.rewardedManager.preload(
                enabledByConfig = remoteConfig.rewardedThemesEnabled,
                isOnline = true
            )

            // 9. Ready -> Home screen
            _uiState.update { it.copy(startupStep = StartupStep.READY, isReady = true, gateError = null) }
        }
    }

    fun recheckOnResume(activity: Activity) {
        viewModelScope.launch {
            if (!networkManager.hasValidatedInternet()) {
                enforceOfflineLockout("Internet connection required")
                return@launch
            }
            val health = networkManager.verifyBackendHealth(maxRetries = 1)
            if (!health.healthy) {
                enforceOfflineLockout("Unable to connect to our servers", backendIssue = true)
            } else if (!_uiState.value.isReady) {
                runStartupSequence(activity)
            }
        }
    }

    private fun enforceOfflineLockout(message: String, backendIssue: Boolean = false) {
        onEmergencyStopAudio()
        assetRepository.clearSessionAssets()
        _uiState.update {
            it.copy(
                activeEffect = null,
                activeAssets = null,
                isEffectPlaying = false,
                isCountdownActive = false,
                isReady = false,
                gateError = if (backendIssue) {
                    AppGateError.BackendUnavailable(message)
                } else {
                    AppGateError.NoInternet(message)
                }
            )
        }
    }

    fun openEffect(effect: PrankEffect) {
        if (!networkManager.hasValidatedInternet()) {
            enforceOfflineLockout("Internet connection required")
            return
        }
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    activeEffect = effect,
                    activeAssets = null,
                    isLoadingEffectAssets = true,
                    assetDownloadProgress = 0f,
                    gateError = null
                )
            }

            runCatching {
                val bitmaps = effect.texturePaths.map { path ->
                    assetRepository.downloadEffectBitmap(path)
                }
                val soundAsset = _uiState.value.soundAssets[effect.soundAssetId]
                val soundBytes = soundAsset?.let { assetRepository.downloadSoundBytes(it.storagePath) }
                LoadedEffectAssets(effect, bitmaps, soundBytes)
            }.onSuccess { loaded ->
                _uiState.update {
                    it.copy(activeAssets = loaded, isLoadingEffectAssets = false)
                }
            }.onFailure { ex ->
                _uiState.update {
                    it.copy(
                        isLoadingEffectAssets = false,
                        gateError = AppGateError.AssetDownloadFailure(
                            effectName = effect.name,
                            detail = ex.message ?: "Failed to download effect assets from server"
                        )
                    )
                }
            }
        }
    }

    fun closeEffect(activity: Activity) {
        onEmergencyStopAudio()
        val prevEffect = _uiState.value.activeEffect
        val wasPlaying = _uiState.value.isEffectPlaying
        val wasCountdown = _uiState.value.isCountdownActive

        prevEffect?.let { eff ->
            val paths = eff.texturePaths + listOfNotNull(_uiState.value.soundAssets[eff.soundAssetId]?.storagePath)
            assetRepository.releaseUnusedEffect(paths)
        }

        _uiState.update {
            it.copy(
                activeEffect = null,
                activeAssets = null,
                isEffectPlaying = false,
                isCountdownActive = false,
                gateError = null
            )
        }

        // Natural transition interstitial (never during active prank or countdown)
        if (!wasPlaying && !wasCountdown && _uiState.value.appConfig.interstitialEnabled) {
            adMobManager.interstitialManager.showIfEligible(
                activity = activity,
                cooldownSeconds = _uiState.value.appConfig.interstitialCooldownSeconds,
                isPrankActive = false,
                isCountdownActive = false,
                onComplete = {
                    adMobManager.interstitialManager.preload(
                        enabledByConfig = _uiState.value.appConfig.interstitialEnabled,
                        isOnline = networkManager.hasValidatedInternet()
                    )
                }
            )
        }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun selectCategory(categoryId: String) {
        _uiState.update { it.copy(selectedCategoryId = categoryId) }
    }

    fun setCountdownActive(active: Boolean) {
        _uiState.update { it.copy(isCountdownActive = active) }
    }

    fun setEffectPlaying(playing: Boolean) {
        _uiState.update { it.copy(isEffectPlaying = playing) }
    }

    fun toggleFavorite(effectId: String) {
        updatePreferences { prefs ->
            val next = if (prefs.favoriteEffectIds.contains(effectId)) {
                prefs.favoriteEffectIds - effectId
            } else {
                prefs.favoriteEffectIds + effectId
            }
            prefs.copy(favoriteEffectIds = next)
        }
    }

    fun updatePreferences(transform: (UserPreferences) -> UserPreferences) {
        val next = transform(_uiState.value.preferences)
        _uiState.update { it.copy(preferences = next) }
        val uid = _uiState.value.userId ?: return
        viewModelScope.launch {
            runCatching { firebaseRepository.saveUserPreferences(uid, next) }
        }
    }

    fun clearSession() {
        onEmergencyStopAudio()
        assetRepository.clearSessionAssets()
    }
}
