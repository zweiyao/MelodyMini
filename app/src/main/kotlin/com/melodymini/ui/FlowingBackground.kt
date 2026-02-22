package com.melodymini.ui

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import kotlin.math.*

private data class Blob(
    val color: Color,
    val baseX: Float,
    val baseY: Float,
    val radius: Float,
    val speedX: Float,
    val speedY: Float,
    val phase: Float
)

@Composable
fun FlowingBackground(colors: List<Color>, modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "bg")
    val time by transition.animateFloat(
        initialValue = 0f,
        targetValue = 100f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 20000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "time"
    )

    val blobs = remember(colors) {
        colors.mapIndexed { i, color ->
            Blob(
                color = color,
                baseX = 0.2f + (i % 3) * 0.3f,
                baseY = 0.2f + (i / 3) * 0.3f,
                radius = 0.4f + (i % 2) * 0.2f,
                speedX = 0.0003f + i * 0.0001f,
                speedY = 0.0002f + i * 0.00015f,
                phase = i * 1.5f
            )
        }
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        // Dark base
        drawRect(Color(0xFF141419))

        val w = size.width
        val h = size.height

        for (blob in blobs) {
            val t = time + blob.phase
            val x = (blob.baseX + sin(t * blob.speedX * 1000.0).toFloat() * 0.3f)
                .coerceIn(0.1f, 0.9f) * w
            val y = (blob.baseY + cos(t * blob.speedY * 1000.0).toFloat() * 0.3f)
                .coerceIn(0.1f, 0.9f) * h
            val r = blob.radius * maxOf(w, h)

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        blob.color.copy(alpha = 0.7f),
                        blob.color.copy(alpha = 0.3f),
                        blob.color.copy(alpha = 0f)
                    ),
                    center = Offset(x, y),
                    radius = r
                ),
                radius = r,
                center = Offset(x, y)
            )
        }

        // Dark overlay for readability
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color(0, 0, 0, 50),
                    Color(0, 0, 0, 25),
                    Color(0, 0, 0, 60)
                )
            )
        )
    }
}
