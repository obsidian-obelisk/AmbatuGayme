package com.ambatugayme.tuner.ui.components

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.unit.dp
import com.ambatugayme.tuner.model.InstalledAppInfo
import com.ambatugayme.tuner.model.TweakProfile
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TweakControlsColumn(
    profile: TweakProfile,
    installedApps: List<InstalledAppInfo>,
    onChange: (TweakProfile) -> Unit,
    onPickCompanion: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showAdvanced by remember { mutableStateOf(false) }
    val companionLabel = installedApps.firstOrNull { it.packageName == profile.allowedCompanionPkg }?.label
        ?: profile.allowedCompanionPkg

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Power Mode", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        val modes = listOf("high", "middle", "low")
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            modes.forEachIndexed { idx, mode ->
                SegmentedButton(
                    selected = profile.powerMode == mode,
                    onClick = { onChange(profile.copy(powerMode = mode)) },
                    shape = SegmentedButtonDefaults.itemShape(idx, modes.size),
                    label = { Text(mode.replaceFirstChar { it.uppercase() }) }
                )
            }
        }

        SectionCard("Performance & Thermals") {
            SwitchRow("HyperOS Game OOM & RT List", profile.perfGameOom) { onChange(profile.copy(perfGameOom = it)) }
            SwitchRow("Block PowerKeeper (AppOps)", profile.blockPowerKeeper) { onChange(profile.copy(blockPowerKeeper = it)) }
            SwitchRow("Disable Thermal Throttling", profile.thermalOverride) { onChange(profile.copy(thermalOverride = it)) }
            SwitchRow("Speed AOT Compile Game", profile.compileSpeed) { onChange(profile.copy(compileSpeed = it)) }
            SwitchRow("Doze Whitelist & Active Bucket", profile.whitelistDoze && profile.standbyActive) {
                onChange(profile.copy(whitelistDoze = it, standbyActive = it))
            }
        }

        SectionCard("RAM & Background") {
            Text("Max Cached Processes: ${profile.maxCachedProcs}", style = MaterialTheme.typography.bodyMedium)
            Slider(
                value = profile.maxCachedProcs.toFloat(),
                onValueChange = { onChange(profile.copy(maxCachedProcs = it.roundToInt())) },
                valueRange = 2f..16f
            )
            Text("Max Empty Time: ${profile.maxEmptyTimeMs / 1000}s", style = MaterialTheme.typography.bodyMedium)
            Slider(
                value = (profile.maxEmptyTimeMs / 1000).toFloat(),
                onValueChange = { onChange(profile.copy(maxEmptyTimeMs = it.roundToInt() * 1000)) },
                valueRange = 5f..60f
            )
            SwitchRow("Cached Apps Freezer", profile.cachedFreezer) { onChange(profile.copy(cachedFreezer = it)) }
            SwitchRow("Kill 3rd-Party Background Apps", profile.killThirdPartyApps) { onChange(profile.copy(killThirdPartyApps = it)) }

            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    if (profile.allowedCompanionPkg != null) {
                        AppIconAvatar(profile.allowedCompanionPkg, 34.dp)
                        Spacer(Modifier.width(8.dp))
                    }
                    Column {
                        Text("Allowed Companion App", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                        Text(companionLabel ?: "None (kill all 3rd-party)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (profile.allowedCompanionPkg != null) {
                        IconButton(onClick = { onChange(profile.copy(allowedCompanionPkg = null)) }) {
                            Icon(Icons.Rounded.Clear, contentDescription = "Clear Companion")
                        }
                    }
                    FilledTonalButton(onClick = onPickCompanion) { Text("Pick") }
                }
            }
        }

        SectionCard("Display, Radios & Anti-Cheat") {
            SwitchRow("Lock 60Hz Refresh Rate", profile.lock60Hz) { onChange(profile.copy(lock60Hz = it)) }
            SwitchRow("Disable Window Blurs", profile.disableBlurs) { onChange(profile.copy(disableBlurs = it)) }
            SwitchRow("Reduce Transparency", profile.reduceTransparency) { onChange(profile.copy(reduceTransparency = it)) }
            SwitchRow("Disable UI Animations", profile.disableAnimations) { onChange(profile.copy(disableAnimations = it)) }
            SwitchRow("Disable Location & Bluetooth", profile.disableLocation && profile.disableBluetooth) {
                onChange(profile.copy(disableLocation = it, disableBluetooth = it))
            }
            SwitchRow("Airplane Mode + Keep Wi-Fi", profile.airplaneKeepWifi) { onChange(profile.copy(airplaneKeepWifi = it)) }
            SwitchRow("Auto-Disable USB & Wireless Debugging", profile.autoDisableAdb) { onChange(profile.copy(autoDisableAdb = it)) }
        }

        Surface(
            modifier = Modifier.fillMaxWidth().animateContentSize(),
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.85f)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                TextButton(onClick = { showAdvanced = !showAdvanced }, modifier = Modifier.fillMaxWidth()) {
                    Text("Advanced Details", modifier = Modifier.weight(1f))
                    Icon(if (showAdvanced) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, null)
                }
                if (showAdvanced) {
                    Text(
                        "• PowerKeeper uses appops deny (never disable/uninstall) to prevent HyperOS bootloops.\n" +
                            "• Game OOM registers your game in perf_proc_game_List for RAM priority.\n" +
                            "• Auto-Disable ADB turns off adb_enabled & adb_wifi_enabled last so Fortnite doesn't kick you; re-enable Wireless Debugging + Shizuku before Revert All.\n" +
                            "• Background killer preserves AmbatuGayme, Shizuku, launcher, keyboard, game & 1 chosen companion app.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionCard(title: String, content: @Composable () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.86f)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            content()
        }
    }
}

@Composable
private fun SwitchRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f).padding(end = 8.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
