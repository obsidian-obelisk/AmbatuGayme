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
    private val nullSentinel = "__NULL__"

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
        if (res.disconnected || (res.exitCode != 0 && res.output.isBlank())) return false
        val m = res.output.lines().mapNotNull { line ->
            val i = line.indexOf('=')
            if (i > 0) line.substring(0, i) to line.substring(i + 1).trim() else null
        }.toMap()
        fun raw(k: String): String {
            val v = m[k].orEmpty()
            return if (v == "null") nullSentinel else v
        }
        snapshotStore.saveIfClean(
            DeviceSnapshot(
                powerMode = raw("pm"),
                perfGameOom = raw("oom"),
                perfProcGameList = raw("plist"),
                userRefreshRate = raw("urr"),
                peakRefreshRate = raw("prr"),
                minRefreshRate = raw("mrr"),
                disableWindowBlurs = raw("blurs"),
                reduceTransparency = raw("rtrans"),
                windowScale = raw("wscale"),
                transitionScale = raw("tscale"),
                animatorScale = raw("ascale"),
                locationMode = raw("loc"),
                bluetoothOn = raw("bt"),
                airplaneModeOn = raw("air"),
                wifiOn = raw("wifi"),
                maxCachedProcs = raw("mcp"),
                maxEmptyTime = raw("met"),
                cachedFreezer = raw("frz"),
                wmSizeOverride = m["wms"].orEmpty(),
                wmDensityOverride = m["wmd"].orEmpty()
            )
        )
        return true
    }

    suspend fun readCurrentDisplayOverrides(): Pair<String, String> {
        val script = """
            echo "S=$(wm size 2>/dev/null | sed -n 's/.*Override size: //p' | tr -d '[:space:]')"
            echo "D=$(wm density 2>/dev/null | sed -n 's/.*Override density: //p' | tr -d '[:space:]')"
        """.trimIndent()
        val res = shizuku.exec(script)
        var s = ""
        var d = ""
        res.output.lines().forEach { line ->
            if (line.startsWith("S=")) s = line.removePrefix("S=").trim()
            if (line.startsWith("D=")) d = line.removePrefix("D=").trim()
        }
        return s to d
    }

    suspend fun restoreDisplayOverrides(sizeOverride: String, densityOverride: String): ApplyOutcome {
        if (shizuku.status.value != ShizukuStatus.READY) {
            return ApplyOutcome(false, "Shizuku not connected.", needsShizuku = true)
        }
        val sizeCmd = if (sizeOverride.isNotBlank()) "wm size $sizeOverride" else "wm size reset"
        val denCmd = if (densityOverride.isNotBlank()) "wm density $densityOverride" else "wm density reset"
        val res = shizuku.exec("$sizeCmd && $denCmd")
        return ApplyOutcome(res.exitCode == 0, if (res.exitCode == 0) "Display reverted" else res.output)
    }

    suspend fun applyGlobalResolution(
        preset: String,
        w: Int = 720,
        h: Int = 1600,
        dpi: Int = 280,
        keepCurrentDensityIfPossible: Boolean = false
    ): ApplyOutcome {
        if (shizuku.status.value != ShizukuStatus.READY) {
            return ApplyOutcome(false, "Shizuku not connected.", needsShizuku = true)
        }
        captureSnapshotIfNeeded()
        val (prevS, prevD) = readCurrentDisplayOverrides()
        val safeW = w.coerceIn(360, 1440)
        val safeH = h.coerceIn(640, 3200)
        val safeD = dpi.coerceIn(100, 640)
        val cmd = when (preset) {
            "540p" -> if (keepCurrentDensityIfPossible) "wm size 540x1200" else "wm size 540x1200 && wm density 210"
            "720p" -> if (keepCurrentDensityIfPossible) "wm size 720x1600" else "wm size 720x1600 && wm density 280"
            "custom" -> "wm size ${safeW}x${safeH} && wm density $safeD"
            else -> "wm size reset && wm density reset"
        }
        val res = shizuku.exec(cmd)
        return ApplyOutcome(res.exitCode == 0, if (res.exitCode == 0) "Display updated" else res.output, prevSizeOverride = prevS, prevDensityOverride = prevD)
    }

    suspend fun applyDensityOnly(dpi: Int): ApplyOutcome {
        if (shizuku.status.value != ShizukuStatus.READY) {
            return ApplyOutcome(false, "Shizuku not connected.", needsShizuku = true)
        }
        captureSnapshotIfNeeded()
        val (prevS, prevD) = readCurrentDisplayOverrides()
        val safeD = dpi.coerceIn(100, 640)
        val res = shizuku.exec("wm density $safeD")
        return ApplyOutcome(res.exitCode == 0, if (res.exitCode == 0) "Scale set (${safeD} dpi)" else res.output, prevSizeOverride = prevS, prevDensityOverride = prevD)
    }

    suspend fun applyDesktopProfile(profile: DesktopProfile): ApplyOutcome {
        if (shizuku.status.value != ShizukuStatus.READY) {
            return ApplyOutcome(false, "Shizuku not connected.", needsShizuku = true)
        }
        captureSnapshotIfNeeded()
        val (prevS, prevD) = readCurrentDisplayOverrides()
        val w = profile.width.coerceIn(360, 1440)
        val h = profile.height.coerceIn(640, 3200)
        val d = computeDensityFromSw(w, h, profile.smallestWidthDp)
        val res = shizuku.exec("wm size ${w}x${h} && wm density $d")
        return ApplyOutcome(
            res.exitCode == 0,
            if (res.exitCode == 0) "${profile.name}: ${w}×${h} · ${profile.smallestWidthDp}dp" else res.output,
            prevSizeOverride = prevS,
            prevDensityOverride = prevD
        )
    }

    suspend fun resetResolutionOnly(): ApplyOutcome {
        if (shizuku.status.value != ShizukuStatus.READY) {
            return ApplyOutcome(false, "Shizuku not connected.", needsShizuku = true)
        }
        val res = shizuku.exec("wm size reset && wm density reset")
        return ApplyOutcome(res.exitCode == 0, if (res.exitCode == 0) "Display reset to default" else res.output)
    }

    suspend fun applyGameSession(
        game: GameConfig,
        profile: TweakProfile,
        desktopProfile: DesktopProfile?,
        onProgress: (String?) -> Unit
    ): ApplyOutcome {
        if (shizuku.status.value != ShizukuStatus.READY) {
            return ApplyOutcome(false, "Shizuku not connected.", needsShizuku = true)
        }
        onProgress("Capturing baseline...")
        captureSnapshotIfNeeded()

        val origGameBucket = queryStandbyBucket(game.packageName)
        snapshotStore.recordPackage(game.packageName, game.resolutionMode == ResolutionMode.GAME_OVERLAY, profile.compileSpeed, origGameBucket)
        val compPkg = profile.allowedCompanionPkg?.takeIf { it.isNotBlank() }
        if (compPkg != null) {
            snapshotStore.recordPackage(compPkg, false, false, queryStandbyBucket(compPkg))
        }

        onProgress("Applying system tweaks...")
        val cmds = mutableListOf<String>()
        cmds += "settings put system power_mode ${profile.powerMode}"
        if (profile.perfGameOom) {
            val currentList = shizuku.exec("settings get system perf_proc_game_List").output.trim()
            val merged = (if (currentList == "null" || currentList.isBlank()) {
                "com.tencent.dm,com.mobile.legends,com.miHoYo.bh3.bilibili"
            } else currentList).split(',').map { it.trim() }.filter { it.isNotEmpty() }.toMutableSet()
            merged.add(game.packageName)
            cmds += "settings put system perf_game_oom_enable true"
            cmds += "settings put system perf_proc_game_List \"${merged.joinToString(",")}\""
        }
        if (profile.blockPowerKeeper) {
            cmds += "appops set com.miui.powerkeeper WRITE_SETTINGS deny"
            cmds += "appops set com.miui.powerkeeper GET_USAGE_STATS deny"
            cmds += "appops set com.miui.powerkeeper RUN_IN_BACKGROUND deny"
        }
        if (profile.customRamLimits) {
            cmds += "device_config set_sync_disabled_for_tests persistent"
            cmds += "device_config put activity_manager max_cached_processes ${profile.maxCachedProcs.coerceIn(4, 32)}"
            cmds += "device_config put activity_manager max_empty_time_millis ${profile.maxEmptyTimeMs.coerceIn(30000, 300000)}"
        }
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
        if (profile.whitelistDoze) cmds += "dumpsys deviceidle whitelist +${game.packageName}"
        if (profile.standbyActive) cmds += "am set-standby-bucket ${game.packageName} active"
        if (compPkg != null) {
            if (profile.whitelistDoze) cmds += "dumpsys deviceidle whitelist +$compPkg"
            if (profile.standbyActive) cmds += "am set-standby-bucket $compPkg active"
        }
        shizuku.exec(cmds.joinToString("; "))

        if (profile.compileSpeed) {
            onProgress("Optimizing app code...")
            shizuku.exec("cmd package compile -m speed -f ${game.packageName}")
        }
        if (profile.killThirdPartyApps) {
            onProgress("Clearing background apps...")
            forceStopBackgroundApps(game.packageName, compPkg)
        }

        onProgress("Setting display mode...")
        when (game.resolutionMode) {
            ResolutionMode.GAME_OVERLAY -> {
                val factor = String.format(Locale.US, "%.2f", game.overlayDownscale.coerceIn(0.50f, 0.90f))
                shizuku.exec(
                    "device_config put game_overlay ${game.packageName} mode=2,downscaleFactor=$factor && " +
                        "cmd game mode 2 ${game.packageName} && am force-stop --user 0 ${game.packageName}"
                )
            }
            ResolutionMode.GLOBAL_WM -> {
                applyGlobalResolution(game.globalPreset, game.customWidth, game.customHeight, game.customDpi)
            }
            ResolutionMode.DESKTOP_PROFILE -> {
                if (desktopProfile != null) applyDesktopProfile(desktopProfile)
            }
            ResolutionMode.OFF -> Unit
        }

        if (profile.airplaneKeepWifi) {
            onProgress("Applying radio mode...")
            shizuku.exec("cmd connectivity airplane-mode enable && sleep 2 && (cmd wifi set-wifi-enabled enabled; svc wifi enable)")
        }
        if (profile.autoDisableAdb) {
            onProgress("Disabling debugging...")
            storage.setAdbDisabledBySession(true)
            shizuku.exec("settings put global adb_enabled 0; settings put global adb_wifi_enabled 0")
            onProgress(null)
            return ApplyOutcome(true, "Applied · Debugging disabled")
        }
        onProgress(null)
        return ApplyOutcome(true, "Profile applied")
    }

    private suspend fun queryStandbyBucket(pkg: String): Int? {
        val out = shizuku.exec("am get-standby-bucket $pkg 2>/dev/null").output.trim()
        return out.toIntOrNull()?.takeIf { it in 10..45 }
    }

    private suspend fun forceStopBackgroundApps(targetPkg: String, companionPkg: String?) {
        val keep = mutableSetOf(appContext.packageName, "moe.shizuku.privileged.api", targetPkg, "com.miui.home")
        if (!companionPkg.isNullOrBlank()) keep += companionPkg
        val homeIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        appContext.packageManager.resolveActivity(homeIntent, PackageManager.MATCH_DEFAULT_ONLY)
            ?.activityInfo?.packageName?.let { keep += it }
        val imm = appContext.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        imm?.enabledInputMethodList?.forEach { keep += it.packageName }
        runCatching {
            val acc = Settings.Secure.getString(appContext.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES)
            acc?.split(':')?.forEach { entry ->
                entry.substringBefore('/').trim().takeIf { it.isNotBlank() }?.let { keep += it }
            }
        }
        val res = shizuku.exec("pm list packages -3")
        val toKill = res.output.lines()
            .mapNotNull { it.removePrefix("package:").trim().takeIf { p -> p.isNotBlank() } }
            .filter { it !in keep }
        toKill.chunked(18).forEach { batch ->
            shizuku.exec(batch.joinToString("; ") { "am force-stop --user 0 $it" })
        }
    }

    suspend fun revertAll(onProgress: (String?) -> Unit): ApplyOutcome {
        if (shizuku.status.value != ShizukuStatus.READY) {
            return ApplyOutcome(false, "Re-enable Wireless Debugging & start Shizuku.", needsShizuku = true)
        }
        onProgress("Restoring baseline...")
        val s = snapshotStore.load()
        val cmds = mutableListOf<String>()
        fun restore(ns: String, k: String, v: String?, fallback: String? = null) {
            when {
                v == nullSentinel -> cmds += "settings delete $ns $k"
                !v.isNullOrBlank() -> cmds += "settings put $ns $k \"$v\""
                fallback != null -> cmds += "settings put $ns $k \"$fallback\""
            }
        }
        restore("system", "power_mode", s?.powerMode, "middle")
        restore("system", "perf_game_oom_enable", s?.perfGameOom)
        restore("system", "perf_proc_game_List", s?.perfProcGameList)
        restore("system", "user_refresh_rate", s?.userRefreshRate)
        restore("system", "peak_refresh_rate", s?.peakRefreshRate)
        restore("system", "min_refresh_rate", s?.minRefreshRate)
        restore("global", "disable_window_blurs", s?.disableWindowBlurs, "0")
        restore("secure", "accessibility_reduce_transparency", s?.reduceTransparency, "0")
        restore("global", "window_animation_scale", s?.windowScale, "1.0")
        restore("global", "transition_animation_scale", s?.transitionScale, "1.0")
        restore("global", "animator_duration_scale", s?.animatorScale, "1.0")
        if (s != null && s.locationMode.isNotBlank() && s.locationMode != nullSentinel) {
            cmds += "settings put secure location_mode ${s.locationMode}"
        }
        when (s?.bluetoothOn) {
            "1" -> cmds += "svc bluetooth enable"
            "0" -> cmds += "svc bluetooth disable"
        }
        cmds += "appops reset com.miui.powerkeeper"
        cmds += "cmd thermalservice reset"
        cmds += "device_config set_sync_disabled_for_tests none"
        if (s != null && s.maxCachedProcs.isNotBlank()) {
            if (s.maxCachedProcs == nullSentinel) cmds += "device_config delete activity_manager max_cached_processes"
            else cmds += "device_config put activity_manager max_cached_processes ${s.maxCachedProcs}"
        }
        if (s != null && s.maxEmptyTime.isNotBlank()) {
            if (s.maxEmptyTime == nullSentinel) cmds += "device_config delete activity_manager max_empty_time_millis"
            else cmds += "device_config put activity_manager max_empty_time_millis ${s.maxEmptyTime}"
        }
        restore("global", "cached_apps_freezer", s?.cachedFreezer)
        cmds += if (!s?.wmSizeOverride.isNullOrBlank()) "wm size ${s!!.wmSizeOverride}" else "wm size reset"
        cmds += if (!s?.wmDensityOverride.isNullOrBlank()) "wm density ${s!!.wmDensityOverride}" else "wm density reset"
        s?.overlayPackages?.forEach { pkg ->
            cmds += "device_config delete game_overlay $pkg"
            cmds += "cmd game mode standard $pkg"
        }
        s?.touchedPackages?.forEach { pkg -> cmds += "dumpsys deviceidle whitelist -$pkg" }
        s?.standbyBuckets?.forEach { (pkg, bucket) -> cmds += "am set-standby-bucket $pkg $bucket" }
        shizuku.exec(cmds.joinToString("; "))

        if (!s?.compiledPackages.isNullOrEmpty()) {
            onProgress("Resetting app compilation...")
            s!!.compiledPackages.forEach { pkg -> shizuku.exec("cmd package compile --reset $pkg") }
        }
        if (s?.airplaneModeOn == "0" || s?.airplaneModeOn == "1") {
            val airCmd = if (s.airplaneModeOn == "1") "cmd connectivity airplane-mode enable" else "cmd connectivity airplane-mode disable"
            val wifiCmd = when (s.wifiOn) {
                "1" -> "sleep 2 && (cmd wifi set-wifi-enabled enabled; svc wifi enable) && sleep 1 && (cmd wifi set-wifi-enabled enabled; svc wifi enable)"
                "0" -> "sleep 2 && (cmd wifi set-wifi-enabled disabled; svc wifi disable)"
                else -> "true"
            }
            onProgress("Restoring radios...")
            shizuku.exec("$airCmd && $wifiCmd")
        }
        snapshotStore.clear()
        storage.setAdbDisabledBySession(false)
        onProgress(null)
        return ApplyOutcome(true, "All tweaks reverted t
