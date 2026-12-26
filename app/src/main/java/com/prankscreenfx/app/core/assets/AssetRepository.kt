package com.prankscreenfx.app.core.assets

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import com.google.firebase.storage.FirebaseStorage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

data class AssetLoadProgress(
    val storagePath: String,
    val progress: Float,
    val isDownloading: Boolean
)

/**
 * Centralized online-only AssetRepository.
 * - Downloads effect assets from Firebase Storage strictly on demand.
 * - Deduplicates concurrent downloads for the same path during a session.
 * - Keeps assets in memory ONLY (zero permanent offline storage).
 * - Clears temporary memory assets when the app session ends or goes idle.
 */
class AssetRepository(
    context: Context,
    private val storage: FirebaseStorage = FirebaseStorage.getInstance()
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val maxMemoryKb = (Runtime.getRuntime().maxMemory() / 1024L / 8L).toInt().coerceAtLeast(8192)
    private val bitmapCache = object : LruCache<String, Bitmap>(maxMemoryKb) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount / 1024
    }

    private val audioBytesCache = ConcurrentHashMap<String, ByteArray>()
    private val inFlightBitmaps = ConcurrentHashMap<String, Deferred<Bitmap>>()
    private val inFlightAudio = ConcurrentHashMap<String, Deferred<ByteArray>>()

    private val _progress = MutableStateFlow<AssetLoadProgress?>(null)
    val progress: StateFlow<AssetLoadProgress?> = _progress.asStateFlow()

    suspend fun getHttpsDownloadUrl(storagePath: String): String {
        val url = storage.reference.child(storagePath).downloadUrl.await().toString()
        require(url.startsWith("https://")) { "Asset URL must use HTTPS" }
        return url
    }

    suspend fun downloadEffectBitmap(storagePath: String): Bitmap = withContext(Dispatchers.IO) {
        bitmapCache.get(storagePath)?.let { return@withContext it }

        val deferred = inFlightBitmaps.computeIfAbsent(storagePath) {
            scope.async {
                try {
                    _progress.value = AssetLoadProgress(storagePath, 0.05f, true)
                    val ref = storage.reference.child(storagePath)
                    val bytes = ref.getBytes(MAX_IMAGE_BYTES).await()
                    _progress.value = AssetLoadProgress(storagePath, 0.85f, true)
                    val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                        ?: error("Failed to decode image asset")
                    bitmapCache.put(storagePath, bitmap)
                    _progress.value = AssetLoadProgress(storagePath, 1f, false)
                    bitmap
                } finally {
                    inFlightBitmaps.remove(storagePath)
                }
            }
        }
        deferred.await()
    }

    suspend fun downloadSoundBytes(storagePath: String): ByteArray = withContext(Dispatchers.IO) {
        audioBytesCache[storagePath]?.let { return@withContext it }

        val deferred = inFlightAudio.computeIfAbsent(storagePath) {
            scope.async {
                try {
                    _progress.value = AssetLoadProgress(storagePath, 0.1f, true)
                    val ref = storage.reference.child(storagePath)
                    val bytes = ref.getBytes(MAX_AUDIO_BYTES).await()
                    audioBytesCache[storagePath] = bytes
                    _progress.value = AssetLoadProgress(storagePath, 1f, false)
                    bytes
                } finally {
                    inFlightAudio.remove(storagePath)
                }
            }
        }
        deferred.await()
    }

    fun releaseUnusedEffect(storagePaths: List<String>) {
        storagePaths.forEach { path ->
            bitmapCache.remove(path)
            audioBytesCache.remove(path)
        }
    }

    fun clearSessionAssets() {
        inFlightBitmaps.values.forEach { it.cancel() }
        inFlightAudio.values.forEach { it.cancel() }
        inFlightBitmaps.clear()
        inFlightAudio.clear()
        bitmapCache.evictAll()
        audioBytesCache.clear()
        _progress.value = null
    }

    companion object {
        private const val MAX_IMAGE_BYTES = 12L * 1024L * 1024L // 12 MB
        private const val MAX_AUDIO_BYTES = 6L * 1024L * 1024L  // 6 MB
    }
}
