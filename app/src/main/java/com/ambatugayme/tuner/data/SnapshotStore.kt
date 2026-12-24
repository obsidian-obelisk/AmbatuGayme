package com.ambatugayme.tuner.data

import android.content.Context
import org.json.JSONObject

data class DeviceSnapshot(
    val powerMode: String,
    val perfGameOom: String,
    val perfProcGameList: String,
    val userRefreshRate: String,
    val peakRefreshRate: String,
    val minRefreshRate: String,
    val disableWindowBlurs: String,
    val reduceTransparency: String,
    val windowScale: String,
    val transitionScale: String,
    val animatorScale: String,
    val locationMode: String,
    val bluetoothOn: String,
    val airplaneModeOn: String,
    val wifiOn: String,
    val maxCachedProcs: String,
    val maxEmptyTime: String,
    val cachedFreezer: String,
    val wmSizeOverride: String,
    val wmDensityOverride: String,
    val touchedPackages: Set<String> = emptySet(),
    val overlayPackages: Set<String> = emptySet(),
    val compiledPackages: Set<String> = emptySet(),
    val standbyBuckets: Map<String, Int> = emptyMap()
)

class SnapshotStore(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences("ambatugayme_v2_snapshot", Context.MODE_PRIVATE)

    fun hasActiveSnapshot(): Boolean = prefs.getBoolean("has_active_snapshot", false)

    fun saveIfClean(s: DeviceSnapshot) {
        if (hasActiveSnapshot()) return
        val bucketsJson = JSONObject().apply {
            s.standbyBuckets.forEach { (k, v) -> put(k, v) }
        }.toString()
        prefs.edit()
            .putBoolean("has_active_snapshot", true)
            .putString("powerMode", s.powerMode)
            .putString("perfGameOom", s.perfGameOom)
            .putString("perfProcGameList", s.perfProcGameList)
            .putString("userRefreshRate", s.userRefreshRate)
            .putString("peakRefreshRate", s.peakRefreshRate)
            .putString("minRefreshRate", s.minRefreshRate)
            .putString("disableWindowBlurs", s.disableWindowBlurs)
            .putString("reduceTransparency", s.reduceTransparency)
            .putString("windowScale", s.windowScale)
            .putString("transitionScale", s.transitionScale)
            .putString("animatorScale", s.animatorScale)
            .putString("locationMode", s.locationMode)
            .putString("bluetoothOn", s.bluetoothOn)
            .putString("airplaneModeOn", s.airplaneModeOn)
            .putString("wifiOn", s.wifiOn)
            .putString("maxCachedProcs", s.maxCachedProcs)
            .putString("maxEmptyTime", s.maxEmptyTime)
            .putString("cachedFreezer", s.cachedFreezer)
            .putString("wmSizeOverride", s.wmSizeOverride)
            .putString("wmDensityOverride", s.wmDensityOverride)
            .putStringSet("touchedPackages", s.touchedPackages)
            .putStringSet("overlayPackages", s.overlayPackages)
            .putStringSet("compiledPackages", s.compiledPackages)
            .putString("standbyBuckets", bucketsJson)
            .apply()
    }

    fun recordPackage(pkg: String, usedOverlay: Boolean, usedCompile: Boolean, origBucket: Int?) {
        if (!hasActiveSnapshot() || pkg.isBlank()) return
        val touched = (prefs.getStringSet("touchedPackages", emptySet()) ?: emptySet()) + pkg
        val overlay = (prefs.getStringSet("overlayPackages", emptySet()) ?: emptySet())
            .let { if (usedOverlay) it + pkg else it }
        val compiled = (prefs.getStringSet("compiledPackages", emptySet()) ?: emptySet())
            .let { if (usedCompile) it + pkg else it }
        val obj = runCatching {
            JSONObject(prefs.getString("standbyBuckets", "{}") ?: "{}")
        }.getOrDefault(JSONObject())
        if (origBucket != null && !obj.has(pkg)) obj.put(pkg, origBucket)
        prefs.edit()
            .putStringSet("touchedPackages", touched)
            .putStringSet("overlayPackages", overlay)
            .putStringSet("compiledPackages", compiled)
            .putString("standbyBuckets", obj.toString())
            .apply()
    }

    fun load(): DeviceSnapshot? {
        if (!hasActiveSnapshot()) return null
        fun s(k: String) = prefs.getString(k, "") ?: ""
        val buckets = mutableMapOf<String, Int>()
        runCatching {
            val obj = JSONObject(prefs.getString("standbyBuckets", "{}") ?: "{}")
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                buckets[k] = obj.getInt(k)
            }
        }
        return DeviceSnapshot(
            powerMode = s("powerMode"),
            perfGameOom = s("perfGameOom"),
            perfProcGameList = s("perfProcGameList"),
            userRefreshRate = s("userRefreshRate"),
            peakRefreshRate = s("peakRefreshRate"),
            minRefreshRate = s("minRefreshRate"),
            disableWindowBlurs = s("disableWindowBlurs"),
            reduceTransparency = s("reduceTransparency"),
            windowScale = s("windowScale"),
            transitionScale = s("transitionScale"),
            animatorScale = s("animatorScale"),
            locationMode = s("locationMode"),
            bluetoothOn = s("bluetoothOn"),
            airplaneModeOn = s("airplaneModeOn"),
            wifiOn = s("wifiOn"),
            maxCachedProcs = s("maxCachedProcs"),
            maxEmptyTime = s("maxEmptyTime"),
            cachedFreezer = s("cachedFreezer"),
            wmSizeOverride = s("wmSizeOverride"),
            wmDensityOverride = s("wmDensityOverride"),
            touchedPackages = prefs.getStringSet("touchedPackages", emptySet()) ?: emptySet(),
            overlayPackages = prefs.getStringSet("overlayPackages", emptySet()) ?: emptySet(),
            compiledPackages = prefs.getStringSet("compiledPackages", emptySet()) ?: emptySet(),
            standbyBuckets = buckets
        )
    }

    fun clear() {
        prefs.edit().clear().apply()
    }
}
