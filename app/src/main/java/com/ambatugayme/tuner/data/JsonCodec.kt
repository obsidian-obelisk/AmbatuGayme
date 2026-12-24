package com.ambatugayme.tuner.data

import com.ambatugayme.tuner.model.DesktopProfile
import com.ambatugayme.tuner.model.GameConfig
import com.ambatugayme.tuner.model.ResolutionMode
import com.ambatugayme.tuner.model.STARTER_MAX_ID
import com.ambatugayme.tuner.model.TweakProfile
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

object JsonCodec {

    fun profilesToJson(list: List<TweakProfile>, pretty: Boolean = false): String {
        val arr = JSONArray()
        list.forEach { arr.put(profileToObj(it)) }
        return if (pretty) arr.toString(2) else arr.toString()
    }

    fun profileToJson(p: TweakProfile): String = profileToObj(p).toString(2)

    fun profilesFromJson(raw: String, regenerateIds: Boolean = false): List<TweakProfile> {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return emptyList()
        val out = mutableListOf<TweakProfile>()
        if (trimmed.startsWith("[")) {
            val arr = JSONArray(trimmed)
            for (i in 0 until arr.length()) {
                arr.optJSONObject(i)?.let { out.add(objToProfile(it, regenerateIds)) }
            }
        } else if (trimmed.startsWith("{")) {
            out.add(objToProfile(JSONObject(trimmed), regenerateIds))
        }
        return out
    }

    fun profileToObj(p: TweakProfile): JSONObject = JSONObject().apply {
        put("id", p.id)
        put("name", p.name)
        put("powerMode", p.powerMode)
        put("perfGameOom", p.perfGameOom)
        put("blockPowerKeeper", p.blockPowerKeeper)
        put("customRamLimits", p.customRamLimits)
        put("maxCachedProcs", p.maxCachedProcs)
        put("maxEmptyTimeMs", p.maxEmptyTimeMs)
        put("cachedFreezer", p.cachedFreezer)
        put("lock60Hz", p.lock60Hz)
        put("disableBlurs", p.disableBlurs)
        put("reduceTransparency", p.reduceTransparency)
        put("disableAnimations", p.disableAnimations)
        put("disableLocation", p.disableLocation)
        put("disableBluetooth", p.disableBluetooth)
        put("airplaneKeepWifi", p.airplaneKeepWifi)
        put("whitelistDoze", p.whitelistDoze)
        put("standbyActive", p.standbyActive)
        put("compileSpeed", p.compileSpeed)
        put("killThirdPartyApps", p.killThirdPartyApps)
        put("allowedCompanionPkg", p.allowedCompanionPkg ?: "")
        put("autoDisableAdb", p.autoDisableAdb)
    }

    fun objToProfile(o: JSONObject, regenerateId: Boolean = false): TweakProfile {
        val id = if (regenerateId) UUID.randomUUID().toString()
        else o.optString("id", UUID.randomUUID().toString()).ifBlank { UUID.randomUUID().toString() }
        return TweakProfile(
            id = id,
            name = o.optString("name", "Profile").ifBlank { "Profile" },
            powerMode = o.optString("powerMode", "high").takeIf { it in listOf("high", "middle", "low") } ?: "high",
            perfGameOom = o.optBoolean("perfGameOom", true),
            blockPowerKeeper = o.optBoolean("blockPowerKeeper", true),
            customRamLimits = o.optBoolean("customRamLimits", false),
            maxCachedProcs = o.optInt("maxCachedProcs", 6).coerceIn(4, 32),
            maxEmptyTimeMs = o.optInt("maxEmptyTimeMs", 60000).coerceIn(30000, 300000),
            cachedFreezer = o.optBoolean("cachedFreezer", true),
            lock60Hz = o.optBoolean("lock60Hz", true),
            disableBlurs = o.optBoolean("disableBlurs", true),
            reduceTransparency = o.optBoolean("reduceTransparency", true),
            disableAnimations = o.optBoolean("disableAnimations", true),
            disableLocation = o.optBoolean("disableLocation", false),
            disableBluetooth = o.optBoolean("disableBluetooth", false),
            airplaneKeepWifi = o.optBoolean("airplaneKeepWifi", false),
            whitelistDoze = o.optBoolean("whitelistDoze", true),
            standbyActive = o.optBoolean("standbyActive", true),
            compileSpeed = o.optBoolean("compileSpeed", true),
            killThirdPartyApps = o.optBoolean("killThirdPartyApps", true),
            allowedCompanionPkg = o.optString("allowedCompanionPkg", "").ifBlank { null },
            autoDisableAdb = o.optBoolean("autoDisableAdb", false)
        )
    }

