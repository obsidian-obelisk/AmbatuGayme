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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSliderState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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

@OptIn(ExperimentalMaterial3Api::class)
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
    val resSlider = rememberSliderState(value = initialStop, steps = 1, valueRange = 0f..2f)
    LaunchedEffect(resSlider) {
        resSlider.onValueChangeFinished = {
            val stop = resSlider.value.roundToInt()
            resSlider.value = stop.toFloat()
            val key = if (stop == 0) "540p" else if (stop == 1) "720p" else "default"
            onApplyPreset(key, 0, 0, 0)
        }
    }

    var showCustom by remember { mutableStateOf(false) }
    var showDesktop by remember { mutableStateOf(false) }
    var wText by remember { mutableStateOf(activeDims.first.toString()) }
    var hText by remember { mutableStateOf(activeDims.second.toString()) }
    var dpiText by remember { mutableStateOf((telemetry.wmDensity.takeIf { it > 0 } ?: telemetry.physicalDensity).toString()) }

    var useDpUnit by remember { mutableStateOf(true) }
    var targetSw by remember { mutableStateOf((telemetry.smallestWidthDp.takeIf { it >= 280 } ?: 411).toFloat()) }
    var targetDpi by remember { mutableStateOf((telemetry.wmDensity.takeIf { it >= 100 } ?: 280).toFloat()) }
    var newName by remember { mutableStateOf("") }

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
                modifier = Modifier
                    .padding(16.dp)
                    .animateContentSize()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Display Resolution", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    GlassPill(
                        text = if (telemetry.smallestWidthDp > 0) "${telemetry.wmSize} · ${telemetry.smallestWidthDp}dp" else telemetry.wmSize
                    )
                }

                Slider(state = resSlider, modifier = Modifier.fillMaxWidth())
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    listOf("540p" to 0f, "720p" to 1f, "Default" to 2f).forEach { (title, idx) ->
                        val active = resSlider.value.roundToInt() == idx.roundToInt()
                        Text(
                            text = title,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                            color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.clickable {
                                resSlider.value = idx
                                val key = if (idx == 0f) "540p" else if (idx == 1f) "720p" else "default"
                                onApplyPreset(key, 0, 0, 0)
                            }
                        )
                    }
                }

                FilledTonalButton(
                    onClick = { showCustom = !showCustom },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(if (showCustom) "Hide Custom" else "Custom")
                }

                if (showCustom) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = wText, onValueChange = { wText = it.filter(Char::isDigit) },
                            label = { Text("Width") }, singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = hText, onValueChange = { hText = it.filter(Char::isDigit) },
                            label = { Text("Height") }, singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = dpiText, onValueChange = { dpiText = it.filter(Char::isDigit) },
                            label = { Text("DPI") }, singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Button(
                        onClick = {
                            val w = wText.toIntOrNull()?.coerceIn(360, 1440) ?: activeDims.first
                            val h = hText.toIntOrNull()?.coerceIn(640, 3200) ?: activeDims.second
                            val d = dpiText.toIntOrNull()?.coerceIn(100, 640) ?: 280
                            onApplyPreset("custom", w, h, d)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Apply Custom (5s Auto-Revert)") }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.28f))

                Row(
                    modifier = Modifier.fillMaxWidth().clickable { showDesktop = !showDesktop }.padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.DesktopWindows, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Desktop / Smallest Width", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                    Icon(if (showDesktop) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, null)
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
                            value = targetSw,
                            valueRange = 300f..800f,
                            stepSize = 10f,
                            valueFormatter = { "${it.roundToInt()} dp" },
                            onValueCommitted = { targetSw = it; targetDpi = computeDensityFromSw(activeDims.first, activeDims.second, it.roundToInt()).toFloat() },
                            helperText = "Applies wm density $computedDpi at ${activeDims.first}×${activeDims.second}"
                        )
                    } else {
                        ExpressiveSlider(
                            label = "Raw wm density (lower = smaller cursor)",
                            value = targetDpi,
                            valueRange = 100f..640f,
                            stepSize = 10f,
                            valueFormatter = { "${it.roundToInt()} dpi" },
                            onValueCommitted = { targetDpi = it; targetSw = computeSwFromDensity(activeDims.first, activeDims.second, it.roundToInt()).toFloat() },
                            helperText = "Equals $computedSw dp smallest width"
                        )
                    }
                    Button(onClick = { onApplyDensityOnly(computedDpi) }, modifier = Modifier.fillMaxWidth()) {
                        Text("Apply Scale Only (5s Auto-Revert)")
                    }
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = newName,
                            onValueChange = { newName = it },
                            placeholder = { Text("${activeDims.first}×${activeDims.second} · ${computedSw}dp") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedButton(onClick = {
                            val title = newName.trim().ifBlank { "${activeDims.first}p · ${computedSw}dp" }
                            val added = DesktopProfile(UUID.randomUUID().toString(), title, activeDims.first, activeDims.second, computedSw)
                            onSaveDesktopProfiles(desktopProfiles + added)
                            newName = ""
                        }) {
                            Icon(Icons.Rounded.Add, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Save")
                        }
                    }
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
        }
    }
}
