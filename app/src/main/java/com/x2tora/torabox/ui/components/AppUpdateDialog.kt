package com.x2tora.torabox.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.x2tora.torabox.ui.theme.ToraStatusTheme
import com.x2tora.torabox.ui.theme.iris.ToraIrisTheme
import com.x2tora.torabox.ui.theme.iris.ToraStateTransition
import com.x2tora.torabox.update.RemoteReleaseInfo
import dev.irisui.buttons.IrisPrimaryButton
import dev.irisui.buttons.IrisSecondaryButton
import dev.irisui.content.IrisMarkdownText
import dev.irisui.core.IrisText
import dev.irisui.core.IrisTheme
import dev.irisui.inputs.IrisProgressBar
import dev.irisui.popups.IrisDialogContainer
import java.util.Locale

sealed interface AppUpdatePhase {
    data object Idle : AppUpdatePhase
    data class Available(val release: RemoteReleaseInfo) : AppUpdatePhase
    data class Downloading(
        val release: RemoteReleaseInfo,
        val progress: Float,
        val downloadedBytes: Long,
        val totalBytes: Long
    ) : AppUpdatePhase
    data class ReadyToInstall(
        val release: RemoteReleaseInfo,
        val needsPermission: Boolean
    ) : AppUpdatePhase
    data class Error(
        val release: RemoteReleaseInfo?,
        val message: String
    ) : AppUpdatePhase
}

data class AppUpdateUiState(
    val currentVersionName: String,
    val isChecking: Boolean = false,
    val showDialog: Boolean = false,
    val phase: AppUpdatePhase = AppUpdatePhase.Idle,
    val lastStatusNote: String? = null
)

@Composable
fun AppUpdateDialog(
    uiState: AppUpdateUiState,
    onDismiss: () -> Unit,
    onStartDownload: () -> Unit,
    onRetryInstall: () -> Unit,
    onOpenPermissionSettings: () -> Unit
) {
    val colors = IrisTheme.colors
    val statusColors = ToraStatusTheme.colors
    val typo = ToraIrisTheme.typography
    val spacing = ToraIrisTheme.spacing
    val activePhase = uiState.phase
    val title = when (activePhase) {
        is AppUpdatePhase.Available -> "새 버전 업데이트 안내"
        is AppUpdatePhase.Downloading -> "업데이트 다운로드 중"
        is AppUpdatePhase.ReadyToInstall -> if (activePhase.needsPermission) "설치 권한 허용 필요" else "업데이트 설치 준비 완료"
        is AppUpdatePhase.Error -> "업데이트 오류"
        AppUpdatePhase.Idle -> "앱 업데이트"
    }
    val isDownloading = activePhase is AppUpdatePhase.Downloading

    IrisDialogContainer(
        visible = uiState.showDialog,
        onDismissRequest = { if (!isDownloading) onDismiss() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(spacing.xl),
            verticalArrangement = Arrangement.spacedBy(spacing.sm)
        ) {
            IrisText(
                text = title,
                style = IrisTheme.typography.dialogTitle,
                color = colors.content,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )

            ToraStateTransition(
                targetState = activePhase::class,
                label = "appUpdatePhaseTransition"
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
            when (activePhase) {
                is AppUpdatePhase.Available -> {
                    val rel = activePhase.release
                    val sizeMb = if (rel.selectedAsset.sizeBytes > 0L) {
                        String.format(Locale.US, "%.2f MB", rel.selectedAsset.sizeBytes / (1024.0 * 1024.0))
                    } else "크기 확인 중"
                    IrisText(
                        text = "v${uiState.currentVersionName} → v${rel.versionName}",
                        style = typo.numericTitle,
                        color = colors.accentText,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                    IrisText(
                        text = "기기 맞춤 패키지: ${rel.matchedAbiLabel} ($sizeMb)",
                        style = typo.numericCaption.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Normal),
                        color = colors.contentSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                    val notes = rel.releaseNotes.ifBlank { "성능 개선 및 오류 수정이 포함된 최신 버전입니다." }
                    val notesShape = ToraIrisTheme.shapes.sm
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 240.dp)
                            .clip(notesShape)
                            .background(ToraIrisTheme.colors.surfaceElevated)
                            .border(0.5.dp, ToraIrisTheme.colors.hairlineBorder, notesShape)
                            .verticalScroll(rememberScrollState())
                            .padding(spacing.sm)
                    ) {
                        IrisMarkdownText(markdown = notes)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(spacing.xs)
                    ) {
                        IrisSecondaryButton(
                            text = "나중에",
                            onClick = onDismiss,
                            modifier = Modifier.weight(1f)
                        )
                        IrisPrimaryButton(
                            text = "업데이트",
                            onClick = onStartDownload,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                is AppUpdatePhase.Downloading -> {
                    val pct = (activePhase.progress * 100f).toInt().coerceIn(0, 100)
                    val downloadedMb = String.format(Locale.US, "%.2f", activePhase.downloadedBytes / (1024.0 * 1024.0))
                    val totalMb = if (activePhase.totalBytes > 0L) {
                        String.format(Locale.US, "%.2f", activePhase.totalBytes / (1024.0 * 1024.0))
                    } else "?"
                    IrisText(
                        text = "v${activePhase.release.versionName} 내려받는 중 $pct%",
                        style = typo.numericBody,
                        color = colors.content,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                    IrisProgressBar(
                        progress = activePhase.progress.coerceIn(0f, 1f),
                        modifier = Modifier.fillMaxWidth()
                    )
                    IrisText(
                        text = "$downloadedMb MB / $totalMb MB (${activePhase.release.matchedAbiLabel})",
                        style = typo.numericCaption.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Normal),
                        color = colors.contentSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                is AppUpdatePhase.ReadyToInstall -> {
                    IrisText(
                        text = if (activePhase.needsPermission) {
                            "보안 설정에서 '토라박스'의 출처를 알 수 없는 앱 설치 권한을 허용한 뒤 [설치 실행]을 눌러 주세요."
                        } else {
                            "업데이트 파일 다운로드가 완료되었습니다. 설치 화면이 열리지 않으면 아래 [설치 실행]을 눌러 주세요."
                        },
                        style = typo.bodySmall,
                        color = colors.contentSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(spacing.xs)
                    ) {
                        IrisSecondaryButton(
                            text = "닫기",
                            onClick = onDismiss,
                            modifier = Modifier.weight(1f)
                        )
                        if (activePhase.needsPermission) {
                            IrisSecondaryButton(
                                text = "권한 설정",
                                onClick = onOpenPermissionSettings,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        IrisPrimaryButton(
                            text = "설치 실행",
                            onClick = onRetryInstall,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                is AppUpdatePhase.Error -> {
                    IrisText(
                        text = activePhase.message,
                        style = typo.bodySmall,
                        color = statusColors.error,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(spacing.xs)
                    ) {
                        IrisSecondaryButton(
                            text = "닫기",
                            onClick = onDismiss,
                            modifier = Modifier.weight(1f)
                        )
                        if (activePhase.release != null) {
                            IrisPrimaryButton(
                                text = "다시 시도",
                                onClick = onStartDownload,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                AppUpdatePhase.Idle -> {
                    IrisSecondaryButton(
                        text = "닫기",
                        onClick = onDismiss,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
                }
            }
        }
    }
}
