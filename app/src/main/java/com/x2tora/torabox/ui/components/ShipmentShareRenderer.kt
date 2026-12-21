package com.x2tora.torabox.ui.components

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import com.x2tora.torabox.domain.KoreanCarrierCatalog
import com.x2tora.torabox.model.ShipmentRecord
import com.x2tora.torabox.model.StandardDeliveryPhase
import com.x2tora.torabox.ui.designsystem.ToraButton
import com.x2tora.torabox.ui.designsystem.ToraButtonVariant
import com.x2tora.torabox.ui.designsystem.ToraDialog
import com.x2tora.torabox.ui.designsystem.ToraTheme
import java.io.File
import java.io.FileOutputStream

object ShipmentShareRenderer {

    fun renderShipmentShareCard(
        context: Context,
        shipment: ShipmentRecord,
        isDark: Boolean
    ): File {
        val width = 1080
        val height = 680
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val bgColor = if (isDark) Color.parseColor("#0B0D11") else Color.parseColor("#F2F4F6")
        val cardColor = if (isDark) Color.parseColor("#161922") else Color.parseColor("#FFFFFF")
        val borderColor = if (isDark) Color.parseColor("#24FFFFFF") else Color.parseColor("#180F172A")
        val textPrimary = if (isDark) Color.parseColor("#F8FAFC") else Color.parseColor("#111827")
        val textSecondary = if (isDark) Color.parseColor("#B4BCCB") else Color.parseColor("#4B5563")
        val textMuted = if (isDark) Color.parseColor("#8892A4") else Color.parseColor("#6B7280")
        val brandColor = if (isDark) Color.parseColor("#3B82F6") else Color.parseColor("#2563EB")
        val brandSoft = if (isDark) Color.parseColor("#172554") else Color.parseColor("#EFF6FF")
        val brandOnSoft = if (isDark) Color.parseColor("#93C5FD") else Color.parseColor("#1D4ED8")

        val accentColor = when (shipment.currentPhase) {
            StandardDeliveryPhase.DELIVERED -> if (isDark) Color.parseColor("#34D399") else Color.parseColor("#059669")
            StandardDeliveryPhase.OUT_FOR_DELIVERY -> if (isDark) Color.parseColor("#FBBF24") else Color.parseColor("#D97706")
            StandardDeliveryPhase.EXCEPTION -> if (isDark) Color.parseColor("#F87171") else Color.parseColor("#DC2626")
            StandardDeliveryPhase.IN_TRANSIT,
            StandardDeliveryPhase.ARRIVED_AT_BRANCH,
            StandardDeliveryPhase.PICKED_UP -> if (isDark) Color.parseColor("#60A5FA") else Color.parseColor("#2563EB")
            else -> brandColor
        }

        val carrier = KoreanCarrierCatalog.findById(shipment.carrierId)
        val carrierShort = carrier?.shortName ?: shipment.carrierId
        val titleText = shipment.displayTitle(carrierShort)
        val statusText = shipment.currentStatusLabel.ifBlank { shipment.currentPhase.label }
        val pipeline = carrier?.stagePipeline.orEmpty()
        val totalSteps = pipeline.size.coerceAtLeast(1)
        val activeIdx = if (shipment.currentPhase == StandardDeliveryPhase.DELIVERED) {
            totalSteps - 1
        } else {
            shipment.currentCarrierStageIndex.coerceIn(0, totalSteps - 1)
        }
        val activeStageName = pipeline.getOrNull(activeIdx)?.stageName ?: shipment.currentPhase.label
        val latest = shipment.events.firstOrNull()

        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        canvas.drawColor(bgColor)

        // Main card container
        val cardRect = RectF(48f, 48f, width - 48f, height - 48f)
        paint.color = cardColor
        paint.style = Paint.Style.FILL
        canvas.drawRoundRect(cardRect, 44f, 44f, paint)
        paint.color = borderColor
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 2.5f
        canvas.drawRoundRect(cardRect, 44f, 44f, paint)
        paint.style = Paint.Style.FILL

        // Header brand pill
        val brandPill = RectF(104f, 108f, 300f, 166f)
        paint.color = brandSoft
        canvas.drawRoundRect(brandPill, 20f, 20f, paint)
        paint.color = brandOnSoft
        paint.textSize = 28f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText("토라박스", 132f, 147f, paint)

        // Status badge on top-right
        paint.textSize = 30f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        val statusW = paint.measureText(statusText) + 56f
        val statusRect = RectF(width - 104f - statusW, 108f, width - 104f, 168f)
        paint.color = Color.argb(34, Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor))
        canvas.drawRoundRect(statusRect, 20f, 20f, paint)
        paint.color = accentColor
        canvas.drawText(statusText, statusRect.left + 28f, 149f, paint)

