package com.ambatugayme.tuner.data

import android.content.Context
import android.content.pm.ApplicationInfo
import com.ambatugayme.tuner.model.BALANCED_PROFILE_ID
import com.ambatugayme.tuner.model.BuiltinWallpaper
import com.ambatugayme.tuner.model.GameConfig
import com.ambatugayme.tuner.model.InstalledAppInfo
import com.ambatugayme.tuner.model.MAX_PROFILE_ID
import com.ambatugayme.tuner.model.MyColorSource
import com.ambatugayme.tuner.model.ThemeConfig
import com.ambatugayme.tuner.model.ThemeMode
import com.ambatugayme.tuner.model.TweakProfile
import com.ambatugayme.tuner.model.defaultBalancedProfile
import com.ambatugayme.tuner.model.defaultMaxProfile

class ProfileStore(context: Context) {

    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences("ambatugayme_prefs", Context.MODE_PRIVATE)

    fun loadTheme(): ThemeConfig {
        val mode = runCatching {
            ThemeMode.valueOf(prefs.getString("theme_mode", ThemeMode.DEFAULT.name)!!)
        }.getOrDefault(ThemeMode.DEFAULT)
        val src = runCatching {
            MyColorSource.valueOf(prefs.getString("my_color_source", MyColorSource.DEVICE_DYNAMIC.name)!!)
        }.getOrDefault(MyColorSource.DEVICE_DYNAMIC)
        val wp = runCatching {
            BuiltinWallpaper.valueOf(prefs.getString("my_wallpaper", BuiltinWallpaper.AURORA_WAVE.name)!!)
        }.getOrDefault(BuiltinWallpaper.AURORA_WAVE)
        return ThemeConfig(
            themeMode = mode,
            colorSource = src,
            manualAccentHex = prefs.getLong("my_accent_hex", 0xFFD94A8C),
            builtinWallpaper = wp,
            customWallpaperUri = prefs.getString("my_custom_uri", null),
            scrimAlpha = prefs.getFloat("theme_scrim", 0.56f),
            blurRadiusDp = prefs.getFloat("theme_blur", 6f)
        )
    }

    fun saveTheme(c: ThemeConfig) {
        prefs.edit()
            .putString("theme_mode", c.themeMode.name)
            .putString("my_color_source", c.colorSource.name)
            .putLong("my_accent_hex", c.manualAccentHex)
            .putString("my_wallpaper", c.builtinWallpaper.name)
            .putString("my_custom_uri", c.customWallpaperUri)
            .putFloat("theme_scrim", c.scrimAlpha)
            .putFloat("theme_blur", c.blurRadiusDp)
            .apply()
    }

    fun loadProfiles(): List<TweakProfile> {
        val raw = prefs.getString("profiles_json", null)
        val parsed = if (raw.isNullOrBlank()) emptyList() else runCatching {
            ProfileJsonCodec.profilesFromJson(raw, allowPresetIds = true)
        }.getOrDefault(emptyList())
        val map = parsed.associateBy { it.id }.toMutableMap()
        if (!map.containsKey(MAX_PROFILE_ID)) map[MAX_PROFILE_ID] = defaultMaxProfile()
        if (!map.containsKey(BALANCED_PROFILE_ID)) map[BALANCED_PROFILE_ID] = defaultBalancedProfile()
        val ordered = mutableListOf<TweakProfile>()
        ordered.add(map.remove(MAX_PROFILE_ID)!!)
        ordered.add(map.remove(BALANCED_PROFILE_ID)!!)
        ordered.addAll(map.values)
        return ordered
    }

    fun saveProfiles(profiles: List<TweakProfile>) {
        prefs.edit().putString("profiles_json", ProfileJsonCodec.profilesToJson(profiles)).apply()
    }

    fun loadGames(): List<GameConfig> {
        if (!prefs.getBoolean("games_seeded", false)) {
            val detected = detectInstalledKnownGames()
            prefs.edit().putBoolean("games_seeded", true).apply()
            saveGames(detected)
            return detected
        }
        val raw = prefs.getString("games_json", null) ?: return emptyList()
        return runCatching { ProfileJsonCodec.gamesFromJson(raw) }.getOrDefault(emptyList())
    }

    fun saveGames(games: List<GameConfig>) {
        prefs.edit().putString("games_json", ProfileJsonCodec.gamesToJson(games)).apply()
    }

    fun isAdbDisabledBySession(): Boolean = prefs.getBoolean("adb_disabled_session", false)

    fun setAdbDisabledBySession(value: Boolean) {
        prefs.edit().putBoolean("adb_disabled_session", value).apply()
    }

    fun scanLaunchableApps(includeSystem: Boolean = false): List<InstalledAppInfo> {
        val pm = appContext.packageManager
        return pm.getInstalledApplications(0)
            .asSequence()
            .filter { it.packageName != appContext.packageName }
            .filter { info ->
                val isSys = (info.flags and ApplicationInfo.FLAG_SYSTEM) != 0
                (includeSystem || !isSys) && pm.getLaunchIntentForPackage(info.packageName) != null
            }
            .map { info ->
                val isSys = (info.flags and ApplicationInfo.FLAG_SYSTEM) != 0
                InstalledAppInfo(
                    packageName = info.packageName,
                    label = pm.getApplicationLabel(info).toString(),
                    isSystem = isSys
                )
            }
            .sortedBy { it.label.lowercase() }
            .toList()
    }

    private fun detectInstalledKnownGames(): List<GameConfig> {
        val pm = appContext.packageManager
        val candidates = listOf(
            "com.epicgames.fortnite",
            "com.mojang.minecraftpe",
            "com.tencent.ig",
            "com.pubg.imobile",
            "com.dts.freefireth",
            "com.mobile.legends",
            "com.HoYoverse.GenshinImpact",
            "com.activision.callofduty.shooter",
            "com.roblox.client"
        )
        return candidates.mapNotNull { pkg ->
            runCatching { pm.getPackageInfo(pkg, 0) }.getOrNull()?.let { GameConfig(packageName = pkg) }
        }
    }
}
