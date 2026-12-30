package com.x2tora.torabox.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.x2tora.torabox.model.AppSettings
import com.x2tora.torabox.model.PendingCaptureItem
import com.x2tora.torabox.model.ShipmentRecord
import com.x2tora.torabox.model.ToraBoxDataState
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/**
 * ACID SQLite local storage engine replacing flat-file JSON reads/writes for scalable performance
 * while keeping full backwards compatibility with JSON backup/restore.
 */
internal class ToraBoxSqliteStore private constructor(
    context: Context,
    private val json: Json
) : SQLiteOpenHelper(context.applicationContext, DB_NAME, null, DB_VERSION) {

    override fun onConfigure(db: SQLiteDatabase) {
        super.onConfigure(db)
        runCatching { db.enableWriteAheadLogging() }
        runCatching { db.rawQuery("PRAGMA busy_timeout = 5000", null).use { it.moveToFirst() } }
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS $TABLE_SHIPMENTS (
                id TEXT PRIMARY KEY NOT NULL,
                waybill_number TEXT NOT NULL,
                carrier_id TEXT NOT NULL,
                current_phase TEXT NOT NULL,
                is_archived INTEGER NOT NULL DEFAULT 0,
                is_pinned INTEGER NOT NULL DEFAULT 0,
                last_updated_ms INTEGER NOT NULL DEFAULT 0,
                sort_order INTEGER NOT NULL DEFAULT 0,
                payload_json TEXT NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS idx_shipments_archived_updated ON $TABLE_SHIPMENTS (is_archived, last_updated_ms DESC)"
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS idx_shipments_waybill ON $TABLE_SHIPMENTS (waybill_number)"
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS $TABLE_META (
                meta_key TEXT PRIMARY KEY NOT NULL,
                meta_value TEXT NOT NULL
            )
            """.trimIndent()
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        onCreate(db)
    }

    fun isInitialized(): Boolean {
        val db = readableDatabase
        db.rawQuery("SELECT meta_value FROM $TABLE_META WHERE meta_key = ?", arrayOf(KEY_INITIALIZED)).use { c ->
            return c.moveToFirst() && c.getString(0) == "1"
        }
    }

    fun readState(): ToraBoxDataState {
        val db = readableDatabase
        val shipments = mutableListOf<ShipmentRecord>()
        db.rawQuery(
            "SELECT payload_json FROM $TABLE_SHIPMENTS ORDER BY sort_order ASC",
            null
        ).use { cursor ->
            while (cursor.moveToNext()) {
                val raw = cursor.getString(0)
                runCatching { json.decodeFromString<ShipmentRecord>(raw) }.getOrNull()?.let {
                    shipments += it
                }
            }
        }

        var settings = AppSettings()
        var recentSearches = emptyList<String>()
        var pendingCaptures = emptyList<PendingCaptureItem>()

        db.rawQuery("SELECT meta_key, meta_value FROM $TABLE_META", null).use { cursor ->
            while (cursor.moveToNext()) {
                val k = cursor.getString(0)
                val v = cursor.getString(1)
                when (k) {
                    KEY_SETTINGS -> runCatching { json.decodeFromString<AppSettings>(v) }.getOrNull()?.let { settings = it }
                    KEY_RECENT -> runCatching { json.decodeFromString<List<String>>(v) }.getOrNull()?.let { recentSearches = it }
                    KEY_PENDING -> runCatching { json.decodeFromString<List<PendingCaptureItem>>(v) }.getOrNull()?.let { pendingCaptures = it }
                }
            }
        }

        return ToraBoxDataState(
            shipments = shipments,
            recentSearches = recentSearches,
            pendingCaptures = pendingCaptures,
            settings = settings
        )
    }

    fun writeState(sanitizedState: ToraBoxDataState) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.delete(TABLE_SHIPMENTS, null, null)
            sanitizedState.shipments.forEachIndexed { idx, record ->
                upsertShipmentRow(db, record, idx)
            }

            putMeta(db, KEY_SETTINGS, json.encodeToString(sanitizedState.settings))
            putMeta(db, KEY_RECENT, json.encodeToString(sanitizedState.recentSearches))
            putMeta(db, KEY_PENDING, json.encodeToString(sanitizedState.pendingCaptures))
            putMeta(db, KEY_INITIALIZED, "1")

            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    /**
     * Incrementally persists only changed shipment rows and metadata keys inside one transaction.
     */
    fun writeStateDiff(previous: ToraBoxDataState, next: ToraBoxDataState) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            if (previous.shipments != next.shipments) {
                val prevById = HashMap<String, ShipmentRecord>(previous.shipments.size)
                val prevIdxById = HashMap<String, Int>(previous.shipments.size)
                previous.shipments.forEachIndexed { idx, record ->
                    prevById[record.id] = record
                    prevIdxById[record.id] = idx
                }
                val nextIds = next.shipments.mapTo(HashSet(next.shipments.size)) { it.id }
                previous.shipments.forEach { old ->
                    if (old.id !in nextIds) {
                        db.delete(TABLE_SHIPMENTS, "id = ?", arrayOf(old.id))
                    }
                }
                next.shipments.forEachIndexed { idx, record ->
                    if (prevById[record.id] != record || prevIdxById[record.id] != idx) {
                        upsertShipmentRow(db, record, idx)
                    }
                }
            }

            if (previous.settings != next.settings) {
                putMeta(db, KEY_SETTINGS, json.encodeToString(next.settings))
            }
            if (previous.recentSearches != next.recentSearches) {
                putMeta(db, KEY_RECENT, json.encodeToString(next.recentSearches))
            }
            if (previous.pendingCaptures != next.pendingCaptures) {
                putMeta(db, KEY_PENDING, json.encodeToString(next.pendingCaptures))
            }
            putMeta(db, KEY_INITIALIZED, "1")

            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun upsertShipmentRow(record: ShipmentRecord, sortOrder: Int) {
        upsertShipmentRow(writableDatabase, record, sortOrder)
    }

    fun deleteShipmentRow(id: String) {
        writableDatabase.delete(TABLE_SHIPMENTS, "id = ?", arrayOf(id))
    }

    fun saveSettingsRow(sanitizedSettings: AppSettings) {
        putMeta(writableDatabase, KEY_SETTINGS, json.encodeToString(sanitizedSettings))
    }

    private fun upsertShipmentRow(db: SQLiteDatabase, record: ShipmentRecord, sortOrder: Int) {
        val cv = ContentValues().apply {
            put("id", record.id)
            put("waybill_number", record.waybillNumber)
            put("carrier_id", record.carrierId)
            put("current_phase", record.currentPhase.name)
            put("is_archived", if (record.isArchived) 1 else 0)
            put("is_pinned", if (record.isPinned) 1 else 0)
            put("last_updated_ms", maxOf(record.lastUpdatedEpochMs, record.createdAtEpochMs))
            put("sort_order", sortOrder)
            put("payload_json", json.encodeToString(record))
        }
        db.insertWithOnConflict(TABLE_SHIPMENTS, null, cv, SQLiteDatabase.CONFLICT_REPLACE)
    }

    private fun putMeta(db: SQLiteDatabase, key: String, value: String) {
        val cv = ContentValues().apply {
            put("meta_key", key)
            put("meta_value", value)
        }
        db.insertWithOnConflict(TABLE_META, null, cv, SQLiteDatabase.CONFLICT_REPLACE)
    }

    companion object {
        private const val DB_NAME = "torabox.db"
        private const val DB_VERSION = 1
        private const val TABLE_SHIPMENTS = "shipments"
        private const val TABLE_META = "app_meta"
        private const val KEY_INITIALIZED = "initialized"
        private const val KEY_SETTINGS = "settings_json"
        private const val KEY_RECENT = "recent_searches_json"
        private const val KEY_PENDING = "pending_captures_json"

        @Volatile
        private var instance: ToraBoxSqliteStore? = null

        fun getInstance(context: Context, json: Json): ToraBoxSqliteStore =
            instance ?: synchronized(this) {
                instance ?: ToraBoxSqliteStore(context.applicationContext, json).also {
                    instance = it
                }
            }
    }
}
