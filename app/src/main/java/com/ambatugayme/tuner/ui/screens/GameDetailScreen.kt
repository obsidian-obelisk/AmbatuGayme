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
import com.ambatugayme.tuner.model.DesktopProfile
import com.ambatugayme.tuner.model.GameConfig
import com.ambatugayme.tuner.model.InstalledAppInfo
import com.ambatugayme.tuner.model.ResolutionMode
import com.ambatugayme.tuner.model.TweakProfile
import com.ambatugayme.tuner.ui.components.AppIconAvatar
import com.ambatugayme.tuner.ui.components.ExpressiveSlider
import com.ambatugayme.tuner.ui.components.GlassCard
import com.ambatugayme.tuner.ui.components.SectionHeading
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GameDetailScreen(
    game: GameConfig,
    profiles: List<TweakProfile>,
    desktopProfiles: List<DesktopProfile>,
    installedApps: List<InstalledAppInfo>,
    onBack: () -> Unit,
    onUpdateGame: (GameConfig) -> Unit,
    onRemoveGame: () -> Unit,
    onOpenProfiles: () -> Unit,
    onLaunchCompanion: (String) -> Unit,
    onApplyOnly: (GameConfig, TweakProfile, DesktopProfile?) -> Unit,
    onApplyAndLaunch: (GameConfig, TweakProfile, DesktopProfile?) -> Unit,
    modifier: Modifier = Modifier
) {
    val label = installedApps.firstOrNull { it.packageName == game.packageName }?.label ?: game.packageName
    val baseProfile = profiles.firstOrNull { it.id == game.profileId } ?: profiles.first()
    val isCustom = game.profileId == CUSTOM_PROFILE_ID
    val effectiveProfile = if (isCustom) {
        game.customProfile ?: baseProfile.copy(id = CUSTOM_PROFILE_ID, name = "Custom")
    } else baseProfile
    val chosenDesktop = desktopProfiles.firstOrNull { it.id == game.desktopProfileId }

    var showCompanionPicker by remember { mutableStateOf(false) }
    var wText by remember(game.packageName) { mutableStateOf(game.customWidth.toString()) }
    var hText by remember(game.packageName) { mutableStateOf(game.customHeight.toString()) }
    var dpiText by remember(game.packageName) { mutableStateOf(game.customDpi.toString()) }

    fun syncCustomGame(): GameConfig = if (game.resolutionMode == ResolutionMode.GLOBAL_WM && game.globalPreset == "custom") {
        game.copy(
            customWidth = wText.toIntOrNull()?.coerceIn(360, 1440) ?: game.customWidth,
            customHeight = hText.toIntOrNull()?.coerceIn(640, 3200) ?: game.customHeight,
            customDpi = dpiText.toIntOrNull()?.coerceIn(100, 640) ?: game.customDpi
        )
    } else game

    Column(
        modifier = modifier.fillMaxSize().padding(horizontal = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        GlassCard {
            Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back") }
                AppIconAvatar(game.packageName, 44.dp)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(label, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(game.packageName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                IconButton(onClick = onRemoveGame) {
                    Icon(Icons.Rounded.DeleteOutline, "Remove", tint = MaterialTheme.colorScheme.error)
                }
            }
        }

        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            GlassCard {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Tuning Profile", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                        TextButton(onClick = onOpenProfiles) { Text("Manage") }
                    }
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        profiles.forEach { p ->
                            FilterChip(selected = game.profileId == p.id, onClick = { onUpdateGame(game.copy(profileId = p.id)) }, label = { Text(p.name) })
                        }
                        FilterChip(
                            selected = isCustom,
                            onClick = {
                                val clone = game.customProfile ?: effectiveProfile.copy(id = CUSTOM_PROFILE_ID, name = "Custom")
                                onUpdateGame(game.copy(profileId = CUSTOM_PROFILE_ID, customProfile = clone))
                            },
                            label = { Text("Custom Copy") }
                        )
                    }
                    if (!isCustom) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(
                                "Power: ${effectiveProfile.powerMode} · Companion: ${effectiveProfile.allowedCompanionPkg?.substringAfterLast('.') ?: "None"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = {
                                onUpdateGame(game.copy(profileId = CUSTOM_PROFILE_ID, customProfile = effectiveProfile.copy(id = CUSTOM_PROFILE_ID, name = "Custom")))
                            }) { Text("Edit Copy") }
                        }
                    }
                }
            }

            GlassCard {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionHeading(
                        title = "Display Mode",
                        infoTitle = "Display Mode",
                        infoBody = "• Default: leaves resolution unchanged.\n• App Scale: applies per-app downscaling via Android Game Mode (supported apps only).\n• Screen Res: changes global display resolution.\n• Desktop: applies one of your saved Resolution + Smallest Width profiles."
                    )
                    val modes = ResolutionMode.entries
                    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                        modes.forEachIndexed { idx, mode ->
                            SegmentedButton(
                                selected = game.resolutionMode == mode,
                                onClick = { onUpdateGame(game.copy(resolutionMode = mode)) },
                                shape = SegmentedButtonDefaults.itemShape(idx, modes.size),
                                label = { Text(mode.label, maxLines = 1, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                    when (game.resolutionMode) {
                        ResolutionMode.OFF -> Unit
                        ResolutionMode.GAME_OVERLAY -> {
                            ExpressiveSlider(
                                label = "App Scale Factor",
                                value = game.overlayDownscale,
                                valueRange = 0.50f..0.90f,
                                stepSize = 0.05f,
                                valueFormatter = { "${(it * 100).roundToInt()}%" },
                                onValueCommitted = { v ->
                                    val snapped = (v * 20f).roundToInt() / 20f
                                    onUpdateGame(game.copy(overlayDownscale = snapped))
                                }
                            )
                        }
                        ResolutionMode.GLOBAL_WM -> {
                            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("540p", "720p", "default", "custom").forEach { preset ->
                                    FilterChip(selected = game.globalPreset == preset, onClick = { onUpdateGame(game.copy(globalPreset = preset)) }, label = { Text(preset) })
                                }
                            }
                            if (game.globalPreset == "custom") {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(wText, { wText = it.filter(Char::isDigit) }, label = { Text("W") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                                    OutlinedTextField(hText, { hText = it.filter(Char::isDigit) }, label = { Text("H") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                                    OutlinedTextField(dpiText, { dpiText = it.filter(Char::isDigit) }, label = { Text("DPI") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                                }
                            }
                        }
                        ResolutionMode.DESKTOP_PROFILE -> {
                            if (desktopProfiles.isEmpty()) {
                                Text("No saved Desktop profiles yet. Create one inside Display → Desktop / Smallest Width.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            } else {
                                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    desktopProfiles.forEach { dp ->
                                        FilterChip(
                                            selected = game.desktopProfileId == dp.id,
                                            onClick = { onUpdateGame(game.copy(desktopProfileId = dp.id)) },
                                            label = { Text("${dp.name} (${dp.smallestWidthDp}dp)") }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (isCustom) {
                TweakEditor(
                    profile = effectiveProfile,
                    installedApps = installedApps,
                    onChange = { onUpdateGame(game.copy(customProfile = it)) },
                    onPickCompanion = { showCompanionPicker = true }
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(bottom = 2.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                effectiveProfile.allowedCompanionPkg?.let { comp ->
                    FilledTonalButton(onClick = { onLaunchCompanion(comp) }, shape = RoundedCornerShape(14.dp), modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.MusicNote, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Companion", maxLines = 1)
                    }
                }
                OutlinedButton(
                    onClick = {
                        val synced = syncCustomGame()
                        onUpdateGame(synced)
                        onApplyOnly(synced, effectiveProfile, chosenDesktop)
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                ) { Text("Apply Only", maxLines = 1) }
            }
            Button(
                onClick = {
                    val synced = syncCustomGame()
                    onUpdateGame(synced)
                    onApplyAndLaunch(synced, effectiveProfile, chosenDesktop)
                },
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
            title = "Allowed Companion App",
            apps = installedApps,
            onPick = { app ->
                onUpdateGame(game.copy(customProfile = effectiveProfile.copy(allowedCompanionPkg = app.packageName)))
                showCompanionPicker = false
            },
            onDismiss = { showCompanionPicker = false }
        )
    }
}
