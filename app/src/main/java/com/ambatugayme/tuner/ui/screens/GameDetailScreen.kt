package com.ambatugayme.tuner.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ambatugayme.tuner.model.CUSTOM_PROFILE_ID
import com.ambatugayme.tuner.model.GameConfig
import com.ambatugayme.tuner.model.InstalledAppInfo
import com.ambatugayme.tuner.model.MAX_PROFILE_ID
import com.ambatugayme.tuner.model.ResolutionMode
import com.ambatugayme.tuner.model.TweakProfile
import com.ambatugayme.tuner.ui.components.AppIconAvatar
import com.ambatugayme.tuner.ui.components.TweakControlsColumn
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GameDetailScreen(
    game: GameConfig,
    profiles: List<TweakProfile>,
    installedApps: List<InstalledAppInfo>,
    onBack: () -> Unit,
    onUpdateGame: (GameConfig) -> Unit,
    onRemoveGame: () -> Unit,
    onOpenProfiles: () -> Unit,
    onLaunchCompanion: (String) -> Unit,
    onApplyOnly: (GameConfig, TweakProfile) -> Unit,
    onApplyAndLaunch: (GameConfig, TweakProfile) -> Unit,
    modifier: Modifier = Modifier
) {
    val label = installedApps.firstOrNull { it.packageName == game.packageName }?.label ?: game.packageName
    val baseProfile = profiles.firstOrNull { it.id == game.profileId }
        ?: profiles.firstOrNull { it.id == MAX_PROFILE_ID }
        ?: profiles.first()
    val isCustomMode = game.profileId == CUSTOM_PROFILE_ID
    val effectiveProfile = if (isCustomMode) {
        game.customProfile ?: baseProfile.copy(id = CUSTOM_PROFILE_ID, name = "Custom", isPreset = false)
    } else baseProfile

    var showCompanionPicker by remember { mutableStateOf(false) }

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
            Row(
                modifier = Modifier.fillMaxWidth().padding(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back") }
                AppIconAvatar(game.packageName, 44.dp)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(label, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(game.packageName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                IconButton(onClick = onRemoveGame) {
                    Icon(Icons.Rounded.DeleteOutline, "Remove Game", tint = MaterialTheme.colorScheme.error)
                }
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.86f)
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Game Profile", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        TextButton(onClick = onOpenProfiles) { Text("Manage Profiles") }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        profiles.forEach { p ->
                            FilterChip(
                                selected = game.profileId == p.id,
                                onClick = { onUpdateGame(game.copy(profileId = p.id)) },
                                label = { Text(p.name) }
                            )
                        }
                        FilterChip(
                            selected = isCustomMode,
                            onClick = {
                                val cloned = game.customProfile ?: effectiveProfile.copy(
                                    id = CUSTOM_PROFILE_ID,
                                    name = "Custom",
                                    isPreset = false
                                )
                                onUpdateGame(game.copy(profileId = CUSTOM_PROFILE_ID, customProfile = cloned))
                            },
                            label = { Text("Custom Profile") }
                        )
                    }
                    if (!isCustomMode) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "Power: ${effectiveProfile.powerMode} • Companion: ${effectiveProfile.allowedCompanionPkg?.substringAfterLast('.') ?: "None"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = {
                                val cloned = effectiveProfile.copy(id = CUSTOM_PROFILE_ID, name = "Custom", isPreset = false)
                                onUpdateGame(game.copy(profileId = CUSTOM_PROFILE_ID, customProfile = cloned))
                            }) { Text("Customize Copy") }
                        }
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.86f)
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Per-Game Resolution Mode", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    val modes = listOf(ResolutionMode.OFF to "Off", ResolutionMode.GAME_OVERLAY to "Overlay", ResolutionMode.GLOBAL_WM to "Global wm")
                    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                        modes.forEachIndexed { idx, (mode, title) ->
                            SegmentedButton(
                                selected = game.resolutionMode == mode,
                                onClick = { onUpdateGame(game.copy(resolutionMode = mode)) },
                                shape = SegmentedButtonDefaults.itemShape(idx, modes.size),
                                label = { Text(title) }
                            )
                        }
                    }
                    when (game.resolutionMode) {
                        ResolutionMode.OFF -> {
                            Text("Resolution unchanged on launch.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        ResolutionMode.GAME_OVERLAY -> {
                            Text("Downscale Factor: ${((game.overlayDownscale * 100).roundToInt())}%", style = MaterialTheme.typography.bodyMedium)
                            Slider(
                                value = game.overlayDownscale,
                                onValueChange = { onUpdateGame(game.copy(overlayDownscale = (it * 20).roundToInt() / 20f)) },
                                valueRange = 0.5f..0.9f
                            )
                            Text(
                                "Works on Minecraft etc.; Fortnite ignores game_overlay (use Global wm + ~70% 3D Res).",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        ResolutionMode.GLOBAL_WM -> {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("540p", "720p", "default", "custom").forEach { preset ->
                                    FilterChip(
                                        selected = game.globalPreset == preset,
                                        onClick = { onUpdateGame(game.copy(globalPreset = preset)) },
                                        label = { Text(preset) }
                                    )
                                }
                            }
                            if (game.globalPreset == "custom") {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = game.customWidth.toString(),
                                        onValueChange = { v -> onUpdateGame(game.copy(customWidth = v.filter(Char::isDigit).toIntOrNull() ?: 720)) },
                                        label = { Text("W") }, singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedTextField(
                                        value = game.customHeight.toString(),
                                        onValueChange = { v -> onUpdateGame(game.copy(customHeight = v.filter(Char::isDigit).toIntOrNull() ?: 1600)) },
                                        label = { Text("H") }, singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedTextField(
                                        value = game.customDpi.toString(),
                                        onValueChange = { v -> onUpdateGame(game.copy(customDpi = v.filter(Char::isDigit).toIntOrNull() ?: 280)) },
                                        label = { Text("DPI") }, singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                            Text(
                                "Tip: 720p (720x1600) + ~70% in-game 3D Res keeps HUD readable.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            if (isCustomMode) {
                TweakControlsColumn(
                    profile = effectiveProfile,
                    installedApps = installedApps,
                    onChange = { updated -> onUpdateGame(game.copy(customProfile = updated)) },
                    onPickCompanion = { showCompanionPicker = true }
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(bottom = 2.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                effectiveProfile.allowedCompanionPkg?.let { comp ->
                    FilledTonalButton(
                        onClick = { onLaunchCompanion(comp) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.MusicNote, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Companion", maxLines = 1)
                    }
                }
                OutlinedButton(
                    onClick = { onApplyOnly(game, effectiveProfile) },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Apply Only", maxLines = 1)
                }
            }
            Button(
                onClick = { onApplyAndLaunch(game, effectiveProfile) },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.PlayArrow, null)
                Spacer(Modifier.width(6.dp))
                Text("Apply & Launch $label", fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }

    if (showCompanionPicker) {
        AppPickerDialog(
            title = "Pick Allowed Companion App",
            apps = installedApps,
            onPick = { app ->
                onUpdateGame(game.copy(customProfile = effectiveProfile.copy(allowedCompanionPkg = app.packageName)))
                showCompanionPicker = false
            },
            onDismiss = { showCompanionPicker = false }
        )
    }
}
