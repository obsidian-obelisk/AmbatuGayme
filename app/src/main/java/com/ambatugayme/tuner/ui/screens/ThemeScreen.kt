package com.ambatugayme.tuner.ui.screens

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
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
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
import com.ambatugayme.tuner.ui.theme.ManualAccentSwatches
import com.ambatugayme.tuner.ui.theme.builtinWallpaperColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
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
                val localUri = withContext(Dispatchers.IO) {
                    runCatching {
                        val dest = File(context.filesDir, "custom_wallpaper_${System.currentTimeMillis()}.jpg")
                        context.filesDir.listFiles()?.filter { it.name.startsWith("custom_wallpaper_") }?.forEach { it.delete() }
                        context.contentResolver.openInputStream(uri)?.use { input ->
                            dest.outputStream().use { output -> input.copyTo(output) }
                        }
                        Uri.fromFile(dest).toString()
                    }.getOrNull()
                }
                if (localUri != null) {
                    onUpdateConfig(config.copy(themeMode = ThemeMode.MATERIAL_YOU, customWallpaperUri = localUri))
                }
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.86f)
        ) {
            Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back") }
                Text("Theme & Wallpapers", style = MaterialTheme.typography.titleMedium)
            }
        }

        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ThemeModeCard(
                    title = "Default Theme",
                    subtitle = "Locked pink collage + blush palette",
                    selected = config.themeMode == ThemeMode.DEFAULT,
                    onClick = { onUpdateConfig(config.copy(themeMode = ThemeMode.DEFAULT)) },
                    modifier = Modifier.weight(1f),
                    preview = {
                        Image(
                            painter = painterResource(id = R.drawable.background),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                )
                ThemeModeCard(
                    title = "Material You",
                    subtitle = "Custom wallpapers & dynamic accents",
                    selected = config.themeMode == ThemeMode.MATERIAL_YOU,
                    onClick = { onUpdateConfig(config.copy(themeMode = ThemeMode.MATERIAL_YOU)) },
                    modifier = Modifier.weight(1f),
                    preview = {
                        val cols = builtinWallpaperColors(config.builtinWallpaper)
                        Box(Modifier.fillMaxSize().background(Brush.linearGradient(cols)))
                    }
                )
            }

            if (config.themeMode == ThemeMode.DEFAULT) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.86f)
                ) {
                    Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Lock, null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(10.dp))
                        Text(
                            "Default Theme enforces the signature AmbatuGayme pink collage background.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.86f)
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Color Source", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        val sources = listOf(
                            MyColorSource.DEVICE_DYNAMIC to "Device",
                            MyColorSource.WALLPAPER_AUTO to "Wallpaper",
                            MyColorSource.MANUAL to "Manual"
                        )
                        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                            sources.forEachIndexed { idx, (src, label) ->
                                SegmentedButton(
                                    selected = config.colorSource == src,
                                    onClick = { onUpdateConfig(config.copy(colorSource = src)) },
                                    shape = SegmentedButtonDefaults.itemShape(idx, sources.size),
                                    label = { Text(label) }
                                )
                            }
                        }
                        if (config.colorSource == MyColorSource.MANUAL) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                ManualAccentSwatches.forEach { hex ->
                                    val chosen = config.manualAccentHex == hex
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .background(Color(hex))
                                            .border(if (chosen) 3.dp else 0.dp, Color.White, CircleShape)
                                            .clickable { onUpdateConfig(config.copy(manualAccentHex = hex)) },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (chosen) Icon(Icons.Rounded.Check, null, tint = Color.Black, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.86f)
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Material You Wallpaper", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            BuiltinWallpaper.entries.forEach { wp ->
                                val active = config.customWallpaperUri == null && config.builtinWallpaper == wp
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.clickable {
                                        onUpdateConfig(config.copy(builtinWallpaper = wp, customWallpaperUri = null))
                                    }
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(72.dp, 96.dp)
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
                                Text("Pick Gallery Image")
                            }
                            if (config.customWallpaperUri != null) {
                                OutlinedButton(onClick = { onUpdateConfig(config.copy(customWallpaperUri = null)) }) {
                                    Text("Use Built-in")
                                }
                            }
                        }
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.86f)
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Readability & Scrim", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    Text("Scrim Darkness: ${(config.scrimAlpha * 100).roundToInt()}%", style = MaterialTheme.typography.bodyMedium)
                    Slider(
                        value = config.scrimAlpha,
                        onValueChange = { onUpdateConfig(config.copy(scrimAlpha = it)) },
                        valueRange = 0.15f..0.88f
                    )
                    Text("Background Blur: ${config.blurRadiusDp.roundToInt()}dp (Android 12+)", style = MaterialTheme.typography.bodyMedium)
                    Slider(
                        value = config.blurRadiusDp,
                        onValueChange = { onUpdateConfig(config.copy(blurRadiusDp = it)) },
                        valueRange = 0f..24f
                    )
                }
            }
        }
    }
}

@Composable
private fun ThemeModeCard(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    preview: @Composable () -> Unit
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .border(if (selected) 2.5.dp else 1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f), RoundedCornerShape(18.dp))
            .clickable { onClick() },
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.88f)
    ) {
        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(Modifier.fillMaxWidth().height(74.dp).clip(RoundedCornerShape(12.dp))) { preview() }
            Text(title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
