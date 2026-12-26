package com.prankscreenfx.app.core.firebase

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Source
import com.google.firebase.remoteconfig.FirebaseRemoteConfig
import com.google.firebase.remoteconfig.FirebaseRemoteConfigSettings
import com.prankscreenfx.app.data.model.AppConfig
import com.prankscreenfx.app.data.model.EffectCategory
import com.prankscreenfx.app.data.model.FeaturedContent
import com.prankscreenfx.app.data.model.MaintenanceStatus
import com.prankscreenfx.app.data.model.PrankEffect
import com.prankscreenfx.app.data.model.SoundAsset
import com.prankscreenfx.app.data.model.UserPreferences
import kotlinx.coroutines.tasks.await

/**
 * Handles Firebase Anonymous Auth, strict Source.SERVER Firestore reads,
 * and Remote Config synchronization.
 */
class FirebaseRepository(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance(),
    private val remoteConfig: FirebaseRemoteConfig = FirebaseRemoteConfig.getInstance()
) {
    init {
        val configSettings = FirebaseRemoteConfigSettings.Builder()
            .setMinimumFetchIntervalInSeconds(300L)
            .build()
        remoteConfig.setConfigSettingsAsync(configSettings)
        remoteConfig.setDefaultsAsync(
            mapOf(
                KEY_MAINTENANCE_MODE to false,
                KEY_MIN_VERSION_CODE to 1L,
                KEY_DISABLED_EFFECT_IDS to "",
                KEY_FEATURED_EFFECT_IDS to "broken_glass,fire_screen,electric_screen",
                KEY_BANNER_ADS_ENABLED to true,
                KEY_INTERSTITIAL_ADS_ENABLED to true,
                KEY_INTERSTITIAL_COOLDOWN_SEC to 90L,
                KEY_REWARDED_THEMES_ENABLED to true
            )
        )
    }

    suspend fun ensureAnonymousSession(): FirebaseUser {
        val existing = auth.currentUser
        if (existing != null) {
            // Verify token is still valid and not expired/revoked
            runCatching { existing.getIdToken(true).await() }.getOrElse {
                auth.signOut()
            }
        }
        val activeUser = auth.currentUser
        if (activeUser != null) return activeUser

        val result = auth.signInAnonymously().await()
        return result.user ?: error("Anonymous authentication returned null user")
    }

    suspend fun fetchRemoteConfig(): RemoteConfigSnapshot {
        remoteConfig.fetchAndActivate().await()
        val disabled = remoteConfig.getString(KEY_DISABLED_EFFECT_IDS)
            .split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toSet()

        val featured = remoteConfig.getString(KEY_FEATURED_EFFECT_IDS)
            .split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toSet()

        return RemoteConfigSnapshot(
            maintenanceMode = remoteConfig.getBoolean(KEY_MAINTENANCE_MODE),
            minSupportedVersionCode = remoteConfig.getLong(KEY_MIN_VERSION_CODE).toInt(),
            disabledEffectIds = disabled,
            featuredEffectIds = featured,
            bannerAdsEnabled = remoteConfig.getBoolean(KEY_BANNER_ADS_ENABLED),
            interstitialAdsEnabled = remoteConfig.getBoolean(KEY_INTERSTITIAL_ADS_ENABLED),
            interstitialCooldownSeconds = remoteConfig.getLong(KEY_INTERSTITIAL_COOLDOWN_SEC).toInt(),
            rewardedThemesEnabled = remoteConfig.getBoolean(KEY_REWARDED_THEMES_ENABLED)
        )
    }

    suspend fun fetchAppConfig(): AppConfig {
        val doc = firestore.collection("app_config").document("global").get(Source.SERVER).await()
        return doc.toObject(AppConfig::class.java) ?: AppConfig()
    }

    suspend fun fetchMaintenanceStatus(): MaintenanceStatus {
        val doc = firestore.collection("maintenance_status").document("current").get(Source.SERVER).await()
        return doc.toObject(MaintenanceStatus::class.java) ?: MaintenanceStatus()
    }

    suspend fun fetchCategories(): List<EffectCategory> {
        val snapshot = firestore.collection("effect_categories")
            .whereEqualTo("enabled", true)
            .orderBy("sortOrder")
            .get(Source.SERVER)
            .await()
        return snapshot.toObjects(EffectCategory::class.java)
    }

    suspend fun fetchEffects(disabledIds: Set<String>): List<PrankEffect> {
        val snapshot = firestore.collection("effects")
            .whereEqualTo("enabled", true)
            .orderBy("sortOrder")
            .get(Source.SERVER)
            .await()
        return snapshot.toObjects(PrankEffect::class.java)
            .filterNot { disabledIds.contains(it.id) }
    }

    suspend fun fetchFeaturedContent(): List<FeaturedContent> {
        val snapshot = firestore.collection("featured_content")
            .whereEqualTo("active", true)
            .get(Source.SERVER)
            .await()
        return snapshot.toObjects(FeaturedContent::class.java)
    }

    suspend fun fetchSoundAssets(): Map<String, SoundAsset> {
        val snapshot = firestore.collection("sound_assets")
            .get(Source.SERVER)
            .await()
        return snapshot.toObjects(SoundAsset::class.java).associateBy { it.id }
    }

    suspend fun fetchUserPreferences(uid: String): UserPreferences {
        val doc = firestore.collection("user_preferences").document(uid).get(Source.SERVER).await()
        return doc.toObject(UserPreferences::class.java) ?: UserPreferences()
    }

    suspend fun saveUserPreferences(uid: String, prefs: UserPreferences) {
        firestore.collection("user_preferences")
            .document(uid)
            .set(prefs)
            .await()
    }

    data class RemoteConfigSnapshot(
        val maintenanceMode: Boolean,
        val minSupportedVersionCode: Int,
        val disabledEffectIds: Set<String>,
        val featuredEffectIds: Set<String>,
        val bannerAdsEnabled: Boolean,
        val interstitialAdsEnabled: Boolean,
        val interstitialCooldownSeconds: Int,
        val rewardedThemesEnabled: Boolean
    )

    companion object {
        private const val KEY_MAINTENANCE_MODE = "maintenance_mode"
        private const val KEY_MIN_VERSION_CODE = "min_supported_version_code"
        private const val KEY_DISABLED_EFFECT_IDS = "disabled_effect_ids"
        private const val KEY_FEATURED_EFFECT_IDS = "featured_effect_ids"
        private const val KEY_BANNER_ADS_ENABLED = "banner_ads_enabled"
        private const val KEY_INTERSTITIAL_ADS_ENABLED = "interstitial_ads_enabled"
        private const val KEY_INTERSTITIAL_COOLDOWN_SEC = "interstitial_cooldown_sec"
        private const val KEY_REWARDED_THEMES_ENABLED = "rewarded_themes_enabled"
    }
}
