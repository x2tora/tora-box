package com.x2tora.torabox.worker

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.x2tora.torabox.data.AutoBackupManager
import com.x2tora.torabox.data.ToraBoxRepository
import java.util.concurrent.TimeUnit

/**
 * Daily safety backup worker writing a rolling JSON snapshot and `latest.json`
 * to the user-selected SAF directory.
 */
class AutoBackupWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val repo = ToraBoxRepository(applicationContext)
        val state = runCatching { repo.load() }.getOrNull() ?: return Result.failure()
        val treeUri = state.settings.autoBackupTreeUri
        if (treeUri.isBlank()) return Result.success()

        val writeResult = AutoBackupManager.writeBackupToTree(
            context = applicationContext,
            treeUriString = treeUri,
            state = state
        )
        return writeResult.fold(
            onSuccess = { timestamp ->
                runCatching {
                    repo.transact { latest ->
                        latest.copy(settings = latest.settings.copy(lastAutoBackupMillis = timestamp))
                    }
                }
                Result.success()
            },
            onFailure = {
                if (runAttemptCount < 2) Result.retry() else Result.failure()
            }
        )
    }
}

object AutoBackupScheduler {
    private const val DAILY_BACKUP_WORK_NAME = "torabox_daily_saf_auto_backup"

    fun syncSchedule(context: Context, enabled: Boolean) {
        val workManager = WorkManager.getInstance(context.applicationContext)
        if (!enabled) {
            workManager.cancelUniqueWork(DAILY_BACKUP_WORK_NAME)
            return
        }
        val constraints = Constraints.Builder()
            .setRequiresBatteryNotLow(true)
            .build()
        val request = PeriodicWorkRequestBuilder<AutoBackupWorker>(24L, TimeUnit.HOURS)
            .setConstraints(constraints)
            .build()
        workManager.enqueueUniquePeriodicWork(
            DAILY_BACKUP_WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            request
        )
    }
}
