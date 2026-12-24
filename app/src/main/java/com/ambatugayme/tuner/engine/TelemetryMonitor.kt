package com.ambatugayme.tuner.engine

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import com.ambatugayme.tuner.data.AppStorage
import com.ambatugayme.tuner.model.ShizukuStatus
import com.ambatugayme.tuner.model.TelemetryState
import com.ambatugayme.tuner.model.computeSwFromDensity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale

class TelemetryMonitor(
    context: Context,
    private val shizuku: ShizukuEngine,
    private val storage: AppStorage,
    private val scope: CoroutineScope
) {
    private val appContext = context.applicationContext
    private val _state = MutableStateFlow(TelemetryState())
    val state: StateFlow<TelemetryState> = _state.asStateFlow()

    private var expandedMode = false
    private var cooldownJob: Job? = null

    init {
        scope.launch(Dispatchers.IO) {
            var tick = 0
            while (true) {
                readNativeMetrics()
                shizuku.refreshStatus()
                val status = shizuku.status.value
                _state.update { it.copy(shizukuStatus = status) }
                if (status == ShizukuStatus.READY) {
                    val pending = storage.getPendingCooldownPowerMode()
                    if (!pending.isNullOrBlank() && cooldownJob?.isActive != true) {
                        shizuku.exec("settings put system power_mode $pending")
                        storage.setPendingCooldownPowerMode(null)
                    }
                    if (expandedMode || tick % 3 == 0) readShizukuMetrics()
                } else {
                    val label = if (status == ShizukuStatus.BINDING) "Connecting" else "—"
                    _state.update {
                        it.copy(
                            wmSize = label,
                            thermalLabel = label,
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
        if (expanded) refreshNow()
    }

    fun setBusy(message: String?) {
        _state.update { it.copy(busyMessage = message) }
    }

    fun refreshNow() {
        scope.launch(Dispatchers.IO) {
            readNativeMetrics()
            shizuku.refreshStatus()
            val status = shizuku.status.value
            _state.update { it.copy(shizukuStatus = status) }
            if (status == ShizukuStatus.READY) readShizukuMetrics()
        }
    }

    private fun readNativeMetrics() {
        val bm = appContext.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val tempTenths = bm?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0
        val level = bm?.getIntExtra(BatteryManager.EXTRA_LEVEL, 0) ?: 0
        val scale = bm?.getIntExtra(BatteryManager.EXTRA_SCALE, 100)?.coerceAtLeast(1) ?: 100
        val am = appContext.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val mi = ActivityManager.MemoryInfo()
        am.getMemoryInfo(mi)
        _state.update {
            it.copy(
                batteryTempC = tempTenths / 10f,
                batteryPercent = (level * 100) / scale,
                freeRamMb = (mi.availMem / (1024 * 1024)).toInt(),
                totalRamMb = (mi.totalMem / (1024 * 1024)).toInt()
            )
        }
    }

    private suspend fun readShizukuMetrics() {
        val script = """
            echo "WM=$(wm size 2>/dev/null | tr '\n' '|' | sed 's/|$//')"
            echo "WD=$(wm density 2>/dev/null | tr '\n' '|' | sed 's/|$//')"
            echo "THL=$(dumpsys thermalservice 2>/dev/null | sed -n 's/.*Thermal Status: *\([0-9]\).*/\1/p' | head -n 1)"
            dumpsys thermalservice 2>/dev/null | grep 'Temperature{' | head -n 20 | sed 's/^/THM=/'
            echo "C0=$(cat /sys/devices/system/cpu/cpu0/cpufreq/scaling_cur_freq 2>/dev/null || echo '-')"
            echo "C4=$(cat /sys/devices/system/cpu/cpu4/cpufreq/scaling_cur_freq 2>/dev/null || echo '-')"
            echo "GCLK=$(cat /sys/class/kgsl/kgsl-3d0/gpuclk 2>/dev/null || cat /sys/class/devfreq/*kgsl*/cur_freq 2>/dev/null | head -n 1 || echo '-')"
            echo "GTMP=$(cat /sys/class/kgsl/kgsl-3d0/temp 2>/dev/null || echo '-')"
            for z in /sys/class/thermal/thermal_zone*; do
              t=$(cat "${'$'}z/type" 2>/dev/null)
              case "${'$'}t" in
                *gpu*|*gpuss*|*cpu*|*tsens*|*soc*)
                  v=$(cat "${'$'}z/temp" 2>/dev/null)
                  [ -n "${'$'}v" ] && echo "TZ=${'$'}t=${'$'}v" ;;
              esac
            done
        """.trimIndent()
        val res = shizuku.exec(script)
        if (res.disconnected || res.output.isBlank()) return

        var physW = _state.value.physicalWidth
        var physH = _state.value.physicalHeight
        var physD = _state.value.physicalDensity
        var curSize = "—"
        var curW = physW
        var curH = physH
        var curD = physD
        var thLevel = -1
        var c0 = "-"
        var c4 = "-"
        var gclk = "-"
        var gtmpRaw: String? = null
        var cpuTemp: Float? = null
        var gpuTemp: Float? = null

        res.output.lines().forEach { line ->
            when {
                line.startsWith("WM=") -> {
                    val raw = line.removePrefix("WM=")
                    parseDims(raw.substringAfter("Physical size:", "").substringBefore("|"))?.let {
                        physW = it.first; physH = it.second
                    }
                    val ov = raw.substringAfter("Override size:", "").substringBefore("|").trim()
                    val ovDims = parseDims(ov)
                    if (ovDims != null) {
                        curW = ovDims.first; curH = ovDims.second; curSize = "${curW}×${curH}"
                    } else {
                        curW = physW; curH = physH; curSize = "${physW}×${physH}"
                    }
                }
                line.startsWith("WD=") -> {
                    val raw = line.removePrefix("WD=")
                    raw.substringAfter("Physical density:", "").substringBefore("|").trim().toIntOrNull()?.let { physD = it }
                    val ov = raw.substringAfter("Override density:", "").substringBefore("|").trim().toIntOrNull()
                    curD = ov ?: physD
                }
                line.startsWith("THL=") -> thLevel = line.removePrefix("THL=").trim().toIntOrNull() ?: -1
                line.startsWith("THM=") -> {
                    val body = line.removePrefix("THM=")
                    val v = Regex("mValue=([-0-9.]+)").find(body)?.groupValues?.get(1)?.toFloatOrNull()
                    val type = Regex("mType=([0-9]+)").find(body)?.groupValues?.get(1)?.toIntOrNull()
                    if (v != null && v in 10f..115f) {
                        if (type == 0 && cpuTemp == null) cpuTemp = v
                        if (type == 1 && gpuTemp == null) gpuTemp = v
                    }
                }
                line.startsWith("C0=") -> c0 = line.removePrefix("C0=").trim()
                line.startsWith("C4=") -> c4 = line.removePrefix("C4=").trim()
                line.startsWith("GCLK=") -> gclk = line.removePrefix("GCLK=").trim()
                line.startsWith("GTMP=") -> gtmpRaw = line.removePrefix("GTMP=").trim()
                line.startsWith("TZ=") -> {
                    val body = line.removePrefix("TZ=")
                    val t = body.substringBefore("=").lowercase(Locale.US)
                    val v = body.substringAfter("=", "").trim().toFloatOrNull()
                    if (v != null) {
                        val c = if (v > 1000f) v / 1000f else v
                        if (c in 10f..115f) {
                            if (gpuTemp == null && (t.contains("gpu") || t.contains("gpuss"))) gpuTemp = c
                            else if (cpuTemp == null && (t.contains("cpu") || t.contains("tsens") || t.contains("soc"))) cpuTemp = c
                        }
                    }
                }
            }
        }
        if (gpuTemp == null) {
            gtmpRaw?.toFloatOrNull()?.let { v ->
                val c = if (v > 1000f) v / 1000f else v
                if (c in 10f..115f) gpuTemp = c
            }
        }
        val cpuClk = listOfNotNull(
            c0.toLongOrNull()?.let { "${it / 1000}" },
            c4.toLongOrNull()?.let { "${it / 1000}" }
        ).joinToString(" / ").let { if (it.isBlank()) "Restricted" else "$it MHz" }
        val gpuClk = gclk.toLongOrNull()?.let {
            val mhz = if (it > 10_000_000L) it / 1_000_000L else if (it > 10_000L) it / 1000L else it
            "$mhz MHz"
        } ?: "Restricted"
        val thLabel = when (thLevel) {
            0 -> "Lv 0 · Normal"
            1 -> "Lv 1 · Light"
            2 -> "Lv 2 · Moderate"
            3 -> "Lv 3 · Severe"
            in 4..9 -> "Lv $thLevel · Critical"
            else -> "Normal"
        }
        _state.update {
            it.copy(
                wmSize = curSize,
                wmDensity = curD,
                physicalWidth = physW,
                physicalHeight = physH,
                physicalDensity = physD,
                smallestWidthDp = computeSwFromDensity(curW, curH, curD),
                thermalLevel = thLevel,
                thermalLabel = thLabel,
                cpuClockText = cpuClk,
                cpuTempText = cpuTemp?.let { c -> String.format(Locale.US, "%.1f°C", c) } ?: "Restricted",
                gpuClockText = gpuClk,
                gpuTempText = gpuTemp?.let { c -> String.format(Locale.US, "%.1f°C", c) } ?: "Restricted"
            )
        }
    }

    private fun parseDims(text: String): Pair<Int, Int>? {
        val clean = text.trim().lowercase(Locale.US)
        val x = clean.indexOf('x')
        if (x <= 0) return null
        val w = clean.substring(0, x).toIntOrNull() ?: return null
        val h = clean.substring(x + 1).toIntOrNull() ?: return null
        return w to h
    }

    fun startCooldown(durationSec: Int) {
        if (cooldownJob?.isActive == true) return
        val safeSec = durationSec.coerceIn(30, 600)
        cooldownJob = scope.launch(Dispatchers.IO) {
            if (shizuku.status.value == ShizukuStatus.READY) {
                val prev = shizuku.exec("settings get system power_mode").output.trim()
                val restoreVal = if (prev.isBlank() || prev == "null") "middle" else prev
                storage.setPendingCooldownPowerMode(restoreVal)
                shizuku.exec("settings put system power_mode low; am kill-all")
            }
            for (sec in safeSec downTo 1) {
                _state.update {
                    it.copy(cooldownActive = true, cooldownRemainingSec = sec, cooldownDurationSec = safeSec)
                }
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
        val prev = storage.getPendingCooldownPowerMode()
        if (!prev.isNullOrBlank() && shizuku.status.value == ShizukuStatus.READY) {
            shizuku.exec("settings put system power_mode $prev")
            storage.setPendingCooldownPowerMode(null)
        }
        _state.update { it.copy(cooldownActive = false, cooldownRemainingSec = 0) }
    }
}
