package com.x2tora.torabox.domain.tracking

import com.x2tora.torabox.domain.KoreanCarrierCatalog
import com.x2tora.torabox.domain.tracking.TrackingHttpSupport.cleanValue
import com.x2tora.torabox.domain.tracking.TrackingHttpSupport.extractDriverInfo
import com.x2tora.torabox.domain.tracking.TrackingHttpSupport.extractTdTextsPreserveBreaks
import com.x2tora.torabox.domain.tracking.TrackingHttpSupport.extractThTdMap
import com.x2tora.torabox.domain.tracking.TrackingHttpSupport.extractTrs
import com.x2tora.torabox.domain.tracking.TrackingHttpSupport.formatDateTimePair
import com.x2tora.torabox.domain.tracking.TrackingHttpSupport.httpGetSuspend
import com.x2tora.torabox.domain.tracking.TrackingHttpSupport.httpPostSuspend
import com.x2tora.torabox.domain.tracking.TrackingHttpSupport.stripTags
import com.x2tora.torabox.model.CarrierInfo
import com.x2tora.torabox.model.StandardDeliveryPhase
import com.x2tora.torabox.model.TrackingEvent
import com.x2tora.torabox.model.TrackingResult
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.URLEncoder

object CjLogisticsAdapter : CarrierTrackerAdapter {
    override val supportedCarrierIds = setOf("kr.cjlogistics", "kr.cjlogistics.intl")

    override suspend fun query(carrier: CarrierInfo, waybill: String): TrackingResult? {
        val encoded = URLEncoder.encode(waybill, "UTF-8")
        var restError: IOException? = null
        val restParsed = try {
            val waybillReply = httpPostSuspend(
                urlStr = "https://trace.cjlogistics.com/next/rest/selectTrackingWaybil.do",
                formBody = "wblNo=$encoded"
            )
            val detailReply = httpPostSuspend(
                urlStr = "https://trace.cjlogistics.com/next/rest/selectTrackingDetailList.do",
                formBody = "wblNo=$encoded"
            )
            parseNextRestJson(carrier, waybill, waybillReply.body, detailReply.body)
        } catch (e: IOException) {
            restError = e
            null
        }
        if (restParsed != null) return restParsed

        return try {
            val initPage = httpGetSuspend("https://www.cjlogistics.com/ko/tool/parcel/tracking")
            val csrf = Regex("""name=["']_csrf["'][^>]*value=["']([^"']+)["']""")
                .find(initPage.body)?.groupValues?.getOrNull(1)
                ?: Regex("""value=["']([^"']+)["'][^>]*name=["']_csrf["']""")
                    .find(initPage.body)?.groupValues?.getOrNull(1)
                ?: run {
                    if (restError != null) throw restError
                    return null
                }
            val postUrl = "https://www.cjlogistics.com/ko/tool/parcel/tracking-detail?paramInvcNo=$encoded&_csrf=${URLEncoder.encode(csrf, "UTF-8")}"
            val detailJsonReply = httpPostSuspend(postUrl, "", cookies = initPage.cookies)
            parseLegacyDetailJson(carrier, waybill, detailJsonReply.body)
        } catch (e: IOException) {
            throw restError ?: e
        }
    }

