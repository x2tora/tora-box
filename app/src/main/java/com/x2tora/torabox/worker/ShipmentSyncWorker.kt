package com.x2tora.torabox.worker

import android.content.Context
import androidx.core.app.NotificationCompat
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.ForegroundInfo
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.OutOfQuotaPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkRequest
import androidx.work.WorkerParameters
import com.x2tora.torabox.R
import com.x2tora.torabox.data.ToraBoxRepository
import com.x2tora.torabox.domain.KoreanCarrierCatalog
import com.x2tora.torabox.domain.ParcelTrackingEngine
import com.x2tora.torabox.domain.ShipmentMaintenance
import com.x2tora.torabox.model.StandardDeliveryPhase
import com.x2tora.torabox.notification.LiveUpdateNotificationManager
import com.x2tora.torabox.notification.NotificationHelper
import com.x2tora.torabox.notification.PhaseChangeNotice
import com.x2tora.torabox.widget.ToraBoxWidgetUpdater
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import java.io.IOException
import java.util.concurrent.TimeUnit

class ShipmentSyncWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result = coroutineScope {
        val repo = ToraBoxRepository(applicationContext)
        val initialState = repo.load()
        val settings = initialState.settings

        val activeTargets = initialState.shipments.filter {
            !it.isArchived && it.currentPhase != StandardDeliveryPhase.DELIVERED
        }

        if (activeTargets.isEmpty()) {
            var archivedCount = 0
            repo.transact { latest ->
                val (archivedList, count) = ShipmentMaintenance.applyAutoArchive(
                    latest.shipments,
                    latest.settings.autoArchiveDeliveredDays
                )
                archivedCount = count
                if (count > 0) latest.copy(shipments = archivedList) else latest
            }
            if (archivedCount > 0) {
                ToraBoxWidgetUpdater.updateAll(applicationContext)
            }
            return@coroutineScope Result.success()
        }

        val workerSemaphore = Semaphore(3)
        val trackingResults = activeTargets.map { record ->
            async {
                workerSemaphore.withPermit {
                    val carrier = KoreanCarrierCatalog.findById(record.carrierId)
                        ?: return@withPermit record.id to null
                    val res = ParcelTrackingEngine.track(
                        carrier = carrier,
                        rawWaybill = record.waybillNumber,
                        sweetTrackerApiKey = settings.sweetTrackerApiKey,
                        customTrackerEndpoint = settings.customTrackerEndpoint,
                        appContext = applicationContext,
                        personalCustomsCode = settings.personalCustomsCode,
                        allowWebViewFallback = false
                    )
                    record.id to res
                }
            }
        }.awaitAll()

        val successCount = trackingResults.count { it.second?.isSuccess == true }
        val transientFailureCount = trackingResults.count { (_, res) ->
            val err = res?.exceptionOrNull() ?: return@count false
            isTransientNetworkError(err)
        }
        val trackingMap = trackingResults.associate { (id, res) -> id to res?.getOrNull() }

        if (successCount == 0 && transientFailureCount > 0 && runAttemptCount < MAX_TRANSIENT_RETRIES) {
            return@coroutineScope Result.retry()
        }

        var phaseChanges: List<PhaseChangeNotice> = emptyList()
        var previousById: Map<String, com.x2tora.torabox.model.ShipmentRecord> = emptyMap()
        val persistedState = repo.transact { latest ->
            previousById = latest.shipments.associateBy { it.id }
            val (mergedShipments, changes) = ShipmentMaintenance.mergeBackgroundTrackingResults(
                latestShipments = latest.shipments,
                trackingMap = trackingMap
            )
            phaseChanges = changes
            val (finalShipments, _) = ShipmentMaintenance.applyAutoArchive(
                mergedShipments,
                latest.settings.autoArchiveDeliveredDays
            )
            latest.copy(shipments = finalShipments)
        }

