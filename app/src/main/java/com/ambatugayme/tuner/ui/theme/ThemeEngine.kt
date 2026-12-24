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
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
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
import kotlin.math.abs

@Immutable
data class ThemeVisuals(
    val cardAlpha: Float = 0.88f,
    val cornerRadiusDp: Float = 20f,
    val isAmoled: Boolean = false
)

val LocalThemeVisuals = compositionLocalOf { ThemeVisuals() }

val AccentSwatches = listOf(
    0xFFEC6FA6, 0xFFF43F5E, 0xFFFB7185, 0xFFFF8A4C,
    0xFFFACC15, 0xFF34D399, 0xFF2DD4BF, 0xFF38BDF8,
    0xFF60A5FA, 0xFF818CF8, 0xFFA78BFA, 0xFFE879F9
)

fun builtinWallpaperColors(wp: BuiltinWallpaper): List<Color> = when (wp) {
    BuiltinWallpaper.AURORA -> listOf(Color(0xFF0E162B), Color(0xFF263B70), Color(0xFF7B4DFF))
    BuiltinWallpaper.PRISM -> listOf(Color(0xFF0D2024), Color(0xFF135B63), Color(0xFF3CE6A6))
    BuiltinWallpaper.OBSIDIAN -> listOf(Color(0xFF12101B), Color(0xFF3C1F69), Color(0xFFEC6FA6))
    BuiltinWallpaper.CYBER_GRID -> listOf(Color(0xFF1E0F19), Color(0xFF631E43), Color(0xFFFF7A59))
    BuiltinWallpaper.VELVET_MESH -> listOf(Color(0xFF191224), Color(0xFF4A2557), Color(0xFF8E7CFF))
    BuiltinWallpaper.MIDNIGHT_DUNES -> listOf(Color(0xFF0E1721), Color(0xFF1E4466), Color(0xFF38BDF8))
}

suspend fun extractSeedColorFromUri(context: Context, uriString: String): Color? = withContext(Dispatchers.IO) {
    runCatching {
        val uri = Uri.parse(uriString)
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        val maxDim = maxOf(bounds.outWidth, bounds.outHeight).coerceAtLeast(1)
        val opts = BitmapFactory.Options().apply { inSampleSize = (maxDim / 48).coerceAtLeast(1) }
        val bmp = context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
            ?: return@runCatching null
        val hsl = FloatArray(3)
        var best: Int? = null
        var bestScore = -1f
        for (y in 0 until bmp.height step 2) {
            for (x in 0 until bmp.width step 2) {
                val px = bmp.getPixel(x, y)
                ColorUtils.colorToHSL(px, hsl)
                if (hsl[2] in 0.20f..0.80f && hsl[1] > 0.24f) {
                    val score = hsl[1] * 2f + (1f - abs(hsl[2] - 0.5f))
                    if (score > bestScore) {
                        bestScore = score
                        best = px
                    }
                }
            }
        }
        bmp.recycle()
        best?.let { Color(it) }
    }.getOrNull()
}

private fun signatureColorScheme(): ColorScheme = darkColorScheme(
    primary = Color(0xFFF7BBD4),
    onPrimary = Color(0xFF470C27),
    primaryContainer = Color(0xFFAD2E65),
    onPrimaryContainer = Color(0xFFFFE4EE),
    secondary = Color(0xFFEB90B8),
    onSecondary = Color(0xFF3C0E23),
    secondaryContainer = Color(0xFF5D1D3B),
    onSecondaryContainer = Color(0xFFFFDEEA),
    tertiary = Color(0xFFFFC1D9),
    onTertiary = Color(0xFF471026),
    background = Color(0xFF14090F),
    onBackground = Color(0xFFFFF4F8),
    surface = Color(0xFF1E0E17),
    onSurface = Color(0xFFFFF4F8),
    surfaceVariant = Color(0xFF381E2C),
    onSurfaceVariant = Color(0xFFE7C7D5),
    surfaceContainer = Color(0xFF28131F),
    surfaceContainerHigh = Color(0xFF341A28),
    surfaceContainerHighest = Color(0xFF422234),
    outline = Color(0xFF9E6B81),
    error = Color(0xFFFF7A88),
    onError = Color(0xFF49000E),
    errorContainer = Color(0xFF7A1D2B),
    onErrorContainer = Color(0xFFFFDCE0)
)