    fun parseNextRestJson(
        carrier: CarrierInfo,
        waybill: String,
        waybillJsonText: String,
        detailJsonText: String
    ): TrackingResult? {
        val wbRoot = runCatching { JSONObject(waybillJsonText) }.getOrNull()
        val dtRoot = runCatching { JSONObject(detailJsonText) }.getOrNull()
        val wbData = wbRoot?.optJSONObject("data")
        val dtData = dtRoot?.optJSONObject("data")
        val list = dtData?.optJSONArray("svcOutList") ?: JSONArray()
        if (wbData == null && list.length() == 0) return null

        val repGoods = wbData?.optString("repGoodsNm", "").orEmpty().trim()
        val dtlGoods = wbData?.optString("goodsDtlNm", "").orEmpty().trim()
        val itemName = listOf(repGoods, dtlGoods).filter { it.isNotBlank() && it != "null" }.distinct().joinToString(" ")
        val qty = cleanValue(wbData?.optString("qty"))
        val senderName = cleanValue(wbData?.optString("sndrNm"))
        val senderPhone = cleanValue(wbData?.optString("sndrClphno"))
        val senderAddr = cleanValue(wbData?.optString("sndrAddr"))
        val recipientName = cleanValue(wbData?.optString("rcvrNm"))
        val recipientPhone = cleanValue(wbData?.optString("rcvrClphno"))
        val recipientAddr = cleanValue(wbData?.optString("rcvrAddr"))
        val accepterName = listOf(cleanValue(wbData?.optString("acprNm")), cleanValue(wbData?.optString("acprRlpDnm")))
            .filter { it.isNotBlank() }
            .joinToString(" · ")

        val events = mutableListOf<TrackingEvent>()
        for (i in 0 until list.length()) {
            val row = list.optJSONObject(i) ?: continue
            val workDt = cleanValue(row.optString("workDt"))
            val workHms = cleanValue(row.optString("workHms"))
            val branNm = cleanValue(row.optString("branNm"))
            val tel = cleanValue(row.optString("procBranTelNo"))
            val statusName = cleanValue(row.optString("crgStDnm")).ifBlank { "이동중" }
            val desc = cleanValue(row.optString("crgStDcdVal"))
            val partner = cleanValue(row.optString("patnBranNm"))
            val fullDesc = buildString {
                append(desc)
                if (partner.isNotBlank()) {
                    if (isNotEmpty()) append(" · ")
                    append("상대점소: $partner")
                }
            }
            val (driverName, driverPhone) = extractDriverInfo("$desc $statusName")
            val phase = KoreanCarrierCatalog.inferPhaseFromText(statusName)
            val stageIdx = KoreanCarrierCatalog.resolveStageForStatus(carrier, statusName, phase)
            val formattedTime = formatDateTimePair(workDt, workHms)
            events += TrackingEvent(
                timeIso = formattedTime,
                displayTime = formattedTime,
                statusName = statusName,
                phase = phase,
                carrierStageIndex = stageIdx,
                location = branNm,
                branchPhone = tel,
                driverName = driverName,
                driverPhone = driverPhone,
                description = fullDesc
            )
        }
        val sortedEvents = events.sortedByDescending { it.displayTime }
        val latest = sortedEvents.firstOrNull()
        return TrackingResult(
            carrierId = carrier.id,
            waybillNumber = waybill,
            itemName = itemName,
            itemQuantity = qty,
            senderName = senderName,
            senderPhone = senderPhone,
            senderAddress = senderAddr,
            recipientName = recipientName,
            recipientPhone = recipientPhone,
            recipientAddress = recipientAddr,
            accepterName = accepterName,
            originWaybill = cleanValue(wbData?.optString("ognWblno")),
            returnWaybill = cleanValue(wbData?.optString("rtnWblno")),
            currentStatusLabel = latest?.statusName ?: "조회 완료",
            currentPhase = latest?.phase ?: StandardDeliveryPhase.PREPARING,
            currentCarrierStageIndex = latest?.carrierStageIndex ?: 0,
            events = sortedEvents,
            syncSource = "CJ대한통운 직접조회"
        )
    }

    fun parseLegacyDetailJson(carrier: CarrierInfo, waybill: String, jsonText: String): TrackingResult? {
        val root = runCatching { JSONObject(jsonText) }.getOrNull() ?: return null
        val parcelResult = root.optJSONObject("parcelResultMap")?.optJSONArray("resultList")?.optJSONObject(0)
        val detailArray = root.optJSONObject("parcelDetailResultMap")?.optJSONArray("resultList") ?: JSONArray()
        if (parcelResult == null && detailArray.length() == 0) return null

        val events = mutableListOf<TrackingEvent>()
        for (i in 0 until detailArray.length()) {
            val row = detailArray.optJSONObject(i) ?: continue
            val scanNm = cleanValue(row.optString("scanNm")).ifBlank { "이동중" }
            val crgNm = cleanValue(row.optString("crgNm"))
            val loc = cleanValue(row.optString("regBranNm"))
            val dTime = cleanValue(row.optString("dTime")).removeSuffix(".0")
            val (driverName, driverPhone) = extractDriverInfo(crgNm)
            val phase = when (cleanValue(row.optString("crgSt"))) {
                "11" -> StandardDeliveryPhase.PICKED_UP
                "21", "41", "42", "44" -> StandardDeliveryPhase.IN_TRANSIT
                "82" -> StandardDeliveryPhase.OUT_FOR_DELIVERY
                "91" -> StandardDeliveryPhase.DELIVERED
                else -> KoreanCarrierCatalog.inferPhaseFromText(scanNm)
            }
            val stageIdx = KoreanCarrierCatalog.resolveStageForStatus(carrier, scanNm, phase)
            val dispTime = dTime.replace("-", ".")
            events += TrackingEvent(
                timeIso = dTime,
                displayTime = dispTime.take(16),
                statusName = scanNm,
                phase = phase,
                carrierStageIndex = stageIdx,
                location = loc,
                driverName = driverName,
                driverPhone = driverPhone,
                description = crgNm
            )
        }
        val sorted = events.sortedByDescending { it.displayTime }
        val latest = sorted.firstOrNull()
        return TrackingResult(
            carrierId = carrier.id,
            waybillNumber = waybill,
            itemName = cleanValue(parcelResult?.optString("itemNm")),
            itemQuantity = cleanValue(parcelResult?.optString("qty")),
            senderName = cleanValue(parcelResult?.optString("sendrNm")),
            recipientName = cleanValue(parcelResult?.optString("rcvrNm")),
            serviceType = cleanValue(parcelResult?.optString("nsDlvNm")),
            originWaybill = cleanValue(parcelResult?.optString("oriTrspbillnum")),
            returnWaybill = cleanValue(parcelResult?.optString("rtnTrspbillnum")),
            currentStatusLabel = latest?.statusName ?: "조회 완료",
            currentPhase = latest?.phase ?: StandardDeliveryPhase.PREPARING,
            currentCarrierStageIndex = latest?.carrierStageIndex ?: 0,
            events = sorted,
            syncSource = "CJ대한통운 직접조회"
        )
    }
}