    fun gamesToJson(list: List<GameConfig>): String {
        val arr = JSONArray()
        list.forEach { g ->
            arr.put(JSONObject().apply {
                put("packageName", g.packageName)
                put("profileId", g.profileId)
                g.customProfile?.let { put("customProfile", profileToObj(it)) }
                put("resolutionMode", g.resolutionMode.name)
                put("overlayDownscale", g.overlayDownscale.toDouble())
                put("globalPreset", g.globalPreset)
                put("customWidth", g.customWidth)
                put("customHeight", g.customHeight)
                put("customDpi", g.customDpi)
                put("desktopProfileId", g.desktopProfileId ?: "")
            })
        }
        return arr.toString()
    }

    fun gamesFromJson(raw: String): List<GameConfig> {
        if (raw.isBlank()) return emptyList()
        val arr = JSONArray(raw)
        val out = mutableListOf<GameConfig>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val pkg = o.optString("packageName", "")
            if (pkg.isBlank()) continue
            val mode = runCatching {
                ResolutionMode.valueOf(o.optString("resolutionMode", ResolutionMode.OFF.name))
            }.getOrDefault(ResolutionMode.OFF)
            out.add(
                GameConfig(
                    packageName = pkg,
                    profileId = o.optString("profileId", STARTER_MAX_ID),
                    customProfile = o.optJSONObject("customProfile")?.let { objToProfile(it, false) },
                    resolutionMode = mode,
                    overlayDownscale = o.optDouble("overlayDownscale", 0.70).toFloat().coerceIn(0.50f, 0.90f),
                    globalPreset = o.optString("globalPreset", "720p"),
                    customWidth = o.optInt("customWidth", 720).coerceIn(360, 1440),
                    customHeight = o.optInt("customHeight", 1600).coerceIn(640, 3200),
                    customDpi = o.optInt("customDpi", 280).coerceIn(100, 640),
                    desktopProfileId = o.optString("desktopProfileId", "").ifBlank { null }
                )
            )
        }
        return out
    }

    fun desktopProfilesToJson(list: List<DesktopProfile>): String {
        val arr = JSONArray()
        list.forEach { d ->
            arr.put(JSONObject().apply {
                put("id", d.id)
                put("name", d.name)
                put("width", d.width)
                put("height", d.height)
                put("smallestWidthDp", d.smallestWidthDp)
            })
        }
        return arr.toString()
    }

    fun desktopProfilesFromJson(raw: String): List<DesktopProfile> {
        if (raw.isBlank()) return emptyList()
        val arr = JSONArray(raw)
        val out = mutableListOf<DesktopProfile>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val id = o.optString("id", UUID.randomUUID().toString()).ifBlank { UUID.randomUUID().toString() }
            out.add(
                DesktopProfile(
                    id = id,
                    name = o.optString("name", "Desktop").ifBlank { "Desktop" },
                    width = o.optInt("width", 540).coerceIn(360, 1440),
                    height = o.optInt("height", 1200).coerceIn(640, 3200),
                    smallestWidthDp = o.optInt("smallestWidthDp", 600).coerceIn(280, 900)
                )
            )
        }
        return out
    }
}
