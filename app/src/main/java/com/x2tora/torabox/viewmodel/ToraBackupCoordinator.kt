package com.x2tora.torabox.viewmodel

import android.app.Application
import com.x2tora.torabox.data.AutoBackupManager
import com.x2tora.torabox.data.BackupDiffSummary
import com.x2tora.torabox.data.LocalBackupSnapshot
import com.x2tora.torabox.data.RestoreMode
import com.x2tora.torabox.data.ToraBoxRepository
import com.x2tora.torabox.model.ToraBoxDataState
import com.x2tora.torabox.worker.AutoBackupScheduler
import com.x2tora.torabox.worker.ShipmentSyncScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Coordinates JSON backup/restore (with diff preview, merge/overwrite, and pre-restore safety snapshot),
 * rolling local snapshots, SAF folder auto-backup (10s debounce + daily worker), and full data reset.
 */
internal class ToraBackupCoordinator(
    private val application: Application,
    private val scope: CoroutineScope,
    private val repo: ToraBoxRepository,
    private val currentState: () -> ToraBoxDataState,
    private val updateAndSave: (transform: (ToraBoxDataState) -> ToraBoxDataState, triggerAutoBackup: Boolean) -> Unit
) {
    private var autoBackupDebounceJob: Job? = null

    fun scheduleDebouncedAutoBackup() {
        val treeUri = currentState().settings.autoBackupTreeUri
        if (treeUri.isBlank()) return
        autoBackupDebounceJob?.cancel()
        autoBackupDebounceJob = scope.launch(Dispatchers.IO) {
            delay(AutoBackupManager.DEBOUNCE_DELAY_MS)
            val latest = currentState()
            val activeTree = latest.settings.autoBackupTreeUri
            if (activeTree.isBlank()) return@launch
            AutoBackupManager.writeBackupToTree(
                context = application,
                treeUriString = activeTree,
                state = latest
            ).onSuccess { ts ->
                updateAndSave(
                    { prev -> prev.copy(settings = prev.settings.copy(lastAutoBackupMillis = ts)) },
                    false
                )
            }
        }
    }

    fun cancelDebouncedAutoBackup() {
        autoBackupDebounceJob?.cancel()
        autoBackupDebounceJob = null
    }

    suspend fun runAutoBackupNow(treeUriOverride: String? = null): Result<Long> =
        withContext(Dispatchers.IO) {
            autoBackupDebounceJob?.cancel()
            val latest = currentState()
            val targetTree = treeUriOverride?.takeIf { it.isNotBlank() } ?: latest.settings.autoBackupTreeUri
            if (targetTree.isBlank()) {
                return@withContext Result.failure(IllegalStateException("SAF 폴더가 설정되지 않았습니다"))
            }
            val result = AutoBackupManager.writeBackupToTree(
                context = application,
                treeUriString = targetTree,
                state = latest
            )
            result.onSuccess { ts ->
                updateAndSave(
                    { prev ->
                        prev.copy(
                            settings = prev.settings.copy(
                                autoBackupTreeUri = targetTree,
                                lastAutoBackupMillis = ts
                            )
                        )
                    },
                    false
                )
            }
            result
        }

    fun readSafLatestBackup(): Result<String> {
        val treeUri = currentState().settings.autoBackupTreeUri
        return AutoBackupManager.readLatestBackupFromTree(application, treeUri)
    }

    fun exportBackupJson(includeSecrets: Boolean = false): String =
        repo.exportJson(currentState(), includeSecrets)

    fun listLocalSnapshots(): List<LocalBackupSnapshot> =
        repo.listLocalSnapshots()

    fun createManualLocalSnapshot(): LocalBackupSnapshot? =
        repo.createManualLocalSnapshot(currentState())

    fun readLocalSnapshot(fileName: String): Result<ToraBoxDataState> =
        repo.readLocalSnapshot(fileName)

    fun computeBackupDiff(incoming: ToraBoxDataState): BackupDiffSummary =
        AutoBackupManager.computeBackupDiff(currentState(), incoming)

    fun restoreLocalSnapshot(
        fileName: String,
        mode: RestoreMode = RestoreMode.OVERWRITE
    ): Result<Int> = runCatching {
        val parsed = repo.readLocalSnapshot(fileName).getOrThrow()
        // Always take a local pre-restore safety snapshot before modifying state.
        repo.createManualLocalSnapshot(currentState())
        updateAndSave({ prev -> applyRestore(prev, parsed, mode) }, true)
        if (mode == RestoreMode.OVERWRITE) {
            syncSchedulers(parsed, currentState().settings.autoBackupTreeUri)
        }
        parsed.shipments.size
    }

    fun previewBackupJson(raw: String): Result<ToraBoxDataState> =
        repo.parseBackupJson(raw)

    fun importBackupJson(
        raw: String,
        mode: RestoreMode = RestoreMode.OVERWRITE
    ): Result<Unit> = runCatching {
        val parsed = repo.parseBackupJson(raw).getOrThrow()
        // Always take a local pre-restore safety snapshot before modifying state.
        repo.createManualLocalSnapshot(currentState())
        updateAndSave({ prev -> applyRestore(prev, parsed, mode) }, true)
        if (mode == RestoreMode.OVERWRITE) {
            syncSchedulers(parsed, currentState().settings.autoBackupTreeUri)
        }
    }

    private fun applyRestore(
        prev: ToraBoxDataState,
        incoming: ToraBoxDataState,
        mode: RestoreMode
    ): ToraBoxDataState = when (mode) {
        RestoreMode.MERGE -> AutoBackupManager.mergeBackupStates(prev, incoming)
        RestoreMode.OVERWRITE -> incoming.copy(
            settings = incoming.settings.copy(
                // Always preserve Keystore secrets and active device SAF folder binding
                sweetTrackerApiKey = prev.settings.sweetTrackerApiKey,
                personalCustomsCode = prev.settings.personalCustomsCode,
                autoBackupTreeUri = incoming.settings.autoBackupTreeUri.ifBlank { prev.settings.autoBackupTreeUri },
                lastAutoBackupMillis = prev.settings.lastAutoBackupMillis,
                appLanguage = prev.settings.appLanguage
            )
        )
    }

    private fun syncSchedulers(parsed: ToraBoxDataState, effectiveTreeUri: String) {
        ShipmentSyncScheduler.syncSchedule(
            context = application,
            enabled = parsed.settings.backgroundSyncEnabled,
            intervalHours = parsed.settings.backgroundSyncIntervalHours
        )
        AutoBackupScheduler.syncSchedule(
            context = application,
            enabled = effectiveTreeUri.isNotBlank()
        )
    }

    fun resetAllData() {
        updateAndSave({ prev -> repo.createResetState(prev.settings) }, true)
    }
}