object KoreaPostAdapter : CarrierTrackerAdapter {
    override val supportedCarrierIds = setOf("kr.epost", "kr.epost.ems")

    override suspend fun query(carrier: CarrierInfo, waybill: String): TrackingResult? {
        if (carrier.id == "kr.epost.ems") {
            val reply = httpGetSuspend("https://service.epost.go.kr/trace.RetrieveEmsRigiTraceList.comm?displayHeader=N&POST_CODE=${URLEncoder.encode(waybill, "UTF-8")}")
            parseHtml(carrier, waybill, reply.body)?.let { return it }
        }
        val reply = httpGetSuspend("https://service.epost.go.kr/trace.RetrieveDomRigiTraceList.comm?displayHeader=N&sid1=${URLEncoder.encode(waybill, "UTF-8")}")
        return parseHtml(carrier, waybill, reply.body)
    }

    fun parseHtml(carrier: CarrierInfo, waybill: String, html: String): TrackingResult? {
        val tableColHtml = Regex("""<table[^>]*class=["'][^"']*table_col[^"']*["'][^>]*>([\s\S]*?)</table>""", RegexOption.IGNORE_CASE)
            .find(html)?.groupValues?.getOrNull(1).orEmpty()
        val infoTds = extractTdTextsPreserveBreaks(tableColHtml)

        var senderName = ""
        var recipientName = ""
        var serviceType = ""
        var itemName = ""
        var accepter = ""

        if (infoTds.isNotEmpty()) {
            val senderLines = infoTds.getOrNull(0)?.split("\n")?.map { it.trim() }?.filter { it.isNotBlank() }.orEmpty()
            senderName = senderLines.firstOrNull().orEmpty()
        }
        if (infoTds.size >= 2) {
            val recvLines = infoTds.getOrNull(1)?.split("\n")?.map { it.trim() }?.filter { it.isNotBlank() }.orEmpty()
            recipientName = recvLines.firstOrNull().orEmpty()
        }
        if (infoTds.size >= 3) {
            val midText = infoTds.getOrNull(2).orEmpty().replace("\n", " ").trim()
            if (midText.isNotBlank()) serviceType = midText
        }
        if (infoTds.size >= 4) {
            val lastText = infoTds.getOrNull(3).orEmpty().replace("\n", " ").trim()
            if (lastText.isNotBlank() && !lastText.contains("배달")) {
                itemName = lastText
            } else if (lastText.contains("수령") || lastText.contains("배달완료")) {
                accepter = lastText
            }
        }
        if (infoTds.size >= 5) {
            val extra = infoTds[4].replace("\n", " ").trim()
            if (extra.isNotBlank()) accepter = extra
        }

        val processTableHtml = Regex("""<table[^>]*id=["']processTable["'][^>]*>([\s\S]*?)</table>""", RegexOption.IGNORE_CASE)
            .find(html)?.groupValues?.getOrNull(1).orEmpty()
        val tbodyHtml = Regex("""<tbody[^>]*>([\s\S]*?)</tbody>""", RegexOption.IGNORE_CASE)
            .find(processTableHtml)?.groupValues?.getOrNull(1) ?: processTableHtml

        val rows = extractTrs(tbodyHtml)
        val events = mutableListOf<TrackingEvent>()
        for (rowHtml in rows) {
            val cols = extractTdTextsPreserveBreaks(rowHtml).map { it.replace("\n", " ").replace(Regex("\\s+"), " ").trim() }
            if (cols.size < 4) continue
            val date = cols[0]
            val time = cols[1]
            val location = cols[2]
            var statusRaw = cols[3]
            if (statusRaw.startsWith("접수 소포 물품 사진") || statusRaw.contains("CDATA")) {
                statusRaw = statusRaw.substringBefore("//").substringBefore("소포 물품 사진").trim().ifBlank { "접수" }
            }
            val (driverName, driverPhone) = extractDriverInfo(statusRaw)
            val phase = KoreanCarrierCatalog.inferPhaseFromText(statusRaw)
            val stageIdx = KoreanCarrierCatalog.resolveStageForStatus(carrier, statusRaw, phase)
            val dispTime = "$date $time".trim()
            events += TrackingEvent(
                timeIso = dispTime,
                displayTime = dispTime,
                statusName = statusRaw.ifBlank { "처리중" },
                phase = phase,
                carrierStageIndex = stageIdx,
                location = location,
                driverName = driverName,
                driverPhone = driverPhone,
                description = statusRaw
            )
        }

        if (events.isEmpty() && senderName.isBlank()) return null
        val sorted = events.sortedByDescending { it.displayTime }
        val latest = sorted.firstOrNull()
        return TrackingResult(
            carrierId = carrier.id,
            waybillNumber = waybill,
            itemName = itemName,
            senderName = senderName,
            recipientName = recipientName,
            accepterName = accepter,
            serviceType = serviceType,
            currentStatusLabel = latest?.statusName ?: "조회 완료",
            currentPhase = latest?.phase ?: StandardDeliveryPhase.PREPARING,
            currentCarrierStageIndex = latest?.carrierStageIndex ?: 0,
            events = sorted,
            syncSource = "우체국 직접조회"
        )
    }
}

