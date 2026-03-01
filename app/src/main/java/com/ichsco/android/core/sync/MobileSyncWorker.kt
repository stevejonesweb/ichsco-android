package org.ichoose.app.core.sync

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import org.ichoose.app.app.IchscoApp

class MobileSyncWorker(
    context: Context,
    workerParams: WorkerParameters,
) : CoroutineWorker(context, workerParams) {

    override suspend fun doWork(): Result {
        val repository = (applicationContext as IchscoApp).container.mobileRepository
        return runCatching {
            if (repository.hasSession()) {
                repository.refreshFeed()
                repository.refreshNotifications().getOrThrow()
                repository.heartbeatStoredDevice()
                repository.unreadSummary()
            }
        }.fold(
            onSuccess = { Result.success() },
            onFailure = { Result.retry() },
        )
    }

    companion object {
        const val WORK_NAME = "mobile_sync_worker"
    }
}
