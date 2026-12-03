package com.ambatugayme.tuner.data

import com.ambatugayme.tuner.model.BALANCED_PROFILE_ID
import com.ambatugayme.tuner.model.GameConfig
import com.ambatugayme.tuner.model.MAX_PROFILE_ID
import com.ambatugayme.tuner.model.ResolutionMode
import com.ambatugayme.tuner.model.TweakProfile
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

object ProfileJsonCodec {

    fun profilesToJson(profiles: List<TweakProfile>, pretty: Boolean = false): String {
        val arr = JSONArray()
        profiles.forEach { arr.put(profileToObj(it)) }
        return if (pretty) arr.toString(2) else arr.toString()
    }

    fun profileToJson(profile: TweakProfile): String = profileToObj(profile).toString(2)

    fun profilesFromJson(raw: String, allowPresetIds: Boolean = false): List<TweakProfile> {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return emptyList()
        val list = mutableListOf<TweakProfile>()
        if (trimmed.startsWith("[")) {
            val arr = JSONArray(trimmed)
            for (i in 0 until arr.length()) {
                val item = arr.optJSONObject(i) ?: continue
                list.add(objToProfile(item, allowPresetIds))
            }
        } else if (trimmed.startsWith("{")) {
            list.add(objToProfile(JSONObject(trimmed), allowPresetIds))
        }
        return list
    }

    fun profileToObj(p: TweakProfile): JSONObject = JSONObject().apply {
        put("id", p.id)
        put("name", p.name)
        put("isPreset", p.isPreset)
        put("powerMode", p.powerMode)
        put("perfGameOom", p.perfGameOom)
        put("blockPowerKeeper", p.blockPowerKeeper)
        put("thermalOverride", p.thermalOverride)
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

    fun objToProfile(o: JSONObject, allowPresetIds: Boolean = true): TweakProfile {
        val rawId = o.optString("id", UUID.randomUUID().toString())
        val isPreset = allowPresetIds && o.optBoolean("isPreset", false)
        val safeId = if (!allowPresetIds && (rawId == MAX_PROFILE_ID || rawId == BALANCED_PROFILE_ID)) {
            UUID.randomUUID().toString()
        } else rawId
        val rawName = o.optString("name", "Imported Profile").ifBlank { "Imported Profile" }
        val finalName = if (!allowPresetIds && (rawId == MAX_PROFILE_ID || rawId == BALANCED_PROFILE_ID)) {
            "$rawName (Imported)"
        } else rawName
        return TweakProfile(
            id = safeId,
            name = finalName,
            isPreset = isPreset,
            powerMode = o.optString("powerMode", "high"),
            perfGameOom = o.optBoolean("perfGameOom", true),
            blockPowerKeeper = o.optBoolean("blockPowerKeeper", true),
            thermalOverride = o.optBoolean("thermalOverride", true),
            maxCachedProcs = o.optInt("maxCachedProcs", 4).coerceIn(2, 32),
            maxEmptyTimeMs = o.optInt("maxEmptyTimeMs", 15000).coerceIn(5000, 120000),
            cachedFreezer = o.optBoolean("cachedFreezer", true),
            lock60Hz = o.optBoolean("lock60Hz", true),
            disableBlurs = o.optBoolean("disableBlurs", true),
            reduceTransparency = o.optBoolean("reduceTransparency", true),
            disableAnimations = o.optBoolean("disableAnimations", true),
            disableLocation = o.optBoolean("disableLocation", true),
            disableBluetooth = o.optBoolean("disableBluetooth", true),
            airplaneKeepWifi = o.optBoolean("airplaneKeepWifi", true),
            whitelistDoze = o.optBoolean("whitelistDoze", true),
            standbyActive = o.optBoolean("standbyActive", true),
            compileSpeed = o.optBoolean("compileSpeed", true),
            killThirdPartyApps = o.optBoolean("killThirdPartyApps", true),
            allowedCompanionPkg = o.optString("allowedCompanionPkg", "").ifBlank { null },
            autoDisableAdb = o.optBoolean("autoDisableAdb", true)
        )
    }

    fun gamesToJson(games: List<GameConfig>): String {
        val arr = JSONArray()
        games.forEach { g ->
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
            val customObj = o.optJSONObject("customProfile")
            out.add(
                GameConfig(
                    packageName = pkg,
                    profileId = o.optString("profileId", MAX_PROFILE_ID),
                    customProfile = customObj?.let { objToProfile(it, allowPresetIds = true) },
                    resolutionMode = mode,
                    overlayDownscale = o.optDouble("overlayDownscale", 0.7).toFloat(),
                    globalPreset = o.optString("globalPreset", "720p"),
                    customWidth = o.optInt("customWidth", 720),
                    customHeight = o.optInt("customHeight", 1600),
                    customDpi = o.optInt("customDpi", 280)
                )
            )
        }
        return out
    }
}
