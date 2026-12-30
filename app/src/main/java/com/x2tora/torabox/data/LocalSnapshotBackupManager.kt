package com.x2tora.torabox.data

import com.x2tora.torabox.model.ToraBoxDataState
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption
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
 * Caches snapshot metadata in memory and writes snapshot files atomically via `.tmp` + rename.
 */
class LocalSnapshotBackupManager(
    private val backupDir: File,
    private val maxSnapshots: Int = 7
) {
    private val lock = Any()
    private var cachedSnapshots: List<LocalBackupSnapshot>? = null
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
    ): LocalBackupSnapshot? = synchronized(lock) {
        runCatching {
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
            val tmp = File(backupDir, "${fileName}.tmp")
            val encoded = json.encodeToString(sanitized)
            tmp.writeText(encoded, Charsets.UTF_8)
            if (!tmp.renameTo(target)) {
                val moved = runCatching {
                    Files.move(
                        tmp.toPath(),
                        target.toPath(),
                        StandardCopyOption.REPLACE_EXISTING,
                        StandardCopyOption.ATOMIC_MOVE
                    )
                }.isSuccess
                if (!moved) {
                    target.writeText(encoded, Charsets.UTF_8)
                    tmp.delete()
                }
            }
            target.setLastModified(nowEpochMs)
            pruneOldSnapshots()
            cachedSnapshots = null
            LocalBackupSnapshot(
                fileName = fileName,
                createdAtEpochMs = nowEpochMs,
                shipmentCount = sanitized.shipments.size,
                sizeBytes = target.length()
            )
        }.getOrNull()
    }

    fun listSnapshots(): List<LocalBackupSnapshot> = synchronized(lock) {
        cachedSnapshots?.let { return it }
        if (!backupDir.exists()) {
            return emptyList<LocalBackupSnapshot>().also { cachedSnapshots = it }
        }
        val files = backupDir.listFiles { f ->
            f.isFile && f.name.startsWith(PREFIX) && f.name.endsWith(SUFFIX)
        }.orEmpty()
        files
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
            .also { cachedSnapshots = it }
    }

    fun readSnapshot(fileName: String): Result<ToraBoxDataState> = runCatching {
        require(!fileName.contains("/") && !fileName.contains("\\") && !fileName.contains("..")) {
            "잘못된 스냅샷 파일 이름입니다"
        }
        val file = File(backupDir, fileName)
        require(file.exists()) { "스냅샷 파일을 찾을 수 없습니다" }
        json.decodeFromString<ToraBoxDataState>(file.readText(Charsets.UTF_8))
    }

    fun deleteSnapshot(fileName: String): Boolean = synchronized(lock) {
        if (fileName.contains("/") || fileName.contains("\\") || fileName.contains("..")) {
            return false
        }
        val file = File(backupDir, fileName)
        val deleted = file.exists() && file.delete()
        if (deleted) cachedSnapshots = null
        deleted
    }

    private fun pruneOldSnapshots() {
        val files = backupDir.listFiles { f ->
            f.isFile && f.name.startsWith(PREFIX) && f.name.endsWith(SUFFIX)
        }.orEmpty().sortedWith(compareByDescending<File> { it.lastModified() }.thenByDescending { it.name })
        if (files.size > maxSnapshots) {
            files.drop(maxSnapshots).forEach { runCatching { it.delete() } }
            cachedSnapshots = null
        }
    }

    companion object {
        private const val PREFIX = "torabox-snapshot-"
        private const val SUFFIX = ".json"
        const val DEFAULT_AUTO_INTERVAL_MS = 6L * 3_600_000L
    }
}
