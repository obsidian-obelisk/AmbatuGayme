package com.ambatugayme.tuner.shizuku

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.os.DeadObjectException
import android.os.IBinder
import android.os.RemoteException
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
    private val execMutex = Mutex()
    private val _status = MutableStateFlow(ShizukuStatus.NOT_RUNNING)
    val status: StateFlow<ShizukuStatus> = _status.asStateFlow()

    @Volatile
    private var shellService: IShellService? = null

    @Volatile
    private var isBinding = false

    private val serviceArgs by lazy {
        Shizuku.UserServiceArgs(
            ComponentName(appContext.packageName, ShellService::class.java.name)
        )
            .daemon(false)
            .processNameSuffix("shell_service")
            .debuggable(false)
            .version(1)
    }

    private val connection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            shellService = IShellService.Stub.asInterface(service)
            isBinding = false
            refreshStatus()
        }

        override fun onServiceDisconnected(name: ComponentName?) {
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
        val installed = isShizukuInstalled()
        if (!installed) {
            _status.value = ShizukuStatus.NOT_INSTALLED
            return
        }
        val alive = try {
            Shizuku.pingBinder()
        } catch (_: Throwable) {
            false
        }
        if (!alive) {
            shellService = null
            isBinding = false
            _status.value = ShizukuStatus.NOT_RUNNING
            return
        }
        val granted = try {
            !Shizuku.isPreV11() && Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
        } catch (_: Throwable) {
            false
        }
        if (!granted) {
            _status.value = ShizukuStatus.NEEDS_PERMISSION
            return
        }
        if (shellService?.asBinder()?.isBinderAlive == true) {
            _status.value = ShizukuStatus.READY
        } else {
            _status.value = ShizukuStatus.BINDING
            bindServiceIfPossible()
        }
    }

    private fun bindServiceIfPossible() {
        if (isBinding || shellService?.asBinder()?.isBinderAlive == true) return
        isBinding = true
        try {
            Shizuku.bindUserService(serviceArgs, connection)
        } catch (_: Throwable) {
            isBinding = false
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
                refreshStatus()
            }
        } catch (_: Throwable) {
            openShizukuApp()
        }
    }

    suspend fun exec(command: String): ShellResult = withContext(Dispatchers.IO) {
        execMutex.withLock {
            refreshStatus()
            var attempts = 0
            while (shellService?.asBinder()?.isBinderAlive != true &&
                _status.value == ShizukuStatus.BINDING &&
                attempts < 20
            ) {
                delay(120)
                attempts++
            }
            val svc = shellService
            if (svc == null || !svc.asBinder().isBinderAlive) {
                return@withLock ShellResult("Shizuku shell not connected", -1, disconnected = true)
            }
            return@withLock try {
                val raw = svc.exec(command) ?: ""
                parseRawResult(raw)
            } catch (_: DeadObjectException) {
                shellService = null
                refreshStatus()
                ShellResult("Shizuku disconnected", 0, disconnected = true)
            } catch (e: RemoteException) {
                shellService = null
                refreshStatus()
                ShellResult("Remote disconnect: ${e.message}", -1, disconnected = true)
            } catch (t: Throwable) {
                ShellResult("Error: ${t.message}", -1)
            }
        }
    }

    private fun parseRawResult(raw: String): ShellResult {
        if (!raw.startsWith("__EXIT__")) return ShellResult(raw, 0)
        val newlineIdx = raw.indexOf('\n')
        val codeStr = if (newlineIdx > 8) raw.substring(8, newlineIdx) else raw.substring(8)
        val code = codeStr.trim().toIntOrNull() ?: 0
        val body = if (newlineIdx >= 0 && newlineIdx + 1 < raw.length) {
            raw.substring(newlineIdx + 1)
        } else ""
        return ShellResult(body, code)
    }

    fun isShizukuInstalled(): Boolean {
        return try {
            appContext.packageManager.getPackageInfo("moe.shizuku.privileged.api", 0)
            true
        } catch (_: Throwable) {
            false
        }
    }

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

    fun dispose() {
        runCatching { Shizuku.removeBinderReceivedListener(binderReceivedListener) }
        runCatching { Shizuku.removeBinderDeadListener(binderDeadListener) }
        runCatching { Shizuku.removeRequestPermissionResultListener(permissionListener) }
        runCatching { Shizuku.unbindUserService(serviceArgs, connection, true) }
    }
}
