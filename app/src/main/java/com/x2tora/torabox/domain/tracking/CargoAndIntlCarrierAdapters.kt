package com.x2tora.torabox.domain.tracking

import com.x2tora.torabox.domain.KoreanCarrierCatalog
import com.x2tora.torabox.domain.tracking.TrackingHttpSupport.cleanValue
import com.x2tora.torabox.domain.tracking.TrackingHttpSupport.extractTdTextsPreserveBreaks
import com.x2tora.torabox.domain.tracking.TrackingHttpSupport.extractThTdMap
import com.x2tora.torabox.domain.tracking.TrackingHttpSupport.extractTrs
import com.x2tora.torabox.domain.tracking.TrackingHttpSupport.httpGetSuspend
import com.x2tora.torabox.domain.tracking.TrackingHttpSupport.httpPostJsonSuspend
import com.x2tora.torabox.domain.tracking.TrackingHttpSupport.httpPostSuspend
import com.x2tora.torabox.model.CarrierInfo
import com.x2tora.torabox.model.StandardDeliveryPhase
import com.x2tora.torabox.model.TrackingEvent
import com.x2tora.torabox.model.TrackingResult
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.nio.charset.Charset

object KyungdongAdapter : CarrierTrackerAdapter {
    override val supportedCarrierIds = setOf("kr.kdexp")

    override suspend fun query(carrier: CarrierInfo, waybill: String): TrackingResult? {
        val enc = URLEncoder.encode(waybill, "UTF-8")
        val reply = httpGetSuspend("https://kdexp.com/service/delivery/new/ajax_basic.do?barcode=$enc")
        val root = runCatching { JSONObject(reply.body) }.getOrNull()
        if (root != null && root.optString("result") == "suc") {
            val data = root.optJSONObject("data")
            val scanList = data?.optJSONArray("scanList") ?: JSONArray()
            val itemObj = data?.optJSONObject("item") ?: data?.optJSONObject("info")
            val itemName = cleanValue(itemObj?.optString("prodNm")).ifBlank { cleanValue(itemObj?.optString("itemNm")) }
            val sender = cleanValue(itemObj?.optString("sndrNm")).ifBlank { cleanValue(itemObj?.optString("sendNm")) }
            val receiver = cleanValue(itemObj?.optString("rcvrNm")).ifBlank { cleanValue(itemObj?.optString("recvNm")) }

            val events = mutableListOf<TrackingEvent>()
            for (i in 0 until scanList.length()) {
                val row = scanList.optJSONObject(i) ?: continue
                val dt = cleanValue(row.optString("scanDt")).removeSuffix(".0").replace("-", ".").take(16)
                val scanTypeNm = cleanValue(row.optString("scanTypeNm")).ifBlank { "이동중" }
                val loc = cleanValue(row.optString("strtPointNm"))
                val tel = cleanValue(row.optString("strtPointTelno"))
                val phase = KoreanCarrierCatalog.inferPhaseFromText(scanTypeNm)
                val stageIdx = KoreanCarrierCatalog.resolveStageForStatus(carrier, scanTypeNm, phase)
                events += TrackingEvent(
                    timeIso = cleanValue(row.optString("scanDt")),
                    displayTime = dt,
                    statusName = scanTypeNm,
                    phase = phase,
                    carrierStageIndex = stageIdx,
                    location = loc,
                    branchPhone = tel,
                    description = "$scanTypeNm - $loc"
                )
            }
            if (events.isNotEmpty()) {
                val sorted = events.sortedByDescending { it.displayTime }
                val latest = sorted.first()
                return TrackingResult(
                    carrierId = carrier.id,
                    waybillNumber = waybill,
                    itemName = itemName,
                    senderName = sender,
                    recipientName = receiver,
                    currentStatusLabel = latest.statusName,
                    currentPhase = latest.phase,
                    currentCarrierStageIndex = latest.carrierStageIndex,
                    events = sorted,
                    syncSource = "경동택배 직접조회"
                )
            }
        }

        val legacy = httpGetSuspend("https://kdexp.com/service/delivery/ajax_basic.do?barcode=$enc")
        val legRoot = runCatching { JSONObject(legacy.body) }.getOrNull() ?: return null
        if (legRoot.optString("result") != "suc") return null
        val items = legRoot.optJSONArray("items") ?: return null
        val events = mutableListOf<TrackingEvent>()
        for (i in 0 until items.length()) {
            val row = items.optJSONObject(i) ?: continue
            val stat = cleanValue(row.optString("stat")).ifBlank { "이동중" }
            val dt = cleanValue(row.optString("reg_date")).removeSuffix(".0").replace("-", ".").take(16)
            val loc = cleanValue(row.optString("location"))
            val tel = cleanValue(row.optString("tel"))
            val phase = KoreanCarrierCatalog.inferPhaseFromText(stat)
            val stageIdx = KoreanCarrierCatalog.resolveStageForStatus(carrier, stat, phase)
            events += TrackingEvent(
                timeIso = dt,
                displayTime = dt,
                statusName = stat,
                phase = phase,
                carrierStageIndex = stageIdx,
                location = loc,
                branchPhone = tel,
                description = "$stat - $loc"
            )
        }
        if (events.isEmpty()) return null
        val sorted = events.sortedByDescending { it.displayTime }
        val latest = sorted.first()
        return TrackingResult(
            carrierId = carrier.id,
            waybillNumber = waybill,
            currentStatusLabel = latest.statusName,
            currentPhase = latest.phase,
            currentCarrierStageIndex = latest.carrierStageIndex,
            events = sorted,
            syncSource = "경동택배 직접조회"
        )
    }
}

