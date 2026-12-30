package com.x2tora.torabox.data

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import com.x2tora.torabox.domain.WaybillDetector
import com.x2tora.torabox.model.ShipmentRecord
import com.x2tora.torabox.model.ToraBoxDataState
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class RestoreMode {
    OVERWRITE,
    MERGE
}

data class BackupDiffSummary(
    val added: Int,
    val updated: Int,
    val unchanged: Int,
    val detailLabel: String,
    val removedOnOverwrite: Int = 0,
    val settingsChanged: Boolean = false
)

data class SafBackupEntry(
    val documentId: String,
    val displayName: String,
    val lastModifiedMs: Long,
    val sizeBytes: Long
)

/**
 * Storage Access Framework (SAF) auto-backup manager & backup diff/merge helper.
 * Uses [DocumentsContract] directly so no extra AndroidX dependency is required.
 * Writes up to [DEFAULT_MAX_ROLLING_BACKUPS] timestamped files (`torabox_backup_*.json`)
 * plus `latest.json`, always stripping Keystore-managed secrets.
 */
object AutoBackupManager {
    const val LATEST_FILE_NAME = "latest.json"
    const val ROLLING_PREFIX = "torabox_backup_"
    const val ROLLING_SUFFIX = ".json"
    const val DEFAULT_MAX_ROLLING_BACKUPS = 5
    const val DEBOUNCE_DELAY_MS = 10_000L

    private val backupJson = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun sanitizeForBackup(state: ToraBoxDataState): ToraBoxDataState =
        state.copy(
            settings = state.settings.copy(
                sweetTrackerApiKey = "",
                personalCustomsCode = ""
            )
        )

    private fun shipmentMatchKey(record: ShipmentRecord): String =
        "${record.carrierId}:${WaybillDetector.normalizeWaybill(record.waybillNumber)}"

    fun computeBackupDiff(
        current: ToraBoxDataState,
        incoming: ToraBoxDataState
    ): BackupDiffSummary {
        val currentById = current.shipments.associateBy { it.id }
        val currentByKey = current.shipments.associateBy(::shipmentMatchKey)
        val matchedIds = hashSetOf<String>()

        var added = 0
        var updated = 0
        var unchanged = 0

        incoming.shipments.forEach { inc ->
            val existing = currentById[inc.id] ?: currentByKey[shipmentMatchKey(inc)]
            if (existing == null) {
                added++
            } else {
                matchedIds += existing.id
                if (inc.copy(id = existing.id) == existing) {
                    unchanged++
                } else {
                    updated++
                }
            }
        }

        val removedOnOverwrite = (current.shipments.size - matchedIds.size).coerceAtLeast(0)
        val normalizedCurrentSettings = current.settings.copy(
            sweetTrackerApiKey = "",
            personalCustomsCode = "",
            autoBackupTreeUri = "",
            lastAutoBackupMillis = 0L
        )
        val normalizedIncomingSettings = incoming.settings.copy(
            sweetTrackerApiKey = "",
            personalCustomsCode = "",
            autoBackupTreeUri = "",
            lastAutoBackupMillis = 0L
        )
        val settingsChanged = normalizedCurrentSettings != normalizedIncomingSettings

        val detail = buildString {
            append("추가 ${added}건 · 변경 ${updated}건 · 동일 ${unchanged}건")
            if (removedOnOverwrite > 0) append(" (덮어쓰기 시 ${removedOnOverwrite}건 제외)")
            if (settingsChanged) append(" · 설정 변경 포함")
        }

        return BackupDiffSummary(
            added = added,
            updated = updated,
            unchanged = unchanged,
            detailLabel = detail,
            removedOnOverwrite = removedOnOverwrite,
            settingsChanged = settingsChanged
        )
    }

