package com.ambatugayme.tuner.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material3.AssistChip
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ambatugayme.tuner.model.ShizukuStatus

private val DiagnosticChips = listOf(
    "Display" to "wm size && wm density",
    "Thermal" to "dumpsys thermalservice | head -n 20",
    "Sensor Probe" to "dumpsys thermalservice | grep 'Temperature{' | head -n 20; ls /sys/class/devfreq 2>/dev/null",
    "Power Mode" to "settings get system power_mode",
    "App Scale" to "device_config list game_overlay",
    "PowerKeeper" to "appops get com.miui.powerkeeper"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConsoleSheet(
    logs: List<String>,
    shizukuStatus: ShizukuStatus,
    onRunCommand: (String) -> Unit,
    onClearLogs: () -> Unit,
    onFixShizuku: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var inputCmd by remember { mutableStateOf("") }
    val scrollState = rememberScrollState()

    LaunchedEffect(logs.size) { scrollState.animateScrollTo(scrollState.maxValue) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Shell Console",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = {
                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    cm.setPrimaryClip(ClipData.newPlainText("AmbatuGayme Log", logs.joinToString("\n")))
                }) {
                    Icon(Icons.Rounded.ContentCopy, "Copy Log", modifier = Modifier.size(18.dp))
                }
                TextButton(onClick = onClearLogs) {
                    Text("Clear", maxLines = 1, softWrap = false)
                }
            }
            if (shizukuStatus != ShizukuStatus.READY) {
                TextButton(onClick = onFixShizuku) {
                    Text("${shizukuStatus.label} — Tap to connect", maxLines = 1)
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DiagnosticChips.forEach { (label, cmd) ->
                    AssistChip(onClick = { onRunCommand(cmd) }, label = { Text(label, maxLines = 1, softWrap = false) })
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(240.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFF0A0C10))
                    .padding(12.dp)
                    .verticalScroll(scrollState)
            ) {
                SelectionContainer {
                    Text(
                        text = if (logs.isEmpty()) "$ Ready." else logs.joinToString("\n"),
                        color = Color(0xFFD6F7E2),
                        fontFamily = FontFamily.Monospace,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = inputCmd,
                    onValueChange = { inputCmd = it },
                    placeholder = { Text("Enter shell command") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = {
                    val cmd = inputCmd.trim()
                    if (cmd.isNotEmpty()) { onRunCommand(cmd); inputCmd = "" }
                }) {
                    Icon(Icons.AutoMirrored.Rounded.Send, "Run")
                }
            }
            Spacer(Modifier.height(10.dp))
        }
    }
}