object DaesinAdapter : CarrierTrackerAdapter {
    override val supportedCarrierIds = setOf("kr.daesin")

    override suspend fun query(carrier: CarrierInfo, waybill: String): TrackingResult? {
        val reply = httpPostSuspend(
            "https://www.ds3211.co.kr/freight/internalFreightSearch.ht",
            "billno=${URLEncoder.encode(waybill, "UTF-8")}",
            responseCharset = Charset.forName("EUC-KR")
        )
        return parseHtml(carrier, waybill, reply.body)
    }

    fun parseHtml(carrier: CarrierInfo, waybill: String, html: String): TrackingResult? {
        if (html.contains("운송된 내역이 없습니다")) return null
        val tables = Regex("""<table[^>]*>([\s\S]*?)</table>""", RegexOption.IGNORE_CASE).findAll(html).map { it.groupValues[1] }.toList()
        if (tables.size < 2) return null

        val infoMap = extractThTdMap(tables[0])
        val infoTds = extractTdTextsPreserveBreaks(tables[0]).map { it.replace("\n", " ").trim() }
        val sender = infoMap.entries.firstOrNull { it.key.contains("보내") }?.value ?: infoTds.getOrNull(0).orEmpty()
        val senderPhone = infoTds.getOrNull(1).orEmpty()
        val receiver = infoMap.entries.firstOrNull { it.key.contains("받으") }?.value ?: infoTds.getOrNull(2).orEmpty()
        val receiverPhone = infoTds.getOrNull(3).orEmpty()
        val itemName = infoMap.entries.firstOrNull { it.key.contains("품명") }?.value ?: infoTds.getOrNull(4).orEmpty()
        val qty = infoMap.entries.firstOrNull { it.key.contains("수량") }?.value ?: infoTds.getOrNull(5).orEmpty()

        val events = mutableListOf<TrackingEvent>()
        for (rowHtml in extractTrs(tables[1]).drop(1)) {
            val cols = extractTdTextsPreserveBreaks(rowHtml).map { it.replace("\n", " ").replace(Regex("\\s+"), " ").trim() }
            if (cols.size < 5) continue
            val stepLabel = cols[0]
            val branch = cols[1]
            val phone = cols[2]
            val enterTime = cols[3].replace("-", ".")
            val leaveTime = cols[4].replace("-", ".")
            val curState = cols.getOrNull(5).orEmpty()
            val chosenTime = leaveTime.ifBlank { enterTime }
            if (chosenTime.isBlank()) continue
            val statusName = when {
                curState == "배송완료" -> "배송완료"
                curState == "배달중" -> "배달중"
                stepLabel == "발송취급점" -> "접수"
                else -> "$stepLabel ${if (leaveTime.isNotBlank()) "출발" else "도착"}"
            }
            val phase = KoreanCarrierCatalog.inferPhaseFromText(statusName)
            val stageIdx = KoreanCarrierCatalog.resolveStageForStatus(carrier, statusName, phase)
            events += TrackingEvent(
                timeIso = chosenTime,
                displayTime = chosenTime,
                statusName = statusName,
                phase = phase,
                carrierStageIndex = stageIdx,
                location = branch,
                branchPhone = phone,
                description = curState
            )
        }
        if (events.isEmpty() && sender.isBlank() && itemName.isBlank()) return null
        val sorted = events.sortedByDescending { it.displayTime }
        val latest = sorted.firstOrNull()
        return TrackingResult(
            carrierId = carrier.id,
            waybillNumber = waybill,
            itemName = itemName,
            itemQuantity = qty,
            senderName = sender,
            senderPhone = senderPhone,
            recipientName = receiver,
            recipientPhone = receiverPhone,
            currentStatusLabel = latest?.statusName ?: "조회 완료",
            currentPhase = latest?.phase ?: StandardDeliveryPhase.PREPARING,
            currentCarrierStageIndex = latest?.carrierStageIndex ?: 0,
            events = sorted,
            syncSource = "대신택배 직접조회"
        )
    }
}

