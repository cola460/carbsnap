package com.carbsnap.app

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Shader
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private data class AuroraBlob(
    val color: Color,
    val phase: Float,
    val radius: Float,
    val alpha: Float
)

private fun createGrain(alpha: Int): ShaderBrush {
    val side = 96
    val bitmap = Bitmap.createBitmap(side, side, Bitmap.Config.ARGB_8888)
    val random = Random(7)
    for (x in 0 until side) {
        for (y in 0 until side) {
            val value = random.nextInt(0, 256)
            bitmap.setPixel(x, y, android.graphics.Color.argb(alpha, value, value, value))
        }
    }
    return ShaderBrush(
        BitmapShader(bitmap, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT)
    )
}

@Composable
fun AuroraBackground(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "aurora")
    val time by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(12000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "auroraTime"
    )
    val breathe by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(7000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "auroraBreathe"
    )
    val shimmer by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(9000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "auroraShimmer"
    )
    val carbColors = LocalCarbColors.current
    val isDark = carbColors.isDark
    val grain = remember(isDark) { createGrain(if (isDark) 7 else 4) }

    val base = if (isDark) Color(0xFF0B0614) else Color(0xFFF7F8FC)
    val blobs = if (isDark) {
        listOf(
            AuroraBlob(Color(0xFF7B61FF), 0.00f, 0.95f, 0.72f),
            AuroraBlob(Color(0xFF4285F4), 0.17f, 0.85f, 0.62f),
            AuroraBlob(Color(0xFF9B72CB), 0.35f, 0.78f, 0.55f),
            AuroraBlob(Color(0xFF00C6FF), 0.53f, 0.62f, 0.42f),
            AuroraBlob(Color(0xFFD96570), 0.71f, 0.52f, 0.34f),
            AuroraBlob(Color(0xFF3B0A5C), 0.87f, 1.10f, 0.55f)
        )
    } else {
        listOf(
            AuroraBlob(Color(0xFF7B61FF), 0.00f, 0.95f, 0.24f),
            AuroraBlob(Color(0xFF4285F4), 0.17f, 0.85f, 0.22f),
            AuroraBlob(Color(0xFF9B72CB), 0.35f, 0.78f, 0.18f),
            AuroraBlob(Color(0xFF00C6FF), 0.53f, 0.62f, 0.14f),
            AuroraBlob(Color(0xFFD96570), 0.71f, 0.52f, 0.12f),
            AuroraBlob(Color(0xFFAFC3FF), 0.87f, 1.10f, 0.26f)
        )
    }
    val scrim = if (isDark) base.copy(alpha = 0.30f) else Color.White.copy(alpha = 0.14f)
    val glowScale = if (isDark) 1f else 0.65f
    val shimmerColor = if (isDark) {
        Color.White.copy(alpha = 0.055f)
    } else {
        Color.White.copy(alpha = 0.45f)
    }

    Canvas(modifier) {
        drawRect(base)

        blobs.forEachIndexed { index, blob ->
            val phase = (time + blob.phase) % 1f
            val angle = 2f * PI.toFloat() * phase
            val x = size.width * (
                0.5f + 0.40f * sin(angle + index * 0.9f) +
                    0.03f * cos(angle * 2f + index * 1.3f)
            )
            val y = size.height * (
                0.5f + 0.32f * cos(angle + index * 1.1f) +
                    0.03f * sin(angle * 2f + index * 0.7f)
            )
            val radius = size.minDimension * blob.radius *
                (0.9f + 0.15f * sin(angle + index * 1.7f))

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        blob.color.copy(alpha = blob.alpha),
                        blob.color.copy(alpha = blob.alpha * 0.45f),
                        blob.color.copy(alpha = 0f)
                    ),
                    center = Offset(x, y),
                    radius = radius
                ),
                radius = radius,
                center = Offset(x, y)
            )
        }

        drawRect(scrim)

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    carbColors.purple.copy(alpha = (0.30f + 0.08f * breathe) * glowScale),
                    carbColors.blueStrong.copy(alpha = 0.16f * glowScale),
                    Color.Transparent
                ),
                center = Offset(size.width * 0.5f, size.height * 0.44f),
                radius = size.minDimension * 0.95f
            ),
            radius = size.minDimension * 0.95f,
            center = Offset(size.width * 0.5f, size.height * 0.44f)
        )

        val band = size.width * (0.5f + 0.45f * sin(2f * PI.toFloat() * shimmer))
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.Transparent,
                    shimmerColor,
                    Color.Transparent
                ),
                start = Offset(band - size.width * 0.35f, 0f),
                end = Offset(band + size.width * 0.35f, size.height)
            )
        )

        drawRect(brush = grain)
    }
}
