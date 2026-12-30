package com.x2tora.torabox.domain

import android.content.Context
import com.x2tora.torabox.domain.tracking.CarrierTrackerRegistry
import com.x2tora.torabox.domain.tracking.CjLogisticsAdapter
import com.x2tora.torabox.domain.tracking.ConvenienceStoreAdapter
import com.x2tora.torabox.domain.tracking.CoupangClsAdapter
import com.x2tora.torabox.domain.tracking.DaesinAdapter
import com.x2tora.torabox.domain.tracking.HanjinAdapter
import com.x2tora.torabox.domain.tracking.KoreaPostAdapter
import com.x2tora.torabox.domain.tracking.LogenAdapter
import com.x2tora.torabox.domain.tracking.LotteAdapter
import com.x2tora.torabox.domain.tracking.TrackingHttpSupport
import com.x2tora.torabox.model.CarrierCategory
import com.x2tora.torabox.model.CarrierInfo
import com.x2tora.torabox.model.StandardDeliveryPhase
import com.x2tora.torabox.model.TrackingEvent
import com.x2tora.torabox.model.TrackingResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.URLEncoder

enum class TrackingFailureKind {
    INVALID_WAYBILL,
    NOT_REGISTERED,
    NETWORK_ERROR,
    TIMEOUT,
    CAPTCHA_OR_LOGIN_REQUIRED
}

class TrackingFailureException(
    val kind: TrackingFailureKind,
    override val message: String
) : IllegalStateException(message)

/**
 * Multi-tier parcel tracking orchestrator delegating direct carrier lookups
 * to modular adapters in [CarrierTrackerRegistry].
 */
object ParcelTrackingEngine {

    private val trackingSemaphore = Semaphore(3)

    suspend fun track(
        carrier: CarrierInfo,
        rawWaybill: String,
        sweetTrackerApiKey: String = "",
        customTrackerEndpoint: String = "https://apis.tracker.delivery",
        appContext: Context? = null,
        personalCustomsCode: String = "",
        allowWebViewFallback: Boolean = true
    ): Result<TrackingResult> = withContext(Dispatchers.IO) {
        val startedMs = System.currentTimeMillis()
        val waybill = WaybillDetector.normalizeWaybill(rawWaybill)
        if (waybill.isBlank()) {
            return@withContext Result.failure(
                TrackingFailureException(TrackingFailureKind.INVALID_WAYBILL, "송장번호를 입력해 주세요")
            )
        }

        fun withLatency(res: TrackingResult): TrackingResult =
            res.copy(latencyMs = (System.currentTimeMillis() - startedMs).coerceAtLeast(1L))

        var sawTimeout = false
        var sawNetworkError = false
        var sawCaptcha = false

        fun recordFailure(err: Throwable) {
            when (err) {
                is SocketTimeoutException -> sawTimeout = true
                is IOException -> sawNetworkError = true
            }
        }

        val httpResult = trackingSemaphore.withPermit {
            // 1. Optional SweetTracker API (73+ domestic carriers)
            val trimmedKey = sweetTrackerApiKey.trim()
            if (trimmedKey.isNotEmpty() && carrier.sweetTrackerCode.all(Char::isDigit)) {
                val stAttempt = runCatching { querySweetTracker(carrier, waybill, trimmedKey) }
                stAttempt.exceptionOrNull()?.let(::recordFailure)
                val stResult = stAttempt.getOrNull()
                if (stResult != null && (stResult.events.isNotEmpty() || stResult.itemName.isNotBlank())) {
                    return@withPermit stResult
                }
            }

            // 2. Modular Direct Carrier Adapters (no API key required)
            val directAttempt = runCatching { CarrierTrackerRegistry.queryDirect(carrier, waybill) }
            directAttempt.exceptionOrNull()?.let(::recordFailure)
            val directResult = directAttempt.getOrNull()
            if (directResult != null && (directResult.events.isNotEmpty() || directResult.itemName.isNotBlank() || directResult.senderName.isNotBlank())) {
                return@withPermit directResult
            }

            // 3. Universal public tracker.delivery REST endpoint fallback
            val trackerId = carrier.trackerDeliveryId
            if (!trackerId.isNullOrBlank()) {
                val fallback = runCatching { queryTrackerDeliveryRest(carrier, waybill, customTrackerEndpoint) }
                fallback.exceptionOrNull()?.let(::recordFailure)
                val res = fallback.getOrNull()
                if (res != null && res.events.isNotEmpty()) {
                    return@withPermit res
                }
            }

            // 4. Convenience-store parcels (GS25/CU) CJ Logistics fallback
            if (carrier.id == "kr.cvsnet" || carrier.id == "kr.cupost") {
                val cjCarrier = KoreanCarrierCatalog.findById("kr.cjlogistics")
                if (cjCarrier != null) {
                    val cjAttempt = runCatching { CjLogisticsAdapter.query(cjCarrier, waybill) }
                    cjAttempt.exceptionOrNull()?.let(::recordFailure)
                    val cjRes = cjAttempt.getOrNull()
                    if (cjRes != null && (cjRes.events.isNotEmpty() || cjRes.itemName.isNotBlank())) {
                        return@withPermit cjRes.copy(
                            carrierId = carrier.id,
                            serviceType = cjRes.serviceType.ifBlank { "${carrier.shortName} 연계배송" }
                        )
                    }
                }
            }

            // 5. UNI-PASS Korea Customs lookup for international shipments
            if (carrier.category == CarrierCategory.INTERNATIONAL || carrier.id == "kr.epost.ems") {
                val customsAttempt = runCatching {
                    UniPassCustomsClient.queryCustomsProgress(carrier, waybill, personalCustomsCode)
                }
                customsAttempt.exceptionOrNull()?.let(::recordFailure)
                val customsRes = customsAttempt.getOrNull()
                if (customsRes != null && customsRes.events.isNotEmpty()) {
                    return@withPermit customsRes
                }
            }
            null
        }
        if (httpResult != null) {
            return@withContext Result.success(withLatency(httpResult))
        }

        // 6. Offscreen WebView JS-rendered fallback when HTTP endpoints returned empty
        if (appContext != null && allowWebViewFallback) {
            val webOutcome = runCatching {
                HiddenWebViewScraper.fetchTrackingOutcome(appContext, carrier, waybill)
            }.getOrDefault(WebViewScrapeOutcome.Empty)
            when (webOutcome) {
                is WebViewScrapeOutcome.Success ->
                    return@withContext Result.success(withLatency(webOutcome.result))
                WebViewScrapeOutcome.BlockedByCaptcha -> sawCaptcha = true
                WebViewScrapeOutcome.Empty -> Unit
            }
        }

        Result.failure(
            classifyTrackingFailure(
                carrierShortName = carrier.shortName,
                waybill = waybill,
                sawCaptcha = sawCaptcha,
                sawTimeout = sawTimeout,
                sawNetworkError = sawNetworkError
            )
        )
    }

