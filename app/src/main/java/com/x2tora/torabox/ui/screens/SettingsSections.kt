package com.x2tora.torabox.ui.screens

import android.Manifest
import android.content.Context
import android.os.Build
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.x2tora.torabox.AppLocaleHelper
import com.x2tora.torabox.BuildConfig
import com.x2tora.torabox.R
import com.x2tora.torabox.domain.NotificationMessageParser
import com.x2tora.torabox.model.StandardDeliveryPhase
import com.x2tora.torabox.model.SwipeActionOption
import com.x2tora.torabox.model.ThemeOption
import com.x2tora.torabox.model.ToraBoxDataState
import com.x2tora.torabox.notification.LiveUpdateNotificationManager
import com.x2tora.torabox.notification.NotificationHelper
import com.x2tora.torabox.notification.ToraBoxNotificationListenerService
import com.x2tora.torabox.ui.components.AppUpdateUiState
import com.x2tora.torabox.ui.designsystem.icons.SolarBoldDuotoneIcons
import com.x2tora.torabox.ui.theme.ToraStatusTheme
import com.x2tora.torabox.ui.theme.iris.ToraIrisTheme
import dev.irisui.content.IrisGroupedList
import dev.irisui.content.IrisIconTile
import dev.irisui.content.IrisListItem
import dev.irisui.content.IrisSectionHeader
import dev.irisui.core.IrisTheme
import dev.irisui.inputs.IrisSwitch
import dev.irisui.popups.IrisMenuItem
import dev.irisui.popups.IrisPopupMenuBox
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
internal fun localizedThemeLabel(option: ThemeOption): String = when (option) {
    ThemeOption.SYSTEM -> stringResource(R.string.theme_system)
    ThemeOption.LIGHT -> stringResource(R.string.theme_light)
    ThemeOption.DARK -> stringResource(R.string.theme_dark)
}

@Composable
internal fun localizedSwipeLabel(option: SwipeActionOption): String = when (option) {
    SwipeActionOption.ARCHIVE -> stringResource(R.string.swipe_archive)
    SwipeActionOption.PIN -> stringResource(R.string.swipe_pin)
    SwipeActionOption.DELETE -> stringResource(R.string.swipe_delete)
}

@Composable
internal fun localizedPhaseLabel(phase: StandardDeliveryPhase): String = when (phase) {
    StandardDeliveryPhase.PREPARING -> stringResource(R.string.phase_preparing)
    StandardDeliveryPhase.PICKED_UP -> stringResource(R.string.phase_picked_up)
    StandardDeliveryPhase.IN_TRANSIT -> stringResource(R.string.phase_in_transit)
    StandardDeliveryPhase.ARRIVED_AT_BRANCH -> stringResource(R.string.phase_arrived_at_branch)
    StandardDeliveryPhase.OUT_FOR_DELIVERY -> stringResource(R.string.phase_out_for_delivery)
    StandardDeliveryPhase.DELIVERED -> stringResource(R.string.phase_delivered)
    StandardDeliveryPhase.EXCEPTION -> stringResource(R.string.phase_exception)
}

@Composable
private fun localizedLanguageLabel(tag: String): String = when (AppLocaleHelper.normalizeTag(tag)) {
    AppLocaleHelper.LANG_KO -> stringResource(R.string.lang_ko)
    AppLocaleHelper.LANG_EN -> stringResource(R.string.lang_en)
    else -> stringResource(R.string.lang_system)
}