object ChunilAdapter : CarrierTrackerAdapter {
    override val supportedCarrierIds = setOf("kr.chunilps")

    override suspend fun query(carrier: CarrierInfo, waybill: String): TrackingResult? {
        val reply = httpGetSuspend(
            "http://www.chunil.co.kr/HTrace/HTrace.jsp?transNo=${URLEncoder.encode(waybill, "UTF-8")}",
            responseCharset = Charset.forName("EUC-KR")
        )
        return parseHtml(carrier, waybill, reply.body)
    }

    internal fun parseHtml(carrier: CarrierInfo, waybill: String, html: String): TrackingResult? {
        val tables = Regex("""<table[^>]*cellspacing=["']1["'][^>]*>([\s\S]*?)</table>""", RegexOption.IGNORE_CASE)
            .findAll(html).map { it.groupValues[1] }.toList()
        if (tables.size < 5) return null
        val senderTds = extractTdTextsPreserveBreaks(tables[0])
        val recvTds = extractTdTextsPreserveBreaks(tables[1])
        val itemTds = extractTdTextsPreserveBreaks(tables[2])
        val events = mutableListOf<TrackingEvent>()
        for (rowHtml in extractTrs(tables[4]).drop(1)) {
            val cols = extractTdTextsPreserveBreaks(rowHtml).map { it.replace("\n", " ").trim() }
            if (cols.size < 4) continue
            val dt = cols[0].replace("-", ".").take(16)
            val loc = cols[1]
            val tel = cols[2]
            val status = cols[3]
            val phase = KoreanCarrierCatalog.inferPhaseFromText(status)
            val stageIdx = KoreanCarrierCatalog.resolveStageForStatus(carrier, status, phase)
            events += TrackingEvent(
                timeIso = cols[0],
                displayTime = dt,
                statusName = status,
                phase = phase,
                carrierStageIndex = stageIdx,
                location = loc,
                branchPhone = tel
            )
        }
        if (events.isEmpty()) return null
        val sorted = events.sortedByDescending { it.displayTime }
        val latest = sorted.first()
        return TrackingResult(
            carrierId = carrier.id,
            waybillNumber = waybill,
            itemName = itemTds.getOrNull(1).orEmpty().trim(),
            itemQuantity = itemTds.getOrNull(3).orEmpty().trim(),
            senderName = senderTds.getOrNull(1).orEmpty().trim(),
            recipientName = recvTds.getOrNull(1).orEmpty().trim(),
            currentStatusLabel = latest.statusName,
            currentPhase = latest.phase,
            currentCarrierStageIndex = latest.carrierStageIndex,
            events = sorted,
            syncSource = "천일택배 직접조회"
        )
    }
}

object IlyangAdapter : CarrierTrackerAdapter {
    override val supportedCarrierIds = setOf("kr.ilyanglogis")

