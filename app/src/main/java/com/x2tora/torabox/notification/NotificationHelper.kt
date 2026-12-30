package com.x2tora.torabox.notification

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.x2tora.torabox.MainActivity
import com.x2tora.torabox.R
import com.x2tora.torabox.model.AppSettings
import com.x2tora.torabox.model.DeliveryAnomalyType
import com.x2tora.torabox.model.PendingCaptureItem
import com.x2tora.torabox.model.StandardDeliveryPhase
import java.util.Calendar

data class PhaseChangeNotice(
    val shipmentId: String,
    val title: String,
    val carrierShortName: String,
    val previousPhase: StandardDeliveryPhase,
    val newPhase: StandardDeliveryPhase,
    val statusLabel: String,
    val location: String
)

object NotificationHelper {
    const val CHANNEL_ID = "torabox_tracking_updates"
    const val EXTRA_SHIPMENT_ID = "extra_shipment_id"
    private const val PREFS_NOTIF_DEDUPE = "torabox_notification_dedupe"
    private const val KEY_DELIVERED_NOTIFIED_IDS = "delivered_notified_ids"
    private const val MAX_DELIVERED_DEDUPE_IDS = 300
    private const val PENDING_CAPTURE_NOTIFICATION_ID = 49_001

    internal fun pendingIntentRequestCode(shipmentId: String, actionTag: String): Int {
        var hash = 17
        hash = 31 * hash + shipmentId.hashCode()
        hash = 31 * hash + actionTag.hashCode()
        return hash and 0x7FFF_FFFF
    }

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            "배송 상태 알림",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "택배 배송 단계가 변경될 때 알림을 보냅니다"
        }
        manager.createNotificationChannel(channel)
    }

    fun hasNotificationPermission(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun isInQuietHours(
        settings: AppSettings,
        hourOfDay: Int = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    ): Boolean {
        if (!settings.quietHoursEnabled) return false
        val start = settings.quietHoursStartHour.coerceIn(0, 23)
        val end = settings.quietHoursEndHour.coerceIn(0, 23)
        return if (start <= end) {
            hourOfDay in start until end
        } else {
            hourOfDay >= start || hourOfDay < end
        }
    }

    fun shouldNotifyPhase(settings: AppSettings, phase: StandardDeliveryPhase): Boolean =
        phase in settings.notifyPhases

    fun notifyPhaseChanges(
        context: Context,
        changes: List<PhaseChangeNotice>,
        settings: AppSettings = AppSettings()
    ) {
        if (changes.isEmpty() || !hasNotificationPermission(context)) return
        if (isInQuietHours(settings)) return
        val filtered = changes.filter { shouldNotifyPhase(settings, it.newPhase) }
        if (filtered.isEmpty()) return

        ensureChannel(context)
        val manager = NotificationManagerCompat.from(context)
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NOTIF_DEDUPE, Context.MODE_PRIVATE)
        val deliveredIds = prefs.getStringSet(KEY_DELIVERED_NOTIFIED_IDS, emptySet()).orEmpty().toMutableSet()
        var dedupeChanged = false

        filtered.take(5).forEach { notice ->
            if (notice.newPhase == StandardDeliveryPhase.DELIVERED) {
                if (notice.shipmentId in deliveredIds) return@forEach
            } else if (deliveredIds.remove(notice.shipmentId)) {
                dedupeChanged = true
            }

            val reqCode = pendingIntentRequestCode(notice.shipmentId, "phase")
            val launchIntent = Intent(context, MainActivity::class.java).apply {
                action = Intent.ACTION_VIEW
                data = Uri.parse("torabox://shipment/${notice.shipmentId}?action=phase")
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra(EXTRA_SHIPMENT_ID, notice.shipmentId)
            }
            val pendingIntent = PendingIntent.getActivity(
                context,
                reqCode,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val contentText = buildString {
                append("${notice.carrierShortName} · ${notice.statusLabel.ifBlank { notice.newPhase.label }}")
                if (notice.location.isNotBlank()) {
                    append(" (${notice.location})")
                }
            }

            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_stat_torabox)
                .setContentTitle("${notice.title} · ${notice.newPhase.label}")
                .setContentText(contentText)
                .setStyle(NotificationCompat.BigTextStyle().bigText(contentText))
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setAutoCancel(true)
                .setContentIntent(pendingIntent)
                .build()

            val posted = runCatching {
                manager.notify(reqCode, notification)
            }.isSuccess

            if (posted && notice.newPhase == StandardDeliveryPhase.DELIVERED) {
                if (deliveredIds.size >= MAX_DELIVERED_DEDUPE_IDS) {
                    val iter = deliveredIds.iterator()
                    if (iter.hasNext()) {
                        iter.next()
                        iter.remove()
                    }
                }
                deliveredIds.add(notice.shipmentId)
                dedupeChanged = true
            }
        }

        if (dedupeChanged) {
            prefs.edit().putStringSet(KEY_DELIVERED_NOTIFIED_IDS, HashSet(deliveredIds)).apply()
        }
    }

    fun notifyAnomaly(
        context: Context,
        shipmentId: String,
        title: String,
        anomaly: DeliveryAnomalyType,
        settings: AppSettings
    ) {
        if (!settings.notifyAnomalies || !hasNotificationPermission(context) || isInQuietHours(settings)) return
        ensureChannel(context)
        val reqCode = pendingIntentRequestCode(shipmentId, "anomaly")
        val launchIntent = Intent(context, MainActivity::class.java).apply {
            action = Intent.ACTION_VIEW
            data = Uri.parse("torabox://shipment/$shipmentId?action=anomaly")
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_SHIPMENT_ID, shipmentId)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            reqCode,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_torabox)
            .setContentTitle("$title · ${anomaly.badgeText}")
            .setContentText("${anomaly.label} 상태가 감지되었습니다. 상세 내역을 확인하세요.")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()
        runCatching {
            NotificationManagerCompat.from(context).notify(reqCode, notification)
        }
    }

    fun notifyPendingCapture(
        context: Context,
        item: PendingCaptureItem,
        totalPendingCount: Int,
        settings: AppSettings
    ) {
        if (!hasNotificationPermission(context) || isInQuietHours(settings)) return
        ensureChannel(context)
        val reqCode = pendingIntentRequestCode(item.id, "pending_capture")
        val launchIntent = Intent(context, MainActivity::class.java).apply {
            action = Intent.ACTION_VIEW
            data = Uri.parse("torabox://home?pending=${item.id}")
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            reqCode,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val summary = listOf(item.sourceAppLabel, item.itemNameHint, item.waybillNumber)
            .filter { it.isNotBlank() }
            .joinToString(" · ")
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_torabox)
            .setContentTitle(context.getString(R.string.notif_pending_capture_title, totalPendingCount.coerceAtLeast(1)))
            .setContentText(summary)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setOnlyAlertOnce(false)
            .setContentIntent(pendingIntent)
            .build()
        runCatching {
            NotificationManagerCompat.from(context).notify(PENDING_CAPTURE_NOTIFICATION_ID, notification)
        }
    }

    fun cancelPendingCaptureNotification(context: Context) {
        runCatching {
            NotificationManagerCompat.from(context).cancel(PENDING_CAPTURE_NOTIFICATION_ID)
        }
    }
}
