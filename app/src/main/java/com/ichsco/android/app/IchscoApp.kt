package org.ichoose.app.app

import android.app.Application
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import org.ichoose.app.core.notifications.SystemAlertNotifier
import org.ichoose.app.core.sync.MobileSyncWorker
import java.util.concurrent.TimeUnit

class IchscoApp : Application() {
    lateinit var container: ServiceContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = ServiceContainer(this)
        SystemAlertNotifier(this).ensureChannel()
        schedulePeriodicSync()
    }

    private fun schedulePeriodicSync() {
        val workRequest = PeriodicWorkRequestBuilder<MobileSyncWorker>(15, TimeUnit.MINUTES).build()
        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            MobileSyncWorker.WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            workRequest,
        )
    }
}