    fun mergeBackupStates(
        current: ToraBoxDataState,
        incoming: ToraBoxDataState
    ): ToraBoxDataState {
        val currentById = current.shipments.associateBy { it.id }
        val currentByKey = current.shipments.associateBy(::shipmentMatchKey)
        val mergedById = LinkedHashMap<String, ShipmentRecord>()
        current.shipments.forEach { mergedById[it.id] = it }

        val newlyAdded = mutableListOf<ShipmentRecord>()
        incoming.shipments.forEach { inc ->
            val existing = currentById[inc.id] ?: currentByKey[shipmentMatchKey(inc)]
            if (existing == null) {
                newlyAdded += inc
            } else {
                val winner = if (inc.lastUpdatedEpochMs >= existing.lastUpdatedEpochMs) inc else existing
                val other = if (winner === inc) existing else inc
                mergedById[existing.id] = winner.copy(
                    id = existing.id,
                    customTitle = winner.customTitle.ifBlank { other.customTitle },
                    itemName = winner.itemName.ifBlank { other.itemName },
                    senderName = winner.senderName.ifBlank { other.senderName },
                    memo = winner.memo.ifBlank { other.memo },
                    groupTag = winner.groupTag.ifBlank { other.groupTag },
                    isPinned = existing.isPinned || inc.isPinned,
                    isLiveUpdatePinned = existing.isLiveUpdatePinned || inc.isLiveUpdatePinned,
                    photoUris = (existing.photoUris + inc.photoUris).distinct().take(5)
                )
            }
        }

        val mergedPending = (current.pendingCaptures + incoming.pendingCaptures)
            .groupBy { WaybillDetector.normalizeWaybill(it.waybillNumber) }
            .values
            .map { group -> group.maxBy { it.capturedAtEpochMs } }
            .sortedByDescending { it.capturedAtEpochMs }

        return ToraBoxDataState(
            shipments = newlyAdded + mergedById.values.toList(),
            recentSearches = (incoming.recentSearches + current.recentSearches).distinct().take(10),
            pendingCaptures = mergedPending,
            settings = current.settings
        )
    }

    fun writeBackupToTree(
        context: Context,
        treeUriString: String,
        state: ToraBoxDataState,
        nowEpochMs: Long = System.currentTimeMillis(),
        maxRollingBackups: Int = DEFAULT_MAX_ROLLING_BACKUPS
    ): Result<Long> = runCatching {
        require(treeUriString.isNotBlank()) { "SAF 폴더가 지정되지 않았습니다" }
        val resolver = context.contentResolver
        val treeUri = Uri.parse(treeUriString)
        val treeDocId = DocumentsContract.getTreeDocumentId(treeUri)
        val parentDocUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, treeDocId)

        val encoded = backupJson.encodeToString(sanitizeForBackup(state)).toByteArray(Charsets.UTF_8)
        val existingEntries = listChildren(context, treeUri)

        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss_SSS", Locale.US).format(Date(nowEpochMs))
        val rollingName = "${ROLLING_PREFIX}${stamp}${ROLLING_SUFFIX}"

        writeDocument(
            context = context,
            treeUri = treeUri,
            parentDocUri = parentDocUri,
            existingEntries = existingEntries,
            displayName = rollingName,
            payload = encoded
        )

        writeDocument(
            context = context,
            treeUri = treeUri,
            parentDocUri = parentDocUri,
            existingEntries = existingEntries,
            displayName = LATEST_FILE_NAME,
            payload = encoded
        )