object HanjinAdapter : CarrierTrackerAdapter {
    override val supportedCarrierIds = setOf("kr.hanjin", "kr.hanjin.b2b")

    override suspend fun query(carrier: CarrierInfo, waybill: String): TrackingResult? {
        val body = "wblnum=${URLEncoder.encode(waybill, "UTF-8")}&mCode=MN038&schLang=KR"
        val reply = httpPostSuspend("https://www.hanjin.com/kor/CMS/DeliveryMgr/WaybillResult.do", body)
        return parseHtml(carrier, waybill, reply.body)
    }

    fun parseHtml(carrier: CarrierInfo, waybill: String, html: String): TrackingResult? {
        if (html.contains("운송장이 등록되지 않")) return null
        val tables = Regex("""<table[^>]*>([\s\S]*?)</table>""", RegexOption.IGNORE_CASE)
            .findAll(html).map { it.groupValues[1] }.toList()
        if (tables.size < 2) return null

        val infoMap = extractThTdMap(tables[0])
        val infoTds = extractTdTextsPreserveBreaks(tables[0]).map { it.replace("\n", " ").trim() }

        val itemName = infoMap.entries.firstOrNull { it.key.contains("상품") || it.key.contains("품명") }?.value
            ?: infoTds.getOrNull(0).orEmpty()
        val senderName = infoMap.entries.firstOrNull { it.key.contains("보내") || it.key.contains("송하") }?.value
            ?: infoTds.getOrNull(1).orEmpty()
        val recipientName = infoMap.entries.firstOrNull { it.key.contains("받으") || it.key.contains("수하") }?.value
            ?: infoTds.getOrNull(2).orEmpty()

        val events = mutableListOf<TrackingEvent>()
        val eventRows = extractTrs(tables[1])
        for (rowHtml in eventRows) {
            val cols = extractTdTextsPreserveBreaks(rowHtml).map { it.replace("\n", " ").replace(Regex("\\s+"), " ").trim() }
            if (cols.size < 4) continue
            val date = cols[0]
            val time = cols[1]
            val location = cols[2]
            val desc = cols[3]
            val phone = cols.getOrNull(4).orEmpty()
            val (driverName, driverPhone) = extractDriverInfo("$desc $phone")
            val phase = KoreanCarrierCatalog.inferPhaseFromText(desc)
            val statusShort = shortenStatus(desc)
            val stageIdx = KoreanCarrierCatalog.resolveStageForStatus(carrier, "$statusShort $desc", phase)
            val dispTime = "${date.replace("-", ".")} $time".trim()
            events += TrackingEvent(
                timeIso = "$date $time".trim(),
                displayTime = dispTime,
                statusName = statusShort,
                phase = phase,
                carrierStageIndex = stageIdx,
                location = location,
                driverName = driverName,
                driverPhone = driverPhone,
                description = desc
            )
        }

        if (events.isEmpty() && senderName.isBlank() && itemName.isBlank()) return null
        val sorted = events.sortedByDescending { it.displayTime }
        val latest = sorted.firstOrNull()
        return TrackingResult(
            carrierId = carrier.id,
            waybillNumber = waybill,
            itemName = itemName,
            senderName = senderName,
            recipientName = recipientName,
            currentStatusLabel = latest?.statusName ?: "조회 완료",
            currentPhase = latest?.phase ?: StandardDeliveryPhase.PREPARING,
            currentCarrierStageIndex = latest?.carrierStageIndex ?: 0,
            events = sorted,
            syncSource = "한진택배 직접조회"
        )
    }

    private fun shortenStatus(desc: String): String = when {
        desc.contains("배송완료") -> "배송완료"
        desc.contains("배송출발") -> "배송출발"
        desc.contains("배송준비") || desc.contains("배송을 준비") -> "배송준비중"
        desc.contains("도착") || desc.contains("입고") -> "터미널도착"
        desc.contains("이동중") || desc.contains("상차") -> "터미널이동"
        desc.contains("집하") -> "집하"
        desc.contains("접수") || desc.contains("등록") -> "운송장등록"
        else -> desc.take(18)
    }
}

object LotteAdapter : CarrierTrackerAdapter {
    override val supportedCarrierIds = setOf("kr.lotte", "kr.lotte.global")

