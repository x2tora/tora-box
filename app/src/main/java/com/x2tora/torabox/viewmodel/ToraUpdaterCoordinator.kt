package com.x2tora.torabox.viewmodel

import android.app.Application
import com.x2tora.torabox.BuildConfig
import com.x2tora.torabox.ui.components.AppUpdatePhase
import com.x2tora.torabox.ui.components.AppUpdateUiState
import com.x2tora.torabox.update.AppUpdater
import com.x2tora.torabox.update.InstallLaunchOutcome
import com.x2tora.torabox.update.UpdateCheckOutcome
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

/**
 * Handles in-app GitHub release update checks, APK download progress, and install handoff.
 */
internal class ToraUpdaterCoordinator(
    private val application: Application,
    private val scope: CoroutineScope
) {
    private val _updateUiState = MutableStateFlow(
        AppUpdateUiState(currentVersionName = BuildConfig.VERSION_NAME)
    )
    val updateUiState: StateFlow<AppUpdateUiState> = _updateUiState.asStateFlow()

    private var downloadedApkFile: File? = null

    fun cleanupCache() {
        AppUpdater.cleanupCache(application)
    }

    fun checkForUpdate(manual: Boolean = false, onFeedback: (String) -> Unit = {}) {
        if (_updateUiState.value.isChecking) return
        scope.launch {
            _updateUiState.update { it.copy(isChecking = true) }
            when (val outcome = AppUpdater.checkLatestRelease(BuildConfig.VERSION_NAME)) {
                is UpdateCheckOutcome.UpdateAvailable -> {
                    _updateUiState.update {
                        it.copy(
                            isChecking = false,
                            showDialog = true,
                            phase = AppUpdatePhase.Available(outcome.release),
                            lastStatusNote = "새 버전 v${outcome.release.versionName}"
                        )
                    }
                }
                is UpdateCheckOutcome.UpToDate -> {
                    _updateUiState.update {
                        it.copy(
                            isChecking = false,
                            lastStatusNote = "최신 버전입니다"
                        )
                    }
                    if (manual) onFeedback("현재 최신 버전(v${BuildConfig.VERSION_NAME})을 사용 중입니다")
                }
                is UpdateCheckOutcome.Failed -> {
                    _updateUiState.update {
                        it.copy(
                            isChecking = false,
                            lastStatusNote = outcome.message
                        )
                    }
                    if (manual) onFeedback(outcome.message)
                }
            }
        }
    }

    fun dismissUpdateDialog() {
        _updateUiState.update { it.copy(showDialog = false) }
    }

    fun startUpdateDownloadAndInstall() {
        val release = when (val p = _updateUiState.value.phase) {
            is AppUpdatePhase.Available -> p.release
            is AppUpdatePhase.Error -> p.release ?: return
            else -> return
        }
        scope.launch {
            _updateUiState.update {
                it.copy(
                    phase = AppUpdatePhase.Downloading(release, 0f, 0L, release.selectedAsset.sizeBytes)
                )
            }
            val dl = AppUpdater.downloadApk(application, release.selectedAsset) { prog, down, total ->
                _updateUiState.update {
                    it.copy(phase = AppUpdatePhase.Downloading(release, prog, down, total))
                }
            }
            dl.onSuccess { file ->
                downloadedApkFile = file
                val outcome = AppUpdater.launchApkInstaller(application, file)
                val needsPerm = outcome == InstallLaunchOutcome.NEEDS_UNKNOWN_SOURCE_PERMISSION
                _updateUiState.update {
                    it.copy(phase = AppUpdatePhase.ReadyToInstall(release, needsPermission = needsPerm))
                }
            }.onFailure { err ->
                _updateUiState.update {
                    it.copy(phase = AppUpdatePhase.Error(release, err.message ?: "다운로드에 실패했습니다"))
                }
            }
        }
    }

    fun retryApkInstall() {
        val file = downloadedApkFile ?: return
        val rel = (_updateUiState.value.phase as? AppUpdatePhase.ReadyToInstall)?.release ?: return
        val outcome = AppUpdater.launchApkInstaller(application, file)
        _updateUiState.update {
            it.copy(
                phase = AppUpdatePhase.ReadyToInstall(
                    rel,
                    needsPermission = outcome == InstallLaunchOutcome.NEEDS_UNKNOWN_SOURCE_PERMISSION
                )
            )
        }
    }

    fun openInstallUnknownSourcesSettings() {
        AppUpdater.openInstallPermissionSettings(application)
    }
}