        val refreshed = listChildren(context, treeUri)
        val rollingFiles = refreshed
            .filter { it.displayName.startsWith(ROLLING_PREFIX) && it.displayName.endsWith(ROLLING_SUFFIX) }
            .sortedWith(compareByDescending<SafBackupEntry> { it.displayName }.thenByDescending { it.lastModifiedMs })
        if (rollingFiles.size > maxRollingBackups) {
            rollingFiles.drop(maxRollingBackups).forEach { old ->
                runCatching {
                    val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, old.documentId)
                    DocumentsContract.deleteDocument(resolver, docUri)
                }
            }
        }
        nowEpochMs
    }

    fun listBackupsInTree(context: Context, treeUriString: String): List<SafBackupEntry> {
        if (treeUriString.isBlank()) return emptyList()
        return runCatching {
            val treeUri = Uri.parse(treeUriString)
            listChildren(context, treeUri)
                .filter {
                    it.displayName == LATEST_FILE_NAME ||
                        (it.displayName.startsWith(ROLLING_PREFIX) && it.displayName.endsWith(ROLLING_SUFFIX))
                }
                .sortedWith(compareByDescending<SafBackupEntry> { it.displayName == LATEST_FILE_NAME }.thenByDescending { it.lastModifiedMs })
        }.getOrDefault(emptyList())
    }

    fun readLatestBackupFromTree(context: Context, treeUriString: String): Result<String> = runCatching {
        require(treeUriString.isNotBlank()) { "SAF 폴더가 지정되지 않았습니다" }
        val treeUri = Uri.parse(treeUriString)
        val entries = listChildren(context, treeUri)
        val latest = entries.firstOrNull { it.displayName == LATEST_FILE_NAME }
            ?: entries
                .filter { it.displayName.startsWith(ROLLING_PREFIX) && it.displayName.endsWith(ROLLING_SUFFIX) }
                .maxByOrNull { it.lastModifiedMs }
            ?: error("latest.json 파일을 찾을 수 없습니다")
        val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, latest.documentId)
        context.contentResolver.openInputStream(docUri)?.use { input ->
            input.bufferedReader(Charsets.UTF_8).readText()
        } ?: error("백업 파일을 열 수 없습니다")
    }

    private fun listChildren(context: Context, treeUri: Uri): List<SafBackupEntry> {
        val treeDocId = DocumentsContract.getTreeDocumentId(treeUri)
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, treeDocId)
        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_LAST_MODIFIED,
            DocumentsContract.Document.COLUMN_SIZE,
            DocumentsContract.Document.COLUMN_MIME_TYPE
        )
        val result = mutableListOf<SafBackupEntry>()
        context.contentResolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
            val idIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
            val nameIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
            val modIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_LAST_MODIFIED)
            val sizeIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_SIZE)
            val mimeIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
            while (cursor.moveToNext()) {
                val mime = if (mimeIdx >= 0 && !cursor.isNull(mimeIdx)) cursor.getString(mimeIdx) else ""
                if (mime == DocumentsContract.Document.MIME_TYPE_DIR) continue
                val id = if (idIdx >= 0 && !cursor.isNull(idIdx)) cursor.getString(idIdx) else continue
                val name = if (nameIdx >= 0 && !cursor.isNull(nameIdx)) cursor.getString(nameIdx) else continue
                val mod = if (modIdx >= 0 && !cursor.isNull(modIdx)) cursor.getLong(modIdx) else 0L
                val size = if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) cursor.getLong(sizeIdx) else 0L
                result += SafBackupEntry(id, name, mod, size)
            }
        }
        return result
    }

    private fun writeDocument(
        context: Context,
        treeUri: Uri,
        parentDocUri: Uri,
        existingEntries: List<SafBackupEntry>,
        displayName: String,
        payload: ByteArray
    ) {
        val resolver = context.contentResolver
        val existing = existingEntries.firstOrNull { it.displayName == displayName }
        val existingUri = existing?.let { DocumentsContract.buildDocumentUriUsingTree(treeUri, it.documentId) }
        if (existingUri != null) {
            val wroteExisting = runCatching {
                resolver.openOutputStream(existingUri, "wt")?.use { out ->
                    out.write(payload)
                    out.flush()
                } ?: error("출력 스트림이 비어 있습니다")
            }.isSuccess
            if (wroteExisting) return
            runCatching { DocumentsContract.deleteDocument(resolver, existingUri) }
        }
        val createdUri = DocumentsContract.createDocument(
            resolver,
            parentDocUri,
            "application/json",
            displayName
        ) ?: error("$displayName 파일을 생성할 수 없습니다")
        resolver.openOutputStream(createdUri, "wt")?.use { out ->
            out.write(payload)
            out.flush()
        } ?: error("$displayName 출력 스트림을 열 수 없습니다")
    }
}
