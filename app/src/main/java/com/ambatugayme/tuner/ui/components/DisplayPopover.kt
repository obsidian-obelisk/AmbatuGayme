package com.ambatugayme.tuner.ui.components

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DesktopWindows
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.ambatugayme.tuner.model.DesktopProfile
import com.ambatugayme.tuner.model.TelemetryState
import com.ambatugayme.tuner.model.computeDensityFromSw
import com.ambatugayme.tuner.model.computeSwFromDensity
import java.util.UUID
import kotlin.math.roundToInt

@Composable
fun DisplayPopoverOverlay(
    telemetry: TelemetryState,
    desktopProfiles: List<DesktopProfile>,
    onApplyPreset: (preset: String, w: Int, h: Int, dpi: Int) -> Unit,
    onApplyDensityOnly: (dpi: Int) -> Unit,
    onApplyDesktopProfile: (DesktopProfile) -> Unit,
    onSaveDesktopProfiles: (List<DesktopProfile>) -> Unit,
    onDismiss: () -> Unit
) {
    val activeDims = remember(telemetry.wmSize, telemetry.physicalWidth, telemetry.physicalHeight) {
        val parts = telemetry.wmSize.replace("×", "x").split("x")
        val w = parts.getOrNull(0)?.trim()?.toIntOrNull() ?: telemetry.physicalWidth
        val h = parts.getOrNull(1)?.trim()?.toIntOrNull() ?: telemetry.physicalHeight
        w to h
    }
    val initialStop = when {
        telemetry.wmSize.contains("540") -> 0f
        telemetry.wmSize.contains("720") -> 1f
        else -> 2f
    }
    var sliderVal by remember(telemetry.wmSize) { mutableFloatStateOf(initialStop) }
    var showCustom by remember { mutableStateOf(false) }
    var showDesktop by remember { mutableStateOf(false) }
    var showSaved by remember { mutableStateOf(false) }
    var wText by remember { mutableStateOf(activeDims.first.toString()) }
    var hText by remember { mutableStateOf(activeDims.second.toString()) }
    var swText by remember { mutableStateOf((telemetry.smallestWidthDp.takeIf { it in 280..900 } ?: 411).toString()) }
    var useDpUnit by remember { mutableStateOf(true) }
    var targetSw by remember { mutableFloatStateOf((telemetry.smallestWidthDp.takeIf { it >= 280 } ?: 411).toFloat()) }
    var targetDpi by remember { mutableFloatStateOf((telemetry.wmDensity.takeIf { it >= 100 } ?: 280).toFloat()) }
    var newName by remember { mutableStateOf("") }

    fun presetKey(idx: Float) = when (idx.roundToInt()) { 0 -> "540p"; 1 -> "720p"; else -> "default" }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.42f))
            .clickable(remember { MutableInteractionSource() }, indication = null, onClick = onDismiss),
        contentAlignment = Alignment.TopCenter
    ) {
        GlassCard(
            highEmphasis = true,
            alphaOverride = 0.96f,
            modifier = Modifier
                .padding(top = 88.dp, start = 14.dp, end = 14.dp, bottom = 24.dp)
                .fillMaxWidth()
                .heightIn(max = 580.dp)
                .clickable(remember { MutableInteractionSource() }, indication = null, onClick = {})
        ) {
            Column(
                modifier = Modifier.padding(16.dp).animateContentSize().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Display Resolution", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    GlassPill(if (telemetry.smallestWidthDp > 0) "${telemetry.wmSize} · ${telemetry.smallestWidthDp}dp" else telemetry.wmSize)
                }
                Slider(
                    value = sliderVal,
                    onValueChange = { sliderVal = it.roundToInt().toFloat() },
                    onValueChangeFinished = { onApplyPreset(presetKey(sliderVal), 0, 0, 0) },
                    valueRange = 0f..2f,
                    steps = 1,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    listOf("540p" to 0f, "720p" to 1f, "Default" to 2f).forEach { (title, idx) ->
                        val active = sliderVal.roundToInt() == idx.roundToInt()
                        Text(
                            text = title,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                            color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.clickable { sliderVal = idx; onApplyPreset(presetKey(idx), 0, 0, 0) }
                        )
                    }
                }
                FilledTonalButton(onClick = { showCustom = !showCustom }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                    Text(if (showCustom) "Hide Custom" else "Custom")
                }
                if (showCustom) {
                    val cw = wText.toIntOrNull()?.coerceIn(360, 1440) ?: activeDims.first
                    val ch = hText.toIntOrNull()?.coerceIn(640, 3200) ?: activeDims.second
                    val csw = swText.toIntOrNull()?.coerceIn(280, 900) ?: 411
                    val cdpi = computeDensityFromSw(cw, ch, csw)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(wText, { wText = it.filter(Char::isDigit) }, label = { Text("Width") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                        OutlinedTextField(hText, { hText = it.filter(Char::isDigit) }, label = { Text("Height") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                        OutlinedTextField(swText, { swText = it.filter(Char::isDigit) }, label = { Text("SW (dp)") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                    }
                    Button(onClick = { onApplyPreset("custom", cw, ch, cdpi) }, modifier = Modifier.fillMaxWidth()) {
                        Text("Apply ${cw}×${ch} · ${csw}dp (5s Safe)")
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.28f))
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.weight(1f).clickable { showDesktop = !showDesktop },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.DesktopWindows, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Desktop / SW", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 1)
                    }
                    Surface(
                        onClick = { showSaved = !showSaved },
                        shape = RoundedCornerShape(50),
                        color = if (showSaved) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHighest,
                        contentColor = if (showSaved) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                    ) {
                        Text(
                            "Saved (${desktopProfiles.size})",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                    Icon(
                        if (showDesktop) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        null,
                        modifier = Modifier.clickable { showDesktop = !showDesktop }
                    )
                }
                if (showSaved) {
                    if (desktopProfiles.isEmpty()) {
                        Text("No saved presets yet.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        desktopProfiles.forEach { dp ->
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f).clickable { onApplyDesktopProfile(dp) }) {
                                    Text(dp.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                    Text("${dp.width}×${dp.height} · ${dp.smallestWidthDp}dp", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                FilledTonalButton(onClick = { onApplyDesktopProfile(dp) }) { Text("Apply") }
                                IconButton(onClick = { onSaveDesktopProfiles(desktopProfiles.filterNot { it.id == dp.id }) }) {
                                    Icon(Icons.Rounded.DeleteOutline, "Delete", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
                if (showDesktop) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = useDpUnit, onClick = { useDpUnit = true }, label = { Text("Smallest Width (dp)") })
                        FilterChip(selected = !useDpUnit, onClick = { useDpUnit = false }, label = { Text("Density (dpi)") })
                    }
                    val computedDpi = if (useDpUnit) computeDensityFromSw(activeDims.first, activeDims.second, targetSw.roundToInt())
                    else targetDpi.roundToInt().coerceIn(100, 640)
                    val computedSw = computeSwFromDensity(activeDims.first, activeDims.second, computedDpi)
                    if (useDpUnit) {
                        ExpressiveSlider(
                            label = "Smallest Width (higher = smaller cursor)",
                            value = targetSw, valueRange = 300f..800f, stepSize = 10f,
                            valueFormatter = { "${it.roundToInt()} dp" },
                            onValueCommitted = { targetSw = it; targetDpi = computeDensityFromSw(activeDims.first, activeDims.second, it.roundToInt()).toFloat() },
                            helperText = "Applies wm density $computedDpi at ${activeDims.first}×${activeDims.second}"
                        )
                    } else {
                        ExpressiveSlider(
                            label = "Raw wm density (lower = smaller cursor)",
                            value = targetDpi, valueRange = 100f..640f, stepSize = 10f,
                            valueFormatter = { "${it.roundToInt()} dpi" },
                            onValueCommitted = { targetDpi = it; targetSw = computeSwFromDensity(activeDims.first, activeDims.second, it.roundToInt()).toFloat() },
                            helperText = "Equals $computedSw dp smallest width"
                        )
                    }
                    Button(onClick = { onApplyDensityOnly(computedDpi) }, modifier = Modifier.fillMaxWidth()) {
                        Text("Apply Scale Only (5s Auto-Revert)")
                    }
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(newName, { newName = it }, placeholder = { Text("${activeDims.first}×${activeDims.second} · ${computedSw}dp") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedButton(onClick = {
                            val title = newName.trim().ifBlank { "${activeDims.first}p · ${computedSw}dp" }
                            onSaveDesktopProfiles(desktopProfiles + DesktopProfile(UUID.randomUUID().toString(), title, activeDims.first, activeDims.second, computedSw))
                            newName = ""
                            showSaved = true
                        }) { Icon(Icons.Rounded.Add, null, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(4.dp)); Text("Save") }
                    }
                }
            }
        }
    }
}
