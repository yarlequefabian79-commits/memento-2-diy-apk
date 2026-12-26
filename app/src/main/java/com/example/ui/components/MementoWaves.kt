package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import com.example.ui.theme.MementoColors

/**
 * Reusable layered crimson/obsidian wave backdrop inspired by editorial mobile hero headers.
 * Draws soft translucent organic ribbons using Compose Canvas (zero external assets).
 */
@Composable
fun MementoHeaderWaves(
    modifier: Modifier = Modifier
) {
    val colors = MementoColors
    val start = colors.waveStart
    val mid = colors.waveMid
    val end = colors.waveEnd
    val ribbonAlpha = if (colors.isDark) 0.22f else 0.19f
    val softRibbonAlpha = if (colors.isDark) 0.12f else 0.12f

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height

        // Deep smooth gradient base
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(start, mid, end),
                start = Offset(0f, 0f),
                end = Offset(w, h)
            )
        )

        // Back translucent wave ribbon
        val backWave = Path().apply {
            moveTo(0f, h * 0.56f)
            cubicTo(w * 0.24f, h * 0.22f, w * 0.52f, h * 0.92f, w * 0.78f, h * 0.44f)
            cubicTo(w * 0.90f, h * 0.24f, w * 0.96f, h * 0.34f, w, h * 0.30f)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        drawPath(path = backWave, color = Color.White.copy(alpha = softRibbonAlpha))

        // Mid layered wave ribbon
        val midWave = Path().apply {
            moveTo(0f, h * 0.78f)
            cubicTo(w * 0.28f, h * 0.42f, w * 0.58f, h * 0.96f, w, h * 0.54f)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        drawPath(path = midWave, color = Color.White.copy(alpha = ribbonAlpha))

        // Soft upper-right luminous crest for depth
        val glowWave = Path().apply {
            moveTo(w * 0.38f, 0f)
            cubicTo(w * 0.54f, h * 0.42f, w * 0.78f, h * 0.12f, w, h * 0.50f)
            lineTo(w, 0f)
            close()
        }
        drawPath(path = glowWave, color = Color.White.copy(alpha = softRibbonAlpha * 0.75f))
    }
}

/**
 * Rising bottom waves matching Memento's header aesthetic on splash / empty accent screens.
 */
@Composable
fun MementoBottomWaves(
    modifier: Modifier = Modifier
) {
    val colors = MementoColors
    val start = colors.waveStart
    val mid = colors.waveMid
    val end = colors.waveEnd

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height

        // Soft upper shadow crest
        val topCrest = Path().apply {
            moveTo(0f, h * 0.36f)
            cubicTo(w * 0.28f, h * 0.04f, w * 0.62f, h * 0.58f, w, h * 0.20f)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        drawPath(path = topCrest, color = end.copy(alpha = if (colors.isDark) 0.32f else 0.22f))

        // Mid translucent ribbon
        val midCrest = Path().apply {
            moveTo(0f, h * 0.54f)
            cubicTo(w * 0.32f, h * 0.24f, w * 0.68f, h * 0.72f, w, h * 0.36f)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        drawPath(
            path = midCrest,
            brush = Brush.horizontalGradient(listOf(end, mid, start))
        )

        // Foreground solid wave accent
        val frontCrest = Path().apply {
            moveTo(0f, h * 0.68f)
            cubicTo(w * 0.36f, h * 0.90f, w * 0.68f, h * 0.44f, w, h * 0.62f)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        drawPath(path = frontCrest, color = Color.White.copy(alpha = 0.14f))
    }
}