    override suspend fun query(carrier: CarrierInfo, waybill: String): TrackingResult? {
        val enc = URLEncoder.encode(waybill, "UTF-8")
        var apiError: IOException? = null
        val apiResult = try {
            val jsonReply = httpGetSuspend("https://ftr.alps.llogis.com:18260/openapi/ftr/getCustomerInvTracking?invNo=$enc")
            parseOpenApiJson(carrier, waybill, jsonReply.body)
        } catch (e: IOException) {
            apiError = e
            null
        }

        val webReply = try {
            httpPostSuspend(
                "https://www.lotteglogis.com/home/reservation/tracking/linkView",
                "InvNo=$enc"
            )
        } catch (e: IOException) {
            if (apiResult != null) return apiResult
            throw apiError ?: e
        }
        val webInfo = extractThTdMap(webReply.body)
        val webItem = webInfo.entries.firstOrNull { it.key.contains("상품") || it.key.contains("품명") }?.value.orEmpty()
        val webSender = webInfo.entries.firstOrNull { it.key.contains("보내") || it.key.contains("송하") }?.value.orEmpty()
        val webRecv = webInfo.entries.firstOrNull { it.key.contains("받으") || it.key.contains("수하") }?.value.orEmpty()

        if (apiResult != null) {
            return apiResult.copy(
                itemName = apiResult.itemName.ifBlank { webItem },
                senderName = apiResult.senderName.ifBlank { webSender },
                recipientName = apiResult.recipientName.ifBlank { webRecv }
            )
        }
        return parseHtmlFallback(carrier, waybill, webReply.body)
            ?: if (apiError != null) throw apiError else null
    }

    fun parseOpenApiJson(carrier: CarrierInfo, waybill: String, jsonText: String): TrackingResult? {
        val root = runCatching { JSONObject(jsonText) }.getOrNull() ?: return null
        val tracking = root.optJSONArray("tracking") ?: return null
        if (tracking.length() == 0) return null

        val userObj = root.optJSONObject("user")
        val resultObj = root.optJSONObject("result")
        val itemName = cleanValue(resultObj?.optString("GODS_NM")).ifBlank { cleanValue(resultObj?.optString("ITEM_NM")) }
        val senderName = cleanValue(userObj?.optString("SNDR_NM")).ifBlank { cleanValue(resultObj?.optString("SNDR_NM")) }
        val recipientName = cleanValue(userObj?.optString("RCVR_NM")).ifBlank { cleanValue(resultObj?.optString("RCVR_NM")) }

        val events = mutableListOf<TrackingEvent>()
        for (i in 0 until tracking.length()) {
            val item = tracking.optJSONObject(i) ?: continue
            val statCd = cleanValue(item.optString("GODS_STAT_CD"))
            val statNm = cleanValue(item.optString("GODS_STAT_NM")).ifBlank { "이동중" }
            val ymd = cleanValue(item.optString("SCAN_YMD"))
            val tme = cleanValue(item.optString("SCAN_TME")).replace("-", "0")
            val branch = cleanValue(item.optString("BRNSHP_NM"))
            val branchTel = cleanValue(item.optString("BRNSHP_TEL"))
            val empNm = cleanValue(item.optString("EMP_NM"))
            val empTel = cleanValue(item.optString("EMP_TEL"))
            val statusDesc = cleanValue(item.optString("STATUS"))
            val partner = cleanValue(item.optString("PTN_BRNSHP_NM"))

            val phase = when (statCd) {
                "09" -> StandardDeliveryPhase.EXCEPTION
                "10" -> StandardDeliveryPhase.PICKED_UP
                "12" -> StandardDeliveryPhase.PREPARING
                "20", "21", "24", "25" -> StandardDeliveryPhase.IN_TRANSIT
                "40" -> StandardDeliveryPhase.OUT_FOR_DELIVERY
                "41", "45" -> StandardDeliveryPhase.DELIVERED
                else -> KoreanCarrierCatalog.inferPhaseFromText(statNm)
            }
            val stageIdx = KoreanCarrierCatalog.resolveStageForStatus(carrier, statNm, phase)
            val dispTime = formatDateTimePair(ymd, tme)
            val fullDesc = listOf(partner, statusDesc).filter { it.isNotBlank() }.joinToString(" · ")
            events += TrackingEvent(
                timeIso = dispTime,
                displayTime = dispTime,
                statusName = statNm,
                phase = phase,
                carrierStageIndex = stageIdx,
                location = branch,
                branchPhone = branchTel,
                driverName = empNm,
                driverPhone = empTel,
                description = fullDesc
            )
        }
        val sorted = events.sortedByDescending { it.displayTime }
        val latest = sorted.firstOrNull()
        return TrackingResult(
            carrierId = carrier.id,
            waybillNumber = waybill,
            itemName = itemName,
            senderName = senderName,
            recipientName = recipientName,
            currentStatusLabel = latest?.statusName ?: "조회 완료",
            currentPhase = latest?.phase ?: StandardDeliveryPhase.PREPARING,
            currentCarrierStageIndex = latest?.carrierStageIndex ?: 0,
            events = sorted,
            syncSource = "롯데택배 직접조회"
        )
    }