    override suspend fun query(carrier: CarrierInfo, waybill: String): TrackingResult? {
        val reply = httpPostSuspend(
            "https://www.ilyanglogis.co.kr/include/getAPIResult.asp",
            "req_type=TRACKING&tracking_type=0&blNum=${URLEncoder.encode(waybill, "UTF-8")}"
        )
        val root = runCatching { JSONObject(reply.body) }.getOrNull() ?: return null
        val api = root.optJSONObject("resultAPI") ?: return null
        if (api.optJSONObject("head")?.optString("returnCode") != "R0") return null
        val body = api.optJSONObject("body") ?: return null
        val trackingList = body.optJSONArray("resultList") ?: return null
        val first = trackingList.optJSONObject(0) ?: return null
        val details = first.optJSONArray("tracking") ?: JSONArray()
        val events = mutableListOf<TrackingEvent>()
        for (i in 0 until details.length()) {
            val row = details.optJSONObject(i) ?: continue
            val status = cleanValue(row.optString("statusName")).ifBlank { cleanValue(row.optString("status")) }
            val dt = cleanValue(row.optString("dateTime")).replace("-", ".").take(16)
            val loc = cleanValue(row.optString("officeName"))
            val phase = KoreanCarrierCatalog.inferPhaseFromText(status)
            val stageIdx = KoreanCarrierCatalog.resolveStageForStatus(carrier, status, phase)
            events += TrackingEvent(
                timeIso = dt,
                displayTime = dt,
                statusName = status,
                phase = phase,
                carrierStageIndex = stageIdx,
                location = loc
            )
        }
        if (events.isEmpty()) return null
        val sorted = events.sortedByDescending { it.displayTime }
        val latest = sorted.first()
        return TrackingResult(
            carrierId = carrier.id,
            waybillNumber = waybill,
            senderName = cleanValue(first.optString("sendName")),
            recipientName = cleanValue(first.optString("receiveName")),
            currentStatusLabel = latest.statusName,
            currentPhase = latest.phase,
            currentCarrierStageIndex = latest.carrierStageIndex,
            events = sorted,
            syncSource = "일양로지스 직접조회"
        )
    }
}

object HapdongAdapter : CarrierTrackerAdapter {
    override val supportedCarrierIds = setOf("kr.hdexp")

    override suspend fun query(carrier: CarrierInfo, waybill: String): TrackingResult? {
        val reply = httpGetSuspend("https://hdexp.co.kr/deliverySearch2.hd?barcode=${URLEncoder.encode(waybill, "UTF-8")}")
        val root = runCatching { JSONObject(reply.body) }.getOrNull() ?: return null
        val info = root.optJSONObject("info")
        val items = root.optJSONArray("items") ?: return null
        if (items.length() == 0) return null
        val events = mutableListOf<TrackingEvent>()
        for (i in 0 until items.length()) {
            val row = items.optJSONObject(i) ?: continue
            val status = cleanValue(row.optString("stat")).ifBlank { "이동중" }
            val dt = cleanValue(row.optString("reg_date")).removeSuffix(".0").replace("-", ".").take(16)
            val loc = cleanValue(row.optString("location"))
            val tel = cleanValue(row.optString("tel"))
            val phase = KoreanCarrierCatalog.inferPhaseFromText(status)
            val stageIdx = KoreanCarrierCatalog.resolveStageForStatus(carrier, status, phase)
            events += TrackingEvent(dt, dt, status, phase, stageIdx, loc, branchPhone = tel)
        }
        val sorted = events.sortedByDescending { it.displayTime }
        val latest = sorted.firstOrNull() ?: return null
        return TrackingResult(
            carrierId = carrier.id,
            waybillNumber = waybill,
            itemName = cleanValue(info?.optString("prod")),
            senderName = cleanValue(info?.optString("send_name")),
            recipientName = cleanValue(info?.optString("re_name")),
            currentStatusLabel = latest.statusName,
            currentPhase = latest.phase,
            currentCarrierStageIndex = latest.carrierStageIndex,
            events = sorted,
            syncSource = "합동택배 직접조회"
        )
    }
}

object KunyoungAdapter : CarrierTrackerAdapter {
    override val supportedCarrierIds = setOf("kr.kunyoung")

