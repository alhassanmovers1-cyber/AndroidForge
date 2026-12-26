package com.prankscreenfx.app.core.network

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import com.prankscreenfx.app.data.model.BackendHealthResponse
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit
import kotlin.math.min
import kotlin.math.pow

enum class ConnectivityState {
    UNKNOWN,
    ONLINE,
    NO_INTERNET,
    BACKEND_UNAVAILABLE
}

/**
 * Centralized NetworkManager enforcing strict online-only operation.
 * Verifies actual validated internet access (NET_CAPABILITY_VALIDATED)
 * AND performs a live HTTPS backend health check with exponential backoff.
 */
class NetworkManager(
    context: Context,
    private val healthCheckUrl: String,
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(6, TimeUnit.SECONDS)
        .readTimeout(6, TimeUnit.SECONDS)
        .callTimeout(10, TimeUnit.SECONDS)
        .retryOnConnectionFailure(false)
        .build()
) {
    private val connectivityManager =
        context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

    private val _connectivityState = MutableStateFlow(ConnectivityState.UNKNOWN)
    val connectivityState: StateFlow<ConnectivityState> = _connectivityState.asStateFlow()

    private val _lastLatencyMs = MutableStateFlow<Long?>(null)
    val lastLatencyMs: StateFlow<Long?> = _lastLatencyMs.asStateFlow()

    private var networkCallback: ConnectivityManager.NetworkCallback? = null

    fun startMonitoring(onConnectionChanged: (Boolean) -> Unit) {
        stopMonitoring()
        val request = NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .addCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
            .build()

        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                if (hasValidatedInternet()) {
                    _connectivityState.value = ConnectivityState.ONLINE
                    onConnectionChanged(true)
                }
            }

            override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) {
                val validated = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                    caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
                _connectivityState.value = if (validated) {
                    ConnectivityState.ONLINE
                } else {
                    ConnectivityState.NO_INTERNET
                }
                onConnectionChanged(validated)
            }

            override fun onLost(network: Network) {
                if (!hasValidatedInternet()) {
                    _connectivityState.value = ConnectivityState.NO_INTERNET
                    _lastLatencyMs.value = null
                    onConnectionChanged(false)
                }
            }
        }
        networkCallback = callback
        connectivityManager.registerNetworkCallback(request, callback)
    }

    fun stopMonitoring() {
        networkCallback?.let {
            runCatching { connectivityManager.unregisterNetworkCallback(it) }
        }
        networkCallback = null
    }

    /**
     * Checks actual validated internet access, NOT merely Wi-Fi or mobile radio attachment.
     */
    fun hasValidatedInternet(): Boolean {
        val activeNetwork = connectivityManager.activeNetwork ?: return false
        val caps = connectivityManager.getNetworkCapabilities(activeNetwork) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }

    /**
     * Executes HTTPS-only backend health check with controlled exponential backoff.
     */
    suspend fun verifyBackendHealth(
        maxRetries: Int = 3,
        initialBackoffMs: Long = 500L,
        maxBackoffMs: Long = 4000L
    ): BackendHealthResponse = withContext(Dispatchers.IO) {
        if (!healthCheckUrl.startsWith("https://")) {
            _connectivityState.value = ConnectivityState.BACKEND_UNAVAILABLE
            return@withContext BackendHealthResponse(
                healthy = false,
                errorMessage = "Insecure health check URL blocked (HTTPS required)."
            )
        }

        if (!hasValidatedInternet()) {
            _connectivityState.value = ConnectivityState.NO_INTERNET
            return@withContext BackendHealthResponse(
                healthy = false,
                errorMessage = "Internet connection required"
            )
        }

        var lastError = "Unable to connect to our servers"
        repeat(maxRetries) { attempt ->
            val startedAt = System.currentTimeMillis()
            try {
                val request = Request.Builder()
                    .url(healthCheckUrl)
                    .header("Accept", "application/json")
                    .header("Cache-Control", "no-store")
                    .get()
                    .build()

                httpClient.newCall(request).execute().use { response ->
                    val latency = System.currentTimeMillis() - startedAt
                    if (response.isSuccessful) {
                        val body = response.body?.string().orEmpty()
                        val json = JSONObject(body)
                        val isOk = json.optString("status") == "ok"
                        val maintenance = json.optBoolean("maintenanceMode", false)
                        val minVersion = json.optInt("minSupportedVersionCode", 1)
                        val serverTime = json.optLong("timestamp", System.currentTimeMillis())

                        _lastLatencyMs.value = latency
                        _connectivityState.value = if (isOk) {
                            ConnectivityState.ONLINE
                        } else {
                            ConnectivityState.BACKEND_UNAVAILABLE
                        }
                        return@withContext BackendHealthResponse(
                            healthy = isOk,
                            maintenanceMode = maintenance,
                            minSupportedVersionCode = minVersion,
                            serverTimestamp = serverTime,
                            latencyMs = latency,
                            errorMessage = if (isOk) null else "Server reported unhealthy status"
                        )
                    } else {
                        lastError = "Unable to connect to our servers (HTTP ${response.code})"
                    }
                }
            } catch (ex: Exception) {
                lastError = "Unable to connect to our servers"
            }

            if (attempt < maxRetries - 1) {
                val delayMs = calculateBackoffMs(attempt, initialBackoffMs, maxBackoffMs)
                delay(delayMs)
            }
        }

        _connectivityState.value = if (hasValidatedInternet()) {
            ConnectivityState.BACKEND_UNAVAILABLE
        } else {
            ConnectivityState.NO_INTERNET
        }
        BackendHealthResponse(healthy = false, errorMessage = lastError)
    }

    companion object {
        fun calculateBackoffMs(
            attemptIndex: Int,
            initialMs: Long = 500L,
            maxMs: Long = 4000L
        ): Long {
            val exp = initialMs * 2.0.pow(attemptIndex.toDouble())
            return min(exp.toLong(), maxMs)
        }
    }
}