        // Title
        paint.color = textPrimary
        paint.textSize = 48f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        val clippedTitle = if (titleText.length > 18) titleText.take(17) + "…" else titleText
        canvas.drawText(clippedTitle, 104f, 258f, paint)

        // Carrier & waybill metadata
        paint.color = textSecondary
        paint.textSize = 32f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        canvas.drawText("$carrierShort  ·  ${shipment.waybillNumber}", 104f, 314f, paint)

        // Step label & timestamp
        paint.color = accentColor
        paint.textSize = 30f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText("${activeIdx + 1}/$totalSteps  ·  $activeStageName", 104f, 396f, paint)

        if (latest?.displayTime?.isNotBlank() == true) {
            paint.color = textMuted
            paint.textSize = 26f
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            val tw = paint.measureText(latest.displayTime)
            canvas.drawText(latest.displayTime, width - 104f - tw, 396f, paint)
        }

        // Route Track signature line
        val trackLeft = 112f
        val trackRight = width - 112f
        val trackY = 448f
        val span = trackRight - trackLeft
        val stepX = if (totalSteps > 1) span / (totalSteps - 1) else 0f
        val activeX = trackLeft + stepX * activeIdx

        // Remaining dashed segment
        if (activeIdx < totalSteps - 1) {
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 10f
            paint.strokeCap = Paint.Cap.ROUND
            paint.color = Color.argb(65, Color.red(textMuted), Color.green(textMuted), Color.blue(textMuted))
            paint.pathEffect = DashPathEffect(floatArrayOf(18f, 16f), 0f)
            canvas.drawLine(activeX, trackY, trackRight, trackY, paint)
            paint.pathEffect = null
        }

        // Completed solid segment
        if (activeIdx > 0) {
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 10f
            paint.strokeCap = Paint.Cap.ROUND
            paint.color = accentColor
            canvas.drawLine(trackLeft, trackY, activeX, trackY, paint)
        }

        // Step dots
        paint.style = Paint.Style.FILL
        for (i in 0 until totalSteps) {
            val x = trackLeft + stepX * i
            when {
                i < activeIdx -> {
                    paint.color = accentColor
                    canvas.drawCircle(x, trackY, 12f, paint)
                }
                i == activeIdx -> {
                    paint.color = accentColor
                    canvas.drawCircle(x, trackY, 20f, paint)
                    paint.color = cardColor
                    canvas.drawCircle(x, trackY, 9f, paint)
                }
                else -> {
                    paint.color = Color.argb(90, Color.red(textMuted), Color.green(textMuted), Color.blue(textMuted))
                    canvas.drawCircle(x, trackY, 9f, paint)
                }
            }
        }

        // Latest event summary
        val summaryLine = latest?.let {
            listOf(it.location, it.description).filter { s -> s.isNotBlank() }.joinToString(" · ")
        }.orEmpty().ifBlank { "최신 배송 이력이 업데이트되면 이곳에 표시됩니다." }
        val clippedSummary = if (summaryLine.length > 34) summaryLine.take(33) + "…" else summaryLine
        paint.color = textSecondary
        paint.textSize = 29f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        canvas.drawText(clippedSummary, 104f, 526f, paint)