    override suspend fun query(carrier: CarrierInfo, waybill: String): TrackingResult? {
        val reply = httpGetSuspend(
            "https://www.kunyoung.com/goods/goods_02.php?mulno=${URLEncoder.encode(waybill, "UTF-8")}",
            responseCharset = Charset.forName("EUC-KR")
        )
        val tables = Regex("""<table[^>]*width=["']717["'][^>]*>([\s\S]*?)</table>""", RegexOption.IGNORE_CASE)
            .findAll(reply.body).map { it.groupValues[1] }.toList()
        if (tables.size < 4) return null
        val events = mutableListOf<TrackingEvent>()
        for (rowHtml in extractTrs(tables[3])) {
            val cols = extractTdTextsPreserveBreaks(rowHtml).map { it.replace("\n", " ").trim() }
            if (cols.size < 4) continue
            val dt = cols[0].replace("-", ".").take(16)
            val status = cols[1]
            val loc = cols[2]
            val tel = cols[3]
            if (dt.isBlank() || status.isBlank()) continue
            val phase = KoreanCarrierCatalog.inferPhaseFromText(status)
            val stageIdx = KoreanCarrierCatalog.resolveStageForStatus(carrier, status, phase)
            events += TrackingEvent(dt, dt, status, phase, stageIdx, loc, branchPhone = tel)
        }
        if (events.isEmpty()) return null
        val sorted = events.sortedByDescending { it.displayTime }
        val latest = sorted.first()
        return TrackingResult(
            carrierId = carrier.id,
            waybillNumber = waybill,
            currentStatusLabel = latest.statusName,
            currentPhase = latest.phase,
            currentCarrierStageIndex = latest.carrierStageIndex,
            events = sorted,
            syncSource = "건영택배 직접조회"
        )
    }
}

object SlxAdapter : CarrierTrackerAdapter {
    override val supportedCarrierIds = setOf("kr.slx")

    override suspend fun query(carrier: CarrierInfo, waybill: String): TrackingResult? {
        val reply = httpGetSuspend("https://net.slx.co.kr/info/tracking.jsp?iv_no=${URLEncoder.encode(waybill, "UTF-8")}")
        val tables = Regex("""<table[^>]*>([\s\S]*?)</table>""", RegexOption.IGNORE_CASE)
            .findAll(reply.body).map { it.groupValues[1] }.toList()
        if (tables.size < 3) return null
        val events = mutableListOf<TrackingEvent>()
        for (rowHtml in extractTrs(tables[2]).drop(1)) {
            val cols = extractTdTextsPreserveBreaks(rowHtml).map { it.replace("\n", " ").trim() }
            if (cols.size < 4) continue
            val dt = cols[0].replace("-", ".").take(16)
            val loc = cols[1]
            val status = cols[2]
            val desc = cols[3]
            if (status.isBlank()) continue
            val phase = KoreanCarrierCatalog.inferPhaseFromText(status)
            val stageIdx = KoreanCarrierCatalog.resolveStageForStatus(carrier, status, phase)
            events += TrackingEvent(dt, dt, status, phase, stageIdx, loc, description = desc)
        }
        if (events.isEmpty()) return null
        val sorted = events.sortedByDescending { it.displayTime }
        val latest = sorted.first()
        return TrackingResult(
            carrierId = carrier.id,
            waybillNumber = waybill,
            currentStatusLabel = latest.statusName,
            currentPhase = latest.phase,
            currentCarrierStageIndex = latest.carrierStageIndex,
            events = sorted,
            syncSource = "SLX택배 직접조회"
        )
    }
}

object HomepickAdapter : CarrierTrackerAdapter {
    override val supportedCarrierIds = setOf("kr.homepick", "kr.homepick.today")

