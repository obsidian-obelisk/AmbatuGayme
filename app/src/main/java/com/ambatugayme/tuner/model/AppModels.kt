package com.ambatugayme.tuner.model

const val CUSTOM_PROFILE_ID = "__custom__"
const val MAX_PROFILE_ID = "max"
const val BALANCED_PROFILE_ID = "balanced"

enum class ResolutionMode { OFF, GAME_OVERLAY, GLOBAL_WM }

enum class ThemeMode { DEFAULT, MATERIAL_YOU }

enum class MyColorSource { DEVICE_DYNAMIC, WALLPAPER_AUTO, MANUAL }

enum class BuiltinWallpaper(val title: String) {
    AURORA_WAVE("Aurora Wave"),
    PRISM_MESH("Prism Mesh"),
    OBSIDIAN_RINGS("Obsidian Rings"),
    SUNSET_GRID("Sunset Grid")
}

enum class ShizukuStatus(val label: String) {
    NOT_INSTALLED("Shizuku Not Installed"),
    NOT_RUNNING("Shizuku Stopped"),
    NEEDS_PERMISSION("Grant Shizuku"),
    BINDING("Connecting Shell..."),
    READY("Shizuku Ready")
}

data class ThemeConfig(
    val themeMode: ThemeMode = ThemeMode.DEFAULT,
    val colorSource: MyColorSource = MyColorSource.DEVICE_DYNAMIC,
    val manualAccentHex: Long = 0xFFD94A8C,
    val builtinWallpaper: BuiltinWallpaper = BuiltinWallpaper.AURORA_WAVE,
    val customWallpaperUri: String? = null,
    val scrimAlpha: Float = 0.56f,
    val blurRadiusDp: Float = 6f
)

data class TweakProfile(
    val id: String,
    val name: String,
    val isPreset: Boolean = false,
    val powerMode: String = "high",
    val perfGameOom: Boolean = true,
    val blockPowerKeeper: Boolean = true,
    val thermalOverride: Boolean = true,
    val maxCachedProcs: Int = 4,
    val maxEmptyTimeMs: Int = 15000,
    val cachedFreezer: Boolean = true,
    val lock60Hz: Boolean = true,
    val disableBlurs: Boolean = true,
    val reduceTransparency: Boolean = true,
    val disableAnimations: Boolean = true,
    val disableLocation: Boolean = true,
    val disableBluetooth: Boolean = true,
    val airplaneKeepWifi: Boolean = true,
    val whitelistDoze: Boolean = true,
    val standbyActive: Boolean = true,
    val compileSpeed: Boolean = true,
    val killThirdPartyApps: Boolean = true,
    val allowedCompanionPkg: String? = null,
    val autoDisableAdb: Boolean = true
)

data class GameConfig(
    val packageName: String,
    val profileId: String = MAX_PROFILE_ID,
    val customProfile: TweakProfile? = null,
    val resolutionMode: ResolutionMode = ResolutionMode.OFF,
    val overlayDownscale: Float = 0.7f,
    val globalPreset: String = "720p",
    val customWidth: Int = 720,
    val customHeight: Int = 1600,
    val customDpi: Int = 280
)

data class InstalledAppInfo(
    val packageName: String,
    val label: String,
    val isSystem: Boolean = false
)

data class TelemetryState(
    val batteryTempC: Float = 0f,
    val batteryPercent: Int = 0,
    val freeRamMb: Int = 0,
    val totalRamMb: Int = 0,
    val wmSize: String = "Unknown",
    val thermalStatus: String = "Unknown",
    val shizukuStatus: ShizukuStatus = ShizukuStatus.NOT_RUNNING,
    val cpuClockText: String = "Needs Shizuku",
    val cpuTempText: String = "Needs Shizuku",
    val gpuClockText: String = "Needs Shizuku",
    val gpuTempText: String = "Needs Shizuku",
    val cooldownActive: Boolean = false,
    val cooldownRemainingSec: Int = 0
)

data class ShellResult(
    val output: String,
    val exitCode: Int,
    val disconnected: Boolean = false
)

fun defaultMaxProfile(): TweakProfile = TweakProfile(
    id = MAX_PROFILE_ID,
    name = "Max",
    isPreset = true,
    powerMode = "high",
    perfGameOom = true,
    blockPowerKeeper = true,
    thermalOverride = true,
    maxCachedProcs = 4,
    maxEmptyTimeMs = 15000,
    cachedFreezer = true,
    lock60Hz = true,
    disableBlurs = true,
    reduceTransparency = true,
    disableAnimations = true,
    disableLocation = true,
    disableBluetooth = true,
    airplaneKeepWifi = true,
    whitelistDoze = true,
    standbyActive = true,
    compileSpeed = true,
    killThirdPartyApps = true,
    allowedCompanionPkg = null,
    autoDisableAdb = true
)

fun defaultBalancedProfile(): TweakProfile = TweakProfile(
    id = BALANCED_PROFILE_ID,
    name = "Balanced",
    isPreset = true,
    powerMode = "high",
    perfGameOom = true,
    blockPowerKeeper = true,
    thermalOverride = false,
    maxCachedProcs = 8,
    maxEmptyTimeMs = 30000,
    cachedFreezer = true,
    lock60Hz = true,
    disableBlurs = true,
    reduceTransparency = false,
    disableAnimations = false,
    disableLocation = false,
    disableBluetooth = false,
    airplaneKeepWifi = false,
    whitelistDoze = true,
    standbyActive = true,
    compileSpeed = false,
    killThirdPartyApps = false,
    allowedCompanionPkg = null,
    autoDisableAdb = false
)
