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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ambatugayme.tuner.model.ShizukuStatus
import com.ambatugayme.tuner.model.TelemetryState

@Composable
fun TelemetryBar(
    telemetry: TelemetryState,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onFixShizuku: () -> Unit,
    onStartCooldown: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isHot = telemetry.batteryTempC >= 41.0f
    val tempColor = if (isHot) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
    val dotColor = when (telemetry.shizukuStatus) {
        ShizukuStatus.READY -> Color(0xFF4ADE80)
        ShizukuStatus.BINDING -> Color(0xFFFACC15)
        else -> MaterialTheme.colorScheme.error
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .animateContentSize(),
        shape = RoundedCornerShape(24.dp),
        tonalElevation = 6.dp,
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.90f)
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
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(Modifier.size(9.dp).clip(CircleShape).background(dotColor))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Thermostat, null, tint = tempColor, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(3.dp))
                        Text(
                            String.format("%.1f°C", telemetry.batteryTempC),
                            style = MaterialTheme.typography.labelLarge,
                            color = tempColor,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.BatteryChargingFull, null, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(16.dp))
                        Text("${telemetry.batteryPercent}%", style = MaterialTheme.typography.labelLarge)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Memory, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(3.dp))
                        Text("${telemetry.freeRamMb} MB free", style = MaterialTheme.typography.labelMedium)
                    }
                }
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandMore else Icons.Rounded.ExpandLess,
                    contentDescription = "Expand Telemetry"
                )
            }

            if (expanded) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                TelemetryLine("Shizuku", telemetry.shizukuStatus.label)
                TelemetryLine("wm size", telemetry.wmSize)
                TelemetryLine("Thermal", telemetry.thermalStatus)
                TelemetryLine("CPU Clocks / Temp", "${telemetry.cpuClockText}  •  ${telemetry.cpuTempText}")
                TelemetryLine("GPU Clocks / Temp", "${telemetry.gpuClockText}  •  ${telemetry.gpuTempText}")
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (telemetry.shizukuStatus != ShizukuStatus.READY) {
                        TextButton(onClick = onFixShizuku, modifier = Modifier.weight(1f)) {
                            Text("Fix Shizuku")
                        }
                    }
                    Button(
                        onClick = onStartCooldown,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF0E7490),
                            contentColor = Color(0xFFE0F7FA)
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1.4f)
                    ) {
                        Icon(Icons.Rounded.AcUnit, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Ambatukul (2m Cooldown)")
                    }
                }
            }
        }
    }
}

@Composable
private fun TelemetryLine(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Medium)
    }
}

@Composable
fun AmbatukulCooldownOverlay(
    remainingSec: Int,
    batteryTempC: Float,
    onCancel: () -> Unit
) {
    val mins = remainingSec / 60
    val secs = remainingSec % 60
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.padding(24.dp)
        ) {
            Icon(Icons.Rounded.AcUnit, null, tint = Color(0xFF38BDF8).copy(alpha = 0.7f), modifier = Modifier.size(44.dp))
            Text(
                text = String.format("%02d:%02d", mins, secs),
                style = MaterialTheme.typography.displayLarge,
                color = Color.White.copy(alpha = 0.72f)
            )
            Text(
                text = "Ambatukul Cooling Mode • ${String.format("%.1f°C", batteryTempC)}",
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.5f)
            )
            Text(
                text = "Screen dimmed & power_mode low active. Restores automatically.",
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.4f)
            )
            Spacer(Modifier.height(8.dp))
            OutlinedButton(onClick = onCancel) {
                Text("Stop & Restore", color = Color.White.copy(alpha = 0.7f))
            }
        }
    }
}