    internal fun classifyTrackingFailure(
        carrierShortName: String,
        waybill: String,
        sawCaptcha: Boolean,
        sawTimeout: Boolean,
        sawNetworkError: Boolean
    ): TrackingFailureException = when {
        sawCaptcha -> TrackingFailureException(
            TrackingFailureKind.CAPTCHA_OR_LOGIN_REQUIRED,
            "${carrierShortName} 조회 페이지에 보안문자(CAPTCHA) 또는 로그인 확인이 필요합니다. 공식 웹 조회에서 직접 확인해 주세요."
        )
        sawTimeout -> TrackingFailureException(
            TrackingFailureKind.TIMEOUT,
            "${carrierShortName} 서버 응답 시간이 초과되었습니다. 잠시 후 다시 시도해 주세요."
        )
        sawNetworkError -> TrackingFailureException(
            TrackingFailureKind.NETWORK_ERROR,
            "네트워크 연결이 불안정해 ${carrierShortName} 조회에 실패했습니다. 연결 상태를 확인해 주세요."
        )
        else -> TrackingFailureException(
            TrackingFailureKind.NOT_REGISTERED,
            "${carrierShortName}에 송장번호(${waybill})가 아직 전산 등록되지 않았거나 번호가 일치하지 않습니다."
        )
    }

