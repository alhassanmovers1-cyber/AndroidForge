package com.prankscreenfx.app.ui.screens

import android.app.Activity
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.prankscreenfx.app.BuildConfig
import com.prankscreenfx.app.core.ads.ConsentManager
import com.prankscreenfx.app.core.ads.RewardedAdManager
import com.prankscreenfx.app.data.model.UserPreferences
import com.prankscreenfx.app.ui.MainUiState
import com.prankscreenfx.app.ui.theme.BrandColors

@Composable
fun SettingsScreen(
    state: MainUiState,
    consentManager: ConsentManager,
    rewardedAdManager: RewardedAdManager,
    activity: Activity,
    onUpdatePrefs: ((UserPreferences) -> UserPreferences) -> Unit,
    onBack: () -> Unit
) {
    var message by remember { mutableStateOf<String?>(null) }
    val prefs = state.preferences

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BrandColors.DeepBlack)
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
            }
            Text("Settings", style = MaterialTheme.typography.headlineMedium)
        }

        Spacer(modifier = Modifier.height(16.dp))
        SettingSwitchRow(
            title = "Sound effects",
            subtitle = "Play downloaded audio when effects trigger",
            checked = prefs.soundEnabled,
            onCheckedChange = { checked -> onUpdatePrefs { it.copy(soundEnabled = checked) } }
        )
        SettingSwitchRow(
            title = "Vibration feedback",
            subtitle = "Use device haptics on impact and sparks",
            checked = prefs.vibrationEnabled,
            onCheckedChange = { checked -> onUpdatePrefs { it.copy(vibrationEnabled = checked) } }
        )

        Spacer(modifier = Modifier.height(12.dp))
        Text("Shake sensitivity", style = MaterialTheme.typography.titleMedium)
        Slider(
            value = prefs.shakeSensitivity,
            onValueChange = { value -> onUpdatePrefs { it.copy(shakeSensitivity = value) } },
            valueRange = 0.1f..1.0f
        )

        Spacer(modifier = Modifier.height(12.dp))
        Text("Default countdown timer", style = MaterialTheme.typography.titleMedium)
        Spacer(modifier = Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(0, 3, 5, 10).forEach { seconds ->
                val selected = prefs.countdownSeconds == seconds
                Button(
                    onClick = { onUpdatePrefs { it.copy(countdownSeconds = seconds) } },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (selected) BrandColors.PrimaryPurple else BrandColors.SurfaceCard
                    )
                ) {
                    Text(if (seconds == 0) "Off" else "${seconds}s")
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))
        HorizontalDivider(color = BrandColors.SurfaceBorder)
        Spacer(modifier = Modifier.height(16.dp))

        Text("Optional Rewarded Theme", style = MaterialTheme.typography.titleMedium)
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            "Watch an optional rewarded video to unlock the Electric Neon visual theme.",
            style = MaterialTheme.typography.bodyMedium
        )
        Spacer(modifier = Modifier.height(10.dp))
        Button(
            onClick = {
                rewardedAdManager.showOptionalReward(
                    activity = activity,
                    onRewardEarned = {
                        onUpdatePrefs { current ->
                            current.copy(
                                unlockedThemes = (current.unlockedThemes + "electric_neon").distinct(),
                                selectedTheme = "electric_neon"
                            )
                        }
                        message = "Electric Neon theme unlocked."
                    },
                    onUnavailable = { err -> message = err }
                )
            },
            colors = ButtonDefaults.buttonColors(containerColor = BrandColors.ElectricBlue),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Watch Video to Unlock")
        }

        Spacer(modifier = Modifier.height(20.dp))
        HorizontalDivider(color = BrandColors.SurfaceBorder)
        Spacer(modifier = Modifier.height(16.dp))

        OutlinedButton(
            onClick = {
                consentManager.showPrivacyOptionsForm(activity) { err ->
                    message = err ?: "Privacy preferences updated."
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Privacy Settings (UMP Consent)")
        }
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedButton(
            onClick = {
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, "Check out Prank Screen FX: ${state.appConfig.playStoreUrl}")
                }
                activity.startActivity(Intent.createChooser(shareIntent, "Share Prank Screen FX"))
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Share App")
        }

        Spacer(modifier = Modifier.height(16.dp))
        Text(
            "Online-only notice: Prank Screen FX verifies live internet connectivity and server health on startup and during playback. No offline prank packs are stored on your device.",
            style = MaterialTheme.typography.bodyMedium
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            "About Prank Screen FX · Version ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
            style = MaterialTheme.typography.labelMedium
        )
        message?.let {
            Spacer(modifier = Modifier.height(12.dp))
            Text(it, style = MaterialTheme.typography.labelMedium, color = BrandColors.FireOrange)
        }
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
