package com.x2tora.torabox.viewmodel

import android.app.Application
import com.x2tora.torabox.data.LocalBackupSnapshot
import com.x2tora.torabox.data.ToraBoxRepository
import com.x2tora.torabox.model.ToraBoxDataState
import com.x2tora.torabox.worker.ShipmentSyncScheduler

/**
 * Coordinates JSON backup/restore, rolling local snapshots, and full data reset.
 */
internal class ToraBackupCoordinator(
    private val application: Application,
    private val repo: ToraBoxRepository,
    private val currentState: () -> ToraBoxDataState,
    private val updateAndSave: ((ToraBoxDataState) -> ToraBoxDataState) -> Unit
) {
    fun exportBackupJson(includeSecrets: Boolean = false): String =
        repo.exportJson(currentState(), includeSecrets)

    fun listLocalSnapshots(): List<LocalBackupSnapshot> =
        repo.listLocalSnapshots()

    fun createManualLocalSnapshot(): LocalBackupSnapshot? =
        repo.createManualLocalSnapshot(currentState())

    fun restoreLocalSnapshot(fileName: String): Result<Int> = runCatching {
        val parsed = repo.readLocalSnapshot(fileName).getOrThrow()
        updateAndSave { prev ->
            parsed.copy(
                settings = parsed.settings.copy(
                    sweetTrackerApiKey = prev.settings.sweetTrackerApiKey,
                    personalCustomsCode = prev.settings.personalCustomsCode
                )
            )
        }
        parsed.shipments.size
    }

    fun previewBackupJson(raw: String): Result<ToraBoxDataState> =
        repo.parseBackupJson(raw)

    fun importBackupJson(raw: String): Result<Unit> = runCatching {
        val parsed = repo.parseBackupJson(raw).getOrThrow()
        updateAndSave { prev ->
            parsed.copy(
                settings = parsed.settings.copy(
                    sweetTrackerApiKey = parsed.settings.sweetTrackerApiKey.ifBlank { prev.settings.sweetTrackerApiKey },
                    personalCustomsCode = parsed.settings.personalCustomsCode.ifBlank { prev.settings.personalCustomsCode }
                )
            )
        }
        ShipmentSyncScheduler.syncSchedule(
            context = application,
            enabled = parsed.settings.backgroundSyncEnabled,
            intervalHours = parsed.settings.backgroundSyncIntervalHours
        )
    }

    fun resetAllData() {
        updateAndSave { prev -> repo.createResetState(prev.settings) }
    }
}
