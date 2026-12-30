package com.x2tora.torabox.domain

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.x2tora.torabox.model.ShipmentRecord
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object ShipmentCsvExporter {

    private const val UTF8_BOM = "\uFEFF"
    private const val HEADER = "택배사,송장번호,물품명,보낸이,현재상태,태그,최근업데이트,보관여부"

    fun buildCsvContent(shipments: List<ShipmentRecord>): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.KOREA)
        val sb = StringBuilder()
        sb.append(UTF8_BOM)
        sb.append(HEADER).append('\n')
        for (record in shipments) {
            val carrierName = KoreanCarrierCatalog.findById(record.carrierId)?.nameKo ?: record.carrierId
            val title = record.displayTitle(
                KoreanCarrierCatalog.findById(record.carrierId)?.shortName ?: record.carrierId
            )
            val status = record.currentStatusLabel.ifBlank { record.currentPhase.label }
            val updatedEpoch = maxOf(record.lastUpdatedEpochMs, record.createdAtEpochMs)
            val updatedText = if (updatedEpoch > 0L) sdf.format(Date(updatedEpoch)) else ""
            val archivedText = if (record.isArchived) "보관" else "활성"

            val row = listOf(
                carrierName,
                record.waybillNumber,
                title,
                record.senderName,
                status,
                record.groupTag,
                updatedText,
                archivedText
            ).joinToString(",") { escapeCsv(it) }
            sb.append(row).append('\n')
        }
        return sb.toString()
    }

    suspend fun exportAndShareCsvAsync(context: Context, shipments: List<ShipmentRecord>): Result<Unit> {
        val appContext = context.applicationContext
        val uriResult = withContext(Dispatchers.IO) {
            runCatching {
                val dateStamp = SimpleDateFormat("yyyyMMdd", Locale.KOREA).format(Date())
                val dir = File(appContext.cacheDir, "exports").apply { mkdirs() }
                val file = File(dir, "torabox_shipments_$dateStamp.csv")
                file.writeText(buildCsvContent(shipments), Charsets.UTF_8)
                FileProvider.getUriForFile(appContext, "${appContext.packageName}.fileprovider", file)
            }
        }
        return withContext(Dispatchers.Main) {
            uriResult.mapCatching { uri ->
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/csv"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(Intent.createChooser(intent, "배송 내역 CSV 내보내기"))
            }
        }
    }

    fun exportAndShareCsv(context: Context, shipments: List<ShipmentRecord>): Result<Unit> = runCatching {
        val dateStamp = SimpleDateFormat("yyyyMMdd", Locale.KOREA).format(Date())
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, "torabox_shipments_$dateStamp.csv")
        file.writeText(buildCsvContent(shipments), Charsets.UTF_8)
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "배송 내역 CSV 내보내기"))
    }

    internal fun escapeCsv(value: String): String {
        val clean = value.replace("\r\n", " ").replace("\r", " ").replace("\n", " ")
        val firstRaw = value.firstOrNull()
        val firstClean = clean.firstOrNull()
        val formulaSafe = if (
            (firstRaw != null && firstRaw in FORMULA_TRIGGER_CHARS) ||
            (firstClean != null && firstClean in FORMULA_TRIGGER_CHARS)
        ) {
            "'$clean"
        } else clean
        return if (formulaSafe.contains(',') || formulaSafe.contains('"')) {
            "\"" + formulaSafe.replace("\"", "\"\"") + "\""
        } else formulaSafe
    }

    private val FORMULA_TRIGGER_CHARS = charArrayOf('=', '+', '-', '@', '\t', '\r')
}