    suspend fun probeAndTrackWaybill(
        rawWaybill: String,
        carrierHintId: String? = null,
        sweetTrackerApiKey: String = "",
        customTrackerEndpoint: String = "https://apis.tracker.delivery",
        appContext: Context? = null,
        personalCustomsCode: String = ""
    ): Result<TrackingResult> = coroutineScope {
        val waybill = WaybillDetector.normalizeWaybill(rawWaybill)
        val candidates = WaybillDetector.recommendCarriers(waybill, carrierHintId)
            .map { it.carrier }
            .distinctBy { it.id }
            .take(6)

        if (candidates.isEmpty()) {
            return@coroutineScope Result.failure(IllegalArgumentException("추측 가능한 택배사 형식이 아닙니다"))
        }

        val deferredResults = candidates.map { candidate ->
            async(Dispatchers.IO) {
                track(
                    carrier = candidate,
                    rawWaybill = waybill,
                    sweetTrackerApiKey = sweetTrackerApiKey,
                    customTrackerEndpoint = customTrackerEndpoint,
                    appContext = appContext,
                    personalCustomsCode = personalCustomsCode
                ).getOrNull()
            }
        }
        val hits = deferredResults.awaitAll().filterNotNull()
        val best = hits.maxByOrNull { hit ->
            var score = hit.events.size * 10
            if (hit.itemName.isNotBlank()) score += 25
            if (hit.senderName.isNotBlank()) score += 15
            score
        }
        if (best != null) {
            Result.success(best)
        } else {
            Result.failure(
                IllegalStateException("추천된 ${candidates.size}개 택배사에서 아직 등록된 배송 이력을 찾지 못했습니다.")
            )
        }
    }

    // Backwards-compatible parser facade delegating to modular adapters
    fun parseCjNextRestJson(carrier: CarrierInfo, waybill: String, waybillJsonText: String, detailJsonText: String): TrackingResult? =
        CjLogisticsAdapter.parseNextRestJson(carrier, waybill, waybillJsonText, detailJsonText)

    fun parseCjLegacyDetailJson(carrier: CarrierInfo, waybill: String, jsonText: String): TrackingResult? =
        CjLogisticsAdapter.parseLegacyDetailJson(carrier, waybill, jsonText)

    fun parseKoreaPostHtml(carrier: CarrierInfo, waybill: String, html: String): TrackingResult? =
        KoreaPostAdapter.parseHtml(carrier, waybill, html)

    fun parseHanjinHtml(carrier: CarrierInfo, waybill: String, html: String): TrackingResult? =
        HanjinAdapter.parseHtml(carrier, waybill, html)

    fun parseLotteOpenApiJson(carrier: CarrierInfo, waybill: String, jsonText: String): TrackingResult? =
        LotteAdapter.parseOpenApiJson(carrier, waybill, jsonText)

    fun parseLogenHtml(carrier: CarrierInfo, waybill: String, html: String): TrackingResult? =
        LogenAdapter.parseHtml(carrier, waybill, html)

    fun parseCvsnetHtml(carrier: CarrierInfo, waybill: String, html: String): TrackingResult? =
        ConvenienceStoreAdapter.parseCvsnetHtml(carrier, waybill, html)

    fun parseCoupangClsHtml(carrier: CarrierInfo, waybill: String, html: String): TrackingResult? =
        CoupangClsAdapter.parseHtml(carrier, waybill, html)

    fun parseDaesinHtml(carrier: CarrierInfo, waybill: String, html: String): TrackingResult? =
        DaesinAdapter.parseHtml(carrier, waybill, html)

    suspend fun queryTrackerDeliveryRest(
        carrier: CarrierInfo,
        waybill: String,
        baseEndpoint: String
    ): TrackingResult? {
        val trackerId = carrier.trackerDeliveryId ?: return null
        val cleanBase = baseEndpoint.trimEnd('/').ifBlank { "https://apis.tracker.delivery" }
        val url = "$cleanBase/carriers/${URLEncoder.encode(trackerId, "UTF-8")}/tracks/${URLEncoder.encode(waybill, "UTF-8")}"
        val reply = TrackingHttpSupport.httpGetSuspend(url)
        if (reply.statusCode !in 200..299) return null
        val root = runCatching { JSONObject(reply.body) }.getOrNull() ?: return null
        val fromName = TrackingHttpSupport.cleanValue(root.optJSONObject("from")?.optString("name"))
        val toName = TrackingHttpSupport.cleanValue(root.optJSONObject("to")?.optString("name"))
        val progresses = root.optJSONArray("progresses") ?: JSONArray()
        val events = mutableListOf<TrackingEvent>()
        for (i in 0 until progresses.length()) {
            val p = progresses.optJSONObject(i) ?: continue
            val statusText = TrackingHttpSupport.cleanValue(p.optJSONObject("status")?.optString("text")).ifBlank { "이동중" }
            val timeRaw = TrackingHttpSupport.cleanValue(p.optString("time"))
            val dispTime = timeRaw.replace("T", " ").replace("-", ".").take(16)
            val loc = TrackingHttpSupport.cleanValue(p.optJSONObject("location")?.optString("name"))
            val desc = TrackingHttpSupport.cleanValue(p.optString("description"))
            val phase = KoreanCarrierCatalog.inferPhaseFromText(statusText)
            val stageIdx = KoreanCarrierCatalog.resolveStageForStatus(carrier, statusText, phase)
            events += TrackingEvent(
                timeIso = timeRaw,
                displayTime = dispTime,
                statusName = statusText,
                phase = phase,
                carrierStageIndex = stageIdx,
                location = loc,
                description = desc
            )
        }
        val stateText = TrackingHttpSupport.cleanValue(root.optJSONObject("state")?.optString("text"))
        if (events.isEmpty() && stateText.isBlank()) return null
        val sorted = events.sortedByDescending { it.displayTime }
        val latest = sorted.firstOrNull()
        return TrackingResult(
            carrierId = carrier.id,
            waybillNumber = waybill,
            senderName = fromName,
            recipientName = toName,
            currentStatusLabel = latest?.statusName ?: stateText.ifBlank { "조회 완료" },
            currentPhase = latest?.phase ?: KoreanCarrierCatalog.inferPhaseFromText(stateText),
            currentCarrierStageIndex = latest?.carrierStageIndex ?: 0,
            events = sorted,
            syncSource = "Delivery Tracker 통합조회"
        )
    }