    private fun parseHtmlFallback(carrier: CarrierInfo, waybill: String, html: String): TrackingResult? {
        val infoMap = extractThTdMap(html)
        val events = mutableListOf<TrackingEvent>()
        val tables = Regex("""<table[^>]*>([\s\S]*?)</table>""", RegexOption.IGNORE_CASE).findAll(html).map { it.groupValues[1] }.toList()
        for (tbl in tables) {
            if (!tbl.contains("단계") && !tbl.contains("현황") && !tbl.contains("처리")) continue
            for (rowHtml in extractTrs(tbl)) {
                val cols = extractTdTextsPreserveBreaks(rowHtml).map { it.replace("\n", " ").replace(Regex("\\s+"), " ").trim() }
                if (cols.size < 4) continue
                val status = cols[0]
                val dispTime = cols[1].replace("-", ".")
                val location = cols[2]
                val desc = cols[3]
                val phase = KoreanCarrierCatalog.inferPhaseFromText(status)
                val stageIdx = KoreanCarrierCatalog.resolveStageForStatus(carrier, status, phase)
                events += TrackingEvent(
                    timeIso = dispTime,
                    displayTime = dispTime,
                    statusName = status,
                    phase = phase,
                    carrierStageIndex = stageIdx,
                    location = location,
                    description = desc
                )
            }
        }
        if (events.isEmpty()) return null
        val sorted = events.sortedByDescending { it.displayTime }
        val latest = sorted.firstOrNull()
        return TrackingResult(
            carrierId = carrier.id,
            waybillNumber = waybill,
            itemName = infoMap.entries.firstOrNull { it.key.contains("상품") || it.key.contains("품명") }?.value.orEmpty(),
            senderName = infoMap.entries.firstOrNull { it.key.contains("보내") || it.key.contains("송하") }?.value.orEmpty(),
            recipientName = infoMap.entries.firstOrNull { it.key.contains("받으") || it.key.contains("수하") }?.value.orEmpty(),
            currentStatusLabel = latest?.statusName ?: "조회 완료",
            currentPhase = latest?.phase ?: StandardDeliveryPhase.PREPARING,
            currentCarrierStageIndex = latest?.carrierStageIndex ?: 0,
            events = sorted,
            syncSource = "롯데택배 웹조회"
        )
    }
}

object LogenAdapter : CarrierTrackerAdapter {
    override val supportedCarrierIds = setOf("kr.logen")

    override suspend fun query(carrier: CarrierInfo, waybill: String): TrackingResult? {
        val reply = httpGetSuspend("https://www.ilogen.com/web/personal/trace/${URLEncoder.encode(waybill, "UTF-8")}")
        return parseHtml(carrier, waybill, reply.body)
    }

