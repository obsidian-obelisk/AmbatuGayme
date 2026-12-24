package com.ambatugayme.tuner.ui.theme

import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.ambatugayme.tuner.R
import com.ambatugayme.tuner.model.BuiltinWallpaper
import com.ambatugayme.tuner.model.ThemeConfig
import com.ambatugayme.tuner.model.ThemeMode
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
                val opts = BitmapFactory.Options().apply { inSampleSize = (maxDim / 1080).coerceAtLeast(1) }
                context.contentResolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it, null, opts)?.asImageBitmap()
                }
            }.getOrNull()
        }
    }

    val blurMod = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && config.blurRadiusDp > 0.5f) {
        Modifier.blur(config.blurRadiusDp.dp, edgeTreatment = BlurredEdgeTreatment.Rectangle)
    } else Modifier

    Box(modifier = modifier.fillMaxSize()) {
        when (config.themeMode) {
            ThemeMode.AMOLED -> {
                Box(Modifier.fillMaxSize().background(Color.Black))
            }
            ThemeMode.DEFAULT -> {
                Image(
                    painter = painterResource(id = R.drawable.background),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize().then(blurMod)
                )
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(Color(0xFF14080E).copy(alpha = config.scrimAlpha.coerceIn(0.10f, 0.88f)))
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
                    ProceduralWallpaperCanvas(
                        wallpaper = config.builtinWallpaper,
                        modifier = Modifier.fillMaxSize().then(blurMod)
                    )
                }
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(Color(0xFF090B11).copy(alpha = config.scrimAlpha.coerceIn(0.10f, 0.88f)))
                )
            }
        }
    }
}

@Composable
private fun ProceduralWallpaperCanvas(wallpaper: BuiltinWallpaper, modifier: Modifier = Modifier) {
    val cols = builtinWallpaperColors(wallpaper)
    Canvas(modifier = modifier) {
        drawRect(Brush.linearGradient(cols, Offset.Zero, Offset(size.width, size.height)))
        when (wallpaper) {
            BuiltinWallpaper.AURORA -> {
                drawCircle(
                    Brush.radialGradient(listOf(cols[2].copy(alpha = 0.52f), Color.Transparent)),
                    radius = size.width * 0.72f,
                    center = Offset(size.width * 0.82f, size.height * 0.24f)
                )
                drawCircle(
                    Brush.radialGradient(listOf(cols[1].copy(alpha = 0.58f), Color.Transparent)),
                    radius = size.width * 0.85f,
                    center = Offset(size.width * 0.12f, size.height * 0.78f)
                )
            }
            BuiltinWallpaper.PRISM -> {
                for (i in 0..4) {
                    drawCircle(
                        cols[2].copy(alpha = 0.13f),
                        radius = size.width * (0.22f + i * 0.15f),
                        center = Offset(size.width * 0.5f, size.height * 0.34f)
                    )
                }
            }
            BuiltinWallpaper.OBSIDIAN -> {
                for (i in 1..6) {
                    drawCircle(
                        Color.White.copy(alpha = 0.06f),
                        radius = size.width * (0.14f * i),
                        center = Offset(size.width * 0.5f, size.height * 0.5f)
                    )
                }
            }
            BuiltinWallpaper.CYBER_GRID -> {
                val stepY = size.height / 15f
                val stepX = size.width / 8f
                for (i in 1..14) drawLine(Color.White.copy(alpha = 0.06f), Offset(0f, i * stepY), Offset(size.width, i * stepY), 2f)
                for (i in 1..7) drawLine(Color.White.copy(alpha = 0.04f), Offset(i * stepX, 0f), Offset(i * stepX, size.height), 1.5f)
            }
            BuiltinWallpaper.VELVET_MESH -> {
                drawCircle(
                    Brush.radialGradient(listOf(cols[2].copy(alpha = 0.45f), Color.Transparent)),
                    radius = size.width * 0.8f,
                    center = Offset(size.width * 0.2f, size.height * 0.25f)
                )
                drawCircle(
                    Brush.radialGradient(listOf(cols[1].copy(alpha = 0.55f), Color.Transparent)),
                    radius = size.width * 0.75f,
                    center = Offset(size.width * 0.85f, size.height * 0.75f)
                )
            }
            BuiltinWallpaper.MIDNIGHT_DUNES -> {
                drawCircle(
                    cols[2].copy(alpha = 0.20f),
                    radius = size.width * 0.95f,
                    center = Offset(size.width * 0.2f, size.height * 0.96f)
                )
                drawCircle(
                    cols[1].copy(alpha = 0.28f),
                    radius = size.width * 0.85f,
                    center = Offset(size.width * 0.9f, size.height * 0.88f)
                )
            }
        }
    }
}
