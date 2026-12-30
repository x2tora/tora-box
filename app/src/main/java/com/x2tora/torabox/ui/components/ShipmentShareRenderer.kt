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
import android.os.Build
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import com.x2tora.torabox.R
import com.x2tora.torabox.domain.KoreanCarrierCatalog
import com.x2tora.torabox.model.ShipmentRecord
import com.x2tora.torabox.model.StandardDeliveryPhase
import com.x2tora.torabox.ui.theme.iris.ToraIrisTheme
import dev.irisui.buttons.IrisPrimaryButton
import dev.irisui.buttons.IrisSecondaryButton
import dev.irisui.core.IrisText
import dev.irisui.core.IrisTheme
import dev.irisui.effects.IrisHaptic
import dev.irisui.effects.LocalColorOSHaptics
import dev.irisui.popups.IrisDialogContainer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

object ShipmentShareRenderer {

    @Volatile
    private var cachedWantedBase: Typeface? = null

    private fun resolveWantedTypeface(context: Context, weight: Int): Typeface {
        val base = cachedWantedBase ?: runCatching {
            ResourcesCompat.getFont(context.applicationContext, R.font.wanted_sans_variable)
        }.getOrNull()?.also { cachedWantedBase = it }
        if (base != null) {
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                Typeface.create(base, weight, false)
            } else {
                Typeface.create(base, if (weight >= 600) Typeface.BOLD else Typeface.NORMAL)
            }
        }
        return Typeface.create(Typeface.DEFAULT, if (weight >= 600) Typeface.BOLD else Typeface.NORMAL)
    }

    fun renderShipmentShareCard(
        context: Context,
        shipment: ShipmentRecord,
        isDark: Boolean
    ): File {
        val width = 1080
        val height = 680
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // ColorOS 17 palette
        val bgColor = if (isDark) Color.parseColor("#0B0A14") else Color.parseColor("#F4F3FA")
        val cardColor = if (isDark) Color.parseColor("#141222") else Color.parseColor("#FFFFFF")
        val borderColor = if (isDark) Color.parseColor("#24FFFFFF") else Color.parseColor("#0F000000")
        val textPrimary = if (isDark) Color.parseColor("#E6FFFFFF") else Color.parseColor("#E6000000")
        val textSecondary = if (isDark) Color.parseColor("#8AFFFFFF") else Color.parseColor("#8A000000")
        val textMuted = if (isDark) Color.parseColor("#59FFFFFF") else Color.parseColor("#59000000")
        val brandColor = if (isDark) Color.parseColor("#7A5AF8") else Color.parseColor("#6038FF")
        val brandSoft = if (isDark) Color.parseColor("#251D4A") else Color.parseColor("#EDE9FE")
        val brandOnSoft = if (isDark) Color.parseColor("#A892FF") else Color.parseColor("#522CE8")

        val accentColor = when (shipment.currentPhase) {
            StandardDeliveryPhase.DELIVERED -> if (isDark) Color.parseColor("#34D399") else Color.parseColor("#00A859")
            StandardDeliveryPhase.OUT_FOR_DELIVERY -> if (isDark) Color.parseColor("#FFB020") else Color.parseColor("#E68A00")
            StandardDeliveryPhase.EXCEPTION -> if (isDark) Color.parseColor("#FF6C61") else Color.parseColor("#DB382C")
            StandardDeliveryPhase.IN_TRANSIT,
            StandardDeliveryPhase.ARRIVED_AT_BRANCH,
            StandardDeliveryPhase.PICKED_UP -> if (isDark) Color.parseColor("#7A5AF8") else Color.parseColor("#6038FF")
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

        val cardRect = RectF(48f, 48f, width - 48f, height - 48f)
        paint.color = cardColor
        paint.style = Paint.Style.FILL
        canvas.drawRoundRect(cardRect, 54f, 54f, paint)
        paint.color = borderColor
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 2f
        canvas.drawRoundRect(cardRect, 54f, 54f, paint)
        paint.style = Paint.Style.FILL

        val boldFace = resolveWantedTypeface(context, 700)
        val regularFace = resolveWantedTypeface(context, 400)

        val brandPill = RectF(104f, 108f, 300f, 166f)
        paint.color = brandSoft
        canvas.drawRoundRect(brandPill, 29f, 29f, paint)
        paint.color = brandOnSoft
        paint.textSize = 28f
        paint.typeface = boldFace
        canvas.drawText("토라박스", 132f, 147f, paint)

        paint.textSize = 30f
        paint.typeface = boldFace
        val statusW = paint.measureText(statusText) + 56f
        val statusRect = RectF(width - 104f - statusW, 108f, width - 104f, 168f)
        paint.color = Color.argb(34, Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor))
        canvas.drawRoundRect(statusRect, 30f, 30f, paint)
        paint.color = accentColor
        canvas.drawText(statusText, statusRect.left + 28f, 149f, paint)

        paint.color = textPrimary
        paint.textSize = 48f
        paint.typeface = boldFace
        val clippedTitle = if (titleText.length > 18) titleText.take(17) + "…" else titleText
        canvas.drawText(clippedTitle, 104f, 258f, paint)

        paint.color = textSecondary
        paint.textSize = 32f
        paint.typeface = regularFace
        canvas.drawText("$carrierShort  ·  ${shipment.waybillNumber}", 104f, 314f, paint)

        paint.color = accentColor
        paint.textSize = 30f
        paint.typeface = boldFace
        canvas.drawText("${activeIdx + 1}/$totalSteps  ·  $activeStageName", 104f, 396f, paint)

        if (latest?.displayTime?.isNotBlank() == true) {
            paint.color = textMuted
            paint.textSize = 26f
            paint.typeface = regularFace
            val tw = paint.measureText(latest.displayTime)
            canvas.drawText(latest.displayTime, width - 104f - tw, 396f, paint)
        }

        val trackLeft = 112f
        val trackRight = width - 112f
        val trackY = 448f
        val span = trackRight - trackLeft
        val stepX = if (totalSteps > 1) span / (totalSteps - 1) else 0f
        val activeX = trackLeft + stepX * activeIdx

        if (activeIdx < totalSteps - 1) {
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 10f
            paint.strokeCap = Paint.Cap.ROUND
            paint.color = Color.argb(65, Color.red(textMuted), Color.green(textMuted), Color.blue(textMuted))
            paint.pathEffect = DashPathEffect(floatArrayOf(18f, 16f), 0f)
            canvas.drawLine(activeX, trackY, trackRight, trackY, paint)
            paint.pathEffect = null
        }

        if (activeIdx > 0) {
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 10f
            paint.strokeCap = Paint.Cap.ROUND
            paint.color = accentColor
            canvas.drawLine(trackLeft, trackY, activeX, trackY, paint)
        }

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

        val summaryLine = latest?.let {
            listOf(it.location, it.description).filter { s -> s.isNotBlank() }.joinToString(" · ")
        }.orEmpty().ifBlank { "최신 배송 이력이 업데이트되면 이곳에 표시됩니다." }
        val clippedSummary = if (summaryLine.length > 34) summaryLine.take(33) + "…" else summaryLine
        paint.color = textSecondary
        paint.textSize = 29f
        paint.typeface = regularFace
        canvas.drawText(clippedSummary, 104f, 526f, paint)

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

    suspend fun shareShipmentCardImageAsync(
        context: Context,
        shipment: ShipmentRecord,
        isDark: Boolean
    ): Result<Unit> {
        val appContext = context.applicationContext
        val uriResult = withContext(Dispatchers.IO) {
            runCatching {
                val file = renderShipmentShareCard(appContext, shipment, isDark)
                FileProvider.getUriForFile(appContext, "${appContext.packageName}.fileprovider", file)
            }
        }
        return withContext(Dispatchers.Main) {
            uriResult.mapCatching { uri ->
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "image/png"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(Intent.createChooser(intent, "배송 현황 이미지 카드 공유"))
            }
        }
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
    val colors = IrisTheme.colors
    val typo = ToraIrisTheme.typography
    val shapes = IrisTheme.shapes
    @Suppress("DEPRECATION")
    val clipboardManager = LocalClipboardManager.current
    val irisHaptics = LocalColorOSHaptics.current

    IrisDialogContainer(
        visible = shipment != null,
        onDismissRequest = onDismiss
    ) {
        if (shipment == null) return@IrisDialogContainer
        val carrierShort = KoreanCarrierCatalog.findById(shipment.carrierId)?.shortName ?: shipment.carrierId
        val qrBitmap = remember(shipment.waybillNumber) {
            runCatching {
                ShipmentShareRenderer.generateWaybillQrBitmap(shipment.waybillNumber, 560)
            }.getOrNull()
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            IrisText(
                text = "송장 QR 코드 공유",
                style = typo.titleLarge,
                color = colors.content,
                textAlign = TextAlign.Center
            )
            IrisText(
                text = "다른 기기의 토라박스 바코드·QR 스캐너로 바로 등록할 수 있습니다.",
                style = typo.bodySmall,
                color = colors.contentSecondary,
                textAlign = TextAlign.Center
            )
            Box(
                modifier = Modifier
                    .size(216.dp)
                    .clip(shapes.card)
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
                IrisText(
                    text = shipment.displayTitle(carrierShort),
                    style = typo.titleMedium,
                    color = colors.content,
                    textAlign = TextAlign.Center
                )
                IrisText(
                    text = "$carrierShort · ${formatReadableWaybill(shipment.waybillNumber)}",
                    style = typo.bodySmall.copy(fontFeatureSettings = "tnum"),
                    color = colors.contentSecondary,
                    textAlign = TextAlign.Center
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                IrisSecondaryButton(
                    text = "번호 복사",
                    onClick = {
                        clipboardManager.setText(AnnotatedString(shipment.waybillNumber))
                        irisHaptics.perform(IrisHaptic.Tick)
                        onCopied()
                    },
                    modifier = Modifier.weight(1f)
                )
                IrisPrimaryButton(
                    text = "닫기",
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}
