package com.ambatugayme.tuner

import android.app.Application
import com.ambatugayme.tuner.data.AppStorage
import com.ambatugayme.tuner.data.SnapshotStore
import com.ambatugayme.tuner.engine.ShizukuEngine
import com.ambatugayme.tuner.engine.SystemTuner
import com.ambatugayme.tuner.engine.TelemetryMonitor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class AmbatuGaymeApp : Application() {
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    lateinit var storage: AppStorage
    lateinit var snapshotStore: SnapshotStore
    lateinit var shizukuEngine: ShizukuEngine
    lateinit var systemTuner: SystemTuner
    lateinit var telemetryMonitor: TelemetryMonitor

    override fun onCreate() {
        super.onCreate()
        storage = AppStorage(this)
        snapshotStore = SnapshotStore(this)
        shizukuEngine = ShizukuEngine(this)
        systemTuner = SystemTuner(this, shizukuEngine, storage, snapshotStore)
        telemetryMonitor = TelemetryMonitor(this, shizukuEngine, storage, appScope)
    }
}
