package com.prankscreenfx.app.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Replay
import androidx.compose.material.icons.outlined.VolumeOff
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.prankscreenfx.app.core.audio.SoundPlayer
import com.prankscreenfx.app.core.haptics.HapticHelper
import com.prankscreenfx.app.core.sensors.ShakeDetector
import com.prankscreenfx.app.data.model.EffectType
import com.prankscreenfx.app.data.model.PrankEffect
import com.prankscreenfx.app.data.model.UserPreferences
import com.prankscreenfx.app.ui.LoadedEffectAssets
import com.prankscreenfx.app.ui.theme.BrandColors
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Interactive full-screen Effect Player rendering live Canvas physics plus downloaded Firebase Storage textures & audio.
 * Supports Broken Glass, Crack Screen, Fire Screen, Electric Screen, Lightning, Impact Screen, Scratch Screen, Water Screen, and Random Prank.
 */
@Composable
fun EffectPlayerScreen(
    effect: PrankEffect,
    assets: LoadedEffectAssets?,
    isLoading: Boolean,
    downloadProgress: Float,
    preferences: UserPreferences,
    soundPlayer: SoundPlayer,
    hapticHelper: HapticHelper,
    onPlaybackStateChanged: (Boolean) -> Unit,
    onCountdownStateChanged: (Boolean) -> Unit,
    onUpdatePrefs: ((UserPreferences) -> UserPreferences) -> Unit,
    onExit: () -> Unit
) {
    val context = LocalContext.current
    var activeType by remember(effect.id) {
        val raw = EffectType.fromId(effect.id)
        mutableStateOf(
            if (raw == EffectType.RANDOM_PRANK) {
                EffectType.entries.filter { it != EffectType.RANDOM_PRANK }.random()
            } else raw
        )
    }
    var triggerCount by remember { mutableIntStateOf(0) }
    var intensity by remember { mutableIntStateOf(2) }
    var countdownRemaining by remember { mutableIntStateOf(0) }
    var isArmed by remember { mutableStateOf(true) }
    var tick by remember { mutableIntStateOf(0) }
    val impactPoints = remember { mutableStateListOf<Offset>() }
    val scratchTrail = remember { mutableStateListOf<Offset>() }

    fun fireEffect(point: Offset? = null) {
        if (isLoading || assets == null) return
        val origin = point ?: Offset(Random.nextFloat(), Random.nextFloat())
        impactPoints.add(origin)
        triggerCount += 1
        onPlaybackStateChanged(true)

        if (preferences.soundEnabled && assets.soundBytes != null) {
            soundPlayer.playBytes(
                assets.soundBytes,
                loop = activeType == EffectType.FIRE_SCREEN
            )
        }
        if (activeType == EffectType.ELECTRIC_SCREEN || activeType == EffectType.LIGHTNING) {
            hapticHelper.triggerElectricBuzz(preferences.vibrationEnabled)
        } else {
            hapticHelper.triggerImpact(preferences.vibrationEnabled, intensity)
        }
    }

    // Countdown loop (no ads may interrupt countdown)
    LaunchedEffect(countdownRemaining) {
        if (countdownRemaining > 0) {
            onCountdownStateChanged(true)
            delay(1000L)
            countdownRemaining -= 1
            if (countdownRemaining == 0) {
                onCountdownStateChanged(false)
                fireEffect(Offset(0.5f, 0.5f))
            }
        }
    }

    // Animation ticker for live fire, electric arcs, lightning flashes, and water droplets
    LaunchedEffect(triggerCount, activeType) {
        if (triggerCount > 0) {
            while (true) {
                delay(33L)
                tick += 1
            }
        }
    }

    // Accelerometer shake activation (no extra permissions)
    DisposableEffect(isArmed, preferences.shakeSensitivity) {
        val detector = ShakeDetector(
            context = context,
            sensitivity = { preferences.shakeSensitivity },
            onShake = {
                if (isArmed && countdownRemaining == 0) {
                    fireEffect()
                }
            }
        )
        detector.start()
        onDispose {
            detector.stop()
            soundPlayer.stop()
            onPlaybackStateChanged(false)
            onCountdownStateChanged(false)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BrandColors.DeepBlack)
            .pointerInput(isLoading, activeType) {
                if (activeType == EffectType.SCRATCH_SCREEN) {
                    detectDragGestures { change, _ ->
                        val norm = Offset(change.position.x / size.width, change.position.y / size.height)
                        scratchTrail.add(norm)
                        if (scratchTrail.size == 1) fireEffect(norm)
                    }
                } else {
                    detectTapGestures { pos ->
                        val norm = Offset(pos.x / size.width, pos.y / size.height)
                        fireEffect(norm)
                    }
                }
            }
    ) {
        if (isLoading) {
            Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                CircularProgressIndicator(
                    progress = { downloadProgress.coerceIn(0.05f, 1f) },
                    color = BrandColors.PrimaryPurple
                )
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "Downloading ${effect.name} (${(downloadProgress * 100).toInt()}%)",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        } else {
            // Render downloaded Firebase texture if present + procedural animated Compose Canvas overlay
            Canvas(modifier = Modifier.fillMaxSize()) {
                val frame = tick
                assets?.textureBitmaps?.firstOrNull()?.let { bmp ->
                    if (triggerCount > 0) {
                        drawImage(bmp.asImageBitmap(), alpha = 0.35f)
                    }
                }

                when (activeType) {
                    EffectType.BROKEN_GLASS, EffectType.CRACK_SCREEN, EffectType.IMPACT_SCREEN -> {
                        impactPoints.forEachIndexed { idx, norm ->
                            val cx = norm.x * size.width
                            val cy = norm.y * size.height
                            val spokes = (6 + intensity * 4)
                            val rand = Random(idx * 97 + activeType.ordinal)
                            repeat(spokes) { s ->
                                val angle = (s.toDouble() / spokes) * Math.PI * 2.0 + rand.nextDouble(-0.2, 0.2)
                                val path = Path().apply {
                                    moveTo(cx, cy)
                                    var px = cx
                                    var py = cy
                                    repeat(5) { step ->
                                        val len = (size.minDimension * 0.08f) * (1f + rand.nextFloat() * 0.5f)
                                        val jitter = rand.nextDouble(-0.25, 0.25)
                                        px += (cos(angle + jitter) * len).toFloat()
                                        py += (sin(angle + jitter) * len).toFloat()
                                        lineTo(px, py)
                                    }
                                }
                                drawPath(path, Color.White.copy(alpha = 0.9f), style = Stroke(width = 2.5f))
                            }
                            drawCircle(Color.White.copy(alpha = 0.35f), radius = 26f * intensity, center = Offset(cx, cy), style = Stroke(width = 2f))
                        }
                    }
                    EffectType.FIRE_SCREEN -> if (triggerCount > 0) {
                        val rand = Random(frame)
                        repeat(38 * intensity) {
                            val x = rand.nextFloat() * size.width
                            val y = size.height - rand.nextFloat() * size.height * 0.72f
                            val radius = 14f + rand.nextFloat() * 44f
                            val color = if (rand.nextBoolean()) BrandColors.FireOrange.copy(alpha = 0.55f) else Color(0xFFFFD166).copy(alpha = 0.45f)
                            drawCircle(color = color, radius = radius, center = Offset(x, y))
                        }
                    }
                    EffectType.ELECTRIC_SCREEN, EffectType.LIGHTNING -> if (triggerCount > 0) {
                        val rand = Random(frame / 2)
                        repeat(3 + intensity) {
                            val path = Path().apply {
                                var x = rand.nextFloat() * size.width
                                var y = 0f
                                moveTo(x, y)
                                while (y < size.height) {
                                    x += (rand.nextFloat() - 0.5f) * 140f
                                    y += 45f + rand.nextFloat() * 70f
                                    lineTo(x, y)
                                }
                            }
                            drawPath(path, BrandColors.ElectricBlue.copy(alpha = 0.95f), style = Stroke(width = 4f))
                            drawPath(path, Color.White.copy(alpha = 0.85f), style = Stroke(width = 1.6f))
                        }
                    }
                    EffectType.WATER_SCREEN -> if (triggerCount > 0) {
                        val rand = Random(42)
                        repeat(65 * intensity) { i ->
                            val x = rand.nextFloat() * size.width
                            val baseY = rand.nextFloat() * size.height
                            val y = (baseY + frame * (1.2f + (i % 5) * 0.45f)) % size.height
                            val r = 5f + rand.nextFloat() * 14f
                            drawCircle(BrandColors.ElectricBlue.copy(alpha = 0.45f), r, Offset(x, y))
                            drawCircle(Color.White.copy(alpha = 0.75f), r * 0.25f, Offset(x - r * 0.28f, y - r * 0.28f))
                        }
                    }
                    EffectType.SCRATCH_SCREEN -> {
                        if (scratchTrail.size > 1) {
                            val path = Path().apply {
                                val first = scratchTrail.first()
                                moveTo(first.x * size.width, first.y * size.height)
                                scratchTrail.drop(1).forEach { pt ->
                                    lineTo(pt.x * size.width, pt.y * size.height)
                                }
                            }
                            drawPath(path, Color.White.copy(alpha = 0.88f), style = Stroke(width = 4f))
                        }
                    }
                    EffectType.RANDOM_PRANK -> Unit
                }
            }

            if (countdownRemaining > 0) {
                Text(
                    text = countdownRemaining.toString(),
                    style = MaterialTheme.typography.displaySmall,
                    color = BrandColors.FireOrange,
                    modifier = Modifier.align(Alignment.Center)
                )
            } else if (triggerCount == 0) {
                Text(
                    text = if (activeType == EffectType.SCRATCH_SCREEN) {
                        "Drag across the screen to scratch"
                    } else {
                        "Tap anywhere or shake phone to trigger ${effect.name}"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = BrandColors.TextMuted,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 32.dp)
                )
            }
        }

        // Top controls
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .padding(horizontal = 12.dp, vertical = 20.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onExit) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back", tint = Color.White)
            }
            Text(effect.name, style = MaterialTheme.typography.titleMedium)
            Row {
                IconButton(onClick = { onUpdatePrefs { it.copy(soundEnabled = !it.soundEnabled) } }) {
                    Icon(
                        if (preferences.soundEnabled) Icons.Outlined.VolumeUp else Icons.Outlined.VolumeOff,
                        contentDescription = "Toggle sound",
                        tint = Color.White
                    )
                }
                IconButton(onClick = {
                    impactPoints.clear()
                    scratchTrail.clear()
                    triggerCount = 0
                    soundPlayer.stop()
                    onPlaybackStateChanged(false)
                }) {
                    Icon(Icons.Outlined.Refresh, contentDescription = "Reset", tint = Color.White)
                }
            }
        }

        // Bottom control strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = {
                    if (preferences.countdownSeconds > 0) {
                        countdownRemaining = preferences.countdownSeconds
                    } else {
                        fireEffect(Offset(0.5f, 0.5f))
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = BrandColors.PrimaryPurple),
                modifier = Modifier.weight(1f)
            ) {
                Text(if (preferences.countdownSeconds > 0) "Start (${preferences.countdownSeconds}s)" else "Trigger")
            }
            Button(
                onClick = {
                    if (effect.id == EffectType.RANDOM_PRANK.id) {
                        activeType = EffectType.entries.filter { it != EffectType.RANDOM_PRANK }.random()
                    }
                    impactPoints.clear()
                    scratchTrail.clear()
                    fireEffect(Offset(0.5f, 0.5f))
                },
                colors = ButtonDefaults.buttonColors(containerColor = BrandColors.SurfaceCard)
            ) {
                Icon(Icons.Outlined.Replay, contentDescription = "Replay")
            }
        }
    }
}
