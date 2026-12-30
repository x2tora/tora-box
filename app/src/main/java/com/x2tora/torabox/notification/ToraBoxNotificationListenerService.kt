package com.x2tora.torabox.notification

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.core.app.NotificationCompat
import com.x2tora.torabox.data.ToraBoxRepository
import com.x2tora.torabox.domain.KoreanCarrierCatalog
import com.x2tora.torabox.domain.NotificationMessageParser
import com.x2tora.torabox.domain.WaybillDetector
import com.x2tora.torabox.model.PendingCaptureItem
import com.x2tora.torabox.model.ShipmentRecord
import com.x2tora.torabox.widget.ToraBoxWidgetUpdater
import com.x2tora.torabox.worker.ShipmentSyncScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

/**
 * Opt-in NotificationListenerService that passively extracts parcel waybills
 * from KakaoTalk, SMS, and shopping app notifications on-device.
 */
class ToraBoxNotificationListenerService : NotificationListenerService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val recentHashes = ConcurrentHashMap<Int, Long>()

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        val notification = sbn?.notification ?: return
        val pkg = sbn.packageName ?: return
        if (pkg == packageName) return

        // Fast-path settings gate before regex parsing or opening SQLite
        if (!shouldInspectPackage(applicationContext, pkg)) return

        val extras = notification.extras ?: return
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val messageParts = buildList {
            val messagingStyle = runCatching {
                NotificationCompat.MessagingStyle.extractMessagingStyleFromNotification(notification)
            }.getOrNull()
            messagingStyle?.messages?.forEach { msg ->
                val msgText = msg.text?.toString().orEmpty().trim()
                if (msgText.isNotEmpty()) add(msgText)
            }
            extras.getCharSequenceArray(Notification.EXTRA_TEXT_LINES)?.forEach { line ->
                val lineText = line?.toString().orEmpty().trim()
                if (lineText.isNotEmpty()) add(lineText)
            }
            extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()?.trim()
                ?.takeIf { it.isNotEmpty() }?.let(::add)
            extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim()
                ?.takeIf { it.isNotEmpty() }?.let(::add)
        }.distinct()
        val text = messageParts.joinToString("\n")
        if (text.isBlank()) return

        val keyHash = "$pkg|$title|$text".hashCode()
        val now = System.currentTimeMillis()
        pruneRecentHashes(now)
        val prevSeen = recentHashes[keyHash]
        if (prevSeen != null && (now - prevSeen) < DEDUPE_WINDOW_MS) return
        recentHashes[keyHash] = now

        val parsed = messageParts.asReversed()
            .firstNotNullOfOrNull { NotificationMessageParser.parse(pkg, title, it) }
            ?: NotificationMessageParser.parse(pkg, title, text)
            ?: return

        scope.launch {
            val repo = ToraBoxRepository(applicationContext)
            var shouldTriggerSync = false
            var shouldUpdateWidget = false
            var pendingToNotify: PendingCaptureItem? = null
            var totalPendingCount = 0
            val cleanWaybill = WaybillDetector.normalizeWaybill(parsed.notice.waybillNumber)

            val updatedState = repo.transact { state ->
                val settings = state.settings
                if (!settings.autoCaptureNotificationsEnabled) return@transact state
                if (pkg !in settings.autoCaptureAllowedPackages) return@transact state

                val alreadyExists = state.shipments.any { it.waybillNumber == cleanWaybill }
                if (alreadyExists) {
                    shouldTriggerSync = true
                    return@transact state
                }

                if (settings.autoCaptureRegisterImmediately) {
                    val guessedCarrierId = parsed.notice.carrierHintId
                        ?.takeIf { KoreanCarrierCatalog.findById(it) != null }
                        ?: WaybillDetector.recommendCarriers(cleanWaybill).firstOrNull()?.carrier?.id
                        ?: "kr.cjlogistics"
                    val carrier = KoreanCarrierCatalog.findById(guessedCarrierId)
                    val newRecord = ShipmentRecord(
                        id = UUID.randomUUID().toString(),
                        waybillNumber = cleanWaybill,
                        carrierId = guessedCarrierId,
                        itemName = parsed.notice.itemNameHint,
                        senderName = parsed.notice.senderNameHint,
                        groupTag = if (carrier?.category?.name == "INTERNATIONAL") "직구" else "자동수집",
                        iconKey = carrier?.iconKey ?: "box",
                        colorHex = carrier?.accentColorHex ?: 0xFF3482FF,
                        createdAtEpochMs = now,
                        lastUpdatedEpochMs = now,
                        lastSyncSource = "${parsed.sourceAppLabel} 자동수집"
                    )
                    shouldUpdateWidget = true
                    shouldTriggerSync = true
                    state.copy(
                        shipments = listOf(newRecord) + state.shipments,
                        pendingCaptures = state.pendingCaptures.filterNot { it.waybillNumber == cleanWaybill }
                    )
                } else {
                    if (state.pendingCaptures.any { it.waybillNumber == cleanWaybill }) return@transact state
                    val pending = PendingCaptureItem(
                        id = UUID.randomUUID().toString(),
                        waybillNumber = cleanWaybill,
                        carrierHintId = parsed.notice.carrierHintId?.takeIf { KoreanCarrierCatalog.findById(it) != null },
                        itemNameHint = parsed.notice.itemNameHint,
                        senderNameHint = parsed.notice.senderNameHint,
                        sourceAppLabel = parsed.sourceAppLabel,
                        capturedAtEpochMs = now
                    )
                    val nextPending = listOf(pending) + state.pendingCaptures.take(19)
                    pendingToNotify = pending
                    totalPendingCount = nextPending.size
                    state.copy(pendingCaptures = nextPending)
                }
            }

            pendingToNotify?.let { pending ->
                NotificationHelper.notifyPendingCapture(
                    context = applicationContext,
                    item = pending,
                    totalPendingCount = totalPendingCount,
                    settings = updatedState.settings
                )
            }
            if (shouldUpdateWidget) {
                ToraBoxWidgetUpdater.updateAll(applicationContext)
            }
            if (shouldTriggerSync) {
                ShipmentSyncScheduler.triggerImmediateSync(applicationContext)
            }
        }
    }

    private fun pruneRecentHashes(nowMs: Long) {
        if (recentHashes.size < 32) return
        val iterator = recentHashes.entries.iterator()
        while (iterator.hasNext()) {
            val entry = iterator.next()
            if ((nowMs - entry.value) >= DEDUPE_WINDOW_MS) {
                iterator.remove()
            }
        }
        if (recentHashes.size > MAX_RECENT_HASHES) {
            recentHashes.clear()
        }
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val DEDUPE_WINDOW_MS = 300_000L
        private const val MAX_RECENT_HASHES = 200
        private const val PREFS_CAPTURE_GATE = "torabox_capture_gate"
        private const val KEY_GATE_INITIALIZED = "initialized"
        private const val KEY_GATE_ENABLED = "enabled"
        private const val KEY_GATE_PACKAGES = "allowed_packages"

        fun updateCaptureGate(context: Context, enabled: Boolean, allowedPackages: Set<String>) {
            runCatching {
                context.applicationContext
                    .getSharedPreferences(PREFS_CAPTURE_GATE, Context.MODE_PRIVATE)
                    .edit()
                    .putBoolean(KEY_GATE_INITIALIZED, true)
                    .putBoolean(KEY_GATE_ENABLED, enabled)
                    .putStringSet(KEY_GATE_PACKAGES, HashSet(allowedPackages))
                    .apply()
            }
        }

        internal fun shouldInspectPackage(context: Context, pkg: String): Boolean {
            val prefs = context.applicationContext
                .getSharedPreferences(PREFS_CAPTURE_GATE, Context.MODE_PRIVATE)
            if (!prefs.getBoolean(KEY_GATE_INITIALIZED, false)) return true
            if (!prefs.getBoolean(KEY_GATE_ENABLED, false)) return false
            val allowed = prefs.getStringSet(KEY_GATE_PACKAGES, emptySet()).orEmpty()
            return pkg in allowed
        }

        fun isEnabled(context: Context): Boolean {
            val enabledListeners = Settings.Secure.getString(
                context.contentResolver,
                "enabled_notification_listeners"
            ).orEmpty()
            val flatName = ComponentName(context, ToraBoxNotificationListenerService::class.java).flattenToString()
            return enabledListeners.split(':').any { it.equals(flatName, ignoreCase = true) }
        }

        fun openSettings(context: Context) {
            val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }
}
