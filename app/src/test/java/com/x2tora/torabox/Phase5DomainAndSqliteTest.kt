package com.x2tora.torabox

import android.app.Notification
import android.content.Context
import androidx.core.app.NotificationCompat
import androidx.core.app.Person
import com.x2tora.torabox.data.AutoBackupManager
import com.x2tora.torabox.data.LocalSnapshotBackupManager
import com.x2tora.torabox.data.ToraBoxRepository
import com.x2tora.torabox.data.ToraBoxSqliteStore
import com.x2tora.torabox.domain.KoreanCarrierCatalog
import com.x2tora.torabox.domain.NotificationMessageParser
import com.x2tora.torabox.domain.WaybillDetector
import com.x2tora.torabox.domain.tracking.CarrierTrackerRegistry
import com.x2tora.torabox.model.AppSettings
import com.x2tora.torabox.model.PendingCaptureItem
import com.x2tora.torabox.model.ShipmentRecord
import com.x2tora.torabox.model.StandardDeliveryPhase
import com.x2tora.torabox.model.ToraBoxDataState
import com.x2tora.torabox.notification.ToraBoxNotificationListenerService
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.File
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class Phase5DomainAndSqliteTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private lateinit var context: Context
    private val json = Json {
        prettyPrint = false
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    @Before
    fun setUp() {
        context = RuntimeEnvironment.getApplication()
        resetSqliteSingleton()
        context.deleteDatabase("torabox.db")
        File(context.filesDir, "torabox_data_emergency.json").delete()
        File(context.filesDir, "torabox_data.json").delete()
    }

    @After
    fun tearDown() {
        resetSqliteSingleton()
    }

    private fun resetSqliteSingleton() {
        val field = ToraBoxSqliteStore::class.java.getDeclaredField("instance")
        field.isAccessible = true
        val existing = field.get(null) as? ToraBoxSqliteStore
        field.set(null, null)
        existing?.close()
    }

    @Test
    fun sqliteStore_enablesWalModeAndSupportsIncrementalDiffUpsertAndDelete() {
        val store = ToraBoxSqliteStore.getInstance(context, json)
        assertFalse(store.isInitialized())

        val db = store.writableDatabase
        db.rawQuery("PRAGMA journal_mode", null).use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("wal", cursor.getString(0).lowercase(Locale.US))
        }
        db.beginTransaction()
        try {
            db.rawQuery("PRAGMA busy_timeout", null).use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals(5000, cursor.getInt(0))
            }
        } finally {
            db.endTransaction()
        }

        val s1 = sampleShipment(id = "s1", waybill = "566820864724", itemName = "정수기 필터")
        val s2 = sampleShipment(id = "s2", waybill = "6091234567890", carrierId = "kr.epost", itemName = "키보드")
        val s3 = sampleShipment(id = "s3", waybill = "390481920144", carrierId = "kr.cvsnet", itemName = "도서")
        val initial = ToraBoxDataState(
            shipments = listOf(s1, s2, s3),
            recentSearches = listOf("정수기"),
            pendingCaptures = listOf(
                PendingCaptureItem(
                    id = "p1",
                    waybillNumber = "401234567890",
                    carrierHintId = "kr.hanjin",
                    sourceAppLabel = "카카오톡",
                    capturedAtEpochMs = 1_000L
                )
            ),
            settings = AppSettings(doorLockHint = "#1234*")
        )
        store.writeState(initial)
        assertTrue(store.isInitialized())
        assertEquals(initial, store.readState())

        // Incremental writeStateDiff: reorder s3 to index 0, add s4, update s1, delete s2, update meta
        val s1Updated = s1.copy(itemName = "정수기 필터 (2개입)", isPinned = true)
        val s4 = sampleShipment(id = "s4", waybill = "90123456789", carrierId = "kr.logen", itemName = "마우스")
        val next = initial.copy(
            shipments = listOf(s3, s4, s1Updated),
            recentSearches = listOf("마우스", "정수기"),
            pendingCaptures = emptyList(),
            settings = initial.settings.copy(doorLockHint = "#5678*")
        )
        store.writeStateDiff(initial, next)
        assertEquals(next, store.readState())
        assertEquals(listOf("s3", "s4", "s1"), store.readState().shipments.map { it.id })

        // Direct row upsert & delete
        val s5 = sampleShipment(id = "s5", waybill = "10123456789012", carrierId = "kr.coupangls", itemName = "케이블")
        store.upsertShipmentRow(s5, sortOrder = 3)
        assertEquals(4, store.readState().shipments.size)
        assertEquals("s5", store.readState().shipments.last().id)

        store.deleteShipmentRow("s4")
        assertEquals(listOf("s3", "s1", "s5"), store.readState().shipments.map { it.id })
    }

    @Test
    fun localSnapshotBackupManager_writesAtomicallyAndInvalidatesCache() {
        val dir = tempFolder.newFolder("snapshots_phase5")
        val manager = LocalSnapshotBackupManager(dir, maxSnapshots = 2)
        val baseTime = 1_798_000_000_000L

        val emptyState = ToraBoxDataState()
        assertNull(manager.saveSnapshotIfDue(emptyState, nowEpochMs = baseTime))

        val s1 = sampleShipment(id = "s1", waybill = "566820864724", itemName = "모니터")
        val state1 = ToraBoxDataState(
            shipments = listOf(s1),
            settings = AppSettings(
                sweetTrackerApiKey = "SECRET_KEY",
                personalCustomsCode = "P123456789012"
            )
        )

        val snap1 = manager.createSnapshot(state1, nowEpochMs = baseTime)
        assertNotNull(snap1)
        assertTrue(dir.listFiles().orEmpty().none { it.name.endsWith(".tmp") })

        val cachedFirst = manager.listSnapshots()
        assertEquals(1, cachedFirst.size)
        assertEquals(snap1!!.fileName, cachedFirst.first().fileName)

        // Creating a second snapshot invalidates cache immediately
        val state2 = state1.copy(shipments = listOf(s1, sampleShipment(id = "s2", waybill = "90123456789", carrierId = "kr.logen")))
        val snap2 = manager.createSnapshot(state2, nowEpochMs = baseTime + 5_000L)
        assertNotNull(snap2)
        val afterSecond = manager.listSnapshots()
        assertEquals(2, afterSecond.size)
        assertEquals(2, afterSecond.first().shipmentCount)
        assertEquals(snap2!!.fileName, afterSecond.first().fileName)

        // Third snapshot prunes oldest down to maxSnapshots=2 and leaves no .tmp artifacts
        val snap3 = manager.createSnapshot(state2, nowEpochMs = baseTime + 10_000L)
        assertNotNull(snap3)
        assertTrue(dir.listFiles().orEmpty().none { it.name.endsWith(".tmp") })
        val afterPrune = manager.listSnapshots()
        assertEquals(2, afterPrune.size)
        assertFalse(afterPrune.any { it.fileName == snap1.fileName })

        // Deleting a snapshot invalidates cache and rejects traversal
        assertFalse(manager.deleteSnapshot("../torabox.db"))
        assertTrue(manager.deleteSnapshot(snap3!!.fileName))
        val afterDelete = manager.listSnapshots()
        assertEquals(1, afterDelete.size)
        assertEquals(snap2.fileName, afterDelete.first().fileName)

        // Secrets must be stripped inside written snapshot
        val restored = manager.readSnapshot(snap2.fileName).getOrThrow()
        assertEquals("", restored.settings.sweetTrackerApiKey)
        assertEquals("", restored.settings.personalCustomsCode)
    }

    @Test
    fun repository_reconcilesNewerEmergencyJsonAndStripsSecretsFromSqlite() {
        val repo = ToraBoxRepository(context)
        val initial = ToraBoxDataState(
            shipments = listOf(sampleShipment(id = "s1", waybill = "566820864724", itemName = "원본")),
            settings = AppSettings(
                sweetTrackerApiKey = "SECRET_API",
                personalCustomsCode = "P123456789012",
                autoLocalBackupEnabled = false
            )
        )
        repo.save(initial)

        // Verify secrets are never persisted in plaintext SQLite
        val rawSqlite = ToraBoxSqliteStore.getInstance(context, json).readState()
        assertEquals("", rawSqlite.settings.sweetTrackerApiKey)
        assertEquals("", rawSqlite.settings.personalCustomsCode)

        val dbFile = context.getDatabasePath("torabox.db")
        val walFile = File(dbFile.path + "-wal")
        val dbLastModified = maxOf(dbFile.lastModified(), walFile.lastModified())

        val emergencyFile = File(context.filesDir, "torabox_data_emergency.json")
        val emergencyState = ToraBoxDataState(
            shipments = listOf(
                sampleShipment(id = "s1", waybill = "566820864724", itemName = "복구된 원본"),
                sampleShipment(id = "s2", waybill = "6091234567890", carrierId = "kr.epost", itemName = "비상 추가")
            ),
            settings = AppSettings(autoLocalBackupEnabled = false)
        )
        emergencyFile.writeText(json.encodeToString(emergencyState), Charsets.UTF_8)
        emergencyFile.setLastModified(dbLastModified + 5_000L)

        // Newer emergency JSON wins, persists into SQLite, and removes emergency file
        val reconciled = repo.load()
        assertEquals(2, reconciled.shipments.size)
        assertEquals("복구된 원본", reconciled.shipments.first().itemName)
        assertFalse(emergencyFile.exists())
        assertEquals(2, ToraBoxSqliteStore.getInstance(context, json).readState().shipments.size)

        // Stale emergency JSON older than DB is ignored in favor of SQLite
        val staleState = ToraBoxDataState(
            shipments = listOf(sampleShipment(id = "stale", waybill = "111111111111", itemName = "오래된 상태"))
        )
        emergencyFile.writeText(json.encodeToString(staleState), Charsets.UTF_8)
        emergencyFile.setLastModified((dbLastModified - 10_000L).coerceAtLeast(1_000L))
        val loadedFromDb = repo.load()
        assertEquals(2, loadedFromDb.shipments.size)

        // Transact updates atomically
        val transacted = repo.transact { prev ->
            prev.copy(recentSearches = listOf("택배조회"))
        }
        assertEquals(listOf("택배조회"), transacted.recentSearches)
        assertEquals(listOf("택배조회"), repo.load().recentSearches)

        // Export strips secrets by default and keeps them only when explicitly requested
        val safeExport = repo.exportJson(initial, includeSecrets = false)
        assertFalse(safeExport.contains("SECRET_API"))
        assertFalse(safeExport.contains("P123456789012"))
        val fullExport = repo.exportJson(initial, includeSecrets = true)
        assertTrue(fullExport.contains("SECRET_API"))
        assertTrue(repo.parseBackupJson(fullExport).isSuccess)
        assertTrue(repo.parseBackupJson("not-json").isFailure)
    }

    @Test
    fun carrierCatalog_inferPhasePriorityAnd27DirectQueryParity() {
        // EXCEPTION has highest priority over DELIVERED / OUT_FOR_DELIVERY keywords
        assertEquals(StandardDeliveryPhase.EXCEPTION, KoreanCarrierCatalog.inferPhaseFromText("배달완료 후 반송"))
        assertEquals(StandardDeliveryPhase.EXCEPTION, KoreanCarrierCatalog.inferPhaseFromText("배송완료 취소"))
        assertEquals(StandardDeliveryPhase.EXCEPTION, KoreanCarrierCatalog.inferPhaseFromText("배달출발 지연"))
        assertEquals(StandardDeliveryPhase.EXCEPTION, KoreanCarrierCatalog.inferPhaseFromText("미배달 수취인 부재"))
        assertEquals(StandardDeliveryPhase.EXCEPTION, KoreanCarrierCatalog.inferPhaseFromText("오배송 확인중"))

        // Non-delivery completions must never be classified as DELIVERED
        listOf(
            "집하완료", "픽업완료", "접수완료", "입고완료", "지점 입고완료",
            "도착완료", "대리점 도착완료", "통관완료", "출고완료", "분류완료", "반송완료"
        ).forEach { status ->
            val phase = KoreanCarrierCatalog.inferPhaseFromText(status)
            assertTrue("Expected '$status' != DELIVERED", phase != StandardDeliveryPhase.DELIVERED)
        }
        assertEquals(StandardDeliveryPhase.ARRIVED_AT_BRANCH, KoreanCarrierCatalog.inferPhaseFromText("대리점 도착완료"))
        assertEquals(StandardDeliveryPhase.IN_TRANSIT, KoreanCarrierCatalog.inferPhaseFromText("허브 입고완료"))
        assertEquals(StandardDeliveryPhase.OUT_FOR_DELIVERY, KoreanCarrierCatalog.inferPhaseFromText("배달준비"))

        // True delivery completions map to DELIVERED
        listOf("배달완료", "배송완료", "전달완료", "수령완료", "수취완료", "고객전달", "인수확인").forEach { status ->
            assertEquals("Expected '$status' == DELIVERED", StandardDeliveryPhase.DELIVERED, KoreanCarrierCatalog.inferPhaseFromText(status))
        }

        // Exact 27/27 directQuery parity with CarrierTrackerRegistry
        val catalogDirectIds = KoreanCarrierCatalog.allCarriers
            .filter { it.supportsDirectQuery }
            .map { it.id }
            .toSet()
        val registryIds = CarrierTrackerRegistry.registeredCarrierIds
        assertEquals(27, catalogDirectIds.size)
        assertEquals(27, registryIds.size)
        assertEquals(catalogDirectIds, registryIds)
    }

    @Test
    fun waybillDetectorAndNotificationStyles_filterNoiseAndExtractMessagingAndInboxLines() {
        val noiseSamples = listOf(
            "0502-1234-5678",
            "0504-123-4567",
            "050512345678",
            "0507-9999-8888",
            "050812345678",
            "202612301530",
            "20261230153045",
            "02-1234-5678",
            "031-123-4567",
            "051-1234-5678",
            "0641234567",
            "070-1234-5678",
            "010-1234-5678",
            "1588-1255"
        )
        noiseSamples.forEach { token ->
            val parsed = WaybillDetector.parseNotificationText("안내 번호 $token")
            assertEquals("Expected noise '$token' to be rejected", "", parsed.waybillNumber)
        }

        // Real waybill survives alongside 0507 safe number, regional phone, and timestamp
        val mixedText = """
            [CJ대한통운] 발송 안내 20261230153045
            기사 안심번호: 0507-1234-5678 / 고객센터 031-123-4567
            운송장번호: 5668-2086-4724
            상품명: 무선 충전기
        """.trimIndent()
        val mixedParsed = WaybillDetector.parseNotificationText(mixedText)
        assertEquals("566820864724", mixedParsed.waybillNumber)
        assertEquals("kr.cjlogistics", mixedParsed.carrierHintId)
        assertEquals("무선 충전기", mixedParsed.itemNameHint)

        // MessagingStyle extraction matching ToraBoxNotificationListenerService
        val sender = Person.Builder().setName("CJ대한통운").build()
        val msgNotification = NotificationCompat.Builder(context, "test_channel")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("카카오톡")
            .setStyle(
                NotificationCompat.MessagingStyle(sender)
                    .addMessage("주문 확인 감사합니다", 1_000L, sender)
                    .addMessage("[CJ대한통운] 운송장번호: 5668-2086-4724 상품명: Mechanical Keyboard", 2_000L, sender)
            )
            .build()
        val extractedStyle = NotificationCompat.MessagingStyle.extractMessagingStyleFromNotification(msgNotification)
        assertNotNull(extractedStyle)
        val msgParts = extractedStyle!!.messages.mapNotNull { it.text?.toString()?.trim()?.takeIf(String::isNotEmpty) }
        val msgParsed = msgParts.asReversed().firstNotNullOfOrNull {
            NotificationMessageParser.parse("com.kakao.talk", "카카오톡", it)
        }
        assertNotNull(msgParsed)
        assertEquals("566820864724", msgParsed!!.notice.waybillNumber)
        assertEquals("kr.cjlogistics", msgParsed.notice.carrierHintId)

        // InboxStyle lines extraction matching ToraBoxNotificationListenerService
        val inboxNotification = NotificationCompat.Builder(context, "test_channel")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("알림 요약")
            .setStyle(
                NotificationCompat.InboxStyle()
                    .addLine("카드승인 12,000원 일시불")
                    .addLine("[한진택배] 상품이 출고되었습니다. 송장번호: 401234567890")
            )
            .build()
        val inboxLines = inboxNotification.extras
            .getCharSequenceArray(Notification.EXTRA_TEXT_LINES)
            ?.map { it.toString().trim() }
            .orEmpty()
        val inboxParsed = inboxLines.asReversed().firstNotNullOfOrNull {
            NotificationMessageParser.parse("com.google.android.apps.messaging", "알림 요약", it)
        }
        assertNotNull(inboxParsed)
        assertEquals("401234567890", inboxParsed!!.notice.waybillNumber)
        assertEquals("kr.hanjin", inboxParsed.notice.carrierHintId)

        // Fast-path notification capture gate
        ToraBoxNotificationListenerService.updateCaptureGate(
            context = context,
            enabled = false,
            allowedPackages = setOf("com.kakao.talk")
        )
        assertFalse(ToraBoxNotificationListenerService.shouldInspectPackage(context, "com.kakao.talk"))
        ToraBoxNotificationListenerService.updateCaptureGate(
            context = context,
            enabled = true,
            allowedPackages = setOf("com.kakao.talk")
        )
        assertTrue(ToraBoxNotificationListenerService.shouldInspectPackage(context, "com.kakao.talk"))
        assertFalse(ToraBoxNotificationListenerService.shouldInspectPackage(context, "com.example.unknown"))
    }

    @Test
    fun autoBackupManager_diffMergeSecretPreservationAndPcccValidation() {
        val currentS1 = sampleShipment(
            id = "cur-1",
            waybill = "566820864724",
            itemName = "정수기 필터",
            memo = "현관 앞",
            isPinned = true,
            lastUpdatedEpochMs = 2_000L,
            photoUris = listOf("content://p1", "content://p2", "content://p3")
        )
        val currentS2 = sampleShipment(
            id = "cur-2",
            waybill = "6091234567890",
            carrierId = "kr.epost",
            itemName = "키보드",
            lastUpdatedEpochMs = 1_000L
        )
        val current = ToraBoxDataState(
            shipments = listOf(currentS1, currentS2),
            recentSearches = listOf("최근1", "공통"),
            pendingCaptures = listOf(
                PendingCaptureItem(id = "p-old", waybillNumber = "401234567890", capturedAtEpochMs = 100L)
            ),
            settings = AppSettings(
                sweetTrackerApiKey = "LOCAL_API_KEY",
                personalCustomsCode = "P123456789012",
                autoBackupTreeUri = "content://tree/local",
                lastAutoBackupMillis = 1234L
            )
        )

        // Incoming differs only in Keystore secrets / device SAF metadata -> settingsChanged must be false
        val incomingMatchByWaybill = currentS1.copy(
            id = "other-id",
            waybillNumber = "5668-2086-4724",
            memo = "",
            isPinned = false,
            lastUpdatedEpochMs = 3_000L,
            photoUris = listOf("content://p2", "content://p4", "content://p5", "content://p6")
        )
        val incomingAdded = sampleShipment(id = "inc-3", waybill = "90123456789", carrierId = "kr.logen", itemName = "책")
        val incoming = ToraBoxDataState(
            shipments = listOf(incomingMatchByWaybill, incomingAdded),
            recentSearches = listOf("공통", "백업1"),
            pendingCaptures = listOf(
                PendingCaptureItem(id = "p-new", waybillNumber = "4012-3456-7890", capturedAtEpochMs = 500L)
            ),
            settings = AppSettings(
                sweetTrackerApiKey = "OTHER_API_KEY",
                personalCustomsCode = "P999999999999",
                autoBackupTreeUri = "content://tree/other",
                lastAutoBackupMillis = 9999L
            )
        )

        val sanitized = AutoBackupManager.sanitizeForBackup(current)
        assertEquals("", sanitized.settings.sweetTrackerApiKey)
        assertEquals("", sanitized.settings.personalCustomsCode)

        val diff = AutoBackupManager.computeBackupDiff(current, incoming)
        assertEquals(1, diff.added)
        assertEquals(1, diff.updated)
        assertEquals(0, diff.unchanged)
        assertEquals(1, diff.removedOnOverwrite)
        assertFalse(diff.settingsChanged)

        val diffWithSettings = AutoBackupManager.computeBackupDiff(
            current,
            incoming.copy(settings = incoming.settings.copy(amoledBlackEnabled = true))
        )
        assertTrue(diffWithSettings.settingsChanged)

        val merged = AutoBackupManager.mergeBackupStates(current, incoming)
        assertEquals(3, merged.shipments.size)
        val mergedS1 = merged.shipments.first { it.id == "cur-1" }
        assertEquals("현관 앞", mergedS1.memo)
        assertTrue(mergedS1.isPinned)
        assertEquals(listOf("content://p1", "content://p2", "content://p3", "content://p4", "content://p5"), mergedS1.photoUris)
        assertEquals("p-new", merged.pendingCaptures.single().id)
        assertEquals(listOf("공통", "백업1", "최근1"), merged.recentSearches)
        // Device Keystore secrets preserved intact
        assertEquals("LOCAL_API_KEY", merged.settings.sweetTrackerApiKey)
        assertEquals("P123456789012", merged.settings.personalCustomsCode)

        // PCCC validation contract matching SettingsDialogs.PCCC_REGEX (^P\d{12}$)
        val pcccRegex = Regex("^P\\d{12}$")
        assertTrue(pcccRegex.matches("P123456789012"))
        assertTrue(pcccRegex.matches(" p123456789012 ".trim().uppercase(Locale.US)))
        listOf("P12345678901", "P1234567890123", "A123456789012", "P12345678901A", "1234567890123", "P1234 5678901").forEach { invalid ->
            assertFalse("Expected invalid PCCC '$invalid' to fail", pcccRegex.matches(invalid))
        }
    }

    private fun sampleShipment(
        id: String,
        waybill: String,
        carrierId: String = "kr.cjlogistics",
        itemName: String = "테스트 물품",
        memo: String = "",
        isPinned: Boolean = false,
        lastUpdatedEpochMs: Long = 1_000L,
        photoUris: List<String> = emptyList()
    ) = ShipmentRecord(
        id = id,
        waybillNumber = waybill,
        carrierId = carrierId,
        itemName = itemName,
        memo = memo,
        isPinned = isPinned,
        createdAtEpochMs = 1_000L,
        lastUpdatedEpochMs = lastUpdatedEpochMs,
        photoUris = photoUris
    )
}
