package com.ambatugayme.tuner.engine

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.os.DeadObjectException
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.RemoteException
import android.os.SystemClock
import android.provider.Settings
import com.ambatugayme.tuner.IShellService
import com.ambatugayme.tuner.model.ShellResult
import com.ambatugayme.tuner.model.ShizukuStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import rikka.shizuku.Shizuku

class ShizukuEngine(context: Context) {

    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())
    private val execMutex = Mutex()
    private val _status = MutableStateFlow(ShizukuStatus.NOT_RUNNING)
    val status: StateFlow<ShizukuStatus> = _status.asStateFlow()

    @Volatile
    private var shellService: IShellService? = null

    @Volatile
    private var isBinding = false

    @Volatile
    private var bindStartedAtMs = 0L

    private val serviceArgs by lazy {
        Shizuku.UserServiceArgs(
            ComponentName(appContext.packageName, ShellService::class.java.name)
        )
            .daemon(false)
            .processNameSuffix("shell_service")
            .tag("ambatugayme_v2_shell")
            .debuggable(false)
            .version(2)
    }

    private val deathRecipient = IBinder.DeathRecipient {
        shellService = null
        isBinding = false
        refreshStatus()
    }

    private val connection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            runCatching { service?.linkToDeath(deathRecipient, 0) }
            shellService = IShellService.Stub.asInterface(service)
            isBinding = false
            refreshStatus()
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            shellService = null
            isBinding = false
            refreshStatus()
        }

        override fun onBindingDied(name: ComponentName?) {
            shellService = null
            isBinding = false
            refreshStatus()
        }

        override fun onNullBinding(name: ComponentName?) {
            shellService = null
            isBinding = false
            refreshStatus()
        }
    }

    private val binderReceivedListener = Shizuku.OnBinderReceivedListener { refreshStatus() }
    private val binderDeadListener = Shizuku.OnBinderDeadListener {
        shellService = null
        isBinding = false
        refreshStatus()
    }
    private val permissionListener = Shizuku.OnRequestPermissionResultListener { _, grantResult ->
        if (grantResult == PackageManager.PERMISSION_GRANTED) {
            isBinding = false
            bindServiceIfPossible()
        }
        refreshStatus()
    }

    init {
        Shizuku.addBinderReceivedListenerSticky(binderReceivedListener)
        Shizuku.addBinderDeadListener(binderDeadListener)
        Shizuku.addRequestPermissionResultListener(permissionListener)
        refreshStatus()
    }

    fun refreshStatus() {
        if (!isShizukuInstalled()) {
            shellService = null
            isBinding = false
            _status.value = ShizukuStatus.NOT_INSTALLED
            return
        }
        val alive = runCatching { Shizuku.pingBinder() }.getOrDefault(false)
        if (!alive) {
            shellService = null
            isBinding = false
            _status.value = ShizukuStatus.NOT_RUNNING
            return
        }
        val granted = runCatching {
            !Shizuku.isPreV11() && Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
        }.getOrDefault(false)
        if (!granted) {
            _status.value = ShizukuStatus.NEEDS_PERMISSION
            return
        }
        if (shellService?.asBinder()?.isBinderAlive == true) {
            isBinding = false
            _status.value = ShizukuStatus.READY
        } else {
            shellService = null
            _status.value = ShizukuStatus.BINDING
            bindServiceIfPossible()
        }
    }

    private fun bindServiceIfPossible() {
        if (shellService?.asBinder()?.isBinderAlive == true) return
        val now = SystemClock.elapsedRealtime()
        if (isBinding && (now - bindStartedAtMs) < 2500L) return
        isBinding = true
        bindStartedAtMs = now
        mainHandler.post {
            try {
                Shizuku.bindUserService(serviceArgs, connection)
            } catch (_: Throwable) {
                isBinding = false
                refreshStatus()
            }
        }
    }

    fun forceRebind() {
        shellService = null
        isBinding = false
        bindStartedAtMs = 0L
        mainHandler.post {
            runCatching { Shizuku.unbindUserService(serviceArgs, connection, false) }
            refreshStatus()
        }
    }

    fun requestPermission() {
        try {
            if (!Shizuku.pingBinder()) {
                openShizukuApp()
                return
            }
            if (!Shizuku.isPreV11() && Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) {
                Shizuku.requestPermission(1001)
            } else {
                forceRebind()
            }
        } catch (_: Throwable) {
            openShizukuApp()
        }
    }

    suspend fun exec(command: String): ShellResult = withContext(Dispatchers.IO) {
        execMutex.withLock {
            refreshStatus()
            var svc = awaitBoundService(18)
            if (svc == null && _status.value == ShizukuStatus.BINDING) {
                forceRebind()
                svc = awaitBoundService(22)
            }
            if (svc == null) {
                return@withLock ShellResult("Shizuku shell unavailable", -1, disconnected = true)
            }
            return@withLock try {
                parseRawResult(svc.exec(command) ?: "")
            } catch (_: DeadObjectException) {
                shellService = null
                isBinding = false
                refreshStatus()
                ShellResult("Shizuku disconnected", 0, disconnected = true)
            } catch (e: RemoteException) {
                shellService = null
                isBinding = false
                refreshStatus()
                ShellResult("Remote disconnect: ${e.message}", -1, disconnected = true)
            } catch (t: Throwable) {
                ShellResult("Error: ${t.message}", -1)
            }
        }
    }

    private suspend fun awaitBoundService(maxTicks: Int): IShellService? {
        repeat(maxTicks) {
            val s = shellService
            if (s != null && s.asBinder().isBinderAlive) return s
            if (_status.value != ShizukuStatus.BINDING && _status.value != ShizukuStatus.READY) return null
            delay(120)
        }
        return shellService?.takeIf { it.asBinder().isBinderAlive }
    }

    private fun parseRawResult(raw: String): ShellResult {
        if (!raw.startsWith("__EXIT__")) return ShellResult(raw, 0)
        val newlineIdx = raw.indexOf('\n')
        val codeStr = if (newlineIdx > 8) raw.substring(8, newlineIdx) else raw.substring(8)
        val code = codeStr.trim().toIntOrNull() ?: 0
        val body = if (newlineIdx >= 0 && newlineIdx + 1 < raw.length) raw.substring(newlineIdx + 1) else ""
        return ShellResult(body, code)
    }

    fun isShizukuInstalled(): Boolean = runCatching {
        appContext.packageManager.getPackageInfo("moe.shizuku.privileged.api", 0)
        true
    }.getOrDefault(false)

    fun openShizukuApp() {
        val intent = appContext.packageManager
            .getLaunchIntentForPackage("moe.shizuku.privileged.api")
            ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (intent != null) appContext.startActivity(intent)
    }

    fun openDeveloperOptions() {
        val intent = Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { appContext.startActivity(intent) }
    }
}
