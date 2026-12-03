package com.ambatugayme.tuner.ui.components

import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import com.ambatugayme.tuner.R
import com.ambatugayme.tuner.model.BuiltinWallpaper
import com.ambatugayme.tuner.model.ThemeConfig
import com.ambatugayme.tuner.model.ThemeMode
import com.ambatugayme.tuner.ui.theme.builtinWallpaperColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun WallpaperBackdrop(config: ThemeConfig, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val customBitmap by produceState<ImageBitmap?>(initialValue = null, config.customWallpaperUri) {
        val uriStr = config.customWallpaperUri
        value = if (uriStr.isNullOrBlank()) null else withContext(Dispatchers.IO) {
            runCatching {
                val uri = Uri.parse(uriStr)
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
                val maxDim = maxOf(bounds.outWidth, bounds.outHeight).coerceAtLeast(1)
                val sample = (maxDim / 1080).coerceAtLeast(1)
                val opts = BitmapFactory.Options().apply { inSampleSize = sample }
                context.contentResolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it, null, opts)?.asImageBitmap()
                }
            }.getOrNull()
        }
    }

    val blurMod = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && config.blurRadiusDp > 0.5f) {
        Modifier.blur(config.blurRadiusDp.dp)
    } else Modifier

    Box(modifier = modifier.fillMaxSize()) {
        when (config.themeMode) {
            ThemeMode.DEFAULT -> {
                Image(
                    painter = painterResource(id = R.drawable.background),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize().then(blurMod)
                )
            }
            ThemeMode.MATERIAL_YOU -> {
                val bmp = customBitmap
                if (bmp != null) {
                    Image(
                        bitmap = bmp,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize().then(blurMod)
                    )
                } else {
                    BuiltinWallpaperCanvas(
                        wallpaper = config.builtinWallpaper,
                        modifier = Modifier.fillMaxSize().then(blurMod)
                    )
                }
            }
        }
        val scrimBase = if (config.themeMode == ThemeMode.DEFAULT) Color(0xFF14090F) else Color(0xFF0A0C12)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(scrimBase.copy(alpha = config.scrimAlpha.coerceIn(0.15f, 0.88f)))
        )
    }
}

@Composable
private fun BuiltinWallpaperCanvas(wallpaper: BuiltinWallpaper, modifier: Modifier = Modifier) {
    val cols = builtinWallpaperColors(wallpaper)
    Canvas(modifier = modifier) {
        drawRect(brush = Brush.linearGradient(colors = cols, start = Offset.Zero, end = Offset(size.width, size.height)))
        when (wallpaper) {
            BuiltinWallpaper.AURORA_WAVE -> {
                drawCircle(
                    brush = Brush.radialGradient(listOf(cols[2].copy(alpha = 0.5f), Color.Transparent)),
                    radius = size.width * 0.7f,
                    center = Offset(size.width * 0.8f, size.height * 0.25f)
                )
                drawCircle(
                    brush = Brush.radialGradient(listOf(cols[1].copy(alpha = 0.55f), Color.Transparent)),
                    radius = size.width * 0.8f,
                    center = Offset(size.width * 0.15f, size.height * 0.78f)
                )
            }
            BuiltinWallpaper.PRISM_MESH -> {
                for (i in 0..4) {
                    drawCircle(
                        color = cols[2].copy(alpha = 0.14f),
                        radius = size.width * (0.25f + i * 0.14f),
                        center = Offset(size.width * 0.5f, size.height * 0.35f)
                    )
                }
            }
            BuiltinWallpaper.OBSIDIAN_RINGS -> {
                for (i in 1..6) {
                    drawCircle(
                        color = Color.White.copy(alpha = 0.06f),
                        radius = size.width * (0.14f * i),
                        center = Offset(size.width * 0.5f, size.height * 0.5f)
                    )
                }
            }
            BuiltinWallpaper.SUNSET_GRID -> {
                val step = size.height / 14f
                for (i in 1..13) {
                    drawLine(
                        color = Color.White.copy(alpha = 0.07f),
                        start = Offset(0f, i * step),
                        end = Offset(size.width, i * step),
                        strokeWidth = 2f
                    )
                }
            }
        }
    }
}

@Composable
fun AppIconAvatar(packageName: String, size: Dp, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val iconBmp by produceState<ImageBitmap?>(initialValue = null, packageName) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                context.packageManager.getApplicationIcon(packageName).toBitmap(144, 144).asImageBitmap()
            }.getOrNull()
        }
    }
    val shape = RoundedCornerShape((size.value * 0.24f).dp)
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
        contentAlignment = Alignment.Center
    ) {
        val bmp = iconBmp
        if (bmp != null) {
            Image(bitmap = bmp, contentDescription = packageName, modifier = Modifier.fillMaxSize())
        } else {
            Icon(
                imageVector = Icons.Rounded.SportsEsports,
                contentDescription = packageName,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(size * 0.55f)
            )
        }
    }
}
