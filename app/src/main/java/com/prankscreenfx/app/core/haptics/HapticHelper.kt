package com.prankscreenfx.app.core.haptics

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

class HapticHelper(context: Context) {
    private val vibrator: Vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
        manager.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
    }

    fun triggerImpact(enabled: Boolean, intensity: Int = 2) {
        if (!enabled || !vibrator.hasVibrator()) return
        val amplitude = when (intensity.coerceIn(1, 3)) {
            1 -> 95
            2 -> 185
            else -> 255
        }
        val durationMs = when (intensity.coerceIn(1, 3)) {
            1 -> 55L
            2 -> 110L
            else -> 180L
        }
        runCatching {
            vibrator.vibrate(VibrationEffect.createOneShot(durationMs, amplitude))
        }
    }

    fun triggerElectricBuzz(enabled: Boolean) {
        if (!enabled || !vibrator.hasVibrator()) return
        val pattern = longArrayOf(0, 40, 25, 65, 25, 45)
        val amplitudes = intArrayOf(0, 180, 0, 240, 0, 160)
        runCatching {
            vibrator.vibrate(VibrationEffect.createWaveform(pattern, amplitudes, -1))
        }
    }
}
