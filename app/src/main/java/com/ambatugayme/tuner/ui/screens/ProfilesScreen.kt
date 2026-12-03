package com.ambatugayme.tuner.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ambatugayme.tuner.data.ProfileJsonCodec
import com.ambatugayme.tuner.model.InstalledAppInfo
import com.ambatugayme.tuner.model.MAX_PROFILE_ID
import com.ambatugayme.tuner.model.TweakProfile
import com.ambatugayme.tuner.model.defaultBalancedProfile
import com.ambatugayme.tuner.model.defaultMaxProfile
import com.ambatugayme.tuner.ui.components.TweakControlsColumn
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
    var showImportDialog by remember { mutableStateOf(false) }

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
                IconButton(onClick = { if (editing != null) editing = null else onBack() }) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back")
                }
                Text(
                    text = if (editing != null) "Edit: ${editing!!.name}" else "Profiles Manager",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f)
                )
                if (editing == null) {
                    IconButton(onClick = { showImportDialog = true }) { Icon(Icons.Rounded.FileDownload, "Import JSON") }
                    IconButton(onClick = { exportJson = ProfileJsonCodec.profilesToJson(profiles, pretty = true) }) {
                        Icon(Icons.Rounded.FileUpload, "Export All JSON")
                    }
                    IconButton(onClick = {
                        val created = defaultMaxProfile().copy(
                            id = UUID.randomUUID().toString(),
                            name = "Custom ${profiles.size + 1}",
                            isPreset = false
                        )
                        editing = created
                    }) { Icon(Icons.Rounded.Add, "New Profile") }
                } else {
                    Button(onClick = {
                        val ed = editing!!
                        val updated = if (profiles.any { it.id == ed.id }) {
                            profiles.map { if (it.id == ed.id) ed else it }
                        } else profiles + ed
                        onSaveProfiles(updated)
                        editing = null
                        onShowMessage("Saved profile '${ed.name}'")
                    }) { Text("Save") }
                }
            }
        }

        val currentEdit = editing
        if (currentEdit == null) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(profiles, key = { it.id }) { p ->
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.86f),
                        modifier = Modifier.fillMaxWidth().clickable { editing = p }
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(p.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                Text(
                                    "Power: ${p.powerMode} • Companion: ${p.allowedCompanionPkg?.substringAfterLast('.') ?: "None"}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = {
                                val clone = p.copy(id = UUID.randomUUID().toString(), name = "${p.name} Copy", isPreset = false)
                                onSaveProfiles(profiles + clone)
                                onShowMessage("Cloned '${p.name}'")
                            }) { Icon(Icons.Rounded.ContentCopy, "Clone") }
                            IconButton(onClick = { exportJson = ProfileJsonCodec.profileToJson(p) }) {
                                Icon(Icons.Rounded.FileUpload, "Export JSON")
                            }
                            if (p.isPreset) {
                                IconButton(onClick = {
                                    val reset = if (p.id == MAX_PROFILE_ID) defaultMaxProfile() else defaultBalancedProfile()
                                    onSaveProfiles(profiles.map { if (it.id == p.id) reset else it })
                                    onShowMessage("Reset '${p.name}' preset")
                                }) { Icon(Icons.Rounded.RestartAlt, "Reset Preset") }
                            } else {
                                IconButton(onClick = {
                                    onSaveProfiles(profiles.filterNot { it.id == p.id })
                                    onShowMessage("Deleted '${p.name}'")
                                }) { Icon(Icons.Rounded.DeleteOutline, "Delete", tint = MaterialTheme.colorScheme.error) }
                            }
                        }
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (!currentEdit.isPreset) {
                    OutlinedTextField(
                        value = currentEdit.name,
                        onValueChange = { editing = currentEdit.copy(name = it) },
                        label = { Text("Profile Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                TweakControlsColumn(
                    profile = currentEdit,
                    installedApps = installedApps,
                    onChange = { editing = it },
                    onPickCompanion = { showCompanionPicker = true }
                )
            }
        }
    }

    if (showCompanionPicker && editing != null) {
        AppPickerDialog(
            title = "Pick 1 Allowed Companion App",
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
            title = { Text("Export Profile JSON") },
            text = {
                OutlinedTextField(
                    value = json,
                    onValueChange = {},
                    readOnly = true,
                    textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                    modifier = Modifier.fillMaxWidth().height(220.dp)
                )
            },
            confirmButton = {
                Button(onClick = {
                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    cm.setPrimaryClip(ClipData.newPlainText("AmbatuGayme Profile", json))
                    onShowMessage("JSON copied to clipboard")
                    exportJson = null
                }) { Text("Copy") }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = {
                        val send = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, json)
                        }
                        context.startActivity(Intent.createChooser(send, "Share Profile JSON"))
                    }) { Text("Share") }
                    TextButton(onClick = { exportJson = null }) { Text("Close") }
                }
            }
        )
    }

    if (showImportDialog) {
        var jsonInput by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showImportDialog = false },
            title = { Text("Import Profile JSON") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalButton(onClick = {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        jsonInput = cm.primaryClip?.getItemAt(0)?.text?.toString().orEmpty()
                    }, modifier = Modifier.fillMaxWidth()) { Text("Paste from Clipboard") }
                    OutlinedTextField(
                        value = jsonInput,
                        onValueChange = { jsonInput = it },
                        placeholder = { Text("Paste JSON object or array...") },
                        textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                        modifier = Modifier.fillMaxWidth().height(180.dp)
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val imported = runCatching { ProfileJsonCodec.profilesFromJson(jsonInput, allowPresetIds = false) }.getOrDefault(emptyList())
                    if (imported.isEmpty()) {
                        onShowMessage("Invalid profile JSON")
                    } else {
                        onSaveProfiles(profiles + imported)
                        onShowMessage("Imported ${imported.size} profile(s)")
                        showImportDialog = false
                    }
                }) { Text("Import") }
            },
            dismissButton = { TextButton(onClick = { showImportDialog = false }) { Text("Cancel") } }
        )
    }
}
