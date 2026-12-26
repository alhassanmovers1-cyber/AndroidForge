package com.prankscreenfx.app.data.model

import androidx.annotation.Keep

enum class EffectType(val id: String, val displayName: String, val categoryId: String) {
    BROKEN_GLASS("broken_glass", "Broken Glass", "glass"),
    CRACK_SCREEN("crack_screen", "Crack Screen", "glass"),
    FIRE_SCREEN("fire_screen", "Fire Screen", "elemental"),
    ELECTRIC_SCREEN("electric_screen", "Electric Screen", "energy"),
    LIGHTNING("lightning", "Lightning", "energy"),
    IMPACT_SCREEN("impact_screen", "Impact Screen", "glass"),
    SCRATCH_SCREEN("scratch_screen", "Scratch Screen", "surface"),
    WATER_SCREEN("water_screen", "Water Screen", "elemental"),
    RANDOM_PRANK("random_prank", "Random Prank", "surprise");

    companion object {
        fun fromId(id: String): EffectType = entries.firstOrNull { it.id == id } ?: BROKEN_GLASS
    }
}

@Keep
data class EffectCategory(
    val id: String = "",
    val name: String = "",
    val sortOrder: Int = 0,
    val enabled: Boolean = true
)

@Keep
data class SoundAsset(
    val id: String = "",
    val effectId: String = "",
    val storagePath: String = "",
    val durationMs: Long = 0L,
    val mimeType: String = "audio/mpeg"
)

@Keep
data class PrankEffect(
    val id: String = "",
    val name: String = "",
    val subtitle: String = "",
    val categoryId: String = "",
    val description: String = "",
    val thumbnailPath: String = "",
    val texturePaths: List<String> = emptyList(),
    val soundAssetId: String = "",
    val animationStyle: String = "default",
    val styles: List<String> = listOf("Classic", "Intense", "Extreme"),
    val intensityLevels: Int = 3,
    val supportsShake: Boolean = true,
    val supportsTouch: Boolean = true,
    val supportsCountdown: Boolean = true,
    val featured: Boolean = false,
    val rewardUnlockedTheme: String = "",
    val enabled: Boolean = true,
    val sortOrder: Int = 0
)

@Keep
data class FeaturedContent(
    val id: String = "",
    val effectId: String = "",
    val headline: String = "",
    val ctaLabel: String = "Try Effect",
    val bannerPath: String = "",
    val active: Boolean = true
)

@Keep
data class MaintenanceStatus(
    val maintenanceMode: Boolean = false,
    val message: String = "Scheduled backend upgrade in progress. Please check back soon.",
    val estimatedReturnUtc: String = ""
)

@Keep
data class AppConfig(
    val minSupportedVersionCode: Int = 1,
    val latestVersionName: String = "1.0.0",
    val bannerEnabled: Boolean = true,
    val interstitialEnabled: Boolean = true,
    val interstitialCooldownSeconds: Int = 90,
    val rewardedThemesEnabled: Boolean = true,
    val privacyPolicyUrl: String = "https://prankscreenfx.app/privacy",
    val playStoreUrl: String = "https://play.google.com/store/apps/details?id=com.prankscreenfx.app"
)

@Keep
data class UserPreferences(
    val soundEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val shakeSensitivity: Float = 0.65f,
    val countdownSeconds: Int = 3,
    val favoriteEffectIds: List<String> = emptyList(),
    val selectedTheme: String = "obsidian_purple",
    val unlockedThemes: List<String> = listOf("obsidian_purple")
)

data class BackendHealthResponse(
    val healthy: Boolean,
    val maintenanceMode: Boolean = false,
    val minSupportedVersionCode: Int = 1,
    val serverTimestamp: Long = 0L,
    val latencyMs: Long = 0L,
    val errorMessage: String? = null
)

enum class StartupStep(val label: String, val index: Int) {
    SPLASH("Starting Prank Screen FX", 1),
    CHECKING_INTERNET("Verifying internet connectivity", 2),
    AUTHENTICATING("Establishing anonymous session", 3),
    HEALTH_CHECK("Verifying backend server health", 4),
    FETCHING_REMOTE_CONFIG("Loading remote configuration", 5),
    FETCHING_CATALOGUE("Loading online effect catalogue", 6),
    PREPARING_ASSETS("Preparing required online assets", 7),
    INITIALIZING_ADS("Handling privacy consent & ads", 8),
    READY("Ready", 9)
}

sealed interface AppGateError {
    data class NoInternet(val detail: String = "Internet connection required") : AppGateError
    data class BackendUnavailable(val detail: String = "Unable to connect to our servers") : AppGateError
    data class AuthFailure(val detail: String = "Anonymous authentication failed") : AppGateError
    data class AssetDownloadFailure(val effectName: String, val detail: String) : AppGateError
    data class MaintenanceMode(val message: String) : AppGateError
    data class UnsupportedVersion(val minVersionCode: Int, val latestName: String) : AppGateError
    data class AdLoadFailure(val detail: String) : AppGateError
}