        // Footer
        paint.color = textMuted
        paint.textSize = 24f
        canvas.drawText("토라박스 · ToraBox", 104f, 588f, paint)

        val dir = File(context.cacheDir, "shares").apply { mkdirs() }
        val file = File(dir, "torabox_share_${shipment.waybillNumber}.png")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        bitmap.recycle()
        return file
    }

    fun shareShipmentCardImage(
        context: Context,
        shipment: ShipmentRecord,
        isDark: Boolean
    ): Result<Unit> = runCatching {
        val file = renderShipmentShareCard(context, shipment, isDark)
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "배송 현황 이미지 카드 공유"))
    }

    fun generateWaybillQrBitmap(
        payload: String,
        sizePx: Int = 640
    ): Bitmap {
        val hints = mapOf(
            EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M,
            EncodeHintType.MARGIN to 1
        )
        val matrix = QRCodeWriter().encode(payload, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val darkInk = Color.parseColor("#111827")
        val pixels = IntArray(sizePx * sizePx)
        for (y in 0 until sizePx) {
            val offset = y * sizePx
            for (x in 0 until sizePx) {
                pixels[offset + x] = if (matrix.get(x, y)) darkInk else Color.WHITE
            }
        }
        bitmap.setPixels(pixels, 0, sizePx, 0, 0, sizePx, sizePx)
        return bitmap
    }
}

@Composable
fun QrCodeShareDialog(
    shipment: ShipmentRecord?,
    onDismiss: () -> Unit,
    onCopied: () -> Unit = {}
) {
    if (shipment == null) return
    val colors = ToraTheme.colors
    val typo = ToraTheme.typography
    @Suppress("DEPRECATION")
    val clipboardManager = LocalClipboardManager.current
    val haptic = LocalHapticFeedback.current
    val carrierShort = KoreanCarrierCatalog.findById(shipment.carrierId)?.shortName ?: shipment.carrierId
    val qrBitmap = remember(shipment.waybillNumber) {
        runCatching {
            ShipmentShareRenderer.generateWaybillQrBitmap(shipment.waybillNumber, 560)
        }.getOrNull()
    }

    ToraDialog(
        show = true,
        title = "송장 QR 코드 공유",
        summary = "다른 기기의 토라박스 바코드·QR 스캐너로 바로 등록할 수 있습니다.",
        onDismissRequest = onDismiss
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(216.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(androidx.compose.ui.graphics.Color.White)
                    .padding(14.dp),
                contentAlignment = Alignment.Center
            ) {
                if (qrBitmap != null) {
                    Image(
                        bitmap = qrBitmap.asImageBitmap(),
                        contentDescription = "송장 QR 코드",
                        modifier = Modifier.size(188.dp)
                    )
                }
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                BasicText(
                    text = shipment.displayTitle(carrierShort),
                    style = typo.bodyMedium.copy(
                        color = colors.textPrimary,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center
                    )
                )
                BasicText(
                    text = "$carrierShort · ${formatReadableWaybill(shipment.waybillNumber)}",
                    style = typo.labelMedium.copy(
                        color = colors.textSecondary,
                        fontFeatureSettings = "tnum",
                        textAlign = TextAlign.Center
                    )
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ToraButton(
                    text = "송장번호 복사",
                    onClick = {
                        clipboardManager.setText(AnnotatedString(shipment.waybillNumber))
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onCopied()
                    },
                    variant = ToraButtonVariant.Secondary,
                    modifier = Modifier.weight(1f)
                )
                ToraButton(
                    text = "닫기",
                    onClick = onDismiss,
                    variant = ToraButtonVariant.Primary,
                    modifier = Modifier.weight(0.8f)
                )
            }
        }
    }
}
