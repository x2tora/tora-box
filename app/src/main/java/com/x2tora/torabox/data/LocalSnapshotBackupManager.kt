package com.x2tora.torabox.data

import com.x2tora.torabox.model.ToraBoxDataState
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class LocalBackupSnapshot(
    val fileName: String,
    val createdAtEpochMs: Long,
    val shipmentCount: Int,
    val sizeBytes: Long
)

/**
 * Rolling on-device JSON snapshot backup manager.
 * Keeps up to [maxSnapshots] sanitized snapshots (excluding Keystore secrets) for instant recovery.
 */
class LocalSnapshotBackupManager(
    private val backupDir: File,
    private val maxSnapshots: Int = 7
) {
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun saveSnapshotIfDue(
        state: ToraBoxDataState,
        nowEpochMs: Long = System.currentTimeMillis(),
        minIntervalMs: Long = DEFAULT_AUTO_INTERVAL_MS
    ): LocalBackupSnapshot? {
        if (state.shipments.isEmpty()) return null
        val latest = listSnapshots().firstOrNull()
        if (latest != null && (nowEpochMs - latest.createdAtEpochMs) < minIntervalMs) {
            return null
        }
        return createSnapshot(state, nowEpochMs)
    }

    fun createSnapshot(
        state: ToraBoxDataState,
        nowEpochMs: Long = System.currentTimeMillis()
    ): LocalBackupSnapshot? = runCatching {
        if (!backupDir.exists()) backupDir.mkdirs()
        val sanitized = state.copy(
            settings = state.settings.copy(
                sweetTrackerApiKey = "",
                personalCustomsCode = ""
            )
        )
        val stamp = SimpleDateFormat("yyyyMMdd-HHmmss-SSS", Locale.US).format(Date(nowEpochMs))
        val fileName = "${PREFIX}${stamp}${SUFFIX}"
        val target = File(backupDir, fileName)
        val encoded = json.encodeToString(sanitized)
        target.writeText(encoded, Charsets.UTF_8)
        target.setLastModified(nowEpochMs)
        pruneOldSnapshots()
        LocalBackupSnapshot(
            fileName = fileName,
            createdAtEpochMs = nowEpochMs,
            shipmentCount = sanitized.shipments.size,
            sizeBytes = target.length()
        )
    }.getOrNull()

    fun listSnapshots(): List<LocalBackupSnapshot> {
        if (!backupDir.exists()) return emptyList()
        val files = backupDir.listFiles { f ->
            f.isFile && f.name.startsWith(PREFIX) && f.name.endsWith(SUFFIX)
        }.orEmpty()
        return files
            .sortedWith(compareByDescending<File> { it.lastModified() }.thenByDescending { it.name })
            .mapNotNull { file ->
                val parsedCount = runCatching {
                    val decoded = json.decodeFromString<ToraBoxDataState>(file.readText(Charsets.UTF_8))
                    decoded.shipments.size
                }.getOrNull() ?: return@mapNotNull null
                LocalBackupSnapshot(
                    fileName = file.name,
                    createdAtEpochMs = file.lastModified(),
                    shipmentCount = parsedCount,
                    sizeBytes = file.length()
                )
            }
    }

    fun readSnapshot(fileName: String): Result<ToraBoxDataState> = runCatching {
        require(!fileName.contains("/") && !fileName.contains("\\") && !fileName.contains("..")) {
            "잘못된 스냅샷 파일 이름입니다"
        }
        val file = File(backupDir, fileName)
        require(file.exists()) { "스냅샷 파일을 찾을 수 없습니다" }
        json.decodeFromString<ToraBoxDataState>(file.readText(Charsets.UTF_8))
    }

    private fun pruneOldSnapshots() {
        val files = backupDir.listFiles { f ->
            f.isFile && f.name.startsWith(PREFIX) && f.name.endsWith(SUFFIX)
        }.orEmpty().sortedWith(compareByDescending<File> { it.lastModified() }.thenByDescending { it.name })
        if (files.size > maxSnapshots) {
            files.drop(maxSnapshots).forEach { runCatching { it.delete() } }
        }
    }

    companion object {
        private const val PREFIX = "torabox-snapshot-"
        private const val SUFFIX = ".json"
        const val DEFAULT_AUTO_INTERVAL_MS = 6L * 3_600_000L
    }
}
