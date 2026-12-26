package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.testTag
import com.example.ui.theme.MementoColors
import java.util.Random

private const val GRAIN_TILE_SIZE = 128

/**
 * Generates a tileable monochrome film-grain noise bitmap once and caches it.
 * Uses a fixed seed so grain texture feels crisp, organic, and consistent across launches.
 */
private fun createFilmGrainBitmap(isDark: Boolean): Bitmap {
    val pixels = IntArray(GRAIN_TILE_SIZE * GRAIN_TILE_SIZE)
    val rng = Random(20261224L)
    for (i in pixels.indices) {
        val luminance = if (isDark) {
            // Subtle warm-neutral film grain over obsidian canvas
            110 + rng.nextInt(146)
        } else {
            // Soft graphite-paper micro grain over light pearl canvas
            rng.nextInt(180)
        }
        pixels[i] = AndroidColor.rgb(luminance, luminance, luminance)
    }
    return Bitmap.createBitmap(
        pixels,
        GRAIN_TILE_SIZE,
        GRAIN_TILE_SIZE,
        Bitmap.Config.ARGB_8888
    )
}

/**
 * Non-blocking full-screen film grain noise overlay rendered at 20% opacity by default.
 * Adapts cleanly to dark and light mode while preserving text legibility and touch pass-through.
 */
@Composable
fun FilmGrainOverlay(
    modifier: Modifier = Modifier,
    opacity: Float = 0.20f
) {
    val isDark = MementoColors.isDark
    val grainBrush = remember(isDark) {
        val bitmap = createFilmGrainBitmap(isDark = isDark).asImageBitmap()
        ShaderBrush(
            ImageShader(
                image = bitmap,
                tileModeX = TileMode.Repeated,
                tileModeY = TileMode.Repeated
            )
        )
    }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .testTag("film_grain_overlay")
    ) {
        drawRect(
            brush = grainBrush,
            alpha = opacity.coerceIn(0f, 1f)
        )
    }
}