    override suspend fun query(carrier: CarrierInfo, waybill: String): TrackingResult? {
        val inquiry = httpGetSuspend("https://www.homepick.com/user/api/delivery/universalInquiry?keyword=${URLEncoder.encode(waybill, "UTF-8")}")
        val root = runCatching { JSONObject(inquiry.body) }.getOrNull() ?: return null
        if (!root.optBoolean("success", false)) return null
        val orderBoxId = cleanValue(root.optString("data"))
        if (orderBoxId.isBlank()) return null
        val detail = httpGetSuspend("https://www.homepick.com/user/api/delivery/${URLEncoder.encode(orderBoxId, "UTF-8")}")
        val dRoot = runCatching { JSONObject(detail.body) }.getOrNull() ?: return null
        val delivery = dRoot.optJSONObject("data")?.optJSONObject("delivery") ?: return null
        val history = delivery.optJSONArray("orderStatusHistoryList") ?: return null
        val events = mutableListOf<TrackingEvent>()
        for (i in 0 until history.length()) {
            val row = history.optJSONObject(i) ?: continue
            val status = cleanValue(row.optString("statusName")).ifBlank { cleanValue(row.optString("status")) }
            val dt = cleanValue(row.optString("createdAt")).replace("T", " ").replace("-", ".").take(16)
            val desc = cleanValue(row.optString("description"))
            val phase = KoreanCarrierCatalog.inferPhaseFromText(status)
            val stageIdx = KoreanCarrierCatalog.resolveStageForStatus(carrier, status, phase)
            events += TrackingEvent(dt, dt, status, phase, stageIdx, location = "", description = desc)
        }
        if (events.isEmpty()) return null
        val sorted = events.sortedByDescending { it.displayTime }
        val latest = sorted.first()
        return TrackingResult(
            carrierId = carrier.id,
            waybillNumber = waybill,
            itemName = cleanValue(delivery.optString("goodsName")),
            senderName = cleanValue(delivery.optString("senderName")),
            recipientName = cleanValue(delivery.optString("receiverName")),
            currentStatusLabel = latest.statusName,
            currentPhase = latest.phase,
            currentCarrierStageIndex = latest.carrierStageIndex,
            events = sorted,
            syncSource = "홈픽 직접조회"
        )
    }
}

object TodayPickupAdapter : CarrierTrackerAdapter {
    override val supportedCarrierIds = setOf("kr.todaypickup")

    override suspend fun query(carrier: CarrierInfo, waybill: String): TrackingResult? {
        val reply = httpGetSuspend("https://mall.todaypickup.com/front/delivery/list/${URLEncoder.encode(waybill, "UTF-8")}")
        val tables = Regex("""<table[^>]*>([\s\S]*?)</table>""", RegexOption.IGNORE_CASE).findAll(reply.body).map { it.groupValues[1] }.toList()
        if (tables.size < 3) return null
        val events = mutableListOf<TrackingEvent>()
        for (rowHtml in extractTrs(tables[2])) {
            val cols = extractTdTextsPreserveBreaks(rowHtml).map { it.replace("\n", " ").trim() }
            if (cols.size < 3) continue
            val dt = cols[0].replace("-", ".").take(16)
            val status = cols[1]
            val loc = cols[2]
            val phase = KoreanCarrierCatalog.inferPhaseFromText(status)
            val stageIdx = KoreanCarrierCatalog.resolveStageForStatus(carrier, status, phase)
            events += TrackingEvent(dt, dt, status, phase, stageIdx, loc)
        }
        if (events.isEmpty()) return null
        val sorted = events.sortedByDescending { it.displayTime }
        val latest = sorted.first()
        return TrackingResult(
            carrierId = carrier.id,
            waybillNumber = waybill,
            currentStatusLabel = latest.statusName,
            currentPhase = latest.phase,
            currentCarrierStageIndex = latest.carrierStageIndex,
            events = sorted,
            syncSource = "오늘의픽업 직접조회"
        )
    }
}

object YongmaAdapter : CarrierTrackerAdapter {
    override val supportedCarrierIds = setOf("kr.yongmalogis")

    override suspend fun query(carrier: CarrierInfo, waybill: String): TrackingResult? {
        val enc = URLEncoder.encode(waybill, "UTF-8")
        val init = httpGetSuspend("https://eis.yongmalogis.co.kr/dm/dmtrc060/selectDmTrc060?ymd=&conscd=&seq=&ordno=$enc")
        val initJson = runCatching { JSONObject(init.body) }.getOrNull() ?: return null
        val ymd = initJson.optString("ymd", "")
        val code = initJson.optString("code", "")
        val seq = initJson.optString("seqnum", "")
        if (ymd.isBlank()) return null
        val stReply = httpGetSuspend(
            "https://eis.yongmalogis.co.kr/dm/dmtrc060/selectDmTrc060Status" +
                "?ymd=${URLEncoder.encode(ymd, "UTF-8")}" +
                "&conscd=${URLEncoder.encode(code, "UTF-8")}" +
                "&seq=${URLEncoder.encode(seq, "UTF-8")}"
        )
        val arr = runCatching { JSONArray(stReply.body) }.getOrNull() ?: return null
        val events = mutableListOf<TrackingEvent>()
        for (i in 0 until arr.length()) {
            val row = arr.optJSONObject(i) ?: continue
            val status = cleanValue(row.optString("statNm")).ifBlank { "이동중" }
            val dt = cleanValue(row.optString("regDt")).replace("-", ".").take(16)
            val loc = cleanValue(row.optString("branNm"))
            val phase = KoreanCarrierCatalog.inferPhaseFromText(status)
            val stageIdx = KoreanCarrierCatalog.resolveStageForStatus(carrier, status, phase)
            events += TrackingEvent(dt, dt, status, phase, stageIdx, loc)
        }
        if (events.isEmpty()) return null
        val sorted = events.sortedByDescending { it.displayTime }
        val latest = sorted.first()
        return TrackingResult(
            carrierId = carrier.id,
            waybillNumber = waybill,
            currentStatusLabel = latest.statusName,
            currentPhase = latest.phase,
            currentCarrierStageIndex = latest.carrierStageIndex,
            events = sorted,
            syncSource = "용마로지스 직접조회"
        )
    }
}

