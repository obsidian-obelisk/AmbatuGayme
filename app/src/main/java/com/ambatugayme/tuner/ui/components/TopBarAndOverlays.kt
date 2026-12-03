package com.ambatugayme.tuner.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Undo
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ambatugayme.tuner.R
import kotlin.math.roundToInt

@Composable
fun TopHeaderBar(
    onOpenResolution: () -> Unit,
    onResetResolution: () -> Unit,
    onOpenTheme: () -> Unit,
    onRequestRevert: () -> Unit,
    onOpenConsole: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            HeaderPillButton("Resolution", Icons.Rounded.AspectRatio, onOpenResolution)
            HeaderPillButton("Reset Res", Icons.Rounded.RestartAlt, onResetResolution)
        }
        Image(
            painter = painterResource(id = R.drawable.header),
            contentDescription = "Theme & Wallpapers",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(72.dp)
                .clip(RoundedCornerShape(18.dp))
                .border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(18.dp))
                .clickable { onOpenTheme() }
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            HeaderPillButton("Revert All", Icons.Rounded.Undo, onRequestRevert, isWarn = true)
            HeaderPillButton("Console", Icons.Rounded.Terminal, onOpenConsole)
        }
    }
}

@Composable
private fun HeaderPillButton(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    isWarn: Boolean = false
) {
    val colors = if (isWarn) {
        ButtonDefaults.filledTonalButtonColors(
            containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.86f),
            contentColor = MaterialTheme.colorScheme.onErrorContainer
        )
    } else {
        ButtonDefaults.filledTonalButtonColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.88f)
        )
    }
    FilledTonalButton(
        onClick = onClick,
        colors = colors,
        shape = RoundedCornerShape(12.dp),
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
        modifier = Modifier.fillMaxWidth().height(34.dp)
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(5.dp))
        Text(label, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun ResolutionPopupOverlay(
    currentWmSize: String,
    onApplyPreset: (String, Int, Int, Int) -> Unit,
    onDismiss: () -> Unit
) {
    val initialStop = when {
        currentWmSize.contains("540x1200") -> 0f
        currentWmSize.contains("720x1600") -> 1f
        else -> 2f
    }
    var sliderVal by remember(currentWmSize) { mutableFloatStateOf(initialStop) }
    var showCustom by remember { mutableStateOf(false) }
    var wText by remember { mutableStateOf("648") }
    var hText by remember { mutableStateOf("1440") }
    var dpiText by remember { mutableStateOf("252") }

    val stopPreset = when (sliderVal.roundToInt()) {
        0 -> "540p"
        1 -> "720p"
        else -> "default"
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.36f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            ),
        contentAlignment = Alignment.TopCenter
    ) {
        Surface(
            modifier = Modifier
                .padding(top = 92.dp, start = 18.dp, end = 18.dp)
                .fillMaxWidth()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                ),
            shape = RoundedCornerShape(24.dp),
            tonalElevation = 10.dp,
            shadowElevation = 12.dp,
            color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.96f)
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Display Resolution", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(currentWmSize, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                }
                Slider(
                    value = sliderVal,
                    onValueChange = { sliderVal = it.roundToInt().toFloat() },
                    onValueChangeFinished = { onApplyPreset(stopPreset, 0, 0, 0) },
                    valueRange = 0f..2f,
                    steps = 1
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    listOf("540p" to 0f, "720p" to 1f, "Device Default" to 2f).forEach { (title, idx) ->
                        val active = sliderVal.roundToInt() == idx.roundToInt()
                        Text(
                            text = title,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                            color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.clickable {
                                sliderVal = idx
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
                            val w = wText.toIntOrNull()?.coerceIn(360, 1440) ?: 720
                            val h = hText.toIntOrNull()?.coerceIn(640, 3200) ?: 1600
                            val d = dpiText.toIntOrNull()?.coerceIn(120, 640) ?: 280
                            onApplyPreset("custom", w, h, d)
                            onDismiss()
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Apply Custom Size")
                    }
                }
            }
        }
    }
}

@Composable
fun RevertConfirmDialog(onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Revert All Tweaks?") },
        text = { Text("Restores your pre-session power mode, HyperOS OOM/PowerKeeper, thermals, RAM limits, resolution, and radios.") },
        confirmButton = { Button(onClick = onConfirm) { Text("Revert All") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun AdbRecoveryDialog(
    onOpenDevOptions: () -> Unit,
    onOpenShizuku: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Shizuku Connection Needed") },
        text = {
            Text(
                "Debugging was turned off for game anti-cheat (or Shizuku isn't running).\n\n" +
                    "1. Open Developer Options & enable Wireless Debugging.\n" +
                    "2. Open Shizuku and tap Start.\n" +
                    "3. Return here and tap Revert All."
            )
        },
        confirmButton = { Button(onClick = onOpenDevOptions) { Text("Dev Options") } },
        dismissButton = {
            Row {
                TextButton(onClick = onOpenShizuku) { Text("Open Shizuku") }
                TextButton(onClick = onDismiss) { Text("Close") }
            }
        }
    )
}