    fun parseHtml(carrier: CarrierInfo, waybill: String, html: String): TrackingResult? {
        val pdTableHtml = Regex("""<table[^>]*class=["'][^"']*pdInfo[^"']*["'][^>]*>([\s\S]*?)</table>""", RegexOption.IGNORE_CASE)
            .find(html)?.groupValues?.getOrNull(1).orEmpty()
        val pdMap = extractThTdMap(pdTableHtml)

        val itemName = pdMap.entries.firstOrNull { it.key.contains("물품") || it.key.contains("품명") || it.key.contains("상품") }?.value.orEmpty()
        val qty = pdMap.entries.firstOrNull { it.key.contains("수량") }?.value.orEmpty()
        val senderName = pdMap.entries.firstOrNull { it.key.contains("보내") || it.key.contains("송하") }?.value.orEmpty()
        val recipientName = pdMap.entries.firstOrNull { it.key.contains("받으") || it.key.contains("수하") }?.value.orEmpty()
        val accepter = pdMap.entries.firstOrNull { it.key.contains("인수") }?.value.orEmpty()

        val tkTableHtml = Regex("""<table[^>]*class=["'][^"']*tkInfo[^"']*["'][^>]*>([\s\S]*?)</table>""", RegexOption.IGNORE_CASE)
            .find(html)?.groupValues?.getOrNull(1)
            ?: Regex("""<table[^>]*class=["'][^"']*data[^"']*["'][^>]*>([\s\S]*?)</table>""", RegexOption.IGNORE_CASE)
                .find(html)?.groupValues?.getOrNull(1).orEmpty()
        val tbodyHtml = Regex("""<tbody[^>]*>([\s\S]*?)</tbody>""", RegexOption.IGNORE_CASE)
            .find(tkTableHtml)?.groupValues?.getOrNull(1) ?: tkTableHtml

        val events = mutableListOf<TrackingEvent>()
        for (rowHtml in extractTrs(tbodyHtml)) {
            if (rowHtml.contains("""class="empty"""") || rowHtml.contains("조회할 수 없습니다")) continue
            val cols = extractTdTextsPreserveBreaks(rowHtml).map { it.replace("\n", " ").replace(Regex("\\s+"), " ").trim() }
            if (cols.size < 4) continue
            val dispTime = cols[0]
            val location = cols[1]
            var status = cols[2]
            if (status == "배송완료 사진확인") status = "배송완료"
            val desc = cols[3]
            val driverName = cols.getOrNull(5).orEmpty()
            val driverPhone = cols.getOrNull(6).orEmpty()
            val phase = KoreanCarrierCatalog.inferPhaseFromText(status)
            val stageIdx = KoreanCarrierCatalog.resolveStageForStatus(carrier, status, phase)
            events += TrackingEvent(
                timeIso = dispTime,
                displayTime = dispTime,
                statusName = status.ifBlank { "이동중" },
                phase = phase,
                carrierStageIndex = stageIdx,
                location = location,
                driverName = driverName,
                driverPhone = driverPhone,
                description = desc
            )
        }

        if (events.isEmpty() && itemName.isBlank() && senderName.isBlank()) return null
        val sorted = events.sortedByDescending { it.displayTime }
        val latest = sorted.firstOrNull()
        return TrackingResult(
            carrierId = carrier.id,
            waybillNumber = waybill,
            itemName = itemName,
            itemQuantity = qty,
            senderName = senderName,
            recipientName = recipientName,
            accepterName = accepter,
            currentStatusLabel = latest?.statusName ?: "조회 완료",
            currentPhase = latest?.phase ?: StandardDeliveryPhase.PREPARING,
            currentCarrierStageIndex = latest?.carrierStageIndex ?: 0,
            events = sorted,
            syncSource = "로젠택배 직접조회"
        )
    }
}

object ConvenienceStoreAdapter : CarrierTrackerAdapter {
    override val supportedCarrierIds = setOf("kr.cvsnet", "kr.cupost")

    override suspend fun query(carrier: CarrierInfo, waybill: String): TrackingResult? {
        return if (carrier.id == "kr.cvsnet") {
            val reply = httpGetSuspend("https://www.cvsnet.co.kr/invoice/tracking.do?invoice_no=${URLEncoder.encode(waybill, "UTF-8")}")
            parseCvsnetHtml(carrier, waybill, reply.body)
        } else {
            val reply = httpGetSuspend("https://www.cupost.co.kr/postbox/delivery/localResult.cupost?invoice_no=${URLEncoder.encode(waybill, "UTF-8")}")
            parseCvsnetHtml(carrier, waybill, reply.body)?.let { return it }
            val allReply = httpGetSuspend("https://www.cupost.co.kr/postbox/delivery/allResult.cupost?invoice_no=${URLEncoder.encode(waybill, "UTF-8")}")
            parseCvsnetHtml(carrier, waybill, allReply.body)
        }
    }

    private fun extractBalancedJsonObject(source: String, startIndex: Int): String? {
        if (startIndex >= source.length || source[startIndex] != '{') return null
        var depth = 0
        var inString = false
        var escape = false
        for (i in startIndex until source.length) {
            val ch = source[i]
            if (inString) {
                if (escape) {
                    escape = false
                } else if (ch == '\\') {
                    escape = true
                } else if (ch == '"') {
                    inString = false
                }
            } else {
                when (ch) {
                    '"' -> inString = true
                    '{' -> depth++
                    '}' -> {
                        depth--
                        if (depth == 0) return source.substring(startIndex, i + 1)
                    }
                }
            }
        }
        return null
    }

    fun parseCvsnetHtml(carrier: CarrierInfo, waybill: String, html: String): TrackingResult? {
        val startMatch = Regex("""(?:var|let|const)\s+trackingInfo\s*=\s*(?=\{)""").find(html) ?: return null
        val jsonText = extractBalancedJsonObject(html, startMatch.range.last + 1) ?: return null
        val json = runCatching { JSONObject(jsonText) }.getOrNull() ?: return null
        val code = json.optInt("code", 200)
        if (code in listOf(100, 400, 404)) return null

        val goodsName = cleanValue(json.optString("goodsName"))
        val serviceName = cleanValue(json.optString("serviceName"))
        val senderObj = json.optJSONObject("sender")
        val receiverObj = json.optJSONObject("receiver")
        val details = json.optJSONArray("trackingDetails") ?: return null
        if (details.length() == 0) return null

        val events = mutableListOf<TrackingEvent>()
        for (i in 0 until details.length()) {
            val row = details.optJSONObject(i) ?: continue
            val transTime = cleanValue(row.optString("transTime")).replace("T", " ").replace("-", ".").take(16)
            val transKind = cleanValue(row.optString("transKind")).ifBlank { "이동중" }
            val transWhere = cleanValue(row.optString("transWhere"))
            val transCode = cleanValue(row.optString("transCode"))
            val phase = when (transCode) {
                "C01" -> StandardDeliveryPhase.PREPARING
                "C015", "11" -> StandardDeliveryPhase.PICKED_UP
                "C02", "C03", "C04", "C07", "C08", "21", "41", "42" -> StandardDeliveryPhase.IN_TRANSIT
                "C09" -> StandardDeliveryPhase.ARRIVED_AT_BRANCH
                "C095", "C10", "82" -> StandardDeliveryPhase.OUT_FOR_DELIVERY
                "C11", "91" -> StandardDeliveryPhase.DELIVERED
                else -> KoreanCarrierCatalog.inferPhaseFromText(transKind)
            }
            val stageIdx = KoreanCarrierCatalog.resolveStageForStatus(carrier, transKind, phase)
            events += TrackingEvent(
                timeIso = cleanValue(row.optString("transTime")),
                displayTime = transTime,
                statusName = transKind,
                phase = phase,
                carrierStageIndex = stageIdx,
                location = transWhere,
                description = transKind
            )
        }
        if (events.isEmpty()) return null
        val sorted = events.sortedByDescending { it.displayTime }
        val latest = sorted.first()
        return TrackingResult(
            carrierId = carrier.id,
            waybillNumber = waybill,
            itemName = goodsName,
            senderName = cleanValue(senderObj?.optString("name")),
            senderPhone = cleanValue(senderObj?.optString("tel")),
            senderAddress = listOf(cleanValue(senderObj?.optString("baseAddress")), cleanValue(senderObj?.optString("detailAddress")))
                .filter { it.isNotBlank() }.joinToString(" "),
            recipientName = cleanValue(receiverObj?.optString("name")),
            recipientPhone = cleanValue(receiverObj?.optString("tel")),
            recipientAddress = listOf(cleanValue(receiverObj?.optString("baseAddress")), cleanValue(receiverObj?.optString("detailAddress")))
                .filter { it.isNotBlank() }.joinToString(" "),
            serviceType = serviceName,
            currentStatusLabel = latest?.statusName ?: "조회 완료",
            currentPhase = latest?.phase ?: StandardDeliveryPhase.PREPARING,
            currentCarrierStageIndex = latest?.carrierStageIndex ?: 0,
            events = sorted,
            syncSource = "${carrier.shortName} 직접조회"
        )
    }
}

object CoupangClsAdapter : CarrierTrackerAdapter {
    override val supportedCarrierIds = setOf("kr.coupangls")

    override suspend fun query(carrier: CarrierInfo, waybill: String): TrackingResult? {
        val reply = httpGetSuspend("https://www.coupangls.com/web/modal/invoice/${URLEncoder.encode(waybill, "UTF-8")}")
        return parseHtml(carrier, waybill, reply.body)
    }

    fun parseHtml(carrier: CarrierInfo, waybill: String, html: String): TrackingResult? {
        if (html.contains("운송장 미등록") || html.contains("waybill is not registered")) return null
        val recipient = Regex("""class=["'][^"']*recipient[^"']*["'][^>]*>[\s\S]*?<div[^>]*>([\s\S]*?)</div>""", RegexOption.IGNORE_CASE)
            .find(html)?.groupValues?.getOrNull(1)?.let(::stripTags)?.removeSuffix("님")?.trim().orEmpty()

        val tableHtml = Regex("""class=["'][^"']*tracking-detail[^"']*["'][^>]*>[\s\S]*?<table[^>]*>([\s\S]*?)</table>""", RegexOption.IGNORE_CASE)
            .find(html)?.groupValues?.getOrNull(1).orEmpty()
        val events = mutableListOf<TrackingEvent>()
        for (rowHtml in extractTrs(tableHtml)) {
            val cols = extractTdTextsPreserveBreaks(rowHtml).map { it.replace("\n", " ").replace(Regex("\\s+"), " ").trim() }
            if (cols.size < 3) continue
            val dispTime = cols[0].replace("-", ".").take(16)
            val loc = cols[1]
            val status = cols[2]
            val phase = KoreanCarrierCatalog.inferPhaseFromText(status)
            val stageIdx = KoreanCarrierCatalog.resolveStageForStatus(carrier, status, phase)
            events += TrackingEvent(
                timeIso = cols[0],
                displayTime = dispTime,
                statusName = status,
                phase = phase,
                carrierStageIndex = stageIdx,
                location = loc,
                description = "$status - $loc"
            )
        }
        if (events.isEmpty()) return null
        val sorted = events.sortedByDescending { it.displayTime }
        val latest = sorted.firstOrNull()
        return TrackingResult(
            carrierId = carrier.id,
            waybillNumber = waybill,
            recipientName = recipient,
            currentStatusLabel = latest?.statusName ?: "조회 완료",
            currentPhase = latest?.phase ?: StandardDeliveryPhase.PREPARING,
            currentCarrierStageIndex = latest?.carrierStageIndex ?: 0,
            events = sorted,
            syncSource = "쿠팡 CLS 직접조회"
        )
    }
}