@Composable
internal fun ThemeSettingsSection(
    state: ToraBoxDataState,
    themeMenuOpen: Boolean,
    onThemeMenuOpenChange: (Boolean) -> Unit,
    languageMenuOpen: Boolean,
    onLanguageMenuOpenChange: (Boolean) -> Unit,
    onUpdateTheme: (ThemeOption) -> Unit,
    onUpdateAppLanguage: (String) -> Unit,
    onUpdateAmoledBlack: (Boolean) -> Unit,
    onUpdateWideDualLayout: (Boolean) -> Unit,
    headerPad: Dp,
    sidePad: Dp,
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current
    val tiles = ToraIrisTheme.colors.tiles
    val effectiveLang = remember(state.settings.appLanguage, context) {
        AppLocaleHelper.getEffectiveLanguage(context, state.settings.appLanguage)
    }
    val amoledOnMsg = stringResource(R.string.toast_amoled_on)
    val amoledOffMsg = stringResource(R.string.toast_amoled_off)
    val dualOnMsg = stringResource(R.string.toast_dual_on)
    val dualOffMsg = stringResource(R.string.toast_dual_off)
    val langUpdatedMsg = stringResource(R.string.toast_language_updated)

    IrisSectionHeader(
        stringResource(R.string.settings_sec_theme),
        topPadding = 12.dp,
        modifier = Modifier.paddingSettingsHorizontal(headerPad)
    )
    IrisGroupedList(
        dividerStart = 68.dp,
        elevated = true,
        modifier = Modifier.paddingSettingsHorizontal(sidePad)
    ) {
        item {
            val options = ThemeOption.entries
            IrisPopupMenuBox(
                expanded = themeMenuOpen,
                onDismissRequest = { onThemeMenuOpenChange(false) },
                menu = {
                    options.forEach { opt ->
                        IrisMenuItem(
                            text = localizedThemeLabel(opt),
                            checked = opt == state.settings.themeOption,
                            onClick = { onUpdateTheme(opt) }
                        )
                    }
                }
            ) {
                IrisListItem(
                    headline = stringResource(R.string.settings_theme_title),
                    supporting = stringResource(R.string.settings_theme_desc),
                    leading = { IrisIconTile(SolarBoldDuotoneIcons.Sun.vector, tiles.blue) },
                    value = localizedThemeLabel(state.settings.themeOption),
                    showDropdown = true,
                    highlighted = themeMenuOpen,
                    onClick = { onThemeMenuOpenChange(true) }
                )
            }
        }
        item {
            val languageTags = listOf(
                AppLocaleHelper.LANG_SYSTEM,
                AppLocaleHelper.LANG_KO,
                AppLocaleHelper.LANG_EN
            )
            IrisPopupMenuBox(
                expanded = languageMenuOpen,
                onDismissRequest = { onLanguageMenuOpenChange(false) },
                menu = {
                    languageTags.forEach { tag ->
                        IrisMenuItem(
                            text = localizedLanguageLabel(tag),
                            checked = tag == effectiveLang,
                            onClick = {
                                onLanguageMenuOpenChange(false)
                                onUpdateAppLanguage(tag)
                                AppLocaleHelper.applyLanguage(context, tag)
                                onNotify(langUpdatedMsg)
                            }
                        )
                    }
                }
            ) {
                IrisListItem(
                    headline = stringResource(R.string.settings_language_title),
                    supporting = stringResource(R.string.settings_language_desc),
                    leading = { IrisIconTile(SolarBoldDuotoneIcons.Globe.vector, tiles.cyan) },
                    value = localizedLanguageLabel(effectiveLang),
                    showDropdown = true,
                    highlighted = languageMenuOpen,
                    onClick = { onLanguageMenuOpenChange(true) }
                )
            }
        }
        item {
            IrisListItem(
                headline = stringResource(R.string.settings_amoled_title),
                supporting = stringResource(R.string.settings_amoled_desc),
                leading = { IrisIconTile(SolarBoldDuotoneIcons.Theme.vector, tiles.indigo) },
                trailing = {
                    IrisSwitch(
                        checked = state.settings.amoledBlackEnabled,
                        onCheckedChange = { enabled ->
                            onUpdateAmoledBlack(enabled)
                            onNotify(if (enabled) amoledOnMsg else amoledOffMsg)
                        }
                    )
                },
                onClick = {
                    val next = !state.settings.amoledBlackEnabled
                    onUpdateAmoledBlack(next)
                    onNotify(if (next) amoledOnMsg else amoledOffMsg)
                }
            )
        }
        item {
            IrisListItem(
                headline = stringResource(R.string.settings_dual_title),
                supporting = stringResource(R.string.settings_dual_desc),
                leading = { IrisIconTile(SolarBoldDuotoneIcons.Tune.vector, tiles.emerald) },
                trailing = {
                    IrisSwitch(
                        checked = state.settings.wideDualLayoutEnabled,
                        onCheckedChange = { enabled ->
                            onUpdateWideDualLayout(enabled)
                            onNotify(if (enabled) dualOnMsg else dualOffMsg)
                        }
                    )
                },
                onClick = {
                    val next = !state.settings.wideDualLayoutEnabled
                    onUpdateWideDualLayout(next)
                    onNotify(if (next) dualOnMsg else dualOffMsg)
                }
            )
        }
    }
}

