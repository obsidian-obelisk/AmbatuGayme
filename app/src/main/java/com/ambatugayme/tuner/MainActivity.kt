package com.ambatugayme.tuner

import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.ambatugayme.tuner.engine.LoopAudioPlayer
import com.ambatugayme.tuner.model.DisplayConfirmState
import com.ambatugayme.tuner.model.GameConfig
import com.ambatugayme.tuner.model.InstalledAppInfo
import com.ambatugayme.tuner.model.MyColorSource
import com.ambatugayme.tuner.model.ShizukuStatus
import com.ambatugayme.tuner.model.ThemeMode
import com.ambatugayme.tuner.ui.components.AdbRecoveryDialog
import com.ambatugayme.tuner.ui.components.AmbatukulCooldownOverlay
import com.ambatugayme.tuner.ui.components.BusyProgressBanner
import com.ambatugayme.tuner.ui.components.ConsoleSheet
import com.ambatugayme.tuner.ui.components.DisplayConfirmOverlay
import com.ambatugayme.tuner.ui.components.DisplayPopoverOverlay
import com.ambatugayme.tuner.ui.components.RevertConfirmDialog
import com.ambatugayme.tuner.ui.components.TelemetryBar
import com.ambatugayme.tuner.ui.components.TopHeaderBar
import com.ambatugayme.tuner.ui.screens.AppPickerDialog
import com.ambatugayme.tuner.ui.screens.GameDetailScreen
import com.ambatugayme.tuner.ui.screens.GameHubScreen
import com.ambatugayme.tuner.ui.screens.ProfilesScreen
import com.ambatugayme.tuner.ui.screens.ThemeScreen
import com.ambatugayme.tuner.ui.theme.AmbatuGaymeTheme
import com.ambatugayme.tuner.ui.theme.WallpaperBackdrop
import com.ambatugayme.tuner.ui.theme.extractSeedColorFromUri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class NavScreen { HUB, GAME_DETAIL, PROFILES, THEME }

class MainActivity : ComponentActivity() {

