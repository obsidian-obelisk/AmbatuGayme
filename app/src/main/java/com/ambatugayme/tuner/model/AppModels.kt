package com.ambatugayme.tuner.model

import kotlin.math.min
import kotlin.math.roundToInt

const val CUSTOM_PROFILE_ID = "__custom__"
const val STARTER_MAX_ID = "starter_max"
const val STARTER_BALANCED_ID = "starter_balanced"

enum class ResolutionMode(val label: String) {
    OFF("Default"),
    GAME_OVERLAY("App Scale"),
    GLOBAL_WM("Screen Res"),
    DESKTOP_PROFILE("Desktop")
}

enum class ThemeMode(val label: String) {
    DEFAULT("Signature"),
    MATERIAL_YOU("Material You"),
    AMOLED("AMOLED")
}

enum class MyColorSource(val label: String) {
    DEVICE_DYNAMIC("Device"),
    WALLPAPER_AUTO("Wallpaper"),
    MANUAL("Swatch")
}

enum class BuiltinWallpaper(val title: String) {
    AURORA("Aurora"),
    PRISM("Prism"),
    OBSIDIAN("Rings"),
    CYBER_GRID("Grid"),
    VELVET_MESH("Velvet"),
    MIDNIGHT_DUNES("Dunes")
}

enum class ShizukuStatus(val label: String) {
    NOT_INSTALLED("Not Installed"),
    NOT_RUNNING("Stopped"),
    NEEDS_PERMISSION("Grant Access"),
    BINDING("Connecting..."),
    READY("Connected")
}

data class ThemeConfig(
    val themeMode: ThemeMode = ThemeMode.DEFAULT,
    val colorSource: MyColorSource = MyColorSource.DEVICE_DYNAMIC,
    val manualAccentHex: Long = 0xFFEC6FA6,
    val builtinWallpaper: BuiltinWallpaper = BuiltinWallpaper.AURORA,
    val customWallpaperUri: String? = null,
    val scrimAlpha: Float = 0.44f,
    val blurRadiusDp: Float = 4f,
    val cardAlpha: Float = 0.88f,
    val cornerRadiusDp: Float = 20f
)

data class DesktopProfile(
    val id: String,
    val name: String,
    val width: Int,
    val height: Int,
    val smallestWidthDp: Int
)

data class TweakProfile(
    val id: String,
    val name: String,
    val powerMode: String = "high",
    val perfGameOom: Boolean = true,
    val blockPowerKeeper: Boolean = true,
    val customRamLimits: Boolean = true,
    val maxCachedProcs: Int = 6,
    val maxEmptyTimeMs: Int = 60000,
    val cachedFreezer: Boolean = true,
    val lock60Hz: Boolean = true,
    val disableBlurs: Boolean = true,
    val reduceTransparency: Boolean = true,
    val disableAnimations: Boolean = true,
    val disableLocation: Boolean = false,
    val disableBluetooth: Boolean = false,
    val airplaneKeepWifi: Boolean = false,
    val whitelistDoze: Boolean = true,
    val standbyActive: Boolean = true,
    val compileSpeed: Boolean = true,
    val killThirdPartyApps: Boolean = true,
    val allowedCompanionPkg: String? = null,
    val autoDisableAdb: Boolean = false
)

data class GameConfig(
    val packageName: String,
    val profileId: String = STARTER_MAX_ID,
    val customProfile: TweakProfile? = null,
    val resolutionMode: ResolutionMode = ResolutionMode.OFF,
    val overlayDownscale: Float = 0.70f,
    val globalPreset: String = "720p",
    val customWidth: Int = 720,
    val customHeight: Int = 1600,
    val customDpi: Int = 280,
    val desktopProfileId: String? = null
)

data class InstalledAppInfo(
    val packageName: String,
    val label: String,
    val isSystem: Boolean = false
)

data class DisplayConfirmState(
    val active: Boolean = false,
    val remainingSec: Int = 5,
    val label: String = "",
    val prevSizeOverride: String = "",
    val prevDensityOverride: String = ""
)

data class TelemetryState(
    val batteryTempC: Float = 0f,
    val batteryPercent: Int = 0,
    val freeRamMb: Int = 0,
    val totalRamMb: Int = 0,
    val wmSize: String = "—",
    val wmDensity: Int = 0,
    val physicalWidth: Int = 1080,
    val physicalHeight: Int = 2400,
    val physicalDensity: Int = 440,
    val smallestWidthDp: Int = 0,
    val thermalLevel: Int = -1,
    val thermalLabel: String = "—",
    val shizukuStatus: ShizukuStatus = ShizukuStatus.NOT_RUNNING,
    val cpuClockText: String = "—",
    val cpuTempText: String = "—",
    val gpuClockText: String = "—",
    val gpuTempText: String = "—",
    val cooldownActive: Boolean = false,
    val cooldownRemainingSec: Int = 0,
    val cooldownDurationSec: Int = 120,
    val busyMessage: String? = null
)

data class ShellResult(
    val output: String,
    val exitCode: Int,
    val disconnected: Boolean = false
)

fun computeDensityFromSw(widthPx: Int, heightPx: Int, smallestWidthDp: Int): Int {
    val safeSw = smallestWidthDp.coerceIn(280, 900)
    val shortSide = min(widthPx, heightPx).coerceAtLeast(360)
    return ((shortSide * 160f) / safeSw).roundToInt().coerceIn(100, 640)
}

fun computeSwFromDensity(widthPx: Int, heightPx: Int, densityDpi: Int): Int {
    val safeDpi = densityDpi.coerceIn(100, 640)
    val shortSide = min(widthPx, heightPx).coerceAtLeast(360)
    return ((shortSide * 160f) / safeDpi).roundToInt()
}

fun starterMaxProfile(): TweakProfile = TweakProfile(
    id = STARTER_MAX_ID,
    name = "Max",
    powerMode = "high",
    perfGameOom = true,
    blockPowerKeeper = true,
    customRamLimits = true,
    maxCachedProcs = 6,
    maxEmptyTimeMs = 60000,
    cachedFreezer = true,
    lock60Hz = true,
    disableBlurs = true,
    reduceTransparency = true,
    disableAnimations = true,
    disableLocation = false,
    disableBluetooth = false,
    airplaneKeepWifi = false,
    whitelistDoze = true,
    standbyActive = true,
    compileSpeed = true,
    killThirdPartyApps = true,
    allowedCompanionPkg = null,
    autoDisableAdb = false
)

fun starterBalancedProfile(): TweakProfile = TweakProfile(
    id = STARTER_BALANCED_ID,
    name = "Balanced",
    powerMode = "high",
    perfGameOom = true,
    blockPowerKeeper = true,
    customRamLimits = false,
    maxCachedProcs = 8,
    maxEmptyTimeMs = 90000,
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