object HonamAdapter : CarrierTrackerAdapter {
    override val supportedCarrierIds = setOf("kr.honamlogis")

    override suspend fun query(carrier: CarrierInfo, waybill: String): TrackingResult? {
        val reply = httpPostSuspend("http://inkoin.com/tracking_number.php", "SLIP_BARCD=${URLEncoder.encode(waybill, "UTF-8")}")
        val root = runCatching { JSONObject(reply.body) }.getOrNull() ?: return null
        if (root.optInt("ODS0_TOTAL", 0) < 1) return null
        val ods = root.optJSONArray("ODS0")?.optJSONObject(0) ?: return null
        val dtl = ods.optJSONArray("TRACKING_DTL") ?: return null
        val events = mutableListOf<TrackingEvent>()
        for (i in 0 until dtl.length()) {
            val row = dtl.optJSONObject(i) ?: continue
            val status = cleanValue(row.optString("SCAN_NM"))
            val dt = cleanValue(row.optString("SCAN_DT")).replace("-", ".").take(16)
            val loc = cleanValue(row.optString("BRAN_NM"))
            val phase = KoreanCarrierCatalog.inferPhaseFromText(status)
            val stageIdx = KoreanCarrierCatalog.resolveStageForStatus(carrier, status, phase)
            events += TrackingEvent(dt, dt, status, phase, stageIdx, loc)
        }
        if (events.isEmpty()) return null
        val sorted = events.sortedByDescending { it.displayTime }
        val latest = sorted.first()
        return TrackingResult(
            carrierId = carrier.id,
            waybillNumber = waybill,
            currentStatusLabel = latest.statusName,
            currentPhase = latest.phase,
            currentCarrierStageIndex = latest.carrierStageIndex,
            events = sorted,
            syncSource = "호남택배 직접조회"
        )
    }
}

object CwayAdapter : CarrierTrackerAdapter {
    override val supportedCarrierIds = setOf("kr.cway")

    override suspend fun query(carrier: CarrierInfo, waybill: String): TrackingResult? {
        val logReply = httpPostSuspend("http://cway.hagoto.com/where/hbl/logList", "hblNo=${URLEncoder.encode(waybill, "UTF-8")}&pageNum=1&isAsc=asc")
        val root = runCatching { JSONObject(logReply.body) }.getOrNull() ?: return null
        val rows = root.optJSONArray("rows") ?: return null
        val events = mutableListOf<TrackingEvent>()
        for (i in 0 until rows.length()) {
            val row = rows.optJSONObject(i) ?: continue
            val status = cleanValue(row.optString("stateName"))
            val dt = cleanValue(row.optString("createTime")).replace("-", ".").take(16)
            val loc = cleanValue(row.optString("branchName"))
            val phase = KoreanCarrierCatalog.inferPhaseFromText(status)
            val stageIdx = KoreanCarrierCatalog.resolveStageForStatus(carrier, status, phase)
            events += TrackingEvent(dt, dt, status, phase, stageIdx, loc)
        }
        if (events.isEmpty()) return null
        val sorted = events.sortedByDescending { it.displayTime }
        val latest = sorted.first()
        return TrackingResult(
            carrierId = carrier.id,
            waybillNumber = waybill,
            currentStatusLabel = latest.statusName,
            currentPhase = latest.phase,
            currentCarrierStageIndex = latest.carrierStageIndex,
            events = sorted,
            syncSource = "우리택배 직접조회"
        )
    }
}