    private val app get() = application as AmbatuGaymeApp
    private lateinit var loopAudio: LoopAudioPlayer
    private var displayConfirmJob: Job? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        loopAudio = LoopAudioPlayer(applicationContext)
        setContent { AmbatuGaymeRoot() }
    }

    override fun onResume() {
        super.onResume()
        app.shizukuEngine.refreshStatus()
        app.telemetryMonitor.refreshNow()
        loopAudio.play()
    }

    override fun onPause() {
        loopAudio.pause()
        super.onPause()
    }

    override fun onDestroy() {
        displayConfirmJob?.cancel()
        loopAudio.release()
        super.onDestroy()
    }

    @Composable
    private fun AmbatuGaymeRoot() {
        val context = LocalContext.current
        val uiScope = rememberCoroutineScope()
        val appScope = app.appScope
        val snackbar = remember { SnackbarHostState() }
        val storage = app.storage
        val shizuku = app.shizukuEngine
        val tuner = app.systemTuner
        val monitor = app.telemetryMonitor

        val telemetry by monitor.state.collectAsState()
        val shizukuStatus by shizuku.status.collectAsState()

        var themeConfig by remember { mutableStateOf(storage.loadTheme()) }
        var extractedSeed by remember { mutableStateOf<Color?>(null) }
        var profiles by remember { mutableStateOf(storage.loadProfiles()) }
        var desktopProfiles by remember { mutableStateOf(storage.loadDesktopProfiles()) }
        var games by remember { mutableStateOf(storage.loadGames()) }
        var installedApps by remember { mutableStateOf<List<InstalledAppInfo>>(emptyList()) }

        var screen by remember { mutableStateOf(NavScreen.HUB) }
        var selectedPkg by remember { mutableStateOf<String?>(null) }
        var showDisplayPopover by remember { mutableStateOf(false) }
        var showConsole by remember { mutableStateOf(false) }
        var showRevertDialog by remember { mutableStateOf(false) }
        var showAdbRecovery by remember { mutableStateOf(false) }
        var showAddGames by remember { mutableStateOf(false) }
        var telemetryExpanded by remember { mutableStateOf(false) }
        var displayConfirm by remember { mutableStateOf(DisplayConfirmState()) }
        var savedBrightness by remember { mutableFloatStateOf(WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE) }
        val consoleLogs = remember { mutableStateListOf<String>() }

        LaunchedEffect(Unit) {
            installedApps = withContext(Dispatchers.IO) { storage.scanLaunchableApps() }
        }
        LaunchedEffect(themeConfig.themeMode, themeConfig.colorSource, themeConfig.customWallpaperUri) {
            extractedSeed = if (
                themeConfig.themeMode == ThemeMode.MATERIAL_YOU &&
                themeConfig.colorSource == MyColorSource.WALLPAPER_AUTO &&
                !themeConfig.customWallpaperUri.isNullOrBlank()
            ) extractSeedColorFromUri(context, themeConfig.customWallpaperUri!!) else null
        }
        LaunchedEffect(telemetry.cooldownActive) {
            val lp = window.attributes
            if (telemetry.cooldownActive) {
                if (lp.screenBrightness >= 0f) savedBrightness = lp.screenBrightness
                lp.screenBrightness = 0.01f
                window.attributes = lp
                window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            } else {
                lp.screenBrightness = savedBrightness
                window.attributes = lp
                window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                savedBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
            }
        }

        BackHandler(enabled = showDisplayPopover || telemetry.cooldownActive || screen != NavScreen.HUB) {
            when {
                showDisplayPopover -> showDisplayPopover = false
                telemetry.cooldownActive -> monitor.cancelCooldown()
                screen != NavScreen.HUB -> screen = NavScreen.HUB
            }
        }

        fun showMsg(msg: String) {
            uiScope.launch { snackbar.showSnackbar(msg) }
        }

        fun handleFixShizuku() {
            when (shizukuStatus) {
                ShizukuStatus.NOT_INSTALLED -> showMsg("Install Shizuku first.")
                ShizukuStatus.NOT_RUNNING -> if (storage.isAdbDisabledBySession()) showAdbRecovery = true else shizuku.openShizukuApp()
                ShizukuStatus.NEEDS_PERMISSION -> shizuku.requestPermission()
                ShizukuStatus.BINDING -> { shizuku.forceRebind(); showMsg("Reconnecting Shizuku...") }
                ShizukuStatus.READY -> shizuku.refreshStatus()
            }
        }

        fun startDisplayAutoRevert(label: String, prevSize: String, prevDensity: String) {
            displayConfirmJob?.cancel()
            showDisplayPopover = false
            displayConfirmJob = appScope.launch {
                for (sec in 5 downTo 1) {
                    displayConfirm = DisplayConfirmState(true, sec, label, prevSize, prevDensity)
                    delay(1000L)
                }
                displayConfirm = DisplayConfirmState()
                val res = tuner.restoreDisplayOverrides(prevSize, prevDensity)
                monitor.refreshNow()
                showMsg(res.message)
            }
        }

        fun launchPkg(pkg: String) {
            val intent = context.packageManager.getLaunchIntentForPackage(pkg)?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (intent != null) context.startActivity(intent) else showMsg("Cannot launch $pkg")
        }

        AmbatuGaymeTheme(config = themeConfig, extractedSeed = extractedSeed) {
            Box(Modifier.fillMaxSize()) {
                WallpaperBackdrop(config = themeConfig)

                Scaffold(containerColor = Color.Transparent, snackbarHost = { SnackbarHost(snackbar) }) { innerPadding ->
                    Column(Modifier.fillMaxSize().padding(innerPadding)) {
                        TopHeaderBar(
                            onOpenDisplay = { showDisplayPopover = true },
                            onResetResolution = {
                                appScope.launch {
                                    displayConfirmJob?.cancel()
                                    displayConfirm = DisplayConfirmState()
                                    val res = tuner.resetResolutionOnly()
                                    monitor.refreshNow()
                                    if (res.needsShizuku) handleFixShizuku() else showMsg(res.message)
                                }
                            },
                            onOpenTheme = { screen = NavScreen.THEME },
                            onRequestRevert = { showRevertDialog = true },
                            onOpenConsole = { showConsole = true }
                        )

                        telemetry.busyMessage?.let { BusyProgressBanner(it) }

                        AnimatedContent(
                            targetState = screen,
                            transitionSpec = {
                                (fadeIn() + scaleIn(initialScale = 0.96f, animationSpec = spring(dampingRatio = 0.85f)))
                                    .togetherWith(fadeOut())
                            },
                            modifier = Modifier.weight(1f),
                            label = "Nav"
                        ) { target ->
                            when (target) {
                                NavScreen.HUB -> GameHubScreen(
                                    games = games,
                                    profiles = profiles,
                                    desktopProfiles = desktopProfiles,
                                    installedApps = installedApps,
                                    shizukuStatus = shizukuStatus,
                                    onSelectGame = { g -> selectedPkg = g.packageName; screen = NavScreen.GAME_DETAIL },
                                    onOpenProfiles = { screen = NavScreen.PROFILES },
                                    onOpenAddGames = { showAddGames = true },
                                    onFixShizuku = ::handleFixShizuku
                                )
                                NavScreen.GAME_DETAIL -> {
                                    val current = games.firstOrNull { it.packageName == selectedPkg }
                                    if (current != null) {
                                        GameDetailScreen(
                                            game = current,
                                            profiles = profiles,
                                            desktopProfiles = desktopProfiles,
                                            installedApps = installedApps,
                                            onBack = { screen = NavScreen.HUB },
                                            onUpdateGame = { updated ->
                                                games = games.map { if (it.packageName == updated.packageName) updated else it }
                                                storage.saveGames(games)
                                            },
                                            onRemoveGame = {
                                                games = games.filterNot { it.packageName == current.packageName }
                                                storage.saveGames(games)
                                                screen = NavScreen.HUB
                                            },
                                            onOpenProfiles = { screen = NavScreen.PROFILES },
                                            onLaunchCompanion = ::launchPkg,
                                            onApplyOnly = { g, p, dp ->
                                                appScope.launch {
                                                    val res = tuner.applyGameSession(g, p, dp) { monitor.setBusy(it) }
                                                    monitor.refreshNow()
                                                    if (res.needsShizuku) handleFixShizuku() else showMsg(res.message)
                                                }
                                            },
                                            onApplyAndLaunch = { g, p, dp ->
                                                appScope.launch {
                                                    val res = tuner.applyGameSession(g, p, dp) { monitor.setBusy(it) }
                                                    monitor.refreshNow()
                                                    if (res.needsShizuku) handleFixShizuku()
                                                    else { showMsg(res.message); if (res.success) launchPkg(g.packageName) }
                                                }
                                            }
                                        )
                                    } else screen = NavScreen.HUB
                                }
                                NavScreen.PROFILES -> ProfilesScreen(
                                    profiles = profiles,
                                    installedApps = installedApps,
                                    onSaveProfiles = { next -> profiles = next; storage.saveProfiles(next) },
                                    onShowMessage = ::showMsg,
                                    onBack = { screen = NavScreen.HUB }
                                )
                                NavScreen.THEME -> ThemeScreen(
                                    config = themeConfig,
                                    onUpdateConfig = { next -> themeConfig = next; storage.saveTheme(next) },
                                    onBack = { screen = NavScreen.HUB }
                                )
                            }
                        }

                        TelemetryBar(
                            telemetry = telemetry,
                            expanded = telemetryExpanded,
                            onToggleExpand = { telemetryExpanded = !telemetryExpanded; monitor.setExpanded(telemetryExpanded) },
                            onFixShizuku = ::handleFixShizuku,
                            onStartCooldown = { sec -> monitor.startCooldown(sec) }
                        )
                    }
                }

                if (showDisplayPopover) {
                    DisplayPopoverOverlay(
                        telemetry = telemetry,
                        desktopProfiles = desktopProfiles,
                        onApplyPreset = { preset, w, h, dpi ->
                            appScope.launch {
                                val res = tuner.applyGlobalResolution(preset, w, h, dpi)
                                monitor.refreshNow()
                                if (res.needsShizuku) handleFixShizuku()
                                else if (res.success && preset != "default") startDisplayAutoRevert("Applied $preset", res.prevSizeOverride, res.prevDensityOverride)
                                else showMsg(res.message)
                            }
                        },
                        onApplyDensityOnly = { dpi ->
                            appScope.launch {
                                val res = tuner.applyDensityOnly(dpi)
                                monitor.refreshNow()
                                if (res.needsShizuku) handleFixShizuku()
                                else if (res.success) startDisplayAutoRevert("Applied $dpi dpi", res.prevSizeOverride, res.prevDensityOverride)
                                else showMsg(res.message)
                            }
                        },
                        onApplyDesktopProfile = { dp ->
                            appScope.launch {
                                val res = tuner.applyDesktopProfile(dp)
                                monitor.refreshNow()
                                if (res.needsShizuku) handleFixShizuku()
                                else if (res.success) startDisplayAutoRevert(res.message, res.prevSizeOverride, res.prevDensityOverride)
                                else showMsg(res.message)
                            }
                        },
                        onSaveDesktopProfiles = { list -> desktopProfiles = list; storage.saveDesktopProfiles(list) },
                        onDismiss = { showDisplayPopover = false }
                    )
                }

                if (displayConfirm.active) {
                    DisplayConfirmOverlay(
                        state = displayConfirm,
                        onKeep = {
                            displayConfirmJob?.cancel()
                            displayConfirm = DisplayConfirmState()
                            showMsg("Display settings kept")
                        },
                        onRevertNow = {
                            val prevS = displayConfirm.prevSizeOverride
                            val prevD = displayConfirm.prevDensityOverride
                            displayConfirmJob?.cancel()
                            displayConfirm = DisplayConfirmState()
                            appScope.launch {
                                val res = tuner.restoreDisplayOverrides(prevS, prevD)
                                monitor.refreshNow()
                                showMsg(res.message)
                            }
                        }
                    )
                }

                if (showConsole) {
                    ConsoleSheet(
                        logs = consoleLogs,
                        shizukuStatus = shizukuStatus,
                        onRunCommand = { cmd ->
                            consoleLogs.add("$ $cmd")
                            appScope.launch {
                                val res = shizuku.exec(cmd)
                                consoleLogs.add(res.output.ifBlank { "(exit ${res.exitCode})" })
                            }
                        },
                        onClearLogs = { consoleLogs.clear() },
                        onFixShizuku = ::handleFixShizuku,
                        onDismiss = { showConsole = false }
                    )
                }

                if (showRevertDialog) {
                    RevertConfirmDialog(
                        onConfirm = {
                            showRevertDialog = false
                            if (shizukuStatus != ShizukuStatus.READY) showAdbRecovery = true
                            else appScope.launch {
                                val res = tuner.revertAll { monitor.setBusy(it) }
                                monitor.refreshNow()
                                if (res.needsShizuku) showAdbRecovery = true else showMsg(res.message)
                            }
                        },
                        onDismiss = { showRevertDialog = false }
                    )
                }

                if (showAdbRecovery) {
                    AdbRecoveryDialog(
                        onOpenDevOptions = { showAdbRecovery = false; shizuku.openDeveloperOptions() },
                        onOpenShizuku = { showAdbRecovery = false; shizuku.openShizukuApp() },
                        onDismiss = { showAdbRecovery = false }
                    )
                }

                if (showAddGames) {
                    AppPickerDialog(
                        title = "Add Game",
                        apps = installedApps,
                        excludedPackages = games.map { it.packageName }.toSet(),
                        onPick = { app ->
                            games = games + GameConfig(packageName = app.packageName, profileId = profiles.first().id)
                            storage.saveGames(games)
                            showAddGames = false
                        },
                        onDismiss = { showAddGames = false }
                    )
                }

                if (telemetry.cooldownActive) {
                    AmbatukulCooldownOverlay(
                        remainingSec = telemetry.cooldownRemainingSec,
                        totalSec = telemetry.cooldownDurationSec,
                        batteryTempC = telemetry.batteryTempC,
                        onCancel = { monitor.cancelCooldown() }
                    )
                }
            }
        }
    }
}
