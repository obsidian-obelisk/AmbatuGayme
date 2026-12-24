package com.ambatugayme.tuner.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ambatugayme.tuner.R
import com.ambatugayme.tuner.model.DisplayConfirmState
import com.ambatugayme.tuner.ui.theme.LocalThemeVisuals

@Composable
fun TopHeaderBar(
    onOpenDisplay: () -> Unit,
    onResetResolution: () -> Unit,
    onOpenTheme: () -> Unit,
    onRequestRevert: () -> Unit,
    onOpenConsole: () -> Unit,
    modifier: Modifier = Modifier
) {
    val visuals = LocalThemeVisuals.current
    val logoShape = RoundedCornerShape((visuals.cornerRadiusDp * 0.9f).dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            HeaderButton("Display", Icons.Rounded.AspectRatio, onOpenDisplay)
            HeaderButton("Reset Res", Icons.Rounded.RestartAlt, onResetResolution)
        }
        Image(
            painter = painterResource(id = R.drawable.header),
            contentDescription = "Theme & Wallpapers",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(72.dp)
                .clip(logoShape)
                .border(2.dp, MaterialTheme.colorScheme.primary, logoShape)
                .clickable { onOpenTheme() }
        )
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            HeaderButton("Revert All", Icons.Rounded.Undo, onRequestRevert, isWarn = true)
            HeaderButton("Console", Icons.Rounded.Terminal, onOpenConsole)
        }
    }
}

@Composable
private fun HeaderButton(label: String, icon: ImageVector, onClick: () -> Unit, isWarn: Boolean = false) {
    val visuals = LocalThemeVisuals.current
    val colors = if (isWarn) {
        ButtonDefaults.filledTonalButtonColors(
            containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = visuals.cardAlpha.coerceAtLeast(0.86f)),
            contentColor = MaterialTheme.colorScheme.onErrorContainer
        )
    } else {
        ButtonDefaults.filledTonalButtonColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = visuals.cardAlpha.coerceAtLeast(0.86f)),
            contentColor = MaterialTheme.colorScheme.onSurface
        )
    }
    FilledTonalButton(
        onClick = onClick,
        colors = colors,
        shape = RoundedCornerShape((visuals.cornerRadiusDp * 0.65f).dp),
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
        modifier = Modifier.fillMaxWidth().height(34.dp)
    ) {
        Icon(icon, null, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(5.dp))
        Text(label, style = MaterialTheme.typography.labelMedium, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun BusyProgressBanner(message: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
    ) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(message, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
fun DisplayConfirmOverlay(
    state: DisplayConfirmState,
    onKeep: () -> Unit,
    onRevertNow: () -> Unit
) {
    AlertDialog(
        onDismissRequest = {},
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        titleContentColor = MaterialTheme.colorScheme.onSurface,
        textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        title = { Text("Keep Display Changes?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("${state.label}\nReverting automatically in ${state.remainingSec}s.")
                LinearProgressIndicator(progress = { (state.remainingSec / 5f).coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = { Button(onClick = onKeep) { Text("Keep (${state.remainingSec}s)") } },
        dismissButton = { TextButton(onClick = onRevertNow) { Text("Revert Now") } }
    )
}

@Composable
fun RevertConfirmDialog(onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        titleContentColor = MaterialTheme.colorScheme.onSurface,
        textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        title = { Text("Revert All Tweaks?") },
        text = { Text("Restores your saved pre-session settings, display overrides, standby buckets, and radios (without enabling Bluetooth/Location if they were off).") },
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
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        titleContentColor = MaterialTheme.colorScheme.onSurface,
        textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        title = { Text("Shizuku Connection Needed") },
        text = { Text("1. Enable Wireless Debugging in Developer Options.\n2. Open Shizuku and tap Start.\n3. Return here and retry.") },
        confirmButton = { Button(onClick = onOpenDevOptions) { Text("Dev Options") } },
        dismissButton = {
            Row {
                TextButton(onClick = onOpenShizuku) { Text("Shizuku") }
                TextButton(onClick = onDismiss) { Text("Close") }
            }
        }
    )
}
