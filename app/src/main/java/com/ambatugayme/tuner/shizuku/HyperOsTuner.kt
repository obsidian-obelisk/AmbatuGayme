package com.ambatugayme.tuner.shizuku

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.view.inputmethod.InputMethodManager
import com.ambatugayme.tuner.data.DeviceSnapshot
import com.ambatugayme.tuner.data.ProfileStore
import com.ambatugayme.tuner.data.SnapshotStore
import com.ambatugayme.tuner.model.GameConfig
import com.ambatugayme.tuner.model.ResolutionMode
import com.ambatugayme.tuner.model.ShizukuStatus
import com.ambatugayme.tuner.model.TweakProfile

data class ApplyOutcome(
    val success: Boolean,
    val message: String,
    val adbDisabled: Boolean = false,
    val needsShizuku: Boolean = false
)

class HyperOsTuner(
    context: Context,
    private val shizuku: ShizukuEngine,
    private val profileStore: ProfileStore,
    private val snapshotStore: SnapshotStore
) {
    private val appContext = context.applicationContext

    suspend fun captureSnapshotIfNeeded(): Boolean {
        if (snapshotStore.hasActiveSnapshot()) return true
        if (shizuku.status.value != ShizukuStatus.READY) return false
        val script = """
            echo "pm=$(settings get system power_mode)"
            echo "oom=$(settings get system perf_game_oom_enable)"
            echo "plist=$(settings get system perf_proc_game_List)"
            echo "urr=$(settings get system user_refresh_rate)"
            echo "prr=$(settings get system peak_refresh_rate)"
            echo "mrr=$(settings get system min_refresh_rate)"
            echo "blurs=$(settings get global disable_window_blurs)"
            echo "rtrans=$(settings get secure accessibility_reduce_transparency)"
            echo "wscale=$(settings get global window_animation_scale)"
            echo "tscale=$(settings get global transition_animation_scale)"
            echo "ascale=$(settings get global animator_duration_scale)"
            echo "loc=$(settings get secure location_mode)"
            echo "bt=$(settings get global bluetooth_on)"
            echo "air=$(settings get global airplane_mode_on)"
            echo "wifi=$(settings get global wifi_on)"
            echo "mcp=$(device_config get activity_manager max_cached_processes)"
            echo "met=$(device_config get activity_manager max_empty_time_millis)"
            echo "frz=$(settings get global cached_apps_freezer)"
            echo "wms=$(wm size 2>/dev/null | sed -n 's/.*Override size: //p' | tr -d '[:space:]')"
            echo "wmd=$(wm density 2>/dev/null | sed -n 's/.*Override density: //p' | tr -d '[:space:]')"
        """.trimIndent()
        val res = shizuku.exec(script)
        if (res.disconnected || res.exitCode != 0 && res.output.isBlank()) return false
        val m = res.output.lines().mapNotNull { line ->
            val idx = line.indexOf('=')
            if (idx > 0) line.substring(0, idx) to line.substring(idx + 1).trim() else null
        }.toMap()
        snapshotStore.saveIfClean(
            DeviceSnapshot(
                powerMode = m["pm"].orEmpty(),
                perfGameOom = m["oom"].orEmpty(),
                perfProcGameList = m["plist"].orEmpty(),
                userRefreshRate = m["urr"].orEmpty(),
                peakRefreshRate = m["prr"].orEmpty(),
                minRefreshRate = m["mrr"].orEmpty(),
                disableWindowBlurs = m["blurs"].orEmpty(),
                reduceTransparency = m["rtrans"].orEmpty(),
                windowScale = m["wscale"].orEmpty(),
                transitionScale = m["tscale"].orEmpty(),
                animatorScale = m["ascale"].orEmpty(),
                locationMode = m["loc"].orEmpty(),
                bluetoothOn = m["bt"].orEmpty(),
                airplaneModeOn = m["air"].orEmpty(),
                wifiOn = m["wifi"].orEmpty(),
                maxCachedProcs = m["mcp"].orEmpty(),
                maxEmptyTime = m["met"].orEmpty(),
                cachedFreezer = m["frz"].orEmpty(),
                wmSizeOverride = m["wms"].orEmpty(),
                wmDensityOverride = m["wmd"].orEmpty()
            )
        )
        return true
    }

    suspend fun applyGlobalResolution(preset: String, w: Int = 720, h: Int = 1600, dpi: Int = 280): ApplyOutcome {
        if (shizuku.status.value != ShizukuStatus.READY) {
            return ApplyOutcome(false, "Shizuku is not ready.", needsShizuku = true)
        }
        captureSnapshotIfNeeded()
        val cmd = when (preset) {
            "540p" -> "wm size 540x1200 && wm density 210"
            "720p" -> "wm size 720x1600 && wm density 280"
            "custom" -> "wm size ${w}x${h} && wm density $dpi"
            else -> "wm size reset && wm density reset"
        }
        val res = shizuku.exec(cmd)
        return ApplyOutcome(res.exitCode == 0, if (res.exitCode == 0) "Resolution updated ($preset)" else res.output)
    }

    suspend fun resetResolutionOnly(): ApplyOutcome {
        if (shizuku.status.value != ShizukuStatus.READY) {
            return ApplyOutcome(false, "Shizuku is not ready.", needsShizuku = true)
        }
        val res = shizuku.exec("wm size reset && wm density reset")
        return ApplyOutcome(res.exitCode == 0, if (res.exitCode == 0) "Resolution reset to device default" else res.output)
    }

    suspend fun applyGameSession(game: GameConfig, profile: TweakProfile): ApplyOutcome {
        if (shizuku.status.value != ShizukuStatus.READY) {
            return ApplyOutcome(false, "Shizuku is not ready.", needsShizuku = true)
        }
        captureSnapshotIfNeeded()
        snapshotStore.addAppliedPackage(
            pkg = game.packageName,
            usedOverlay = game.resolutionMode == ResolutionMode.GAME_OVERLAY,
            usedCompile = profile.compileSpeed
        )
        val cmds = mutableListOf<String>()
        cmds += "settings put system power_mode ${profile.powerMode}"
        if (profile.perfGameOom) {
            val base = "com.tencent.dm,com.mobile.legends,com.miHoYo.bh3.bilibili,${game.packageName}"
            cmds += "settings put system perf_game_oom_enable true"
            cmds += "settings put system perf_proc_game_List \"$base\""
        }
        if (profile.blockPowerKeeper) {
            cmds += "appops set com.miui.powerkeeper WRITE_SETTINGS deny"
            cmds += "appops set com.miui.powerkeeper GET_USAGE_STATS deny"
            cmds += "appops set com.miui.powerkeeper RUN_IN_BACKGROUND deny"
        }
        if (profile.thermalOverride) cmds += "cmd thermalservice override-status 0"
        cmds += "device_config set_sync_disabled_for_tests persistent"
        cmds += "device_config put activity_manager max_cached_processes ${profile.maxCachedProcs}"
        cmds += "device_config put activity_manager max_empty_time_millis ${profile.maxEmptyTimeMs}"
        if (profile.cachedFreezer) cmds += "settings put global cached_apps_freezer enabled"
        if (profile.lock60Hz) {
            cmds += "settings put system user_refresh_rate 60"
            cmds += "settings put system peak_refresh_rate 60.0"
            cmds += "settings put system min_refresh_rate 60.0"
        }
        if (profile.disableBlurs) cmds += "settings put global disable_window_blurs 1"
        if (profile.reduceTransparency) cmds += "settings put secure accessibility_reduce_transparency 1"
        if (profile.disableAnimations) {
            cmds += "settings put global window_animation_scale 0"
            cmds += "settings put global transition_animation_scale 0"
            cmds += "settings put global animator_duration_scale 0"
        }
        if (profile.disableLocation) cmds += "settings put secure location_mode 0"
        if (profile.disableBluetooth) cmds += "svc bluetooth disable"
        if (profile.airplaneKeepWifi) {
            cmds += "cmd connectivity airplane-mode enable && sleep 2 && (cmd wifi set-wifi-enabled enabled; svc wifi enable)"
        }
        if (profile.whitelistDoze) cmds += "dumpsys deviceidle whitelist +${game.packageName}"
        if (profile.standbyActive) cmds += "am set-standby-bucket ${game.packageName} active"
        profile.allowedCompanionPkg?.takeIf { it.isNotBlank() }?.let { comp ->
            cmds += "dumpsys deviceidle whitelist +$comp"
            cmds += "am set-standby-bucket $comp active"
        }
        shizuku.exec(cmds.joinToString("; "))
        if (profile.compileSpeed) {
            shizuku.exec("cmd package compile -m speed -f ${game.packageName}")
        }
        if (profile.killThirdPartyApps) {
            forceStopBackgroundApps(game.packageName, profile.allowedCompanionPkg)
        }
        when (game.resolutionMode) {
            ResolutionMode.GAME_OVERLAY -> {
                shizuku.exec(
                    "device_config put game_overlay ${game.packageName} mode=2,downscaleFactor=${game.overlayDownscale} && " +
                        "cmd game mode 2 ${game.packageName} && am force-stop ${game.packageName}"
                )
            }
            ResolutionMode.GLOBAL_WM -> {
                applyGlobalResolution(game.globalPreset, game.customWidth, game.customHeight, game.customDpi)
            }
            ResolutionMode.OFF -> Unit
        }
        if (profile.autoDisableAdb) {
            profileStore.setAdbDisabledBySession(true)
            shizuku.exec("settings put global adb_enabled 0; settings put global adb_wifi_enabled 0")
            return ApplyOutcome(true, "Applied! Debugging turned off for anti-cheat.", adbDisabled = true)
        }
        return ApplyOutcome(true, "Tweaks applied for ${game.packageName}.")
    }

    private suspend fun forceStopBackgroundApps(targetPkg: String, companionPkg: String?) {
        val protected = mutableSetOf(appContext.packageName, "moe.shizuku.privileged.api", targetPkg, "com.miui.home")
        companionPkg?.takeIf { it.isNotBlank() }?.let { protected += it }
        val homeIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        appContext.packageManager.resolveActivity(homeIntent, PackageManager.MATCH_DEFAULT_ONLY)
            ?.activityInfo?.packageName?.let { protected += it }
        val imm = appContext.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        imm?.enabledInputMethodList?.forEach { protected += it.packageName }
        val res = shizuku.exec("pm list packages -3")
        val toKill = res.output.lines()
            .mapNotNull { it.removePrefix("package:").trim().takeIf { p -> p.isNotBlank() } }
            .filter { it !in protected }
        toKill.chunked(18).forEach { batch ->
            shizuku.exec(batch.joinToString("; ") { "am force-stop $it" })
        }
    }

    suspend fun revertAll(): ApplyOutcome {
        if (shizuku.status.value != ShizukuStatus.READY) {
            return ApplyOutcome(false, "Re-enable Wireless Debugging & start Shizuku to revert.", needsShizuku = true)
        }
        val s = snapshotStore.load()
        val cmds = mutableListOf<String>()
        fun cleanVal(v: String?) = !v.isNullOrBlank() && v != "null"
        fun putOrDelete(ns: String, k: String, v: String?, fallback: String? = null) {
            cmds += if (cleanVal(v)) "settings put $ns $k \"$v\""
            else if (fallback != null) "settings put $ns $k \"$fallback\""
            else "settings delete $ns $k"
        }
        putOrDelete("system", "power_mode", s?.powerMode, "middle")
        putOrDelete("system", "perf_game_oom_enable", s?.perfGameOom, "")
        putOrDelete("system", "perf_proc_game_List", s?.perfProcGameList, "com.tencent.dm,com.mobile.legends,com.miHoYo.bh3.bilibili")
        putOrDelete("system", "user_refresh_rate", s?.userRefreshRate)
        putOrDelete("system", "peak_refresh_rate", s?.peakRefreshRate)
        putOrDelete("system", "min_refresh_rate", s?.minRefreshRate)
        putOrDelete("global", "disable_window_blurs", s?.disableWindowBlurs, "0")
        putOrDelete("secure", "accessibility_reduce_transparency", s?.reduceTransparency, "0")
        putOrDelete("global", "window_animation_scale", s?.windowScale, "1.0")
        putOrDelete("global", "transition_animation_scale", s?.transitionScale, "1.0")
        putOrDelete("global", "animator_duration_scale", s?.animatorScale, "1.0")
        putOrDelete("secure", "location_mode", s?.locationMode, "3")
        cmds += if (s?.bluetoothOn == "1") "svc bluetooth enable" else "svc bluetooth disable"
        cmds += "appops reset com.miui.powerkeeper"
        cmds += "cmd thermalservice reset"
        cmds += "device_config set_sync_disabled_for_tests none"
        if (cleanVal(s?.maxCachedProcs)) cmds += "device_config put activity_manager max_cached_processes ${s!!.maxCachedProcs}"
        else cmds += "device_config delete activity_manager max_cached_processes"
        if (cleanVal(s?.maxEmptyTime)) cmds += "device_config put activity_manager max_empty_time_millis ${s!!.maxEmptyTime}"
        else cmds += "device_config delete activity_manager max_empty_time_millis"
        putOrDelete("global", "cached_apps_freezer", s?.cachedFreezer)
        cmds += if (cleanVal(s?.wmSizeOverride)) "wm size ${s!!.wmSizeOverride}" else "wm size reset"
        cmds += if (cleanVal(s?.wmDensityOverride)) "wm density ${s!!.wmDensityOverride}" else "wm density reset"
        s?.overlayPackages?.forEach { pkg ->
            cmds += "device_config delete game_overlay $pkg"
            cmds += "cmd game mode standard $pkg"
        }
        s?.touchedPackages?.forEach { pkg -> cmds += "dumpsys deviceidle whitelist -$pkg" }
        shizuku.exec(cmds.joinToString("; "))
        s?.compiledPackages?.forEach { pkg -> shizuku.exec("cmd package compile --reset $pkg") }
        val airCmd = if (s?.airplaneModeOn == "1") "cmd connectivity airplane-mode enable" else "cmd connectivity airplane-mode disable"
        val wifiCmd = if (s == null || s.wifiOn == "1") {
            "sleep 2 && (cmd wifi set-wifi-enabled enabled; svc wifi enable) && sleep 1 && (cmd wifi set-wifi-enabled enabled; svc wifi enable)"
        } else {
            "sleep 2 && (cmd wifi set-wifi-enabled disabled; svc wifi disable)"
        }
        shizuku.exec("$airCmd && $wifiCmd")
        snapshotStore.clear()
        profileStore.setAdbDisabledBySession(false)
        return ApplyOutcome(true, "All tweaks & baseline settings restored.")
    }
}
