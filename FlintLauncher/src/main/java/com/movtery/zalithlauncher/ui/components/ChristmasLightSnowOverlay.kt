/*
 * Flint Launcher
 * Lightweight Christmas falling snow effect with soft glowing halos for Light Theme
 */

package com.movtery.zalithlauncher.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

private class SnowFlake(
    var x: Float,
    var y: Float,
    val radius: Float,
    val speed: Float,
    val driftAmp: Float,
    val driftFreq: Float,
    val phase: Float,
    val glowAlpha: Float,
    val coreAlpha: Float
)

/**
 * Ultra-lightweight Christmas falling snow with soft glowing ("lighting") halos.
 * Runs only in Light Theme, uses 26 pre-allocated particles, pauses automatically
 * when the app leaves the STARTED lifecycle state, and creates zero per-frame allocations.
 */
@Composable
fun ChristmasLightSnowOverlay(
    modifier: Modifier = Modifier
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val flakes = remember {
        val rng = Random(20261225)
        Array(26) {
            val r = 2.0f + rng.nextFloat() * 3.0f
            SnowFlake(
                x = rng.nextFloat(),
                y = rng.nextFloat(),
                radius = r,
                speed = 0.032f + rng.nextFloat() * 0.045f,
                driftAmp = 0.008f + rng.nextFloat() * 0.014f,
                driftFreq = 0.6f + rng.nextFloat() * 1.1f,
                phase = rng.nextFloat() * (2f * PI.toFloat()),
                glowAlpha = 0.28f + rng.nextFloat() * 0.22f,
                coreAlpha = 0.72f + rng.nextFloat() * 0.25f
            )
        }
    }

    var frameTick by remember { mutableLongStateOf(0L) }

    LaunchedEffect(lifecycleOwner) {
        var lastNanos = 0L
        var elapsedSec = 0f
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                withFrameNanos { nanos ->
                    if (lastNanos != 0L) {
                        val dt = ((nanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                        elapsedSec += dt
                        for (i in flakes.indices) {
                            val f = flakes[i]
                            f.y += f.speed * dt
                            if (f.y > 1.05f) {
                                f.y = -0.04f
                                f.x = (f.x + 0.37f) % 1f
                            }
                        }
                        frameTick = nanos
                    }
                    lastNanos = nanos
                }
            }
        }
    }

    val haloColor = Color(0xFFE9D5FF)
    val coreColor = Color.White

    Canvas(modifier = modifier.fillMaxSize()) {
        // Read frameTick so Compose redraws only the Canvas layer (no recomposition of parent UI)
        val tSec = (frameTick / 1_000_000_000.0).toFloat()
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        for (i in flakes.indices) {
            val f = flakes[i]
            val sway = sin(tSec * f.driftFreq + f.phase) * f.driftAmp
            val twinkle = 0.75f + 0.25f * sin(tSec * (f.driftFreq * 2.1f) + f.phase)
            val cx = ((f.x + sway) * w).coerceIn(0f, w)
            val cy = f.y * h
            val center = Offset(cx, cy)

            // Soft glowing ("lighting") halo
            drawCircle(
                color = haloColor.copy(alpha = (f.glowAlpha * twinkle).coerceIn(0f, 1f)),
                radius = f.radius * 2.4f,
                center = center
            )
            // Bright snow core
            drawCircle(
                color = coreColor.copy(alpha = (f.coreAlpha * twinkle).coerceIn(0f, 1f)),
                radius = f.radius,
                center = center
            )
        }
    }
}