    private suspend fun querySweetTracker(
        carrier: CarrierInfo,
        waybill: String,
        apiKey: String
    ): TrackingResult? {
        val url = "https://info.sweettracker.co.kr/api/v1/trackingInfo" +
            "?t_key=${URLEncoder.encode(apiKey, "UTF-8")}" +
            "&t_code=${URLEncoder.encode(carrier.sweetTrackerCode, "UTF-8")}" +
            "&t_invoice=${URLEncoder.encode(waybill, "UTF-8")}"
        val reply = TrackingHttpSupport.httpGetSuspend(url)
        val root = runCatching { JSONObject(reply.body) }.getOrNull() ?: return null
        if (root.optBoolean("status", true) == false && root.optString("code").isNotBlank()) return null

        val itemName = TrackingHttpSupport.cleanValue(root.optString("itemName"))
        val senderName = TrackingHttpSupport.cleanValue(root.optString("senderName"))
        val receiverName = TrackingHttpSupport.cleanValue(root.optString("receiverName"))
        val details = root.optJSONArray("trackingDetails") ?: JSONArray()
        val events = mutableListOf<TrackingEvent>()
        for (i in 0 until details.length()) {
            val row = details.optJSONObject(i) ?: continue
            val timeString = TrackingHttpSupport.cleanValue(row.optString("timeString")).replace("-", ".").take(16)
            val kind = TrackingHttpSupport.cleanValue(row.optString("kind")).ifBlank { "이동중" }
            val where = TrackingHttpSupport.cleanValue(row.optString("where"))
            val telno = TrackingHttpSupport.cleanValue(row.optString("telno"))
            val telno2 = TrackingHttpSupport.cleanValue(row.optString("telno2"))
            val manName = TrackingHttpSupport.cleanValue(row.optString("manName"))
            val phase = KoreanCarrierCatalog.inferPhaseFromText(kind)
            val stageIdx = KoreanCarrierCatalog.resolveStageForStatus(carrier, kind, phase)
            events += TrackingEvent(
                timeIso = timeString,
                displayTime = timeString,
                statusName = kind,
                phase = phase,
                carrierStageIndex = stageIdx,
                location = where,
                branchPhone = telno,
                driverName = manName,
                driverPhone = telno2,
                description = kind
            )
        }
        if (events.isEmpty() && itemName.isBlank() && senderName.isBlank()) return null
        val sorted = events.sortedByDescending { it.displayTime }
        val latest = sorted.firstOrNull()
        return TrackingResult(
            carrierId = carrier.id,
            waybillNumber = waybill,
            itemName = itemName,
            senderName = senderName,
            recipientName = receiverName,
            accepterName = TrackingHttpSupport.cleanValue(root.optString("receiverAddr")),
            currentStatusLabel = latest?.statusName ?: "조회 완료",
            currentPhase = latest?.phase ?: StandardDeliveryPhase.PREPARING,
            currentCarrierStageIndex = latest?.carrierStageIndex ?: 0,
            events = sorted,
            syncSource = "스마트택배 API"
        )
    }
}
