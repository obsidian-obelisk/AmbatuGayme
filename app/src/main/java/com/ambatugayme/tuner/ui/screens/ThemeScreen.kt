package com.ambatugayme.tuner.ui.screens

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ambatugayme.tuner.R
import com.ambatugayme.tuner.model.BuiltinWallpaper
import com.ambatugayme.tuner.model.MyColorSource
import com.ambatugayme.tuner.model.ThemeConfig
import com.ambatugayme.tuner.model.ThemeMode
import com.ambatugayme.tuner.ui.components.ExpressiveSlider
import com.ambatugayme.tuner.ui.components.GlassCard
import com.ambatugayme.tuner.ui.theme.AccentSwatches
import com.ambatugayme.tuner.ui.theme.builtinWallpaperColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ThemeScreen(
    config: ThemeConfig,
    onUpdateConfig: (ThemeConfig) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch {
                val savedUri = withContext(Dispatchers.IO) {
                    runCatching {
                        val dest = File(context.filesDir, "custom_wallpaper_${System.currentTimeMillis()}.jpg")
                        val copied = context.contentResolver.openInputStream(uri)?.use { input ->
                            dest.outputStream().use { output -> input.copyTo(output) }
                        } ?: 0L
                        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                        BitmapFactory.decodeFile(dest.path, bounds)
                        if (copied <= 0L || bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                            dest.delete()
                            return@runCatching null
                        }
                        context.filesDir.listFiles()
                            ?.filter { it.name.startsWith("custom_wallpaper_") && it.name != dest.name }
                            ?.forEach { it.delete() }
                        Uri.fromFile(dest).toString()
                    }.getOrNull()
                }
                if (savedUri != null) {
                    onUpdateConfig(config.copy(themeMode = ThemeMode.MATERIAL_YOU, customWallpaperUri = savedUri))
                }
            }
        }
    }

    Column(modifier = modifier.fillMaxSize().padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        GlassCard {
            Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back") }
                Text("Theme Studio", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
        }

        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ThemePreviewCard("Signature", config.themeMode == ThemeMode.DEFAULT, { onUpdateConfig(config.copy(themeMode = ThemeMode.DEFAULT)) }, Modifier.weight(1f)) {
                    Image(painterResource(R.drawable.background), null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                }
                ThemePreviewCard("Material You", config.themeMode == ThemeMode.MATERIAL_YOU, { onUpdateConfig(config.copy(themeMode = ThemeMode.MATERIAL_YOU)) }, Modifier.weight(1f)) {
                    Box(Modifier.fillMaxSize().background(Brush.linearGradient(builtinWallpaperColors(config.builtinWallpaper))))
                }
                ThemePreviewCard("AMOLED", config.themeMode == ThemeMode.AMOLED, { onUpdateConfig(config.copy(themeMode = ThemeMode.AMOLED)) }, Modifier.weight(1f)) {
                    Box(Modifier.fillMaxSize().background(Color.Black).border(1.dp, Color(config.manualAccentHex), RoundedCornerShape(10.dp)))
                }
            }

            if (config.themeMode == ThemeMode.DEFAULT) {
                GlassCard {
                    Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Lock, null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(10.dp))
                        Text("Locked collage wallpaper with rose-berry palette.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            } else {
                GlassCard {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Accent Source", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                        val sources = if (config.themeMode == ThemeMode.AMOLED) listOf(MyColorSource.DEVICE_DYNAMIC, MyColorSource.MANUAL)
                        else MyColorSource.entries
                        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                            sources.forEachIndexed { idx, src ->
                                SegmentedButton(
                                    selected = config.colorSource == src,
                                    onClick = { onUpdateConfig(config.copy(colorSource = src)) },
                                    shape = SegmentedButtonDefaults.itemShape(idx, sources.size),
                                    label = { Text(src.label, maxLines = 1) }
                                )
                            }
                        }
                        if (config.colorSource == MyColorSource.MANUAL || config.themeMode == ThemeMode.AMOLED) {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                AccentSwatches.forEach { hex ->
                                    val chosen = config.manualAccentHex == hex
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(Color(hex))
                                            .border(if (chosen) 3.dp else 0.dp, Color.White, CircleShape)
                                            .clickable { onUpdateConfig(config.copy(colorSource = MyColorSource.MANUAL, manualAccentHex = hex)) },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (chosen) Icon(Icons.Rounded.Check, null, tint = Color.Black, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }

                if (config.themeMode == ThemeMode.MATERIAL_YOU) {
                    GlassCard {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Wallpaper", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                BuiltinWallpaper.entries.forEach { wp ->
                                    val active = config.customWallpaperUri == null && config.builtinWallpaper == wp
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier.clickable { onUpdateConfig(config.copy(builtinWallpaper = wp, customWallpaperUri = null)) }
                                    ) {
                                        Box(
                                            Modifier
                                                .size(68.dp, 92.dp)
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(Brush.linearGradient(builtinWallpaperColors(wp)))
                                                .border(if (active) 3.dp else 1.dp, if (active) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.25f), RoundedCornerShape(14.dp))
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Text(wp.title, style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Rounded.Image, null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Pick Image")
                                }
                                if (config.customWallpaperUri != null) {
                                    OutlinedButton(onClick = { onUpdateConfig(config.copy(customWallpaperUri = null)) }) { Text("Reset") }
                                }
                            }
                        }
                    }
                }
            }

            GlassCard {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Appearance", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                    if (config.themeMode != ThemeMode.AMOLED) {
                        ExpressiveSlider("Background Dim", config.scrimAlpha, 0.10f..0.88f, 0.05f, { "${(it * 100).roundToInt()}%" }, { onUpdateConfig(config.copy(scrimAlpha = it)) })
                        ExpressiveSlider("Background Blur", config.blurRadiusDp, 0f..24f, 2f, { "${it.roundToInt()} dp" }, { onUpdateConfig(config.copy(blurRadiusDp = it)) })
                    }
                    ExpressiveSlider("Card Opacity", config.cardAlpha, 0.50f..1.0f, 0.05f, { "${(it * 100).roundToInt()}%" }, { onUpdateConfig(config.copy(cardAlpha = it)) })
                    ExpressiveSlider("Corner Roundness", config.cornerRadiusDp, 8f..30f, 2f, { "${it.roundToInt()} dp" }, { onUpdateConfig(config.copy(cornerRadiusDp = it)) })
                }
            }
        }
    }
}

@Composable
private fun ThemePreviewCard(
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    preview: @Composable () -> Unit
) {
    GlassCard(
        onClick = onClick,
        borderColor = if (selected) MaterialTheme.colorScheme.primary else null,
        modifier = modifier
    ) {
        Column(Modifier.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(Modifier.fillMaxWidth().height(60.dp).clip(RoundedCornerShape(10.dp))) { preview() }
            Text(title, style = MaterialTheme.typography.labelMedium, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal, maxLines = 1)
        }
    }
}