object GoodsToLuckAdapter : CarrierTrackerAdapter {
    override val supportedCarrierIds = setOf("kr.goodstoluck")

    override suspend fun query(carrier: CarrierInfo, waybill: String): TrackingResult? {
        val reply = httpPostSuspend(
            "http://www.goodstoluck.co.kr/tracking/tracking_proc.php",
            "RetrieveFlag=SEARCH&Txt_word=${URLEncoder.encode(waybill, "UTF-8")}"
        )
        if (reply.body.contains("result_none_tb")) return null
        val tables = Regex("""<table[^>]*>([\s\S]*?)</table>""", RegexOption.IGNORE_CASE).findAll(reply.body).map { it.groupValues[1] }.toList()
        if (tables.size < 2) return null
        val events = mutableListOf<TrackingEvent>()
        for (rowHtml in extractTrs(tables[1]).drop(1)) {
            val cols = extractTdTextsPreserveBreaks(rowHtml).map { it.replace("\n", " ").trim() }
            if (cols.size < 4) continue
            val dt = cols[0].replace("-", ".").take(16)
            val loc = cols[1]
            val status = cols[2]
            val desc = cols[3]
            val phase = KoreanCarrierCatalog.inferPhaseFromText(status)
            val stageIdx = KoreanCarrierCatalog.resolveStageForStatus(carrier, status, phase)
            events += TrackingEvent(dt, dt, status, phase, stageIdx, loc, description = desc)
        }
        if (events.isEmpty()) return null
        val sorted = events.sortedByDescending { it.displayTime }
        val latest = sorted.first()
        return TrackingResult(
            carrierId = carrier.id,
            waybillNumber = waybill,
            currentStatusLabel = latest.statusName,
            currentPhase = latest.phase,
            currentCarrierStageIndex = latest.carrierStageIndex,
            events = sorted,
            syncSource = "굿투럭 직접조회"
        )
    }
}

object PantosAdapter : CarrierTrackerAdapter {
    override val supportedCarrierIds = setOf("kr.epantos")

    override suspend fun query(carrier: CarrierInfo, waybill: String): TrackingResult? {
        val listReply = httpPostJsonSuspend(
            "https://www.epantos.com/eCommerce/action/portal.TrackingPopup.retreiveTrackingList",
            JSONObject().put("quickNo", waybill).put("locale", "ko").toString()
        )
        val listRoot = runCatching { JSONObject(listReply.body) }.getOrNull() ?: return null
        val first = listRoot.optJSONObject("body")?.optJSONArray("list")?.optJSONObject(0) ?: return null
        val dtlReply = httpPostJsonSuspend(
            "https://www.epantos.com/eCommerce/action/portal.TrackingPopup.retreiveTrackingListDtl",
            JSONObject()
                .put("hblNo", first.optString("hblNo"))
                .put("mblNo", first.optString("mblNo"))
                .put("locale", "ko")
                .put("expsBizTypeCd", first.optString("expsBizTypeCd"))
                .toString()
        )
        val dtlRoot = runCatching { JSONObject(dtlReply.body) }.getOrNull() ?: return null
        val arr = dtlRoot.optJSONObject("body")?.optJSONArray("list") ?: return null
        val events = mutableListOf<TrackingEvent>()
        for (i in 0 until arr.length()) {
            val row = arr.optJSONObject(i) ?: continue
            val status = cleanValue(row.optString("statusNm"))
            val dt = cleanValue(row.optString("statusDtm")).replace("-", ".").take(16)
            val loc = cleanValue(row.optString("locNm"))
            val phase = KoreanCarrierCatalog.inferPhaseFromText(status)
            val stageIdx = KoreanCarrierCatalog.resolveStageForStatus(carrier, status, phase)
            events += TrackingEvent(dt, dt, status, phase, stageIdx, loc)
        }
        if (events.isEmpty()) return null
        val sorted = events.sortedByDescending { it.displayTime }
        val latest = sorted.first()
        return TrackingResult(
            carrierId = carrier.id,
            waybillNumber = waybill,
            currentStatusLabel = latest.statusName,
            currentPhase = latest.phase,
            currentCarrierStageIndex = latest.carrierStageIndex,
            events = sorted,
            syncSource = "LX판토스 직접조회"
        )
    }
}
