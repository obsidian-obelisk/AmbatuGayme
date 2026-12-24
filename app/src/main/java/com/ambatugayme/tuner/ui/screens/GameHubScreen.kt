package com.ambatugayme.tuner.ui.screens

import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ambatugayme.tuner.model.CUSTOM_PROFILE_ID
import com.ambatugayme.tuner.model.DesktopProfile
import com.ambatugayme.tuner.model.GameConfig
import com.ambatugayme.tuner.model.InstalledAppInfo
import com.ambatugayme.tuner.model.ResolutionMode
import com.ambatugayme.tuner.model.ShizukuStatus
import com.ambatugayme.tuner.model.TweakProfile
import com.ambatugayme.tuner.ui.components.AppIconAvatar
import com.ambatugayme.tuner.ui.components.GlassCard
import com.ambatugayme.tuner.ui.components.GlassPill
import com.ambatugayme.tuner.ui.theme.LocalThemeVisuals
import kotlin.math.roundToInt

@Composable
fun GameHubScreen(
    games: List<GameConfig>,
    profiles: List<TweakProfile>,
    desktopProfiles: List<DesktopProfile>,
    installedApps: List<InstalledAppInfo>,
    shizukuStatus: ShizukuStatus,
    onSelectGame: (GameConfig) -> Unit,
    onOpenProfiles: () -> Unit,
    onOpenAddGames: () -> Unit,
    onFixShizuku: () -> Unit,
    modifier: Modifier = Modifier
) {
    val visuals = LocalThemeVisuals.current
    val labelMap = remember(installedApps) { installedApps.associate { it.packageName to it.label } }
    val profileMap = remember(profiles) { profiles.associateBy { it.id } }
    val desktopMap = remember(desktopProfiles) { desktopProfiles.associateBy { it.id } }

    Column(
        modifier = modifier.fillMaxSize().padding(horizontal = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilledTonalButton(
                onClick = onOpenProfiles,
                shape = RoundedCornerShape((visuals.cornerRadiusDp * 0.7f).dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Rounded.Tune, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Profiles (${profiles.size})", maxLines = 1, softWrap = false)
            }
            Button(
                onClick = onOpenAddGames,
                shape = RoundedCornerShape((visuals.cornerRadiusDp * 0.7f).dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Rounded.Add, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Add Games", maxLines = 1, softWrap = false)
            }
        }

        if (shizukuStatus != ShizukuStatus.READY) {
            GlassCard(onClick = onFixShizuku, borderColor = MaterialTheme.colorScheme.error.copy(alpha = 0.55f)) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.WarningAmber, null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("${shizukuStatus.label} — Tap to connect", style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        if (games.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                GlassCard {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Rounded.SportsEsports, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(48.dp))
                        Text("No Games Added", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            "Tap Add Games to choose your apps.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 112.dp),
                contentPadding = PaddingValues(top = 4.dp, bottom = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(games, key = { it.packageName }) { game ->
                    val title = labelMap[game.packageName] ?: game.packageName.substringAfterLast('.')
                    val pName = if (game.profileId == CUSTOM_PROFILE_ID) "Custom"
                    else profileMap[game.profileId]?.name ?: profiles.firstOrNull()?.name ?: "Profile"
                    val dispTag = when (game.resolutionMode) {
                        ResolutionMode.OFF -> null
                        ResolutionMode.GAME_OVERLAY -> "${(game.overlayDownscale * 100).roundToInt()}%"
                        ResolutionMode.GLOBAL_WM -> game.globalPreset
                        ResolutionMode.DESKTOP_PROFILE -> desktopMap[game.desktopProfileId]?.let { "${it.smallestWidthDp}dp" }
                    }
                    GlassCard(onClick = { onSelectGame(game) }, modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            AppIconAvatar(game.packageName, 70.dp)
                            Text(
                                text = title,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            GlassPill(text = if (dispTag != null) "$pName · $dispTag" else pName)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AppPickerDialog(
    title: String,
    apps: List<InstalledAppInfo>,
    excludedPackages: Set<String> = emptySet(),
    onPick: (InstalledAppInfo) -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(apps, query, excludedPackages) {
        val q = query.trim().lowercase()
        apps.filter {
            it.packageName !in excludedPackages &&
                (q.isEmpty() || it.label.lowercase().contains(q) || it.packageName.lowercase().contains(q))
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        titleContentColor = MaterialTheme.colorScheme.onSurface,
        textContentColor = MaterialTheme.colorScheme.onSurface,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search apps...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                LazyColumn(modifier = Modifier.height(300.dp)) {
                    items(filtered, key = { it.packageName }) { app ->
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable { onPick(app) }.padding(vertical = 8.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            AppIconAvatar(app.packageName, 38.dp)
                            Column(Modifier.weight(1f)) {
                                Text(app.label, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(app.packageName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}
