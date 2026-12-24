package com.ambatugayme.tuner.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ambatugayme.tuner.model.InstalledAppInfo
import com.ambatugayme.tuner.model.TweakProfile
import com.ambatugayme.tuner.ui.components.AppIconAvatar
import com.ambatugayme.tuner.ui.components.ExpressiveSlider
import com.ambatugayme.tuner.ui.components.GlassCard
import com.ambatugayme.tuner.ui.components.SectionHeading
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TweakEditor(
    profile: TweakProfile,
    installedApps: List<InstalledAppInfo>,
    onChange: (TweakProfile) -> Unit,
    onPickCompanion: () -> Unit,
    modifier: Modifier = Modifier
) {
    val companionLabel = installedApps.firstOrNull { it.packageName == profile.allowedCompanionPkg }?.label
        ?: profile.allowedCompanionPkg

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        GlassCard {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionHeading(
                    title = "Power & Priority",
                    infoTitle = "Power & Priority",
                    infoBody = "Sets system power mode, registers your app in HyperOS game priority, restricts PowerKeeper via safe appops (never disabled), and optionally pre-compiles app code."
                )
                val modes = listOf("high", "middle", "low")
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    modes.forEachIndexed { idx, mode ->
                        SegmentedButton(
                            selected = profile.powerMode == mode,
                            onClick = { onChange(profile.copy(powerMode = mode)) },
                            shape = SegmentedButtonDefaults.itemShape(idx, modes.size),
                            label = { Text(mode.replaceFirstChar { it.uppercase() }) }
                        )
                    }
                }
                TweakSwitch("Game OOM Priority", profile.perfGameOom) { onChange(profile.copy(perfGameOom = it)) }
                TweakSwitch("Restrict PowerKeeper", profile.blockPowerKeeper) { onChange(profile.copy(blockPowerKeeper = it)) }
                TweakSwitch("Speed AOT Compile", profile.compileSpeed) { onChange(profile.copy(compileSpeed = it)) }
                TweakSwitch("Doze Whitelist & Active", profile.whitelistDoze && profile.standbyActive) {
                    onChange(profile.copy(whitelistDoze = it, standbyActive = it))
                }
            }
        }

        GlassCard {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionHeading(
                    title = "Memory & Background",
                    infoTitle = "Memory & Background",
                    infoBody = "Custom RAM limits are optional; leaving them off lets Android and Cached Apps Freezer manage memory without cold-restart stutter. Background killer preserves launcher, keyboard, accessibility tools, Shizuku, AmbatuGayme, target app, and 1 companion app."
                )
                TweakSwitch("Cached Apps Freezer", profile.cachedFreezer) { onChange(profile.copy(cachedFreezer = it)) }
                TweakSwitch("Custom RAM Limits", profile.customRamLimits) { onChange(profile.copy(customRamLimits = it)) }
                if (profile.customRamLimits) {
                    ExpressiveSlider(
                        label = "Max Cached Processes",
                        value = profile.maxCachedProcs.toFloat(),
                        valueRange = 4f..32f,
                        stepSize = 1f,
                        valueFormatter = { "${it.roundToInt()}" },
                        onValueCommitted = { onChange(profile.copy(maxCachedProcs = it.roundToInt())) }
                    )
                    ExpressiveSlider(
                        label = "Max Empty Time",
                        value = (profile.maxEmptyTimeMs / 1000).toFloat(),
                        valueRange = 30f..300f,
                        stepSize = 10f,
                        valueFormatter = { "${it.roundToInt()}s" },
                        onValueCommitted = { onChange(profile.copy(maxEmptyTimeMs = it.roundToInt() * 1000)) }
                    )
                }
                TweakSwitch("Close 3rd-Party Apps", profile.killThirdPartyApps) { onChange(profile.copy(killThirdPartyApps = it)) }

                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        if (profile.allowedCompanionPkg != null) {
                            AppIconAvatar(profile.allowedCompanionPkg, 34.dp)
                            Spacer(Modifier.width(8.dp))
                        }
                        Column {
                            Text("Allowed Companion", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                            Text(
                                companionLabel ?: "None",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (profile.allowedCompanionPkg != null) {
                            IconButton(onClick = { onChange(profile.copy(allowedCompanionPkg = null)) }) {
                                Icon(Icons.Rounded.Clear, "Clear")
                            }
                        }
                        FilledTonalButton(onClick = onPickCompanion) { Text("Pick") }
                    }
                }
            }
        }

        GlassCard {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionHeading(
                    title = "Display, Radios & Security",
                    infoTitle = "Display, Radios & Security",
                    infoBody = "Bluetooth and Location stay unchanged by default. If you turn either toggle on, Revert All strictly restores the original state without turning on anything that was already off. Airplane + Wi-Fi and Anti-Debug run at the very end."
                )
                TweakSwitch("Lock 60Hz Refresh", profile.lock60Hz) { onChange(profile.copy(lock60Hz = it)) }
                TweakSwitch("Disable Window Blurs", profile.disableBlurs) { onChange(profile.copy(disableBlurs = it)) }
                TweakSwitch("Reduce Transparency", profile.reduceTransparency) { onChange(profile.copy(reduceTransparency = it)) }
                TweakSwitch("Disable UI Animations", profile.disableAnimations) { onChange(profile.copy(disableAnimations = it)) }
                TweakSwitch("Disable Location (GPS)", profile.disableLocation) { onChange(profile.copy(disableLocation = it)) }
                TweakSwitch("Disable Bluetooth", profile.disableBluetooth) { onChange(profile.copy(disableBluetooth = it)) }
                TweakSwitch("Airplane + Keep Wi-Fi", profile.airplaneKeepWifi) { onChange(profile.copy(airplaneKeepWifi = it)) }
                TweakSwitch("Auto-Disable Debugging", profile.autoDisableAdb) { onChange(profile.copy(autoDisableAdb = it)) }
            }
        }
    }
}

@Composable
private fun TweakSwitch(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f).padding(end = 8.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
