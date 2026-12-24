package com.ambatugayme.tuner.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ambatugayme.tuner.data.JsonCodec
import com.ambatugayme.tuner.model.InstalledAppInfo
import com.ambatugayme.tuner.model.TweakProfile
import com.ambatugayme.tuner.model.starterBalancedProfile
import com.ambatugayme.tuner.ui.components.GlassCard
import java.util.UUID

@Composable
fun ProfilesScreen(
    profiles: List<TweakProfile>,
    installedApps: List<InstalledAppInfo>,
    onSaveProfiles: (List<TweakProfile>) -> Unit,
    onShowMessage: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var editing by remember { mutableStateOf<TweakProfile?>(null) }
    var showCompanionPicker by remember { mutableStateOf(false) }
    var exportJson by remember { mutableStateOf<String?>(null) }
    var showImport by remember { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxSize().padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        GlassCard {
            Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { if (editing != null) editing = null else onBack() }) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back")
                }
                Text(
                    text = if (editing != null) editing!!.name else "Profiles",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                if (editing == null) {
                    IconButton(onClick = { showImport = true }) { Icon(Icons.Rounded.FileDownload, "Import") }
                    IconButton(onClick = { exportJson = JsonCodec.profilesToJson(profiles, true) }) { Icon(Icons.Rounded.FileUpload, "Export All") }
                    IconButton(onClick = {
                        editing = starterBalancedProfile().copy(id = UUID.randomUUID().toString(), name = "New Profile")
                    }) { Icon(Icons.Rounded.Add, "New") }
                } else {
                    Button(onClick = {
                        val ed = editing!!.copy(name = editing!!.name.trim().ifBlank { "Profile" })
                        val next = if (profiles.any { it.id == ed.id }) profiles.map { if (it.id == ed.id) ed else it } else profiles + ed
                        onSaveProfiles(next)
                        editing = null
                        onShowMessage("Saved '${ed.name}'")
                    }) { Text("Save") }
                }
            }
        }

        val current = editing
        if (current == null) {
            LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(profiles, key = { it.id }) { p ->
                    GlassCard(onClick = { editing = p }) {
                        Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(p.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                Text(
                                    "Power: ${p.powerMode} · Companion: ${p.allowedCompanionPkg?.substringAfterLast('.') ?: "None"}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = {
                                onSaveProfiles(profiles + p.copy(id = UUID.randomUUID().toString(), name = "${p.name} Copy"))
                                onShowMessage("Cloned '${p.name}'")
                            }) { Icon(Icons.Rounded.ContentCopy, "Clone") }
                            IconButton(onClick = { exportJson = JsonCodec.profileToJson(p) }) {
                                Icon(Icons.Rounded.FileUpload, "Export")
                            }
                            IconButton(onClick = {
                                if (profiles.size <= 1) onShowMessage("Keep at least 1 profile")
                                else {
                                    onSaveProfiles(profiles.filterNot { it.id == p.id })
                                    onShowMessage("Deleted '${p.name}'")
                                }
                            }) { Icon(Icons.Rounded.DeleteOutline, "Delete", tint = MaterialTheme.colorScheme.error) }
                        }
                    }
                }
            }
        } else {
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = current.name,
                    onValueChange = { editing = current.copy(name = it) },
                    label = { Text("Profile Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                TweakEditor(
                    profile = current,
                    installedApps = installedApps,
                    onChange = { editing = it },
                    onPickCompanion = { showCompanionPicker = true }
                )
            }
        }
    }

    if (showCompanionPicker && editing != null) {
        AppPickerDialog(
            title = "Allowed Companion App",
            apps = installedApps,
            onPick = { app ->
                editing = editing?.copy(allowedCompanionPkg = app.packageName)
                showCompanionPicker = false
            },
            onDismiss = { showCompanionPicker = false }
        )
    }

    exportJson?.let { json ->
        AlertDialog(
            onDismissRequest = { exportJson = null },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            textContentColor = MaterialTheme.colorScheme.onSurface,
            title = { Text("Export JSON") },
            text = {
                OutlinedTextField(
                    value = json, onValueChange = {}, readOnly = true,
                    textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                    modifier = Modifier.fillMaxWidth().height(220.dp)
                )
            },
            confirmButton = {
                Button(onClick = {
                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    cm.setPrimaryClip(ClipData.newPlainText("AmbatuGayme Profile", json))
                    onShowMessage("Copied JSON")
                    exportJson = null
                }) { Text("Copy") }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = {
                        val send = Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_TEXT, json) }
                        context.startActivity(Intent.createChooser(send, "Share JSON"))
                    }) { Text("Share") }
                    TextButton(onClick = { exportJson = null }) { Text("Close") }
                }
            }
        )
    }

    if (showImport) {
        var jsonIn by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showImport = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            textContentColor = MaterialTheme.colorScheme.onSurface,
            title = { Text("Import JSON") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalButton(onClick = {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        jsonIn = cm.primaryClip?.getItemAt(0)?.text?.toString().orEmpty()
                    }, modifier = Modifier.fillMaxWidth()) { Text("Paste Clipboard") }
                    OutlinedTextField(
                        value = jsonIn, onValueChange = { jsonIn = it },
                        placeholder = { Text("Paste JSON...") },
                        textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                        modifier = Modifier.fillMaxWidth().height(180.dp)
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val parsed = runCatching { JsonCodec.profilesFromJson(jsonIn, regenerateIds = true) }.getOrDefault(emptyList())
                    if (parsed.isEmpty()) onShowMessage("Invalid JSON")
                    else {
                        onSaveProfiles(profiles + parsed)
                        onShowMessage("Imported ${parsed.size} profile(s)")
                        showImport = false
                    }
                }) { Text("Import") }
            },
            dismissButton = { TextButton(onClick = { showImport = false }) { Text("Cancel") } }
        )
    }
}
