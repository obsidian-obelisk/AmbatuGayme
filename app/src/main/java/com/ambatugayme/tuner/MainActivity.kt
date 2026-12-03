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
import androidx.lifecycle.lifecycleScope
import com.ambatugayme.tuner.data.ProfileStore
import com.ambatugayme.tuner.data.SnapshotStore
import com.ambatugayme.tuner.model.GameConfig
import com.ambatugayme.tuner.model.InstalledAppInfo
import com.ambatugayme.tuner.model.MyColorSource
import com.ambatugayme.tuner.model.ShizukuStatus
import com.ambatugayme.tuner.model.ThemeMode
import com.ambatugayme.tuner.shizuku.HyperOsTuner
import com.ambatugayme.tuner.shizuku.ShizukuEngine
import com.ambatugayme.tuner.shizuku.TelemetryMonitor
import com.ambatugayme.tuner.ui.components.AdbRecoveryDialog
import com.ambatugayme.tuner.ui.components.AmbatukulCooldownOverlay
import com.ambatugayme.tuner.ui.components.ConsoleSheet
import com.ambatugayme.tuner.ui.components.ResolutionPopupOverlay
import com.ambatugayme.tuner.ui.components.RevertConfirmDialog
import com.ambatugayme.tuner.ui.components.TelemetryBar
import com.ambatugayme.tuner.ui.components.TopHeaderBar
import com.ambatugayme.tuner.ui.components.WallpaperBackdrop
import com.ambatugayme.tuner.ui.screens.AppPickerDialog
import com.ambatugayme.tuner.ui.screens.GameDetailScreen
import com.ambatugayme.tuner.ui.screens.GameHubScreen
import com.ambatugayme.tuner.ui.screens.ProfilesScreen
import com.ambatugayme.tuner.ui.screens.ThemeScreen
import com.ambatugayme.tuner.ui.theme.AmbatuGaymeTheme
import com.ambatugayme.tuner.ui.theme.extractSeedColorFromUri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class NavScreen { HUB, GAME_DETAIL, PROFILES, THEME }

class MainActivity : ComponentActivity() {

    private lateinit var profileStore: ProfileStore
    private lateinit var snapshotStore: SnapshotStore
    private lateinit var shizukuEngine: ShizukuEngine
    private lateinit var tuner: HyperOsTuner
    private lateinit var telemetryMonitor: TelemetryMonitor

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        profileStore = ProfileStore(applicationContext)
        snapshotStore = SnapshotStore(applicationContext)
        shizukuEngine = ShizukuEngine(applicationContext)
        tuner = HyperOsTuner(applicationContext, shizukuEngine, profileStore, snapshotStore)
        telemetryMonitor = TelemetryMonitor(applicationContext, shizukuEngine, lifecycleScope)

