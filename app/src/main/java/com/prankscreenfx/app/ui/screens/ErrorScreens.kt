package com.prankscreenfx.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.DownloadForOffline
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material.icons.outlined.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.prankscreenfx.app.data.model.AppGateError
import com.prankscreenfx.app.ui.theme.BrandColors

/**
 * Full-screen lockout views for every mandatory online-only error condition.
 * Never blocks system navigation or emergency features.
 */
@Composable
fun ErrorGateScreen(
    error: AppGateError,
    onRetry: () -> Unit,
    onBackHome: (() -> Unit)? = null
) {
    val (icon: ImageVector, title: String, subtitle: String, showRetry: Boolean) = when (error) {
        is AppGateError.NoInternet -> Quad(
            Icons.Outlined.WifiOff,
            "Internet connection required",
            "Prank Screen FX requires an active internet connection. Offline playback and cached prank effects are disabled.",
            true
        )
        is AppGateError.BackendUnavailable -> Quad(
            Icons.Outlined.CloudOff,
            "Unable to connect to our servers",
            error.detail,
            true
        )
        is AppGateError.AuthFailure -> Quad(
            Icons.Outlined.Lock,
            "Authentication failed",
            "Could not establish a secure anonymous session. Please verify your connection and retry.",
            true
        )
        is AppGateError.AssetDownloadFailure -> Quad(
            Icons.Outlined.DownloadForOffline,
            "Unable to load ${error.effectName}",
            error.detail,
            true
        )
        is AppGateError.MaintenanceMode -> Quad(
            Icons.Outlined.Build,
            "Scheduled Maintenance",
            error.message,
            true
        )
        is AppGateError.UnsupportedVersion -> Quad(
            Icons.Outlined.SystemUpdate,
            "Update required",
            "Please update to version ${error.latestName} or newer to continue using online effects.",
            false
        )
        is AppGateError.AdLoadFailure -> Quad(
            Icons.Outlined.CloudOff,
            "Ad temporarily unavailable",
            error.detail,
            true
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BrandColors.DeepBlack)
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = BrandColors.FireOrange,
            modifier = Modifier.size(64.dp)
        )
        Spacer(modifier = Modifier.height(24.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(32.dp))
        if (showRetry) {
            Button(
                onClick = onRetry,
                colors = ButtonDefaults.buttonColors(containerColor = BrandColors.PrimaryPurple),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Text("Retry")
            }
        }
        if (onBackHome != null) {
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedButton(
                onClick = onBackHome,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Text("Back to Catalogue")
            }
        }
    }
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