private fun seedDarkColorScheme(seed: Color, amoled: Boolean): ColorScheme {
    val hsl = FloatArray(3)
    ColorUtils.colorToHSL(seed.toArgb(), hsl)
    fun tone(sat: Float, lum: Float, shift: Float = 0f): Color {
        val h = (hsl[0] + shift + 360f) % 360f
        return Color(ColorUtils.HSLToColor(floatArrayOf(h, sat.coerceIn(0f, 1f), lum.coerceIn(0f, 1f))))
    }
    val s = hsl[1].coerceAtLeast(0.46f)
    return darkColorScheme(
        primary = tone(s, 0.78f),
        onPrimary = tone(s, 0.14f),
        primaryContainer = tone(s * 0.85f, if (amoled) 0.24f else 0.30f),
        onPrimaryContainer = tone(s, 0.94f),
        secondary = tone(s * 0.65f, 0.74f, 22f),
        onSecondary = tone(s * 0.5f, 0.14f, 22f),
        secondaryContainer = tone(s * 0.5f, if (amoled) 0.18f else 0.24f, 22f),
        onSecondaryContainer = tone(s * 0.6f, 0.92f, 22f),
        tertiary = tone(s * 0.75f, 0.76f, -28f),
        onTertiary = tone(s * 0.6f, 0.14f, -28f),
        background = if (amoled) Color.Black else tone(0.18f, 0.08f),
        onBackground = Color(0xFFF6F4F8),
        surface = if (amoled) Color(0xFF070709) else tone(0.18f, 0.11f),
        onSurface = Color(0xFFF6F4F8),
        surfaceVariant = if (amoled) Color(0xFF15161B) else tone(0.20f, 0.19f),
        onSurfaceVariant = Color(0xFFD5CEDC),
        surfaceContainer = if (amoled) Color(0xFF0D0E12) else tone(0.20f, 0.14f),
        surfaceContainerHigh = if (amoled) Color(0xFF15161C) else tone(0.22f, 0.18f),
        surfaceContainerHighest = if (amoled) Color(0xFF1E2028) else tone(0.24f, 0.23f),
        outline = if (amoled) Color(0xFF3E414F) else tone(0.22f, 0.48f),
        error = Color(0xFFFF7A88),
        onError = Color(0xFF49000E),
        errorContainer = Color(0xFF7A1D2B),
        onErrorContainer = Color(0xFFFFDCE0)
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
        ThemeMode.DEFAULT -> signatureColorScheme()
        ThemeMode.AMOLED -> {
            val seed = when (config.colorSource) {
                MyColorSource.DEVICE_DYNAMIC -> {
                    if (Build.VERSION.SDK_INT >= 31) dynamicDarkColorScheme(context).primary
                    else Color(config.manualAccentHex)
                }
                else -> Color(config.manualAccentHex)
            }
            seedDarkColorScheme(seed, amoled = true)
        }
        ThemeMode.MATERIAL_YOU -> when (config.colorSource) {
            MyColorSource.DEVICE_DYNAMIC -> {
                if (Build.VERSION.SDK_INT >= 31) dynamicDarkColorScheme(context)
                else seedDarkColorScheme(Color(config.manualAccentHex), amoled = false)
            }
            MyColorSource.WALLPAPER_AUTO -> {
                val fallback = builtinWallpaperColors(config.builtinWallpaper).last()
                seedDarkColorScheme(extractedSeed ?: fallback, amoled = false)
            }
            MyColorSource.MANUAL -> seedDarkColorScheme(Color(config.manualAccentHex), amoled = false)
        }
    }
    val visuals = ThemeVisuals(
        cardAlpha = config.cardAlpha,
        cornerRadiusDp = config.cornerRadiusDp,
        isAmoled = config.themeMode == ThemeMode.AMOLED
    )
    CompositionLocalProvider(LocalThemeVisuals provides visuals) {
        MaterialExpressiveTheme(
            colorScheme = scheme,
            motionScheme = MotionScheme.expressive(),
            content = content
        )
    }
}