        setContent {
            AmbatuGaymeRoot()
        }
    }

    override fun onResume() {
        super.onResume()
        shizukuEngine.refreshStatus()
    }

    override fun onDestroy() {
        shizukuEngine.dispose()
        super.onDestroy()
    }

    @Composable
    private fun AmbatuGaymeRoot() {
        val context = LocalContext.current
        val scope = rememberCoroutineScope()
        val snackbar = remember { SnackbarHostState() }
        val telemetry by telemetryMonitor.state.collectAsState()
        val shizukuStatus by shizukuEngine.status.collectAsState()

        var themeConfig by remember { mutableStateOf(profileStore.loadTheme()) }
        var extractedSeed by remember { mutableStateOf<Color?>(null) }
        var profiles by remember { mutableStateOf(profileStore.loadProfiles()) }
        var games by remember { mutableStateOf(profileStore.loadGames()) }
        var installedApps by remember { mutableStateOf<List<InstalledAppInfo>>(emptyList()) }

        var screen by remember { mutableStateOf(NavScreen.HUB) }
        var selectedPkg by remember { mutableStateOf<String?>(null) }
        var showResPopup by remember { mutableStateOf(false) }
        var showConsole by remember { mutableStateOf(false) }
        var showRevertDialog by remember { mutableStateOf(false) }
        var showAdbRecovery by remember { mutableStateOf(false) }
        var showAddGames by remember { mutableStateOf(false) }
        var telemetryExpanded by remember { mutableStateOf(false) }
        var savedBrightness by remember { mutableFloatStateOf(WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE) }
        val consoleLogs = remember { mutableStateListOf<String>() }

        LaunchedEffect(Unit) {
            installedApps = withContext(Dispatchers.IO) { profileStore.scanLaunchableApps() }
        }

        LaunchedEffect(themeConfig.themeMode, themeConfig.colorSource, themeConfig.customWallpaperUri) {
            extractedSeed = if (
                themeConfig.themeMode == ThemeMode.MATERIAL_YOU &&
                themeConfig.colorSource == MyColorSource.WALLPAPER_AUTO &&
                !themeConfig.customWallpaperUri.isNullOrBlank()
            ) {
                extractSeedColorFromUri(context, themeConfig.customWallpaperUri!!)
            } else null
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

        BackHandler(enabled = showResPopup || telemetry.cooldownActive || screen != NavScreen.HUB) {
            when {
                showResPopup -> showResPopup = false
                telemetry.cooldownActive -> telemetryMonitor.cancelCooldown()
                screen != NavScreen.HUB -> screen = NavScreen.HUB
            }
        }

        fun showMsg(msg: String) {
            scope.launch { snackbar.showSnackbar(msg) }
        }

        fun handleFixShizuku() {
            when (shizukuStatus) {
                ShizukuStatus.NOT_INSTALLED -> showMsg("Install Shizuku from Play Store / GitHub first.")
                ShizukuStatus.NOT_RUNNING -> {
                    if (profileStore.isAdbDisabledBySession()) showAdbRecovery = true
                    else shizukuEngine.openShizukuApp()
                }
                ShizukuStatus.NEEDS_PERMISSION -> shizukuEngine.requestPermission()
                ShizukuStatus.BINDING, ShizukuStatus.READY -> shizukuEngine.refreshStatus()
            }
        }

        fun launchPkg(pkg: String) {
            val intent = context.packageManager.getLaunchIntentForPackage(pkg)
                ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (intent != null) context.startActivity(intent) else showMsg("Cannot launch $pkg")
        }

        AmbatuGaymeTheme(config = themeConfig, extractedSeed = extractedSeed) {
            Box(Modifier.fillMaxSize()) {
                WallpaperBackdrop(config = themeConfig)

                Scaffold(
                    containerColor = Color.Transparent,
                    snackbarHost = { SnackbarHost(snackbar) }
                ) { innerPadding ->
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        TopHeaderBar(
                            onOpenResolution = { showResPopup = true },
                            onResetResolution = {
                                scope.launch {
                                    val res = tuner.resetResolutionOnly()
                                    if (res.needsShizuku) handleFixShizuku() else showMsg(res.message)
                                }
                            },
                            onOpenTheme = { screen = NavScreen.THEME },
                            onRequestRevert = { showRevertDialog = true },
                            onOpenConsole = { showConsole = true }
                        )

                        AnimatedContent(
                            targetState = screen,
                            transitionSpec = {
                                (fadeIn() + scaleIn(initialScale = 0.96f, animationSpec = spring(dampingRatio = 0.85f)))
                                    .togetherWith(fadeOut())
                            },
                            modifier = Modifier.weight(1f),
                            label = "MainNav"
                        ) { target ->
                            when (target) {
                                NavScreen.HUB -> GameHubScreen(
                                    games = games,
                                    profiles = profiles,
                                    installedApps = installedApps,
                                    shizukuStatus = shizukuStatus,
                                    onSelectGame = { g ->
                                        selectedPkg = g.packageName
                                        screen = NavScreen.GAME_DETAIL
                                    },
                                    onOpenProfiles = { screen = NavScreen.PROFILES },
                                    onOpenAddGames = { showAddGames = true },
                                    onFixShizuku = ::handleFixShizuku
                                )
                                NavScreen.GAME_DETAIL -> {
                                    val currentGame = games.firstOrNull { it.packageName == selectedPkg }
                                    if (currentGame != null) {
                                        GameDetailScreen(
                                            game = currentGame,
                                            profiles = profiles,
                                            installedApps = installedApps,
                                            onBack = { screen = NavScreen.HUB },
                                            onUpdateGame = { updated ->
                                                games = games.map { if (it.packageName == updated.packageName) updated else it }
                                                profileStore.saveGames(games)
                                            },
                                            onRemoveGame = {
                                                games = games.filterNot { it.packageName == currentGame.packageName }
                                                profileStore.saveGames(games)
                                                screen = NavScreen.HUB
                                            },
                                            onOpenProfiles = { screen = NavScreen.PROFILES },
                                            onLaunchCompanion = ::launchPkg,
                                            onApplyOnly = { g, p ->
                                                scope.launch {
                                                    val res = tuner.applyGameSession(g, p)
                                                    if (res.needsShizuku) handleFixShizuku() else showMsg(res.message)
                                                }
                                            },
                                            onApplyAndLaunch = { g, p ->
                                                scope.launch {
                                                    val res = tuner.applyGameSession(g, p)
                                                    if (res.needsShizuku) {
                                                        handleFixShizuku()
                                                    } else {
                                                        showMsg(res.message)
                                                        if (res.success) launchPkg(g.packageName)
                                                    }
                                                }
                                            }
                                        )
                                    } else {
                                        screen = NavScreen.HUB
                                    }
                                }
                                NavScreen.PROFILES -> ProfilesScreen(
                                    profiles = profiles,
                                    installedApps = installedApps,
                                    onSaveProfiles = { updated ->
                                        profiles = updated
                                        profileStore.saveProfiles(updated)
                                    },
                                    onShowMessage = ::showMsg,
                                    onBack = { screen = NavScreen.HUB }
                                )
                                NavScreen.THEME -> ThemeScreen(
                                    config = themeConfig,
                                    onUpdateConfig = { updated ->
                                        themeConfig = updated
                                        profileStore.saveTheme(updated)
                                    },
                                    onBack = { screen = NavScreen.HUB }
                                )
                            }
                        }

                        TelemetryBar(
                            telemetry = telemetry,
                            expanded = telemetryExpanded,
                            onToggleExpand = {
                                telemetryExpanded = !telemetryExpanded
                                telemetryMonitor.setExpanded(telemetryExpanded)
                            },
                            onFixShizuku = ::handleFixShizuku,
                            onStartCooldown = { telemetryMonitor.startCooldown() }
                        )
                    }
                }

                if (showResPopup) {
                    ResolutionPopupOverlay(
                        currentWmSize = telemetry.wmSize,
                        onApplyPreset = { preset, w, h, d ->
                            scope.launch {
                                val res = tuner.applyGlobalResolution(preset, w, h, d)
                                if (res.needsShizuku) handleFixShizuku() else showMsg(res.message)
                            }
                        },
                        onDismiss = { showResPopup = false }
                    )
                }

                if (showConsole) {
                    ConsoleSheet(
                        logs = consoleLogs,
                        shizukuStatus = shizukuStatus,
                        onRunCommand = { cmd ->
                            consoleLogs.add("$ $cmd")
                            scope.launch {
                                val res = shizukuEngine.exec(cmd)
                                val out = res.output.ifBlank { "(exit ${res.exitCode})" }
                                consoleLogs.add(out)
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
                            if (shizukuStatus != ShizukuStatus.READY) {
                                showAdbRecovery = true
                            } else {
                                scope.launch {
                                    val res = tuner.revertAll()
                                    if (res.needsShizuku) showAdbRecovery = true else showMsg(res.message)
                                }
                            }
                        },
                        onDismiss = { showRevertDialog = false }
                    )
                }

                if (showAdbRecovery) {
                    AdbRecoveryDialog(
                        onOpenDevOptions = {
                            showAdbRecovery = false
                            shizukuEngine.openDeveloperOptions()
                        },
                        onOpenShizuku = {
                            showAdbRecovery = false
                            shizukuEngine.openShizukuApp()
                        },
                        onDismiss = { showAdbRecovery = false }
                    )
                }

                if (showAddGames) {
                    AppPickerDialog(
                        title = "Add Game to Hub",
                        apps = installedApps,
                        excludedPackages = games.map { it.packageName }.toSet(),
                        onPick = { app ->
                            games = games + GameConfig(packageName = app.packageName)
                            profileStore.saveGames(games)
                            showAddGames = false
                        },
                        onDismiss = { showAddGames = false }
                    )
                }

                if (telemetry.cooldownActive) {
                    AmbatukulCooldownOverlay(
                        remainingSec = telemetry.cooldownRemainingSec,
                        batteryTempC = telemetry.batteryTempC,
                        onCancel = { telemetryMonitor.cancelCooldown() }
                    )
                }
            }
        }
    }
}