        val latestSettings = persistedState.settings
        val finalShipments = persistedState.shipments
        ToraBoxWidgetUpdater.updateAll(applicationContext)
        LiveUpdateNotificationManager.syncLiveUpdates(applicationContext, finalShipments, latestSettings)
        if (latestSettings.backgroundSyncEnabled && phaseChanges.isNotEmpty()) {
            NotificationHelper.notifyPhaseChanges(applicationContext, phaseChanges, latestSettings)
        }
        if (latestSettings.backgroundSyncEnabled && latestSettings.notifyAnomalies) {
            finalShipments.forEach { record ->
                val prev = previousById[record.id]
                val anomaly = record.anomalyType
                if (anomaly != null && prev?.anomalyType != anomaly && !record.isArchived) {
                    val carrierShort = KoreanCarrierCatalog.findById(record.carrierId)?.shortName ?: record.carrierId
                    NotificationHelper.notifyAnomaly(
                        context = applicationContext,
                        shipmentId = record.id,
                        title = record.displayTitle(carrierShort),
                        anomaly = anomaly,
                        settings = latestSettings
                    )
                }
            }
        }
        Result.success()
    }

    private fun isTransientNetworkError(error: Throwable): Boolean {
        var cur: Throwable? = error
        while (cur != null) {
            if (cur is IOException) return true
            val msg = cur.message.orEmpty()
            if (TRANSIENT_MARKERS.any { msg.contains(it, ignoreCase = true) }) return true
            cur = cur.cause
        }
        return false
    }

    override suspend fun getForegroundInfo(): ForegroundInfo {
        NotificationHelper.ensureChannel(applicationContext)
        val notification = NotificationCompat.Builder(applicationContext, NotificationHelper.CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_torabox)
            .setContentTitle(applicationContext.getString(R.string.tile_refresh_label))
            .setContentText(applicationContext.getString(R.string.detail_refreshing))
            .setOngoing(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
        return ForegroundInfo(SYNC_FOREGROUND_NOTIFICATION_ID, notification)
    }

    companion object {
        private const val SYNC_FOREGROUND_NOTIFICATION_ID = 4209
        private const val MAX_TRANSIENT_RETRIES = 3
        private val TRANSIENT_MARKERS = listOf(
            "timeout", "timed out", "시간이 초과", "네트워크", "연결",
            "502", "503", "504", "429", "unable to resolve host"
        )
    }
}

object ShipmentSyncScheduler {
    private const val PERIODIC_WORK_NAME = "torabox_periodic_shipment_sync"
    private const val IMMEDIATE_WORK_NAME = "torabox_immediate_shipment_sync"

    fun syncSchedule(context: Context, enabled: Boolean, intervalHours: Int) {
        val workManager = WorkManager.getInstance(context.applicationContext)
        if (!enabled) {
            workManager.cancelUniqueWork(PERIODIC_WORK_NAME)
            return
        }
        val clampedHours = intervalHours.coerceIn(1, 24).toLong()
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .setRequiresBatteryNotLow(true)
            .build()
        val request = PeriodicWorkRequestBuilder<ShipmentSyncWorker>(clampedHours, TimeUnit.HOURS)
            .setConstraints(constraints)
            .setBackoffCriteria(
                BackoffPolicy.EXPONENTIAL,
                WorkRequest.MIN_BACKOFF_MILLIS,
                TimeUnit.MILLISECONDS
            )
            .build()
        workManager.enqueueUniquePeriodicWork(
            PERIODIC_WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            request
        )
    }

    fun triggerImmediateSync(context: Context, expedited: Boolean = false) {
        val workManager = WorkManager.getInstance(context.applicationContext)
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
        val request = OneTimeWorkRequestBuilder<ShipmentSyncWorker>()
            .setConstraints(constraints)
            .setBackoffCriteria(
                BackoffPolicy.EXPONENTIAL,
                WorkRequest.MIN_BACKOFF_MILLIS,
                TimeUnit.MILLISECONDS
            )
            .apply {
                if (expedited) {
                    setExpedited(OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST)
                }
            }
            .build()
        workManager.enqueueUniqueWork(
            IMMEDIATE_WORK_NAME,
            if (expedited) ExistingWorkPolicy.REPLACE else ExistingWorkPolicy.KEEP,
            request
        )
    }
}
