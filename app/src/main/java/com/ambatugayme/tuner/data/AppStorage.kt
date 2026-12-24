package com.ambatugayme.tuner.data

import android.content.Context
import android.content.pm.ApplicationInfo
import com.ambatugayme.tuner.model.BuiltinWallpaper
import com.ambatugayme.tuner.model.DesktopProfile
import com.ambatugayme.tuner.model.GameConfig
import com.ambatugayme.tuner.model.InstalledAppInfo
import com.ambatugayme.tuner.model.MyColorSource
import com.ambatugayme.tuner.model.ThemeConfig
import com.ambatugayme.tuner.model.ThemeMode
import com.ambatugayme.tuner.model.TweakProfile
import com.ambatugayme.tuner.model.starterBalancedProfile
import com.ambatugayme.tuner.model.starterMaxProfile

class AppStorage(context: Context) {

    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences("ambatugayme_v2_prefs", Context.MODE_PRIVATE)

    fun loadTheme(): ThemeConfig {
        val mode = runCatching {
            ThemeMode.valueOf(prefs.getString("theme_mode", ThemeMode.DEFAULT.name)!!)
        }.getOrDefault(ThemeMode.DEFAULT)
        val src = runCatching {
            MyColorSource.valueOf(prefs.getString("my_color_source", MyColorSource.DEVICE_DYNAMIC.name)!!)
        }.getOrDefault(MyColorSource.DEVICE_DYNAMIC)
        val wp = runCatching {
            BuiltinWallpaper.valueOf(prefs.getString("my_wallpaper", BuiltinWallpaper.AURORA.name)!!)
        }.getOrDefault(BuiltinWallpaper.AURORA)
        return ThemeConfig(
            themeMode = mode,
            colorSource = src,
            manualAccentHex = prefs.getLong("my_accent_hex", 0xFFEC6FA6),
            builtinWallpaper = wp,
            customWallpaperUri = prefs.getString("my_custom_uri", null),
            scrimAlpha = prefs.getFloat("theme_scrim", 0.44f).coerceIn(0.10f, 0.88f),
            blurRadiusDp = prefs.getFloat("theme_blur", 4f).coerceIn(0f, 24f),
            cardAlpha = prefs.getFloat("theme_card_alpha", 0.88f).coerceIn(0.50f, 1.0f),
            cornerRadiusDp = prefs.getFloat("theme_corner", 20f).coerceIn(8f, 30f)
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
            .putFloat("theme_card_alpha", c.cardAlpha)
            .putFloat("theme_corner", c.cornerRadiusDp)
            .apply()
    }

    fun loadProfiles(): List<TweakProfile> {
        if (!prefs.getBoolean("profiles_seeded", false)) {
            val starter = listOf(starterMaxProfile(), starterBalancedProfile())
            prefs.edit().putBoolean("profiles_seeded", true).apply()
            saveProfiles(starter)
            return starter
        }
        val raw = prefs.getString("profiles_json", null)
        val parsed = if (raw.isNullOrBlank()) emptyList() else runCatching {
            JsonCodec.profilesFromJson(raw, regenerateIds = false)
        }.getOrDefault(emptyList())
        return if (parsed.isEmpty()) listOf(starterMaxProfile()) else parsed
    }

    fun saveProfiles(list: List<TweakProfile>) {
        prefs.edit().putString("profiles_json", JsonCodec.profilesToJson(list)).apply()
    }

    fun loadDesktopProfiles(): List<DesktopProfile> {
        val raw = prefs.getString("desktop_profiles_json", null) ?: return emptyList()
        return runCatching { JsonCodec.desktopProfilesFromJson(raw) }.getOrDefault(emptyList())
    }

    fun saveDesktopProfiles(list: List<DesktopProfile>) {
        prefs.edit().putString("desktop_profiles_json", JsonCodec.desktopProfilesToJson(list)).apply()
    }

    fun loadGames(): List<GameConfig> {
        val raw = prefs.getString("games_json", null) ?: return emptyList()
        return runCatching { JsonCodec.gamesFromJson(raw) }.getOrDefault(emptyList())
    }

    fun saveGames(list: List<GameConfig>) {
        prefs.edit().putString("games_json", JsonCodec.gamesToJson(list)).apply()
    }

    fun isAdbDisabledBySession(): Boolean = prefs.getBoolean("adb_disabled_session", false)
    fun setAdbDisabledBySession(v: Boolean) {
        prefs.edit().putBoolean("adb_disabled_session", v).apply()
    }

    fun getPendingCooldownPowerMode(): String? = prefs.getString("pending_cooldown_pm", null)
    fun setPendingCooldownPowerMode(v: String?) {
        prefs.edit().putString("pending_cooldown_pm", v).apply()
    }

    fun scanLaunchableApps(): List<InstalledAppInfo> {
        val pm = appContext.packageManager
        return pm.getInstalledApplications(0)
            .asSequence()
            .filter { it.packageName != appContext.packageName }
            .filter { info ->
                val isSys = (info.flags and ApplicationInfo.FLAG_SYSTEM) != 0
                !isSys && pm.getLaunchIntentForPackage(info.packageName) != null
            }
            .map { info ->
                InstalledAppInfo(
                    packageName = info.packageName,
                    label = pm.getApplicationLabel(info).toString(),
                    isSystem = false
                )
            }
            .sortedBy { it.label.lowercase() }
            .toList()
    }
}
