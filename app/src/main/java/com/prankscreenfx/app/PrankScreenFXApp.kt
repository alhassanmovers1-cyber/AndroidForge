package com.prankscreenfx.app

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.appcheck.playintegrity.PlayIntegrityAppCheckProviderFactory
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.prankscreenfx.app.core.assets.AssetRepository
import com.prankscreenfx.app.core.firebase.FirebaseRepository
import com.prankscreenfx.app.core.network.NetworkManager

class PrankScreenFXApp : Application(), ImageLoaderFactory {

    lateinit var networkManager: NetworkManager
        private set
    lateinit var firebaseRepository: FirebaseRepository
        private set
    lateinit var assetRepository: AssetRepository
        private set

    override fun onCreate() {
        super.onCreate()
        FirebaseApp.initializeApp(this)
        configureAppCheck()
        disableFirestoreOfflinePersistence()

        networkManager = NetworkManager(
            context = this,
            healthCheckUrl = BuildConfig.HEALTH_CHECK_URL
        )
        firebaseRepository = FirebaseRepository()
        assetRepository = AssetRepository(this)
    }

    private fun configureAppCheck() {
        val appCheck = FirebaseAppCheck.getInstance()
        val factory = if (BuildConfig.USE_DEBUG_APP_CHECK) {
            DebugAppCheckProviderFactory.getInstance()
        } else {
            PlayIntegrityAppCheckProviderFactory.getInstance()
        }
        appCheck.installAppCheckProviderFactory(factory)
    }

    /**
     * Strict online-only policy: never serve cached offline Firestore catalogues.
     */
    private fun disableFirestoreOfflinePersistence() {
        val settings = FirebaseFirestoreSettings.Builder()
            .setLocalCacheSettings(
                com.google.firebase.firestore.MemoryCacheSettings.newBuilder().build()
            )
            .build()
        FirebaseFirestore.getInstance().firestoreSettings = settings
    }

    /**
     * Coil configured strictly for in-memory session caching — zero disk caching of prank assets.
     */
    override fun newImageLoader(): ImageLoader {
        return ImageLoader.Builder(this)
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(0.20)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .maxSizeBytes(0L)
                    .directory(cacheDir.resolve("disabled_disk_cache"))
                    .build()
            }
            .respectCacheHeaders(false)
            .crossfade(true)
            .build()
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= TRIM_MEMORY_UI_HIDDEN) {
            assetRepository.clearSessionAssets()
        }
    }
}