@Composable
internal fun TrackingSettingsSection(
    context: Context,
    state: ToraBoxDataState,
    intervalMenuOpen: Boolean,
    onIntervalMenuOpenChange: (Boolean) -> Unit,
    archiveMenuOpen: Boolean,
    onArchiveMenuOpenChange: (Boolean) -> Unit,
    onUpdateAutoRefreshOnLaunch: (Boolean) -> Unit,
    onUpdateAutoDetectClipboard: (Boolean) -> Unit,
    onUpdateBackgroundSync: (Boolean, Int) -> Unit,
    onRequestNotificationPermission: (String) -> Unit,
    onUpdateAutoArchiveDays: (Int) -> Unit,
    onOpenSweetTrackerDialog: () -> Unit,
    onOpenEndpointDialog: () -> Unit,
    onOpenCarrierDirectory: () -> Unit,
    onLoadSampleShipments: () -> Unit,
    headerPad: Dp,
    sidePad: Dp,
    onNotify: (String) -> Unit
) {
    val tiles = ToraIrisTheme.colors.tiles
    val bgOnMsg = stringResource(R.string.toast_bg_sync_on_short)
    val bgOffMsg = stringResource(R.string.toast_bg_sync_off)
    val samplesAddedMsg = stringResource(R.string.toast_samples_added)

    IrisSectionHeader(
        stringResource(R.string.settings_sec_tracking),
        modifier = Modifier.paddingSettingsHorizontal(headerPad)
    )
    IrisGroupedList(
        dividerStart = 68.dp,
        elevated = true,
        modifier = Modifier.paddingSettingsHorizontal(sidePad)
    ) {
        item {
            IrisListItem(
                headline = stringResource(R.string.settings_auto_refresh_title),
                supporting = stringResource(R.string.settings_auto_refresh_desc),
                leading = { IrisIconTile(SolarBoldDuotoneIcons.Refresh.vector, tiles.blue) },
                trailing = {
                    IrisSwitch(
                        checked = state.settings.autoRefreshOnLaunch,
                        onCheckedChange = onUpdateAutoRefreshOnLaunch
                    )
                },
                onClick = { onUpdateAutoRefreshOnLaunch(!state.settings.autoRefreshOnLaunch) }
            )
        }
        item {
            IrisListItem(
                headline = stringResource(R.string.settings_clipboard_detect_title),
                leading = { IrisIconTile(SolarBoldDuotoneIcons.Paste.vector, tiles.cyan) },
                trailing = {
                    IrisSwitch(
                        checked = state.settings.autoDetectClipboardWaybill,
                        onCheckedChange = onUpdateAutoDetectClipboard
                    )
                },
                onClick = { onUpdateAutoDetectClipboard(!state.settings.autoDetectClipboardWaybill) }
            )
        }
        item {
            val toggleBgSync: (Boolean) -> Unit = { enable ->
                if (enable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    !NotificationHelper.hasNotificationPermission(context)
                ) {
                    onRequestNotificationPermission(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    onUpdateBackgroundSync(enable, state.settings.backgroundSyncIntervalHours)
                    onNotify(if (enable) bgOnMsg else bgOffMsg)
                }
            }
            IrisListItem(
                headline = stringResource(R.string.settings_bg_sync_title),
                supporting = stringResource(R.string.settings_bg_sync_desc),
                leading = { IrisIconTile(SolarBoldDuotoneIcons.Bell.vector, tiles.amber) },
                trailing = {
                    IrisSwitch(
                        checked = state.settings.backgroundSyncEnabled,
                        onCheckedChange = toggleBgSync
                    )
                },
                onClick = { toggleBgSync(!state.settings.backgroundSyncEnabled) }
            )
        }
        if (state.settings.backgroundSyncEnabled) {
            item {
                val intervals = listOf(1, 3, 6, 12)
                val intervalLabels = intervals.map { stringResource(R.string.settings_interval_hours, it) }
                val selectedIntervalIndex = intervals.indexOf(state.settings.backgroundSyncIntervalHours)
                    .takeIf { it >= 0 } ?: 1
                IrisPopupMenuBox(
                    expanded = intervalMenuOpen,
                    onDismissRequest = { onIntervalMenuOpenChange(false) },
                    menu = {
                        intervalLabels.forEachIndexed { idx, label ->
                            IrisMenuItem(
                                text = label,
                                checked = idx == selectedIntervalIndex,
                                onClick = { onUpdateBackgroundSync(true, intervals[idx]) }
                            )
                        }
                    }
                ) {
                    IrisListItem(
                        headline = stringResource(R.string.settings_bg_interval_title),
                        leading = { IrisIconTile(SolarBoldDuotoneIcons.Stopwatch.vector, tiles.amber) },
                        value = intervalLabels[selectedIntervalIndex],
                        showDropdown = true,
                        highlighted = intervalMenuOpen,
                        onClick = { onIntervalMenuOpenChange(true) }
                    )
                }
            }
        }
        item {
            val archiveDaysOptions = listOf(0, 3, 7, 14)
            val archiveLabels = listOf(
                stringResource(R.string.settings_archive_off),
                stringResource(R.string.settings_archive_days, 3),
                stringResource(R.string.settings_archive_days, 7),
                stringResource(R.string.settings_archive_days, 14)
            )
            val selectedArchiveIndex = archiveDaysOptions.indexOf(state.settings.autoArchiveDeliveredDays)
                .takeIf { it >= 0 } ?: 0
            IrisPopupMenuBox(
                expanded = archiveMenuOpen,
                onDismissRequest = { onArchiveMenuOpenChange(false) },
                menu = {
                    archiveLabels.forEachIndexed { idx, label ->
                        IrisMenuItem(
                            text = label,
                            checked = idx == selectedArchiveIndex,
                            onClick = { onUpdateAutoArchiveDays(archiveDaysOptions[idx]) }
                        )
                    }
                }
            ) {
                IrisListItem(
                    headline = stringResource(R.string.settings_auto_archive_title),
                    leading = { IrisIconTile(SolarBoldDuotoneIcons.ArchiveBox.vector, tiles.emerald) },
                    value = archiveLabels[selectedArchiveIndex],
                    showDropdown = true,
                    highlighted = archiveMenuOpen,
                    onClick = { onArchiveMenuOpenChange(true) }
                )
            }
        }
        item {
            IrisListItem(
                headline = stringResource(R.string.settings_sweettracker_title),
                supporting = if (state.settings.sweetTrackerApiKey.isBlank()) {
                    stringResource(R.string.settings_sweettracker_unset)
                } else {
                    stringResource(R.string.settings_sweettracker_set)
                },
                leading = { IrisIconTile(SolarBoldDuotoneIcons.Lock.vector, tiles.neutral) },
                showChevron = true,
                onClick = onOpenSweetTrackerDialog
            )
        }
        item {
            IrisListItem(
                headline = stringResource(R.string.settings_endpoint_title),
                supporting = state.settings.customTrackerEndpoint,
                leading = { IrisIconTile(SolarBoldDuotoneIcons.Globe.vector, tiles.blue) },
                showChevron = true,
                onClick = onOpenEndpointDialog
            )
        }
        item {
            IrisListItem(
                headline = stringResource(R.string.settings_carrier_dir_title),
                supporting = stringResource(R.string.settings_carrier_dir_desc),
                leading = { IrisIconTile(SolarBoldDuotoneIcons.HubWarehouse.vector, tiles.indigo) },
                showChevron = true,
                onClick = onOpenCarrierDirectory
            )
        }
        item {
            IrisListItem(
                headline = stringResource(R.string.settings_sample_title),
                supporting = stringResource(R.string.settings_sample_desc),
                leading = { IrisIconTile(SolarBoldDuotoneIcons.ParcelBox.vector, tiles.emerald) },
                showChevron = true,
                onClick = {
                    onLoadSampleShipments()
                    onNotify(samplesAddedMsg)
                }
            )
        }
    }
}

@Composable
internal fun NotificationSettingsSection(
    context: Context,
    state: ToraBoxDataState,
    listenerGranted: Boolean,
    canPostPromoted: Boolean,
    onUpdateAutoCaptureNotifications: (Boolean) -> Unit,
    onUpdateAutoCaptureRegisterImmediately: (Boolean) -> Unit,
    onOpenCaptureAppsDialog: () -> Unit,
    onOpenNotifyPhasesDialog: () -> Unit,
    onUpdateQuietHours: (Boolean, Int, Int) -> Unit,
    onOpenQuietHoursDialog: () -> Unit,
    onUpdateNotifyAnomalies: (Boolean) -> Unit,
    onUpdateLiveUpdatesEnabled: (Boolean) -> Unit,
    onRequestLiveUpdatePermission: (String) -> Unit,
    headerPad: Dp,
    sidePad: Dp,
    onNotify: (String) -> Unit
) {
    val statusColors = ToraStatusTheme.colors
    val tiles = ToraIrisTheme.colors.tiles
    val openCaptureMsg = stringResource(R.string.toast_capture_open_settings)

    IrisSectionHeader(
        stringResource(R.string.settings_sec_notifications),
        modifier = Modifier.paddingSettingsHorizontal(headerPad)
    )
    IrisGroupedList(
        dividerStart = 68.dp,
        elevated = true,
        modifier = Modifier.paddingSettingsHorizontal(sidePad)
    ) {
        item {
            val toggleCapture: (Boolean) -> Unit = { enable ->
                if (enable && !ToraBoxNotificationListenerService.isEnabled(context)) {
                    onUpdateAutoCaptureNotifications(true)
                    ToraBoxNotificationListenerService.openSettings(context)
                    onNotify(openCaptureMsg)
                } else {
                    onUpdateAutoCaptureNotifications(enable)
                }
            }
            IrisListItem(
                headline = stringResource(R.string.settings_capture_title),
                supporting = if (listenerGranted) {
                    stringResource(R.string.settings_capture_granted)
                } else {
                    stringResource(R.string.settings_capture_needed)
                },
                leading = { IrisIconTile(SolarBoldDuotoneIcons.SmsParse.vector, tiles.emerald) },
                trailing = {
                    IrisSwitch(
                        checked = state.settings.autoCaptureNotificationsEnabled && listenerGranted,
                        onCheckedChange = toggleCapture
                    )
                },
                onClick = { toggleCapture(!(state.settings.autoCaptureNotificationsEnabled && listenerGranted)) }
            )
        }
        if (state.settings.autoCaptureNotificationsEnabled) {
            item {
                IrisListItem(
                    headline = stringResource(R.string.settings_capture_immediate_title),
                    supporting = if (state.settings.autoCaptureRegisterImmediately) {
                        stringResource(R.string.settings_capture_immediate_on)
                    } else {
                        stringResource(R.string.settings_capture_immediate_off)
                    },
                    leading = { IrisIconTile(SolarBoldDuotoneIcons.WaybillSlip.vector, tiles.blue) },
                    trailing = {
                        IrisSwitch(
                            checked = state.settings.autoCaptureRegisterImmediately,
                            onCheckedChange = onUpdateAutoCaptureRegisterImmediately
                        )
                    },
                    onClick = { onUpdateAutoCaptureRegisterImmediately(!state.settings.autoCaptureRegisterImmediately) }
                )
            }
            item {
                val enabledAppNames = NotificationMessageParser.supportedCaptureApps
                    .filter { (pkg, _) -> pkg in state.settings.autoCaptureAllowedPackages }
                    .map { it.second }
                IrisListItem(
                    headline = stringResource(R.string.settings_capture_apps_title),
                    supporting = if (enabledAppNames.isEmpty()) {
                        stringResource(R.string.settings_capture_apps_none)
                    } else {
                        stringResource(
                            R.string.settings_capture_apps_summary,
                            enabledAppNames.size,
                            enabledAppNames.take(3).joinToString(", ")
                        ) + if (enabledAppNames.size > 3) {
                            stringResource(R.string.settings_capture_apps_extra, enabledAppNames.size - 3)
                        } else ""
                    },
                    leading = { IrisIconTile(SolarBoldDuotoneIcons.AppsGrid.vector, tiles.indigo) },
                    showChevron = true,
                    onClick = onOpenCaptureAppsDialog
                )
            }
        }
        item {
            val selectablePhases = listOf(
                StandardDeliveryPhase.PICKED_UP,
                StandardDeliveryPhase.IN_TRANSIT,
                StandardDeliveryPhase.ARRIVED_AT_BRANCH,
                StandardDeliveryPhase.OUT_FOR_DELIVERY,
                StandardDeliveryPhase.DELIVERED,
                StandardDeliveryPhase.EXCEPTION
            )
            val selectedPhaseNames = selectablePhases
                .filter { it in state.settings.notifyPhases }
                .map { localizedPhaseLabel(it) }
            IrisListItem(
                headline = stringResource(R.string.settings_notify_phases_title),
                supporting = if (selectedPhaseNames.isEmpty()) {
                    stringResource(R.string.settings_notify_phases_none)
                } else {
                    selectedPhaseNames.joinToString(" · ")
                },
                leading = { IrisIconTile(SolarBoldDuotoneIcons.Bell.vector, tiles.amber) },
                showChevron = true,
                onClick = onOpenNotifyPhasesDialog
            )
        }
        item {
            val quietStart = state.settings.quietHoursStartHour
            val quietEnd = state.settings.quietHoursEndHour
            IrisListItem(
                headline = stringResource(R.string.settings_quiet_title, quietStart, quietEnd),
                supporting = stringResource(R.string.settings_quiet_desc),
                leading = { IrisIconTile(SolarBoldDuotoneIcons.MoonSleep.vector, tiles.indigo) },
                trailing = {
                    IrisSwitch(
                        checked = state.settings.quietHoursEnabled,
                        onCheckedChange = { enabled ->
                            onUpdateQuietHours(enabled, quietStart, quietEnd)
                        }
                    )
                },
                onClick = {
                    onUpdateQuietHours(!state.settings.quietHoursEnabled, quietStart, quietEnd)
                }
            )
        }
        if (state.settings.quietHoursEnabled) {
            item {
                val quietStart = state.settings.quietHoursStartHour
                val quietEnd = state.settings.quietHoursEndHour
                val endPrefix = if (quietStart > quietEnd) {
                    stringResource(R.string.settings_quiet_next_day)
                } else ""
                IrisListItem(
                    headline = stringResource(R.string.settings_quiet_range_title),
                    supporting = stringResource(R.string.settings_quiet_range_fmt, quietStart, endPrefix, quietEnd),
                    leading = { IrisIconTile(SolarBoldDuotoneIcons.Stopwatch.vector, tiles.indigo) },
                    showChevron = true,
                    onClick = onOpenQuietHoursDialog
                )
            }
        }
        item {
            IrisListItem(
                headline = stringResource(R.string.settings_anomaly_title),
                supporting = stringResource(R.string.settings_anomaly_desc),
                leading = { IrisIconTile(SolarBoldDuotoneIcons.Warning.vector, IrisTheme.colors.destructiveContainer) },
                trailing = {
                    IrisSwitch(
                        checked = state.settings.notifyAnomalies,
                        onCheckedChange = onUpdateNotifyAnomalies
                    )
                },
                onClick = { onUpdateNotifyAnomalies(!state.settings.notifyAnomalies) }
            )
        }
        if (LiveUpdateNotificationManager.isSupported()) {
            item {
                val toggleLive: (Boolean) -> Unit = { enable ->
                    if (enable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        !NotificationHelper.hasNotificationPermission(context)
                    ) {
                        onRequestLiveUpdatePermission(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        onUpdateLiveUpdatesEnabled(enable)
                    }
                }
                IrisListItem(
                    headline = stringResource(R.string.settings_live_updates_title),
                    supporting = stringResource(R.string.settings_live_updates_desc),
                    leading = { IrisIconTile(SolarBoldDuotoneIcons.DeliveryTruck.vector, tiles.blue) },
                    trailing = {
                        IrisSwitch(
                            checked = state.settings.liveUpdatesEnabled,
                            onCheckedChange = toggleLive
                        )
                    },
                    onClick = { toggleLive(!state.settings.liveUpdatesEnabled) }
                )
            }
            if (state.settings.liveUpdatesEnabled && !canPostPromoted) {
                item {
                    IrisListItem(
                        headline = stringResource(R.string.settings_promoted_title),
                        supporting = stringResource(R.string.settings_promoted_desc),
                        leading = { IrisIconTile(SolarBoldDuotoneIcons.Info.vector, tiles.amber) },
                        showChevron = true,
                        onClick = { LiveUpdateNotificationManager.openPromotionSettings(context) }
                    )
                }
            }
        }
    }
}

@Composable
internal fun SecurityConvenienceSection(
    state: ToraBoxDataState,
    biometricAvailable: Boolean,
    swipeRightMenuOpen: Boolean,
    onSwipeRightMenuOpenChange: (Boolean) -> Unit,
    swipeLeftMenuOpen: Boolean,
    onSwipeLeftMenuOpenChange: (Boolean) -> Unit,
    onOpenPcccDialog: () -> Unit,
    onUpdateBiometricLock: (Boolean) -> Unit,
    onOpenDoorLockDialog: () -> Unit,
    onUpdateSwipeActions: (SwipeActionOption, SwipeActionOption) -> Unit,
    headerPad: Dp,
    sidePad: Dp,
    onNotify: (String) -> Unit
) {
    val statusColors = ToraStatusTheme.colors
    val tiles = ToraIrisTheme.colors.tiles
    val bioRequiredMsg = stringResource(R.string.toast_biometric_required)

    IrisSectionHeader(
        stringResource(R.string.settings_sec_security),
        modifier = Modifier.paddingSettingsHorizontal(headerPad)
    )
    IrisGroupedList(
        dividerStart = 68.dp,
        elevated = true,
        modifier = Modifier.paddingSettingsHorizontal(sidePad)
    ) {
        item {
            val maskedPccc = state.settings.personalCustomsCode.let { p ->
                if (p.length >= 6) "${p.take(2)}*******${p.takeLast(3)}"
                else if (p.isNotBlank()) stringResource(R.string.settings_pccc_set)
                else stringResource(R.string.settings_pccc_unset)
            }
            IrisListItem(
                headline = stringResource(R.string.settings_pccc_title),
                supporting = maskedPccc,
                leading = { IrisIconTile(SolarBoldDuotoneIcons.CustomsPlane.vector, tiles.blue) },
                showChevron = true,
                onClick = onOpenPcccDialog
            )
        }
        item {
            val toggleBio: (Boolean) -> Unit = { enable ->
                if (enable && !biometricAvailable) {
                    onNotify(bioRequiredMsg)
                } else {
                    onUpdateBiometricLock(enable)
                }
            }
            IrisListItem(
                headline = stringResource(R.string.settings_biometric_title),
                supporting = if (biometricAvailable) {
                    stringResource(R.string.settings_biometric_available)
                } else {
                    stringResource(R.string.settings_biometric_unavailable)
                },
                leading = { IrisIconTile(SolarBoldDuotoneIcons.ShieldCheck.vector, tiles.emerald) },
                trailing = {
                    IrisSwitch(
                        checked = state.settings.biometricLockEnabled,
                        onCheckedChange = toggleBio
                    )
                },
                onClick = { toggleBio(!state.settings.biometricLockEnabled) }
            )
        }
        item {
            IrisListItem(
                headline = stringResource(R.string.settings_door_lock_title),
                supporting = state.settings.doorLockHint.ifBlank {
                    stringResource(R.string.settings_door_lock_unset)
                },
                leading = { IrisIconTile(SolarBoldDuotoneIcons.Notes.vector, tiles.cyan) },
                showChevron = true,
                onClick = onOpenDoorLockDialog
            )
        }
        item {
            val swipeOpts = SwipeActionOption.entries
            IrisPopupMenuBox(
                expanded = swipeRightMenuOpen,
                onDismissRequest = { onSwipeRightMenuOpenChange(false) },
                menu = {
                    swipeOpts.forEach { opt ->
                        IrisMenuItem(
                            text = localizedSwipeLabel(opt),
                            checked = opt == state.settings.swipeRightAction,
                            onClick = { onUpdateSwipeActions(opt, state.settings.swipeLeftAction) }
                        )
                    }
                }
            ) {
                IrisListItem(
                    headline = stringResource(R.string.settings_swipe_right_title),
                    leading = { IrisIconTile(SolarBoldDuotoneIcons.ArchiveBox.vector, tiles.emerald) },
                    value = localizedSwipeLabel(state.settings.swipeRightAction),
                    showDropdown = true,
                    highlighted = swipeRightMenuOpen,
                    onClick = { onSwipeRightMenuOpenChange(true) }
                )
            }
        }
        item {
            val swipeOpts = SwipeActionOption.entries
            IrisPopupMenuBox(
                expanded = swipeLeftMenuOpen,
                onDismissRequest = { onSwipeLeftMenuOpenChange(false) },
                menu = {
                    swipeOpts.forEach { opt ->
                        IrisMenuItem(
                            text = localizedSwipeLabel(opt),
                            checked = opt == state.settings.swipeLeftAction,
                            onClick = { onUpdateSwipeActions(state.settings.swipeRightAction, opt) }
                        )
                    }
                }
            ) {
                IrisListItem(
                    headline = stringResource(R.string.settings_swipe_left_title),
                    leading = { IrisIconTile(SolarBoldDuotoneIcons.Delete.vector, IrisTheme.colors.destructiveContainer) },
                    value = localizedSwipeLabel(state.settings.swipeLeftAction),
                    showDropdown = true,
                    highlighted = swipeLeftMenuOpen,
                    onClick = { onSwipeLeftMenuOpenChange(true) }
                )
            }
        }
    }
}

@Composable
internal fun BackupDataSection(
    state: ToraBoxDataState,
    onUpdateAutoLocalBackup: (Boolean) -> Unit,
    onOpenSnapshotsDialog: () -> Unit,
    onPickSafBackupFolder: () -> Unit,
    onRunSafBackupNow: () -> Unit,
    onRestoreSafLatest: () -> Unit,
    onDisconnectSafFolder: () -> Unit,
    onExportBackupFile: () -> Unit,
    onImportBackupFile: () -> Unit,
    onOpenPasteRestoreDialog: () -> Unit,
    onOpenResetConfirm: () -> Unit,
    headerPad: Dp,
    sidePad: Dp
) {
    val statusColors = ToraStatusTheme.colors
    val tiles = ToraIrisTheme.colors.tiles
    val safConnected = state.settings.autoBackupTreeUri.isNotBlank()
    val lastSafText = if (state.settings.lastAutoBackupMillis > 0L) {
        remember(state.settings.lastAutoBackupMillis) {
            SimpleDateFormat("yyyy.MM.dd HH:mm", Locale.getDefault())
                .format(Date(state.settings.lastAutoBackupMillis))
        }
    } else {
        stringResource(R.string.settings_saf_never)
    }

    IrisSectionHeader(
        stringResource(R.string.settings_sec_backup),
        modifier = Modifier.paddingSettingsHorizontal(headerPad)
    )
    IrisGroupedList(
        dividerStart = 68.dp,
        elevated = true,
        modifier = Modifier.paddingSettingsHorizontal(sidePad)
    ) {
        item {
            IrisListItem(
                headline = stringResource(R.string.settings_saf_folder_title),
                supporting = if (safConnected) {
                    stringResource(R.string.settings_saf_folder_set, lastSafText)
                } else {
                    stringResource(R.string.settings_saf_folder_unset)
                },
                leading = { IrisIconTile(SolarBoldDuotoneIcons.Folder.vector, tiles.blue) },
                showChevron = true,
                onClick = onPickSafBackupFolder
            )
        }
        if (safConnected) {
            item {
                IrisListItem(
                    headline = stringResource(R.string.settings_saf_backup_now_title),
                    supporting = stringResource(R.string.settings_saf_backup_now_desc),
                    leading = { IrisIconTile(SolarBoldDuotoneIcons.Backup.vector, tiles.emerald) },
                    showChevron = true,
                    onClick = onRunSafBackupNow
                )
            }
            item {
                IrisListItem(
                    headline = stringResource(R.string.settings_saf_restore_title),
                    supporting = stringResource(R.string.settings_saf_restore_desc),
                    leading = { IrisIconTile(SolarBoldDuotoneIcons.Import.vector, tiles.cyan) },
                    showChevron = true,
                    onClick = onRestoreSafLatest
                )
            }
            item {
                IrisListItem(
                    headline = stringResource(R.string.settings_saf_disconnect_title),
                    leading = { IrisIconTile(SolarBoldDuotoneIcons.Close.vector, tiles.neutral) },
                    showChevron = true,
                    onClick = onDisconnectSafFolder
                )
            }
        }
        item {
            IrisListItem(
                headline = stringResource(R.string.settings_auto_local_backup_title),
                supporting = stringResource(R.string.settings_auto_local_backup_desc),
                leading = { IrisIconTile(SolarBoldDuotoneIcons.Backup.vector, tiles.blue) },
                trailing = {
                    IrisSwitch(
                        checked = state.settings.autoLocalBackupEnabled,
                        onCheckedChange = onUpdateAutoLocalBackup
                    )
                },
                onClick = { onUpdateAutoLocalBackup(!state.settings.autoLocalBackupEnabled) }
            )
        }
        item {
            IrisListItem(
                headline = stringResource(R.string.settings_snapshots_title),
                supporting = stringResource(R.string.settings_snapshots_desc),
                leading = { IrisIconTile(SolarBoldDuotoneIcons.Stopwatch.vector, tiles.indigo) },
                showChevron = true,
                onClick = onOpenSnapshotsDialog
            )
        }
        item {
            IrisListItem(
                headline = stringResource(R.string.settings_export_json_title),
                leading = { IrisIconTile(SolarBoldDuotoneIcons.Backup.vector, tiles.emerald) },
                showChevron = true,
                onClick = onExportBackupFile
            )
        }
        item {
            IrisListItem(
                headline = stringResource(R.string.settings_import_json_title),
                leading = { IrisIconTile(SolarBoldDuotoneIcons.Import.vector, tiles.cyan) },
                showChevron = true,
                onClick = onImportBackupFile
            )
        }
        item {
            IrisListItem(
                headline = stringResource(R.string.settings_paste_restore_title),
                leading = { IrisIconTile(SolarBoldDuotoneIcons.Copy.vector, tiles.neutral) },
                showChevron = true,
                onClick = onOpenPasteRestoreDialog
            )
        }
        item {
            IrisListItem(
                headline = stringResource(R.string.settings_reset_all_title),
                supporting = stringResource(R.string.settings_reset_all_desc),
                leading = { IrisIconTile(SolarBoldDuotoneIcons.Reset.vector, IrisTheme.colors.destructiveContainer) },
                showChevron = true,
                onClick = onOpenResetConfirm
            )
        }
    }
}

@Composable
internal fun AppInfoSection(
    updateUiState: AppUpdateUiState,
    onCheckForUpdate: () -> Unit,
    onOpenLicenseDialog: () -> Unit,
    headerPad: Dp,
    sidePad: Dp
) {
    val tiles = ToraIrisTheme.colors.tiles
    IrisSectionHeader(
        stringResource(R.string.settings_sec_info),
        modifier = Modifier.paddingSettingsHorizontal(headerPad)
    )
    IrisGroupedList(
        dividerStart = 68.dp,
        elevated = true,
        modifier = Modifier.paddingSettingsHorizontal(sidePad)
    ) {
        item {
            IrisListItem(
                headline = stringResource(R.string.settings_update_check_title),
                supporting = when {
                    updateUiState.isChecking -> stringResource(R.string.settings_update_checking)
                    !updateUiState.lastStatusNote.isNullOrBlank() -> "v${BuildConfig.VERSION_NAME} · ${updateUiState.lastStatusNote}"
                    else -> "v${BuildConfig.VERSION_NAME}"
                },
                leading = { IrisIconTile(SolarBoldDuotoneIcons.Refresh.vector, tiles.blue) },
                showChevron = true,
                onClick = onCheckForUpdate
            )
        }
        item {
            IrisListItem(
                headline = stringResource(R.string.settings_licenses_title),
                supporting = stringResource(R.string.settings_licenses_desc),
                leading = { IrisIconTile(SolarBoldDuotoneIcons.Info.vector, tiles.neutral) },
                showChevron = true,
                onClick = onOpenLicenseDialog
            )
        }
        item {
            IrisListItem(
                headline = stringResource(R.string.settings_app_title),
                supporting = "v${BuildConfig.VERSION_NAME}",
                leading = { IrisIconTile(SolarBoldDuotoneIcons.BoxMinimal.vector, tiles.blue) }
            )
        }
    }
}

private fun Modifier.paddingSettingsHorizontal(pad: Dp): Modifier =
    padding(horizontal = pad)
