package com.ambatugayme.tuner.engine

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import com.ambatugayme.tuner.data.AppStorage
import com.ambatugayme.tuner.data.DeviceSnapshot
import com.ambatugayme.tuner.data.SnapshotStore
import com.ambatugayme.tuner.model.DesktopProfile
import com.ambatugayme.tuner.model.GameConfig
import com.ambatugayme.tuner.model.ResolutionMode
import com.ambatugayme.tuner.model.ShizukuStatus
import com.ambatugayme.tuner.model.TweakProfile
import com.ambatugayme.tuner.model.computeDensityFromSw
import java.util.Locale

data class ApplyOutcome(
    val success: Boolean,
    val message: String,
    val needsShizuku: Boolean = false,
    val prevSizeOverride: String = "",
    val prevDensityOverride: String = ""
)

class SystemTuner(
    context: Context,
    private val shizuku: ShizukuEngine,
    private val storage: AppStorage,
    private val snapshotStore: SnapshotStore
) {
    private val appContext = context.applicationContext
    private val nullTag = "__NULL__"

    suspend fun captureSnapshotIfNeeded(): Boolean {
        if (snapshotStore.hasActiveSnapshot()) return true
        if (shizuku.status.value != ShizukuStatus.READY) return false
        val script = listOf(
            "pm=system:power_mode", "oom=system:perf_game_oom_enable", "plist=system:perf_proc_game_List",
            "urr=system:user_refresh_rate", "prr=system:peak_refresh_rate", "mrr=system:min_refresh_rate",
            "blurs=global:disable_window_blurs", "rtrans=secure:accessibility_reduce_transparency",
            "wscale=global:window_animation_scale", "tscale=global:transition_animation_scale",
            "ascale=global:animator_duration_scale", "loc=secure:location_mode", "bt=global:bluetooth_on",
            "air=global:airplane_mode_on", "wifi=global:wifi_on", "frz=global:cached_apps_freezer"
        ).joinToString("\n") {
            val (k, ref) = it.split("=")
            val (ns, name) = ref.split(":")
            "echo '$k='$(settings get $ns $name)"
        } + "\necho 'mcp='$(device_config get activity_manager max_cached_processes)" +
            "\necho 'met='$(device_config get activity_manager max_empty_time_millis)" +
            "\necho 'wms='$(wm size 2>/dev/null | sed -n 's/.*Override size: //p' | tr -d '[:space:]')" +
            "\necho 'wmd='$(wm density 2>/dev/null | sed -n 's/.*Override density: //p' | tr -d '[:space:]')"
        val res = shizuku.exec(script)
        if (res.disconnected || (res.exitCode != 0 && res.output.isBlank())) return false
        val m = res.output.lines().mapNotNull { l -> l.indexOf('=').takeIf { it > 0 }?.let { l.substring(0, it) to l.substring(it + 1).trim() } }.toMap()
        fun raw(k: String) = m[k].orEmpty().let { if (it == "null") nullTag else it }
        snapshotStore.saveIfClean(
            DeviceSnapshot(
                raw("pm"), raw("oom"), raw("plist"), raw("urr"), raw("prr"), raw("mrr"),
                raw("blurs"), raw("rtrans"), raw("wscale"), raw("tscale"), raw("ascale"),
                raw("loc"), raw("bt"), raw("air"), raw("wifi"), raw("mcp"), raw("met"),
                raw("frz"), m["wms"].orEmpty(), m["wmd"].orEmpty()
            )
        )
        return true
    }

    suspend fun readCurrentDisplayOverrides(): Pair<String, String> {
        val res = shizuku.exec("echo S=$(wm size 2>/dev/null | sed -n 's/.*Override size: //p' | tr -d '[:space:]'); echo D=$(wm density 2>/dev/null | sed -n 's/.*Override density: //p' | tr -d '[:space:]')")
        var s = ""
        var d = ""
        res.output.lines().forEach {
            if (it.startsWith("S=")) s = it.removePrefix("S=").trim()
            if (it.startsWith("D=")) d = it.removePrefix("D=").trim()
        }
        return s to d
    }

    suspend fun restoreDisplayOverrides(sizeOv: String, denOv: String): ApplyOutcome {
        if (shizuku.status.value != ShizukuStatus.READY) return ApplyOutcome(false, "Shizuku not connected.", needsShizuku = true)
        val sc = if (sizeOv.isNotBlank()) "wm size $sizeOv" else "wm size reset"
        val dc = if (denOv.isNotBlank()) "wm density $denOv" else "wm density reset"
        val res = shizuku.exec("$sc && $dc")
        return ApplyOutcome(res.exitCode == 0, if (res.exitCode == 0) "Display reverted" else res.output)
    }

    suspend fun applyGlobalResolution(preset: String, w: Int = 720, h: Int = 1600, dpi: Int = 280): ApplyOutcome {
        if (shizuku.status.value != ShizukuStatus.READY) return ApplyOutcome(false, "Shizuku not connected.", needsShizuku = true)
        captureSnapshotIfNeeded()
        val (ps, pd) = readCurrentDisplayOverrides()
        val cmd = when (preset) {
            "540p" -> "wm size 540x1200 && wm density 210"
            "720p" -> "wm size 720x1600 && wm density 280"
            "custom" -> "wm size ${w.coerceIn(360, 1440)}x${h.coerceIn(640, 3200)} && wm density ${dpi.coerceIn(100, 640)}"
            else -> "wm size reset && wm density reset"
        }
        val res = shizuku.exec(cmd)
        return ApplyOutcome(res.exitCode == 0, if (res.exitCode == 0) "Display updated" else res.output, prevSizeOverride = ps, prevDensityOverride = pd)
    }

    suspend fun applyDensityOnly(dpi: Int): ApplyOutcome {
        if (shizuku.status.value != ShizukuStatus.READY) return ApplyOutcome(false, "Shizuku not connected.", needsShizuku = true)
        captureSnapshotIfNeeded()
        val (ps, pd) = readCurrentDisplayOverrides()
        val safeD = dpi.coerceIn(100, 640)
        val res = shizuku.exec("wm density $safeD")
        return ApplyOutcome(res.exitCode == 0, if (res.exitCode == 0) "Scale set ($safeD dpi)" else res.output, prevSizeOverride = ps, prevDensityOverride = pd)
    }

    suspend fun applyDesktopProfile(dp: DesktopProfile): ApplyOutcome {
        if (shizuku.status.value != ShizukuStatus.READY) return ApplyOutcome(false, "Shizuku not connected.", needsShizuku = true)
        captureSnapshotIfNeeded()
        val (ps, pd) = readCurrentDisplayOverrides()
        val w = dp.width.coerceIn(360, 1440)
        val h = dp.height.coerceIn(640, 3200)
        val d = computeDensityFromSw(w, h, dp.smallestWidthDp)
        val res = shizuku.exec("wm size ${w}x${h} && wm density $d")
        return ApplyOutcome(res.exitCode == 0, if (res.exitCode == 0) "${dp.name}: ${w}×${h} · ${dp.smallestWidthDp}dp" else res.output, prevSizeOverride = ps, prevDensityOverride = pd)
    }

    suspend fun resetResolutionOnly(): ApplyOutcome {
        if (shizuku.status.value != ShizukuStatus.READY) return ApplyOutcome(false, "Shizuku not connected.", needsShizuku = true)
        val res = shizuku.exec("wm size reset && wm density reset")
        return ApplyOutcome(res.exitCode == 0, if (res.exitCode == 0) "Display reset to default" else res.output)
    }

    suspend fun applyGameSession(game: GameConfig, p: TweakProfile, dp: DesktopProfile?, onProgress: (String?) -> Unit): ApplyOutcome {
        if (shizuku.status.value != ShizukuStatus.READY) return ApplyOutcome(false, "Shizuku not connected.", needsShizuku = true)
        onProgress("Capturing baseline...")
        captureSnapshotIfNeeded()
        snapshotStore.recordPackage(game.packageName, game.resolutionMode == ResolutionMode.GAME_OVERLAY, p.compileSpeed, queryBucket(game.packageName))
        val comp = p.allowedCompanionPkg?.takeIf { it.isNotBlank() }
        if (comp != null) snapshotStore.recordPackage(comp, false, false, queryBucket(comp))

        onProgress("Applying system tweaks...")
        val c = mutableListOf("settings put system power_mode ${p.powerMode}")
        if (p.perfGameOom) {
            val cur = shizuku.exec("settings get system perf_proc_game_List").output.trim()
            val base = if (cur == "null" || cur.isBlank()) "com.tencent.dm,com.mobile.legends,com.miHoYo.bh3.bilibili" else cur
            val merged = (base.split(',').map { it.trim() }.filter { it.isNotEmpty() } + game.packageName).distinct().joinToString(",")
            c += "settings put system perf_game_oom_enable true"
            c += "settings put system perf_proc_game_List '$merged'"
        }
        if (p.blockPowerKeeper) {
            c += "appops set com.miui.powerkeeper WRITE_SETTINGS deny"
            c += "appops set com.miui.powerkeeper GET_USAGE_STATS deny"
            c += "appops set com.miui.powerkeeper RUN_IN_BACKGROUND deny"
        }
        if (p.customRamLimits) {
            c += "device_config set_sync_disabled_for_tests persistent"
            c += "device_config put activity_manager max_cached_processes ${p.maxCachedProcs.coerceIn(4, 32)}"
            c += "device_config put activity_manager max_empty_time_millis ${p.maxEmptyTimeMs.coerceIn(30000, 300000)}"
        }
        if (p.cachedFreezer) c += "settings put global cached_apps_freezer enabled"
        if (p.lock60Hz) {
            c += "settings put system user_refresh_rate 60"
            c += "settings put system peak_refresh_rate 60.0"
            c += "settings put system min_refresh_rate 60.0"
        }
        if (p.disableBlurs) c += "settings put global disable_window_blurs 1"
        if (p.reduceTransparency) c += "settings put secure accessibility_reduce_transparency 1"
        if (p.disableAnimations) {
            c += "settings put global window_animation_scale 0"
            c += "settings put global transition_animation_scale 0"
            c += "settings put global animator_duration_scale 0"
        }
        if (p.disableLocation) c += "settings put secure location_mode 0"
        if (p.disableBluetooth) c += "svc bluetooth disable"
        if (p.whitelistDoze) c += "dumpsys deviceidle whitelist +${game.packageName}"
        if (p.standbyActive) c += "am set-standby-bucket ${game.packageName} active"
        if (comp != null) {
            if (p.whitelistDoze) c += "dumpsys deviceidle whitelist +$comp"
            if (p.standbyActive) c += "am set-standby-bucket $comp active"
        }
        shizuku.exec(c.joinToString("; "))

        if (p.compileSpeed) { onProgress("Optimizing app code..."); shizuku.exec("cmd package compile -m speed -f ${game.packageName}") }
        if (p.killThirdPartyApps) { onProgress("Clearing background apps..."); forceStopThirdParty(game.packageName, comp) }

        onProgress("Setting display mode...")
        when (game.resolutionMode) {
            ResolutionMode.GAME_OVERLAY -> {
                val f = String.format(Locale.US, "%.2f", game.overlayDownscale.coerceIn(0.50f, 0.90f))
                shizuku.exec("device_config put game_overlay ${game.packageName} mode=2,downscaleFactor=$f && cmd game mode 2 ${game.packageName} && am force-stop --user 0 ${game.packageName}")
            }
            ResolutionMode.GLOBAL_WM -> applyGlobalResolution(game.globalPreset, game.customWidth, game.customHeight, game.customDpi)
            ResolutionMode.DESKTOP_PROFILE -> if (dp != null) applyDesktopProfile(dp)
            ResolutionMode.OFF -> Unit
        }
        if (p.airplaneKeepWifi) {
            onProgress("Applying radio mode...")
            shizuku.exec("cmd connectivity airplane-mode enable && sleep 2 && (cmd wifi set-wifi-enabled enabled; svc wifi enable)")
        }
        if (p.autoDisableAdb) {
            onProgress("Disabling debugging...")
            storage.setAdbDisabledBySession(true)
            shizuku.exec("settings put global adb_enabled 0; settings put global adb_wifi_enabled 0")
            onProgress(null)
            return ApplyOutcome(true, "Applied · Debugging disabled")
        }
        onProgress(null)
        return ApplyOutcome(true, "Profile applied")
    }

    private suspend fun queryBucket(pkg: String): Int? =
        shizuku.exec("am get-standby-bucket $pkg 2>/dev/null").output.trim().toIntOrNull()?.takeIf { it in 10..45 }

    private suspend fun forceStopThirdParty(targetPkg: String, compPkg: String?) {
        val keep = mutableSetOf(appContext.packageName, "moe.shizuku.privileged.api", targetPkg, "com.miui.home")
        if (!compPkg.isNullOrBlank()) keep += compPkg
        appContext.packageManager.resolveActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME), PackageManager.MATCH_DEFAULT_ONLY)
            ?.activityInfo?.packageName?.let { keep += it }
        (appContext.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager)?.enabledInputMethodList?.forEach { keep += it.packageName }
        runCatching {
            Settings.Secure.getString(appContext.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES)
                ?.split(':')?.forEach { it.substringBefore('/').trim().takeIf(String::isNotBlank)?.let(keep::add) }
        }
        val kill = shizuku.exec("pm list packages -3").output.lines()
            .mapNotNull { it.removePrefix("package:").trim().takeIf(String::isNotBlank) }
            .filter { it !in keep }
        kill.chunked(18).forEach { batch -> shizuku.exec(batch.joinToString("; ") { "am force-stop --user 0 $it" }) }
    }

    suspend fun revertAll(onProgress: (String?) -> Unit): ApplyOutcome {
        if (shizuku.status.value != ShizukuStatus.READY) return ApplyOutcome(false, "Re-enable Wireless Debugging & start Shizuku.", needsShizuku = true)
        onProgress("Restoring baseline...")
        val s = snapshotStore.load()
        val c = mutableListOf<String>()
        fun r(ns: String, k: String, v: String?, fb: String? = null) {
            when {
                v == nullTag -> c += "settings delete $ns $k"
                !v.isNullOrBlank() -> c += "settings put $ns $k '$v'"
                fb != null -> c += "settings put $ns $k '$fb'"
            }
        }
        r("system", "power_mode", s?.powerMode, "middle")
        r("system", "perf_game_oom_enable", s?.perfGameOom)
        r("system", "perf_proc_game_List", s?.perfProcGameList)
        r("system", "user_refresh_rate", s?.userRefreshRate)
        r("system", "peak_refresh_rate", s?.peakRefreshRate)
        r("system", "min_refresh_rate", s?.minRefreshRate)
        r("global", "disable_window_blurs", s?.disableWindowBlurs, "0")
        r("secure", "accessibility_reduce_transparency", s?.reduceTransparency, "0")
        r("global", "window_animation_scale", s?.windowScale, "1.0")
        r("global", "transition_animation_scale", s?.transitionScale, "1.0")
        r("global", "animator_duration_scale", s?.animatorScale, "1.0")
        if (s != null && s.locationMode.isNotBlank() && s.locationMode != nullTag) c += "settings put secure location_mode ${s.locationMode}"
        when (s?.bluetoothOn) { "1" -> c += "svc bluetooth enable"; "0" -> c += "svc bluetooth disable" }
        c += "appops reset com.miui.powerkeeper"
        c += "cmd thermalservice reset"
        c += "device_config set_sync_disabled_for_tests none"
        if (s != null && s.maxCachedProcs.isNotBlank()) c += if (s.maxCachedProcs == nullTag) "device_config delete activity_manager max_cached_processes" else "device_config put activity_manager max_cached_processes ${s.maxCachedProcs}"
        if (s != null && s.maxEmptyTime.isNotBlank()) c += if (s.maxEmptyTime == nullTag) "device_config delete activity_manager max_empty_time_millis" else "device_config put activity_manager max_empty_time_millis ${s.maxEmptyTime}"
        r("global", "cached_apps_freezer", s?.cachedFreezer)
        c += if (!s?.wmSizeOverride.isNullOrBlank()) "wm size ${s!!.wmSizeOverride}" else "wm size reset"
        c += if (!s?.wmDensityOverride.isNullOrBlank()) "wm density ${s!!.wmDensityOverride}" else "wm density reset"
        s?.overlayPackages?.forEach { c += "device_config delete game_overlay $it"; c += "cmd game mode standard $it" }
        s?.touchedPackages?.forEach { c += "dumpsys deviceidle whitelist -$it" }
        s?.standbyBuckets?.forEach { (p, b) -> c += "am set-standby-bucket $p $b" }
        shizuku.exec(c.joinToString("; "))
        if (!s?.compiledPackages.isNullOrEmpty()) {
            onProgress("Resetting app compilation...")
            s!!.compiledPackages.forEach { shizuku.exec("cmd package compile --reset $it") }
        }
        if (s?.airplaneModeOn == "0" || s?.airplaneModeOn == "1") {
            val air = if (s.airplaneModeOn == "1") "cmd connectivity airplane-mode enable" else "cmd connectivity airplane-mode disable"
            val wifi = when (s.wifiOn) {
                "1" -> "sleep 2 && (cmd wifi set-wifi-enabled enabled; svc wifi enable) && sleep 1 && (cmd wifi set-wifi-enabled enabled; svc wifi enable)"
                "0" -> "sleep 2 && (cmd wifi set-wifi-enabled disabled; svc wifi disable)"
                else -> "true"
            }
            onProgress("Restoring radios...")
            shizuku.exec("$air && $wifi")
        }
        snapshotStore.clear()
        storage.setAdbDisabledBySession(false)
        onProgress(null)
        return ApplyOutcome(true, "All tweaks reverted to baseline")
    }
}
