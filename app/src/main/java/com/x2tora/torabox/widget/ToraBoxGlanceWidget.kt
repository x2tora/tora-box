package com.x2tora.torabox.widget

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.ActionParameters
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.color.ColorProvider
import androidx.glance.unit.ColorProvider as GlanceColorProvider
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.x2tora.torabox.MainActivity
import com.x2tora.torabox.R
import com.x2tora.torabox.data.ToraBoxRepository
import com.x2tora.torabox.domain.KoreanCarrierCatalog
import com.x2tora.torabox.model.AppSettings
import com.x2tora.torabox.model.ShipmentRecord
import com.x2tora.torabox.model.StandardDeliveryPhase
import com.x2tora.torabox.model.ThemeOption
import com.x2tora.torabox.notification.NotificationHelper
import com.x2tora.torabox.worker.ShipmentSyncScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class WidgetPalette(
    val bgSurface: GlanceColorProvider,
    val cardSurface: GlanceColorProvider,
    val textPrimary: GlanceColorProvider,
    val textSecondary: GlanceColorProvider,
    val accent: GlanceColorProvider,
    val pillBg: GlanceColorProvider,
    val error: GlanceColorProvider,
    val errorPillBg: GlanceColorProvider,
    val outForDelivery: GlanceColorProvider,
    val delivered: GlanceColorProvider
)

private fun themedColorProvider(
    themeOption: ThemeOption,
    light: Color,
    dark: Color
): GlanceColorProvider = when (themeOption) {
    ThemeOption.LIGHT -> ColorProvider(day = light, night = light)
    ThemeOption.DARK -> ColorProvider(day = dark, night = dark)
    ThemeOption.SYSTEM -> ColorProvider(day = light, night = dark)
}

private fun resolveWidgetPalette(settings: AppSettings): WidgetPalette {
    val theme = settings.themeOption
    val darkBg = if (settings.amoledBlackEnabled) Color(0xFF000000) else Color(0xFF0B0A14)
    val darkCard = if (settings.amoledBlackEnabled) Color(0xFF101016) else Color(0xFF141222)
    return WidgetPalette(
        bgSurface = themedColorProvider(theme, Color(0xFFF4F3FA), darkBg),
        cardSurface = themedColorProvider(theme, Color(0xFFFFFFFF), darkCard),
        textPrimary = themedColorProvider(theme, Color(0xE6000000), Color(0xE6FFFFFF)),
        textSecondary = themedColorProvider(theme, Color(0x8A000000), Color(0x8AFFFFFF)),
        accent = themedColorProvider(theme, Color(0xFF6038FF), Color(0xFF7A5AF8)),
        pillBg = themedColorProvider(theme, Color(0x1F6038FF), Color(0x2E7A5AF8)),
        error = themedColorProvider(theme, Color(0xFFDB382C), Color(0xFFFF6C61)),
        errorPillBg = themedColorProvider(theme, Color(0x1FDB382C), Color(0x2EFF6C61)),
        outForDelivery = themedColorProvider(theme, Color(0xFFE68A00), Color(0xFFFFB020)),
        delivered = themedColorProvider(theme, Color(0xFF00A859), Color(0xFF34D399))
    )
}

private fun formatSyncedTimestamp(context: Context, lastSyncedMs: Long): String? {
    if (lastSyncedMs <= 0L) return null
    val timeStr = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(lastSyncedMs))
    return context.getString(R.string.widget_synced_at, timeStr)
}

private fun buildShipmentIntent(context: Context, shipmentId: String): Intent =
    Intent(context, MainActivity::class.java).apply {
        action = Intent.ACTION_VIEW
        data = Uri.parse("torabox://shipment/$shipmentId")
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        putExtra(NotificationHelper.EXTRA_SHIPMENT_ID, shipmentId)
    }

class ToraBoxGlanceWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val state = ToraBoxRepository(context).load()
        val activeShipments = state.shipments
            .filter { !it.isArchived }
            .sortedWith(
                compareByDescending<ShipmentRecord> { it.isPinned }
                    .thenBy { it.currentPhase == StandardDeliveryPhase.DELIVERED }
                    .thenByDescending { it.currentPhase == StandardDeliveryPhase.EXCEPTION || it.anomalyType != null }
                    .thenByDescending { it.currentPhase == StandardDeliveryPhase.OUT_FOR_DELIVERY }
                    .thenByDescending { maxOf(it.lastUpdatedEpochMs, it.createdAtEpochMs) }
            )
        val lastSyncedMs = state.shipments.maxOfOrNull { it.lastUpdatedEpochMs } ?: 0L

        provideContent {
            ToraBoxWidgetContent(
                context = context,
                activeShipments = activeShipments,
                settings = state.settings,
                lastSyncedMs = lastSyncedMs
            )
        }
    }
}

@Composable
private fun ToraBoxWidgetContent(
    context: Context,
    activeShipments: List<ShipmentRecord>,
    settings: AppSettings,
    lastSyncedMs: Long
) {
    val palette = resolveWidgetPalette(settings)
    val inProgressCount = activeShipments.count { it.currentPhase != StandardDeliveryPhase.DELIVERED }
    val outForDeliveryCount = activeShipments.count { it.currentPhase == StandardDeliveryPhase.OUT_FOR_DELIVERY }
    val syncedLabel = formatSyncedTimestamp(context, lastSyncedMs)

    val launchHomeIntent = Intent(context, MainActivity::class.java).apply {
        action = Intent.ACTION_VIEW
        data = Uri.parse("torabox://home")
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
    }
    val launchAddIntent = Intent(context, MainActivity::class.java).apply {
        action = "com.x2tora.torabox.ACTION_ADD_SHIPMENT"
        data = Uri.parse("torabox://add")
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
    }

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(palette.bgSurface)
            .cornerRadius(20.dp)
            .padding(14.dp)
    ) {
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = GlanceModifier
                    .defaultWeight()
                    .clickable(actionStartActivity(launchHomeIntent))
            ) {
                Text(
                    text = context.getString(R.string.app_name),
                    style = TextStyle(
                        color = palette.textPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
                val countSubtitle = when {
                    outForDeliveryCount > 0 -> context.getString(
                        R.string.widget_subtitle_out,
                        inProgressCount,
                        outForDeliveryCount
                    )
                    inProgressCount > 0 -> context.getString(R.string.widget_subtitle_active, inProgressCount)
                    else -> context.getString(R.string.widget_subtitle_all, activeShipments.size)
                }
                val subtitle = if (syncedLabel != null) "$countSubtitle · $syncedLabel" else countSubtitle
                Text(
                    text = subtitle,
                    maxLines = 1,
                    style = TextStyle(
                        color = if (outForDeliveryCount > 0) palette.accent else palette.textSecondary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium
                    )
                )
            }

            Box(
                modifier = GlanceModifier
                    .background(palette.cardSurface)
                    .cornerRadius(12.dp)
                    .clickable(actionStartActivity(launchAddIntent))
                    .padding(horizontal = 9.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = context.getString(R.string.widget_add_btn),
                    style = TextStyle(
                        color = palette.textPrimary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
            }
            Spacer(modifier = GlanceModifier.width(6.dp))
            Box(
                modifier = GlanceModifier
                    .background(palette.pillBg)
                    .cornerRadius(12.dp)
                    .clickable(actionRunCallback<RefreshWidgetAction>())
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = context.getString(R.string.widget_refresh_btn),
                    style = TextStyle(
                        color = palette.accent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
            }
        }

        Spacer(modifier = GlanceModifier.height(10.dp))

        if (activeShipments.isEmpty()) {
            Box(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .background(palette.cardSurface)
                    .cornerRadius(14.dp)
                    .clickable(actionStartActivity(launchHomeIntent))
                    .padding(12.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = context.getString(R.string.widget_empty),
                    style = TextStyle(color = palette.textSecondary, fontSize = 12.sp)
                )
            }
        } else {
            Column(modifier = GlanceModifier.fillMaxWidth()) {
                activeShipments.take(3).forEachIndexed { index, record ->
                    if (index > 0) {
                        Spacer(modifier = GlanceModifier.height(6.dp))
                    }
                    val carrierShort = KoreanCarrierCatalog.findById(record.carrierId)?.shortName ?: record.carrierId
                    val detailIntent = buildShipmentIntent(context, record.id)
                    val isErrorState = record.currentPhase == StandardDeliveryPhase.EXCEPTION || record.anomalyType != null
                    val phaseColor = when {
                        isErrorState -> palette.error
                        record.currentPhase == StandardDeliveryPhase.OUT_FOR_DELIVERY -> palette.outForDelivery
                        record.currentPhase == StandardDeliveryPhase.DELIVERED -> palette.delivered
                        else -> palette.accent
                    }
                    val badgeLabel = if (isErrorState) {
                        record.anomalyType?.badgeText ?: record.currentPhase.label
                    } else {
                        record.currentPhase.label
                    }

                    Row(
                        modifier = GlanceModifier
                            .fillMaxWidth()
                            .background(palette.cardSurface)
                            .cornerRadius(12.dp)
                            .clickable(actionStartActivity(detailIntent))
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = GlanceModifier.defaultWeight()) {
                            Text(
                                text = record.displayTitle(carrierShort),
                                maxLines = 1,
                                style = TextStyle(
                                    color = palette.textPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                            Text(
                                text = "$carrierShort · ${record.waybillNumber}",
                                maxLines = 1,
                                style = TextStyle(
                                    color = palette.textSecondary,
                                    fontSize = 10.sp
                                )
                            )
                        }
                        Spacer(modifier = GlanceModifier.width(8.dp))
                        if (isErrorState) {
                            Box(
                                modifier = GlanceModifier
                                    .background(palette.errorPillBg)
                                    .cornerRadius(8.dp)
                                    .padding(horizontal = 7.dp, vertical = 3.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = badgeLabel,
                                    style = TextStyle(
                                        color = palette.error,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }
                        } else {
                            Text(
                                text = badgeLabel,
                                style = TextStyle(
                                    color = phaseColor,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}

class RefreshWidgetAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        ShipmentSyncScheduler.triggerImmediateSync(context, expedited = true)
        ToraBoxWidgetUpdater.updateAll(context)
    }
}

class ToraBoxWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = ToraBoxGlanceWidget()
}

class ToraBoxCompactWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val state = ToraBoxRepository(context).load()
        val active = state.shipments.filter { !it.isArchived }
        val inProgress = active.count { it.currentPhase != StandardDeliveryPhase.DELIVERED }
        val outForDelivery = active.count { it.currentPhase == StandardDeliveryPhase.OUT_FOR_DELIVERY }
        val exceptionCount = active.count {
            it.currentPhase == StandardDeliveryPhase.EXCEPTION || it.anomalyType != null
        }
        val lastSyncedMs = state.shipments.maxOfOrNull { it.lastUpdatedEpochMs } ?: 0L

        provideContent {
            val palette = resolveWidgetPalette(state.settings)
            val syncedLabel = formatSyncedTimestamp(context, lastSyncedMs)
            val launchIntent = Intent(context, MainActivity::class.java).apply {
                action = Intent.ACTION_VIEW
                data = Uri.parse("torabox://home")
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            }

            Row(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .background(palette.bgSurface)
                    .cornerRadius(18.dp)
                    .clickable(actionStartActivity(launchIntent))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = GlanceModifier.defaultWeight()) {
                    Text(
                        text = context.getString(R.string.app_name),
                        style = TextStyle(color = palette.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    )
                    val statusLine = when {
                        exceptionCount > 0 -> context.getString(R.string.widget_compact_exception, exceptionCount)
                        outForDelivery > 0 -> context.getString(R.string.widget_compact_out, outForDelivery)
                        else -> context.getString(R.string.widget_compact_active, inProgress)
                    }
                    Text(
                        text = if (syncedLabel != null) "$statusLine · $syncedLabel" else statusLine,
                        maxLines = 1,
                        style = TextStyle(
                            color = when {
                                exceptionCount > 0 -> palette.error
                                outForDelivery > 0 -> palette.accent
                                else -> palette.textSecondary
                            },
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium
                        )
                    )
                }
                Text(
                    text = inProgress.toString(),
                    style = TextStyle(
                        color = if (exceptionCount > 0) palette.error else palette.accent,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
            }
        }
    }
}

class ToraBoxCompactWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = ToraBoxCompactWidget()
}

class ToraBoxFocusWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val state = ToraBoxRepository(context).load()
        val focusRecord = state.shipments
            .filter { !it.isArchived }
            .sortedWith(
                compareByDescending<ShipmentRecord> { it.isPinned }
                    .thenBy { it.currentPhase == StandardDeliveryPhase.DELIVERED }
                    .thenByDescending { it.currentPhase == StandardDeliveryPhase.EXCEPTION || it.anomalyType != null }
                    .thenByDescending { it.currentPhase == StandardDeliveryPhase.OUT_FOR_DELIVERY }
                    .thenByDescending { maxOf(it.lastUpdatedEpochMs, it.createdAtEpochMs) }
            )
            .firstOrNull()
        val lastSyncedMs = focusRecord?.lastUpdatedEpochMs
            ?.takeIf { it > 0L }
            ?: state.shipments.maxOfOrNull { it.lastUpdatedEpochMs }
            ?: 0L

        provideContent {
            val palette = resolveWidgetPalette(state.settings)
            val syncedLabel = formatSyncedTimestamp(context, lastSyncedMs)
            val launchHomeIntent = Intent(context, MainActivity::class.java).apply {
                action = Intent.ACTION_VIEW
                data = Uri.parse("torabox://home")
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            }

            Column(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .background(palette.bgSurface)
                    .cornerRadius(22.dp)
                    .padding(14.dp)
            ) {
                if (focusRecord == null) {
                    Box(
                        modifier = GlanceModifier
                            .fillMaxSize()
                            .background(palette.cardSurface)
                            .cornerRadius(16.dp)
                            .clickable(actionStartActivity(launchHomeIntent))
                            .padding(14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = context.getString(R.string.widget_focus_empty),
                            style = TextStyle(color = palette.textSecondary, fontSize = 12.sp)
                        )
                    }
                } else {
                    val carrierShort = KoreanCarrierCatalog.findById(focusRecord.carrierId)?.shortName ?: focusRecord.carrierId
                    val detailIntent = buildShipmentIntent(context, focusRecord.id)
                    val latestEvent = focusRecord.events.firstOrNull()
                    val isErrorState = focusRecord.currentPhase == StandardDeliveryPhase.EXCEPTION ||
                        focusRecord.anomalyType != null
                    val barColor = if (isErrorState) palette.error else palette.accent

                    Row(
                        modifier = GlanceModifier
                            .fillMaxWidth()
                            .clickable(actionStartActivity(detailIntent)),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = GlanceModifier.defaultWeight()) {
                            Text(
                                text = focusRecord.displayTitle(carrierShort),
                                maxLines = 1,
                                style = TextStyle(color = palette.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                            )
                            val subText = buildString {
                                append("$carrierShort · ${focusRecord.waybillNumber}")
                                if (syncedLabel != null) append(" · $syncedLabel")
                            }
                            Text(
                                text = subText,
                                maxLines = 1,
                                style = TextStyle(color = palette.textSecondary, fontSize = 10.sp)
                            )
                        }
                        Box(
                            modifier = GlanceModifier
                                .background(palette.pillBg)
                                .cornerRadius(12.dp)
                                .clickable(actionRunCallback<RefreshWidgetAction>())
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = context.getString(R.string.widget_refresh_btn),
                                style = TextStyle(color = palette.accent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            )
                        }
                    }

                    Spacer(modifier = GlanceModifier.height(10.dp))

                    val activeStep = focusRecord.currentPhase.stepIndex.coerceIn(0, 5)
                    Row(modifier = GlanceModifier.fillMaxWidth()) {
                        for (step in 0..5) {
                            if (step > 0) Spacer(modifier = GlanceModifier.width(4.dp))
                            val filled = step <= activeStep
                            Box(
                                modifier = GlanceModifier
                                    .defaultWeight()
                                    .height(6.dp)
                                    .cornerRadius(3.dp)
                                    .background(if (filled) barColor else palette.cardSurface)
                            ) {}
                        }
                    }

                    Spacer(modifier = GlanceModifier.height(10.dp))

                    Column(
                        modifier = GlanceModifier
                            .fillMaxSize()
                            .background(palette.cardSurface)
                            .cornerRadius(14.dp)
                            .clickable(actionStartActivity(detailIntent))
                            .padding(12.dp)
                    ) {
                        Text(
                            text = buildString {
                                append(focusRecord.currentPhase.label)
                                val anomaly = focusRecord.anomalyType
                                if (anomaly != null) {
                                    append(" · ").append(anomaly.badgeText)
                                } else if (focusRecord.estimatedDeliveryLabel.isNotBlank()) {
                                    append(" · ").append(focusRecord.estimatedDeliveryLabel)
                                }
                            },
                            style = TextStyle(
                                color = if (isErrorState) palette.error else palette.accent,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        Spacer(modifier = GlanceModifier.height(4.dp))
                        Text(
                            text = latestEvent?.let { ev ->
                                listOf(ev.location, ev.description).filter { it.isNotBlank() }.joinToString(" · ").ifBlank { ev.statusName }
                            } ?: focusRecord.currentStatusLabel,
                            maxLines = 2,
                            style = TextStyle(color = palette.textPrimary, fontSize = 11.sp)
                        )
                        if (latestEvent?.displayTime?.isNotBlank() == true) {
                            Spacer(modifier = GlanceModifier.height(4.dp))
                            Text(
                                text = latestEvent.displayTime,
                                style = TextStyle(color = palette.textSecondary, fontSize = 10.sp)
                            )
                        }
                    }
                }
            }
        }
    }
}

class ToraBoxFocusWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = ToraBoxFocusWidget()
}

object ToraBoxWidgetUpdater {
    private val updateScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val jobLock = Any()
    private var pendingUpdateJob: Job? = null

    fun updateAllAsync(context: Context, debounceMs: Long = 350L) {
        val appContext = context.applicationContext
        synchronized(jobLock) {
            pendingUpdateJob?.cancel()
            pendingUpdateJob = updateScope.launch {
                delay(debounceMs)
                updateAll(appContext)
            }
        }
    }

    suspend fun updateAll(context: Context) {
        val appContext = context.applicationContext
        runCatching {
            val manager = GlanceAppWidgetManager(appContext)
            manager.getGlanceIds(ToraBoxGlanceWidget::class.java).forEach { id ->
                ToraBoxGlanceWidget().update(appContext, id)
            }
            manager.getGlanceIds(ToraBoxCompactWidget::class.java).forEach { id ->
                ToraBoxCompactWidget().update(appContext, id)
            }
            manager.getGlanceIds(ToraBoxFocusWidget::class.java).forEach { id ->
                ToraBoxFocusWidget().update(appContext, id)
            }
        }
    }
}
