package com.ambatugayme.tuner.ui.theme

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.core.graphics.ColorUtils
import com.ambatugayme.tuner.model.BuiltinWallpaper
import com.ambatugayme.tuner.model.MyColorSource
import com.ambatugayme.tuner.model.ThemeConfig
import com.ambatugayme.tuner.model.ThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

fun builtinWallpaperColors(wp: BuiltinWallpaper): List<Color> = when (wp) {
    BuiltinWallpaper.AURORA_WAVE -> listOf(Color(0xFF10192E), Color(0xFF283C75), Color(0xFF7B4DFF))
    BuiltinWallpaper.PRISM_MESH -> listOf(Color(0xFF112224), Color(0xFF155E63), Color(0xFF42E6A4))
    BuiltinWallpaper.OBSIDIAN_RINGS -> listOf(Color(0xFF12101B), Color(0xFF3E206D), Color(0xFFFF6B9D))
    BuiltinWallpaper.SUNSET_GRID -> listOf(Color(0xFF211018), Color(0xFF6B2142), Color(0xFFFF8F5C))
}

val ManualAccentSwatches = listOf(
    0xFFD94A8C, 0xFF7C6BFF, 0xFF3FD89B, 0xFF4FB3FF, 0xFFFF8B5E, 0xFFFFC95C
)

suspend fun extractSeedColorFromUri(context: Context, uriString: String): Color? = withContext(Dispatchers.IO) {
    runCatching {
        val uri = Uri.parse(uriString)
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        val maxDim = maxOf(bounds.outWidth, bounds.outHeight).coerceAtLeast(1)
        val sample = (maxDim / 48).coerceAtLeast(1)
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        val bmp = context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
            ?: return@runCatching null
        val hsl = FloatArray(3)
        var bestColor: Int? = null
        var bestScore = -1f
        for (y in 0 until bmp.height step 2) {
            for (x in 0 until bmp.width step 2) {
                val px = bmp.getPixel(x, y)
                ColorUtils.colorToHSL(px, hsl)
                if (hsl[2] in 0.18f..0.82f && hsl[1] > 0.22f) {
                    val score = hsl[1] * 2f + (1f - kotlin.math.abs(hsl[2] - 0.5f))
                    if (score > bestScore) {
                        bestScore = score
                        bestColor = px
                    }
                }
            }
        }
        bmp.recycle()
        bestColor?.let { Color(it) }
    }.getOrNull()
}

private fun defaultRoseColorScheme(): ColorScheme = darkColorScheme(
    primary = Color(0xFFF5B7D0),
    onPrimary = Color(0xFF4A0E29),
    primaryContainer = Color(0xFFB5336B),
    onPrimaryContainer = Color(0xFFFFDCE9),
    secondary = Color(0xFFE78AB4),
    onSecondary = Color(0xFF3E0F24),
    secondaryContainer = Color(0xFF6B2344),
    onSecondaryContainer = Color(0xFFFFD8E6),
    tertiary = Color(0xFFFFB4CE),
    onTertiary = Color(0xFF471128),
    background = Color(0xFF190C13),
    onBackground = Color(0xFFFFF1F6),
    surface = Color(0xFF23111A),
    onSurface = Color(0xFFFFF1F6),
    surfaceVariant = Color(0xFF3A202D),
    onSurfaceVariant = Color(0xFFE5C1D0),
    surfaceContainer = Color(0xFF2D1722),
    surfaceContainerHigh = Color(0xFF3B202E),
    surfaceContainerHighest = Color(0xFF482839),
    outline = Color(0xFF936076),
    error = Color(0xFFFF6E7F)
)

private fun seedDarkColorScheme(seed: Color): ColorScheme {
    val hsl = FloatArray(3)
    ColorUtils.colorToHSL(seed.toArgb(), hsl)
    fun tone(sat: Float, lum: Float, hueShift: Float = 0f): Color {
        val h = (hsl[0] + hueShift + 360f) % 360f
        return Color(ColorUtils.HSLToColor(floatArrayOf(h, sat.coerceIn(0f, 1f), lum.coerceIn(0f, 1f))))
    }
    val s = hsl[1].coerceAtLeast(0.45f)
    return darkColorScheme(
        primary = tone(s, 0.78f),
        onPrimary = tone(s, 0.16f),
        primaryContainer = tone(s * 0.85f, 0.32f),
        onPrimaryContainer = tone(s, 0.92f),
        secondary = tone(s * 0.65f, 0.72f, 24f),
        onSecondary = tone(s * 0.5f, 0.16f, 24f),
        secondaryContainer = tone(s * 0.5f, 0.25f, 24f),
        onSecondaryContainer = tone(s * 0.6f, 0.90f, 24f),
        tertiary = tone(s * 0.75f, 0.76f, -32f),
        onTertiary = tone(s * 0.6f, 0.16f, -32f),
        background = tone(0.18f, 0.08f),
        onBackground = Color(0xFFF3EFF4),
        surface = tone(0.18f, 0.11f),
        onSurface = Color(0xFFF3EFF4),
        surfaceVariant = tone(0.20f, 0.19f),
        onSurfaceVariant = tone(0.16f, 0.78f),
        surfaceContainer = tone(0.20f, 0.14f),
        surfaceContainerHigh = tone(0.22f, 0.18f),
        surfaceContainerHighest = tone(0.24f, 0.23f),
        outline = tone(0.22f, 0.48f)
    )
}

@Composable
fun AmbatuGaymeTheme(
    config: ThemeConfig,
    extractedSeed: Color?,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val scheme = when (config.themeMode) {
        ThemeMode.DEFAULT -> defaultRoseColorScheme()
        ThemeMode.MATERIAL_YOU -> when (config.colorSource) {
            MyColorSource.DEVICE_DYNAMIC -> {
                if (Build.VERSION.SDK_INT >= 31) dynamicDarkColorScheme(context)
                else seedDarkColorScheme(Color(0xFF7B9CFF))
            }
            MyColorSource.WALLPAPER_AUTO -> {
                val fallback = builtinWallpaperColors(config.builtinWallpaper).last()
                seedDarkColorScheme(extractedSeed ?: fallback)
            }
            MyColorSource.MANUAL -> seedDarkColorScheme(Color(config.manualAccentHex))
        }
    }
    MaterialExpressiveTheme(
        colorScheme = scheme,
        motionScheme = MotionScheme.expressive(),
        content = content
    )
}
