package com.ambatugayme.tuner.ui.components

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ambatugayme.tuner.model.ShizukuStatus
import com.ambatugayme.tuner.model.TelemetryState
import java.util.Locale

@Composable
fun TelemetryBar(
    telemetry: TelemetryState,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onFixShizuku: () -> Unit,
    onStartCooldown: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var cooldownSec by remember { mutableIntStateOf(120) }
    val isHot = telemetry.batteryTempC >= 41.0f
    val tempColor = if (isHot) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
    val dotColor = when (telemetry.shizukuStatus) {
        ShizukuStatus.READY -> Color(0xFF4ADE80)
        ShizukuStatus.BINDING -> Color(0xFFFACC15)
        else -> MaterialTheme.colorScheme.error
    }
    val ramText = String.format(Locale.US, "%.1f GB", telemetry.freeRamMb / 1024f)
    val shortDisp = if (telemetry.wmSize.contains("×") && telemetry.smallestWidthDp > 0) {
        "${telemetry.wmSize.substringBefore("×")}p·${telemetry.smallestWidthDp}dp"
    } else telemetry.wmSize

    GlassCard(
        highEmphasis = true,
        alphaOverride = 0.92f,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .animateContentSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onToggleExpand() }
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(Modifier.size(9.dp).clip(CircleShape).background(dotColor))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Thermostat, null, tint = tempColor, modifier = Modifier.size(16.dp))
                        Text(String.format(Locale.US, "%.1f°C", telemetry.batteryTempC), style = MaterialTheme.typography.labelLarge, color = tempColor, fontWeight = FontWeight.Bold)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.BatteryChargingFull, null, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(15.dp))
                        Text("${telemetry.batteryPercent}%", style = MaterialTheme.typography.labelLarge)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Memory, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(2.dp))
                        Text(ramText, style = MaterialTheme.typography.labelMedium)
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (shortDisp != "—") GlassPill(shortDisp)
                    Icon(if (expanded) Icons.Rounded.ExpandMore else Icons.Rounded.ExpandLess, "Toggle Telemetry")
                }
            }

            if (expanded) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MetricTile("Shizuku", telemetry.shizukuStatus.label, Modifier.weight(1f))
                    MetricTile("Display", if (telemetry.wmDensity > 0) "${telemetry.wmSize}·${telemetry.wmDensity}dpi" else telemetry.wmSize, Modifier.weight(1f))
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val thColor = when {
                        telemetry.thermalLevel >= 3 -> MaterialTheme.colorScheme.error
                        telemetry.thermalLevel >= 1 -> Color(0xFFFACC15)
                        else -> MaterialTheme.colorScheme.onSurface
                    }
                    MetricTile("Thermal", telemetry.thermalLabel, Modifier.weight(1f), valueColor = thColor)
                    MetricTile("CPU", "${telemetry.cpuClockText} · ${telemetry.cpuTempText}", Modifier.weight(1f))
                }
                val gpuVal = if (telemetry.gpuClockText == "Restricted" && telemetry.gpuTempText == "Restricted") {
                    "Restricted by kernel"
                } else "${telemetry.gpuClockText} · ${telemetry.gpuTempText}"
                MetricTile("GPU", gpuVal, Modifier.fillMaxWidth(), muted = gpuVal.startsWith("Restricted"))

                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(60 to "1m", 120 to "2m", 300 to "5m").forEach { (sec, lbl) ->
                        FilterChip(selected = cooldownSec == sec, onClick = { cooldownSec = sec }, label = { Text(lbl) })
                    }
                    Spacer(Modifier.weight(1f))
                    if (telemetry.shizukuStatus != ShizukuStatus.READY) {
                        TextButton(onClick = onFixShizuku) { Text("Connect") }
                    }
                }
                Button(
                    onClick = { onStartCooldown(cooldownSec) },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0E7490), contentColor = Color(0xFFE0F7FA)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.AcUnit, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Ambatukul Cooldown (${cooldownSec / 60}m)", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun MetricTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
    muted: Boolean = false
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.65f),
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(Modifier.padding(horizontal = 10.dp, vertical = 7.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                value,
                style = MaterialTheme.typography.labelMedium,
                color = if (muted) MaterialTheme.colorScheme.onSurfaceVariant else valueColor,
                fontWeight = if (muted) FontWeight.Normal else FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun AmbatukulCooldownOverlay(remainingSec: Int, totalSec: Int, batteryTempC: Float, onCancel: () -> Unit) {
    val progress = (remainingSec.toFloat() / totalSec.coerceAtLeast(1)).coerceIn(0f, 1f)
    Box(Modifier.fillMaxSize().background(Color.Black), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Box(contentAlignment = Alignment.Center) {
                CircularProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.size(164.dp),
                    color = Color(0xFF38BDF8).copy(alpha = 0.7f),
                    trackColor = Color.White.copy(alpha = 0.1f),
                    strokeWidth = 6.dp
                )
                Text(
                    String.format(Locale.US, "%02d:%02d", remainingSec / 60, remainingSec % 60),
                    style = MaterialTheme.typography.displayMedium,
                    color = Color.White.copy(alpha = 0.78f)
                )
            }
            Text(
                String.format(Locale.US, "Cooling • %.1f°C", batteryTempC),
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.55f)
            )
            OutlinedButton(onClick = onCancel) {
                Text("Stop & Restore", color = Color.White.copy(alpha = 0.75f))
            }
        }
    }
}
