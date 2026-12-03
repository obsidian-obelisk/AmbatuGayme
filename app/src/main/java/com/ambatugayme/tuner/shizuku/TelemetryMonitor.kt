package com.ambatugayme.tuner.shizuku

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import com.ambatugayme.tuner.model.ShizukuStatus
import com.ambatugayme.tuner.model.TelemetryState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class TelemetryMonitor(
    context: Context,
    private val shizuku: ShizukuEngine,
    private val scope: CoroutineScope
) {
    private val appContext = context.applicationContext
    private val _state = MutableStateFlow(TelemetryState())
    val state: StateFlow<TelemetryState> = _state.asStateFlow()

    private var expandedMode = false
    private var preCooldownPowerMode: String? = null
    private var cooldownJob: Job? = null

    init {
        scope.launch(Dispatchers.IO) {
            var tick = 0
            while (true) {
                readNativeMetrics()
                val status = shizuku.status.value
                _state.update { it.copy(shizukuStatus = status) }
                if (status == ShizukuStatus.READY && (expandedMode || tick % 3 == 0)) {
                    readShizukuMetrics()
                } else if (status != ShizukuStatus.READY) {
                    val label = if (status == ShizukuStatus.BINDING) "Connecting..." else "Needs Shizuku"
                    _state.update {
                        it.copy(
                            wmSize = label,
                            thermalStatus = label,
                            cpuClockText = label,
                            cpuTempText = label,
                            gpuClockText = label,
                            gpuTempText = label
                        )
                    }
                }
                tick++
                delay(if (expandedMode) 2000L else 3000L)
            }
        }
    }

    fun setExpanded(expanded: Boolean) {
        expandedMode = expanded
        if (expanded && shizuku.status.value == ShizukuStatus.READY) {
            scope.launch(Dispatchers.IO) { readShizukuMetrics() }
        }
    }

    private fun readNativeMetrics() {
        val bmIntent = appContext.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val tempTenths = bmIntent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0
        val level = bmIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, 0) ?: 0
        val scale = bmIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100)?.coerceAtLeast(1) ?: 100
        val pct = (level * 100) / scale
        val am = appContext.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val mi = ActivityManager.MemoryInfo()
        am.getMemoryInfo(mi)
        _state.update {
            it.copy(
                batteryTempC = tempTenths / 10f,
                batteryPercent = pct,
                freeRamMb = (mi.availMem / (1024 * 1024)).toInt(),
                totalRamMb = (mi.totalMem / (1024 * 1024)).toInt()
            )
        }
    }

    private suspend fun readShizukuMetrics() {
        val script = """
            echo "WM=$(wm size 2>/dev/null | tr '\n' '|' | sed 's/|$//')"
            echo "TH=$(dumpsys thermalservice 2>/dev/null | grep -iE 'override|thermal status' | head -n 2 | tr '\n' ';')"
            echo "C0=$(cat /sys/devices/system/cpu/cpu0/cpufreq/scaling_cur_freq 2>/dev/null || echo '-')"
            echo "C4=$(cat /sys/devices/system/cpu/cpu4/cpufreq/scaling_cur_freq 2>/dev/null || echo '-')"
            echo "GCLK=$(cat /sys/class/kgsl/kgsl-3d0/gpuclk 2>/dev/null || echo '-')"
            echo "GTMP=$(cat /sys/class/kgsl/kgsl-3d0/temp 2>/dev/null || echo '-')"
            for z in /sys/class/thermal/thermal_zone*; do
              t=$(cat "${'$'}z/type" 2>/dev/null)
              v=$(cat "${'$'}z/temp" 2>/dev/null)
              [ -n "${'$'}t" ] && echo "TZ=${'$'}t=${'$'}v"
            done | head -n 24
        """.trimIndent()
        val res = shizuku.exec(script)
        if (res.disconnected || res.output.isBlank()) return
        var wm = "Default"
        var th = "Normal"
        var c0 = "-"
        var c4 = "-"
        var gclk = "-"
        var gtmp = "-"
        var cpuZoneTemp: String? = null
        res.output.lines().forEach { line ->
            when {
                line.startsWith("WM=") -> {
                    val raw = line.removePrefix("WM=")
                    wm = raw.substringAfter("Override size:", "").trim().ifBlank {
                        raw.substringAfter("Physical size:", "Unknown").substringBefore("|").trim()
                    }
                }
                line.startsWith("TH=") -> {
                    val raw = line.removePrefix("TH=").trim(';', ' ')
                    th = if (raw.isBlank()) "N/A (SELinux)" else raw.replace("Current thermal status:", "Status:").replace("Override status:", "Override:")
                }
                line.startsWith("C0=") -> c0 = line.removePrefix("C0=").trim()
                line.startsWith("C4=") -> c4 = line.removePrefix("C4=").trim()
                line.startsWith("GCLK=") -> gclk = line.removePrefix("GCLK=").trim()
                line.startsWith("GTMP=") -> gtmp = line.removePrefix("GTMP=").trim()
                line.startsWith("TZ=") && cpuZoneTemp == null -> {
                    val body = line.removePrefix("TZ=")
                    val type = body.substringBefore("=").lowercase()
                    val v = body.substringAfter("=", "").trim().toFloatOrNull()
                    if (v != null && (type.contains("cpu") || type.contains("tsens") || type.contains("soc"))) {
                        val c = if (v > 1000f) v / 1000f else v
                        if (c in 10f..115f) cpuZoneTemp = String.format("%.1f°C", c)
                    }
                }
            }
        }
        val cpuClk = listOfNotNull(
            c0.toLongOrNull()?.let { "${it / 1000}" },
            c4.toLongOrNull()?.let { "${it / 1000}" }
        ).joinToString(" / ").let { if (it.isBlank()) "N/A (SELinux)" else "$it MHz" }
        val gpuClk = gclk.toLongOrNull()?.let { "${it / 1_000_000} MHz" } ?: "N/A (SELinux)"
        val gpuTmp = gtmp.toFloatOrNull()?.let {
            val c = if (it > 1000f) it / 1000f else it
            String.format("%.1f°C", c)
        } ?: "N/A (SELinux)"
        _state.update {
            it.copy(
                wmSize = wm,
                thermalStatus = th,
                cpuClockText = cpuClk,
                cpuTempText = cpuZoneTemp ?: "N/A (SELinux)",
                gpuClockText = gpuClk,
                gpuTempText = gpuTmp
            )
        }
    }

    fun startCooldown() {
        if (cooldownJob?.isActive == true) return
        cooldownJob = scope.launch(Dispatchers.IO) {
            if (shizuku.status.value == ShizukuStatus.READY) {
                val prev = shizuku.exec("settings get system power_mode").output.trim()
                preCooldownPowerMode = if (prev.isBlank() || prev == "null") "middle" else prev
                shizuku.exec("settings put system power_mode low; am kill-all")
            } else {
                preCooldownPowerMode = null
            }
            for (sec in 120 downTo 1) {
                _state.update { it.copy(cooldownActive = true, cooldownRemainingSec = sec) }
                delay(1000L)
            }
            finishCooldownRestore()
        }
    }

    fun cancelCooldown() {
        cooldownJob?.cancel()
        cooldownJob = null
        scope.launch(Dispatchers.IO) { finishCooldownRestore() }
    }

    private suspend fun finishCooldownRestore() {
        val prev = preCooldownPowerMode
        preCooldownPowerMode = null
        if (prev != null && shizuku.status.value == ShizukuStatus.READY) {
            shizuku.exec("settings put system power_mode $prev")
        }
        _state.update { it.copy(cooldownActive = false, cooldownRemainingSec = 0) }
    }
}
