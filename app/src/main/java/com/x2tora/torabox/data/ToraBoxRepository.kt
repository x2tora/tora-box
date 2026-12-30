package com.x2tora.torabox.data

import android.content.Context
import com.x2tora.torabox.domain.KoreanCarrierCatalog
import com.x2tora.torabox.model.AppSettings
import com.x2tora.torabox.model.ShipmentRecord
import com.x2tora.torabox.model.StandardDeliveryPhase
import com.x2tora.torabox.model.ToraBoxDataState
import com.x2tora.torabox.model.TrackingEvent
import com.x2tora.torabox.notification.ToraBoxNotificationListenerService
import com.x2tora.torabox.security.SecureVault
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.util.UUID
import java.util.concurrent.locks.ReentrantLock
import kotlin.concurrent.withLock

class ToraBoxRepository(context: Context) {

    private val appContext = context.applicationContext
    private val legacyJsonFile = File(appContext.filesDir, "torabox_data.json")
    private val emergencyJsonFile = File(appContext.filesDir, "torabox_data_emergency.json")
    private val backupDir = File(appContext.filesDir, "auto_backups")
    private val snapshotManager: LocalSnapshotBackupManager
        get() = getSnapshotManager(backupDir)
    private val dbJson = Json {
        prettyPrint = false
        ignoreUnknownKeys = true
        encodeDefaults = true
    }
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }
    private val sqliteStore by lazy { ToraBoxSqliteStore.getInstance(appContext, dbJson) }

    fun load(): ToraBoxDataState = storeLock.withLock {
        loadUnlocked(strictRead = false).state
    }

    fun save(state: ToraBoxDataState) = storeLock.withLock {
        saveUnlocked(state)
    }

    /**
     * Atomically loads the latest persisted state, applies [transform], and saves it back.
     * Prevents lost updates across ViewModel, WorkManager, and NotificationListenerService.
     * Uses strict read semantics so a SQLite lock/read error never wipes shipments with an empty state.
     */
    fun transact(transform: (ToraBoxDataState) -> ToraBoxDataState): ToraBoxDataState =
        storeLock.withLock {
            val loaded = loadUnlocked(strictRead = true)
            val current = loaded.state
            val next = transform(current)
            if (next != current) {
                saveUnlocked(
                    state = next,
                    previous = if (loaded.fromSqlite) current else null
                )
            }
            next
        }

    fun listLocalSnapshots(): List<LocalBackupSnapshot> = storeLock.withLock {
        snapshotManager.listSnapshots()
    }

    fun createManualLocalSnapshot(state: ToraBoxDataState): LocalBackupSnapshot? = storeLock.withLock {
        snapshotManager.createSnapshot(state)
    }

    fun readLocalSnapshot(fileName: String): Result<ToraBoxDataState> = storeLock.withLock {
        snapshotManager.readSnapshot(fileName)
    }

    private fun readJsonFileIfValid(file: File): ToraBoxDataState? {
        if (!file.exists() || !file.isFile) return null
        return runCatching {
            json.decodeFromString<ToraBoxDataState>(file.readText(Charsets.UTF_8))
        }.getOrNull()
    }

    private fun writeEmergencyJson(sanitized: ToraBoxDataState) {
        runCatching {
            val encoded = json.encodeToString(sanitized)
            val tmp = File(emergencyJsonFile.parentFile, "torabox_data_emergency.json.tmp")
            tmp.writeText(encoded, Charsets.UTF_8)
            if (!tmp.renameTo(emergencyJsonFile)) {
                emergencyJsonFile.writeText(encoded, Charsets.UTF_8)
                tmp.delete()
            }
            emergencyJsonFile.setLastModified(System.currentTimeMillis())
        }
    }

    private data class LoadedState(
        val state: ToraBoxDataState,
        val fromSqlite: Boolean
    )

    private fun loadUnlocked(strictRead: Boolean): LoadedState {
        val dbFile = appContext.getDatabasePath("torabox.db")
        val walFile = File(dbFile.path + "-wal")
        val dbLastModified = maxOf(dbFile.lastModified(), walFile.lastModified())
        val initializedResult = runCatching { sqliteStore.isInitialized() }
        var fromSqlite = false
        val base = when {
            initializedResult.isSuccess && initializedResult.getOrThrow() -> {
                val sqlResult = runCatching { sqliteStore.readState() }
                val emergencyState = readJsonFileIfValid(emergencyJsonFile)
                val emergencyIsNewer = emergencyState != null &&
                    (!dbFile.exists() || emergencyJsonFile.lastModified() >= dbLastModified)
                when {
                    sqlResult.isFailure -> {
                        emergencyState
                            ?: readJsonFileIfValid(legacyJsonFile)
                            ?: if (strictRead) {
                                throw sqlResult.exceptionOrNull()!!
                            } else {
                                ToraBoxDataState()
                            }
                    }
                    emergencyIsNewer -> {
                        runCatching {
                            sqliteStore.writeState(emergencyState)
                            emergencyJsonFile.delete()
                            fromSqlite = true
                        }
                        emergencyState
                    }
                    else -> {
                        fromSqlite = true
                        sqlResult.getOrThrow()
                    }
                }
            }
            initializedResult.isSuccess -> {
                // One-time lossless migration from emergency/legacy JSON -> SQLite
                val migrated = readJsonFileIfValid(emergencyJsonFile)
                    ?: readJsonFileIfValid(legacyJsonFile)
                    ?: ToraBoxDataState()
                runCatching {
                    sqliteStore.writeState(
                        migrated.copy(
                            settings = migrated.settings.copy(
                                sweetTrackerApiKey = "",
                                personalCustomsCode = ""
                            )
                        )
                    )
                    if (emergencyJsonFile.exists()) emergencyJsonFile.delete()
                    fromSqlite = true
                }
                migrated
            }
            else -> {
                // SQLite itself failed to open/check initialization: reconcile fallback or abort writes
                readJsonFileIfValid(emergencyJsonFile)
                    ?: readJsonFileIfValid(legacyJsonFile)
                    ?: if (strictRead) {
                        throw initializedResult.exceptionOrNull()!!
                    } else {
                        ToraBoxDataState()
                    }
            }
        }
        ToraBoxNotificationListenerService.updateCaptureGate(
            appContext,
            base.settings.autoCaptureNotificationsEnabled,
            base.settings.autoCaptureAllowedPackages
        )
        // Hydrate encrypted secrets from Android Keystore; migrate if legacy plaintext exists
        val vaultKey = SecureVault.loadSweetTrackerApiKey(appContext)
        val vaultPccc = SecureVault.loadPersonalCustomsCode(appContext)
        val effectiveKey = vaultKey.ifBlank {
            base.settings.sweetTrackerApiKey.also {
                if (it.isNotBlank()) SecureVault.saveSweetTrackerApiKey(appContext, it)
            }
        }
        val effectivePccc = vaultPccc.ifBlank {
            base.settings.personalCustomsCode.also {
                if (it.isNotBlank()) SecureVault.savePersonalCustomsCode(appContext, it)
            }
        }
        return LoadedState(
            state = base.copy(
                settings = base.settings.copy(
                    sweetTrackerApiKey = effectiveKey,
                    personalCustomsCode = effectivePccc
                )
            ),
            fromSqlite = fromSqlite
        )
    }

    private fun saveUnlocked(state: ToraBoxDataState, previous: ToraBoxDataState? = null) {
        SecureVault.saveSweetTrackerApiKey(appContext, state.settings.sweetTrackerApiKey)
        SecureVault.savePersonalCustomsCode(appContext, state.settings.personalCustomsCode)
        ToraBoxNotificationListenerService.updateCaptureGate(
            appContext,
            state.settings.autoCaptureNotificationsEnabled,
            state.settings.autoCaptureAllowedPackages
        )
        val sanitized = state.copy(
            settings = state.settings.copy(
                sweetTrackerApiKey = "",
                personalCustomsCode = ""
            )
        )
        val sanitizedPrev = previous?.copy(
            settings = previous.settings.copy(
                sweetTrackerApiKey = "",
                personalCustomsCode = ""
            )
        )
        if (sanitizedPrev != null && sanitized == sanitizedPrev) {
            return
        }
        runCatching {
            if (sanitizedPrev != null) {
                sqliteStore.writeStateDiff(sanitizedPrev, sanitized)
            } else {
                sqliteStore.writeState(sanitized)
            }
            if (emergencyJsonFile.exists()) emergencyJsonFile.delete()
        }.onFailure {
            // Emergency fallback to atomic JSON file if SQLite write ever fails
            writeEmergencyJson(sanitized)
        }
        if (state.settings.autoLocalBackupEnabled && sanitized.shipments.isNotEmpty()) {
            snapshotManager.saveSnapshotIfDue(sanitized)
        }
    }

    companion object {
        private val storeLock = ReentrantLock()
        private val snapshotManagers = mutableMapOf<String, LocalSnapshotBackupManager>()

        private fun getSnapshotManager(backupDir: File): LocalSnapshotBackupManager =
            synchronized(snapshotManagers) {
                snapshotManagers.getOrPut(backupDir.canonicalPath) {
                    LocalSnapshotBackupManager(backupDir)
                }
            }
    }

    fun exportJson(state: ToraBoxDataState, includeSecrets: Boolean = false): String {
        val target = if (includeSecrets) {
            state
        } else {
            state.copy(
                settings = state.settings.copy(
                    sweetTrackerApiKey = "",
                    personalCustomsCode = ""
                )
            )
        }
        return json.encodeToString(target)
    }

    fun parseBackupJson(raw: String): Result<ToraBoxDataState> = runCatching {
        val cleaned = raw.trim()
        require(cleaned.startsWith("{")) { "올바른 JSON 형식이 아닙니다." }
        json.decodeFromString<ToraBoxDataState>(cleaned)
    }

    fun createResetState(keepSettings: AppSettings): ToraBoxDataState =
        ToraBoxDataState(settings = keepSettings)

    fun createSampleShipments(nowMs: Long = System.currentTimeMillis()): List<ShipmentRecord> {
        val cj = KoreanCarrierCatalog.findById("kr.cjlogistics")!!
        val epost = KoreanCarrierCatalog.findById("kr.epost")!!
        val gs = KoreanCarrierCatalog.findById("kr.cvsnet")!!

        return listOf(
            ShipmentRecord(
                id = UUID.randomUUID().toString(),
                waybillNumber = "566820864724",
                carrierId = cj.id,
                itemName = "루헨스 정수기 필터 외 1건",
                itemQuantity = "1",
                senderName = "이*호 (루헨스공식스토어)",
                recipientName = "최*우",
                serviceType = "일반택배",
                currentStatusLabel = "배달출발",
                currentPhase = StandardDeliveryPhase.OUT_FOR_DELIVERY,
                currentCarrierStageIndex = 4,
                isPinned = true,
                iconKey = "box",
                colorHex = cj.accentColorHex,
                createdAtEpochMs = nowMs - 86_400_000L,
                lastUpdatedEpochMs = nowMs,
                lastSyncSource = "샘플 데이터",
                events = listOf(
                    TrackingEvent(
                        timeIso = "2026-11-17 08:15",
                        displayTime = "2026.11.17 08:15",
                        statusName = "배달출발",
                        phase = StandardDeliveryPhase.OUT_FOR_DELIVERY,
                        carrierStageIndex = 4,
                        location = "서울강남대리점",
                        driverName = "김배송",
                        driverPhone = "010-1234-5678",
                        description = "고객님께 12시~14시 사이 배송 예정입니다."
                    ),
                    TrackingEvent(
                        timeIso = "2026-11-17 05:22",
                        displayTime = "2026.11.17 05:22",
                        statusName = "간선하차",
                        phase = StandardDeliveryPhase.ARRIVED_AT_BRANCH,
                        carrierStageIndex = 3,
                        location = "강남Sub",
                        description = "배달 대리점에 도착했습니다."
                    ),
                    TrackingEvent(
                        timeIso = "2026-11-16 22:10",
                        displayTime = "2026.11.16 22:10",
                        statusName = "간선상차",
                        phase = StandardDeliveryPhase.IN_TRANSIT,
                        carrierStageIndex = 2,
                        location = "곤지암Hub",
                        description = "허브 터미널에서 이동중입니다."
                    ),
                    TrackingEvent(
                        timeIso = "2026-11-16 17:40",
                        displayTime = "2026.11.16 17:40",
                        statusName = "집화처리",
                        phase = StandardDeliveryPhase.PICKED_UP,
                        carrierStageIndex = 1,
                        location = "경기용인집배점",
                        description = "보내는 분으로부터 상품을 인수받았습니다."
                    )
                )
            ),
            ShipmentRecord(
                id = UUID.randomUUID().toString(),
                waybillNumber = "6091234567890",
                carrierId = epost.id,
                itemName = "기계식 키보드 저소음 적축",
                itemQuantity = "1",
                senderName = "주식회사 토라기어",
                recipientName = "김*라",
                serviceType = "우체국소포",
                currentStatusLabel = "발송",
                currentPhase = StandardDeliveryPhase.IN_TRANSIT,
                currentCarrierStageIndex = 2,
                iconKey = "mail",
                colorHex = epost.accentColorHex,
                createdAtEpochMs = nowMs - 43_200_000L,
                lastUpdatedEpochMs = nowMs,
                lastSyncSource = "샘플 데이터",
                events = listOf(
                    TrackingEvent(
                        timeIso = "2026-11-17 02:35",
                        displayTime = "2026.11.17 02:35",
                        statusName = "발송",
                        phase = StandardDeliveryPhase.IN_TRANSIT,
                        carrierStageIndex = 2,
                        location = "대전우편집중국",
                        description = "발송 - 대전우편집중국"
                    ),
                    TrackingEvent(
                        timeIso = "2026-11-16 16:08",
                        displayTime = "2026.11.16 16:08",
                        statusName = "접수",
                        phase = StandardDeliveryPhase.PREPARING,
                        carrierStageIndex = 0,
                        location = "성남분당우체국",
                        description = "창구 소포 접수"
                    )
                )
            ),
            ShipmentRecord(
                id = UUID.randomUUID().toString(),
                waybillNumber = "390481920144",
                carrierId = gs.id,
                itemName = "잡화/서적 (중고거래)",
                itemQuantity = "1",
                senderName = "박*민",
                recipientName = "최*우",
                serviceType = "반값택배",
                accepterName = "GS25 역삼센트럴점 픽업완료",
                currentStatusLabel = "고객전달",
                currentPhase = StandardDeliveryPhase.DELIVERED,
                currentCarrierStageIndex = 5,
                iconKey = "store",
                colorHex = gs.accentColorHex,
                createdAtEpochMs = nowMs - 259_200_000L,
                lastUpdatedEpochMs = nowMs,
                lastSyncSource = "샘플 데이터",
                events = listOf(
                    TrackingEvent(
                        timeIso = "2026-11-15 19:40",
                        displayTime = "2026.11.15 19:40",
                        statusName = "고객전달",
                        phase = StandardDeliveryPhase.DELIVERED,
                        carrierStageIndex = 5,
                        location = "GS25 역삼센트럴점",
                        description = "고객전달 하였습니다."
                    ),
                    TrackingEvent(
                        timeIso = "2026-11-15 11:20",
                        displayTime = "2026.11.15 11:20",
                        statusName = "점포도착",
                        phase = StandardDeliveryPhase.OUT_FOR_DELIVERY,
                        carrierStageIndex = 4,
                        location = "GS25 역삼센트럴점",
                        description = "도착 점포에 보관중입니다."
                    )
                )
            )
        )
    }
}
