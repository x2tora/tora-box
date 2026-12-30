package com.x2tora.torabox

import com.x2tora.torabox.domain.HiddenWebViewScraper
import com.x2tora.torabox.domain.KoreanCarrierCatalog
import com.x2tora.torabox.domain.ShipmentCsvExporter
import com.x2tora.torabox.domain.WaybillDetector
import com.x2tora.torabox.domain.WebViewScrapeOutcome
import com.x2tora.torabox.domain.tracking.ChunilAdapter
import com.x2tora.torabox.domain.tracking.ConvenienceStoreAdapter
import com.x2tora.torabox.model.ShipmentRecord
import com.x2tora.torabox.model.StandardDeliveryPhase
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.Locale

class Phase1RegressionTest {

    @Test
    fun `inferPhaseFromText does not misclassify exceptions or intermediate completions as delivered`() {
        val nonDelivered = listOf(
            "집하완료",
            "픽업완료",
            "통관완료",
            "접수완료",
            "입고완료",
            "반송완료",
            "간선상차",
            "간선하차",
            "출고완료",
            "도착완료",
            "분류완료",
            "수취거부",
            "수취인 부재",
            "파손",
            "분실",
            "배송지연",
            "통관보류",
            "미배달",
            "오배송",
            "주소불명"
        )
        nonDelivered.forEach { label ->
            val phase = KoreanCarrierCatalog.inferPhaseFromText(label)
            assertNotEquals("Expected '$label' not to be DELIVERED", StandardDeliveryPhase.DELIVERED, phase)
        }

        assertEquals(StandardDeliveryPhase.PICKED_UP, KoreanCarrierCatalog.inferPhaseFromText("집하완료"))
        assertEquals(StandardDeliveryPhase.PICKED_UP, KoreanCarrierCatalog.inferPhaseFromText("픽업완료"))
        assertEquals(StandardDeliveryPhase.PREPARING, KoreanCarrierCatalog.inferPhaseFromText("접수완료"))
        assertEquals(StandardDeliveryPhase.EXCEPTION, KoreanCarrierCatalog.inferPhaseFromText("반송완료"))
        assertEquals(StandardDeliveryPhase.EXCEPTION, KoreanCarrierCatalog.inferPhaseFromText("수취거부"))
        assertEquals(StandardDeliveryPhase.EXCEPTION, KoreanCarrierCatalog.inferPhaseFromText("수취인 부재"))

        val delivered = listOf("배송완료", "배달완료", "전달완료", "수령완료", "수취완료", "고객전달")
        delivered.forEach { label ->
            assertEquals("Expected '$label' to be DELIVERED", StandardDeliveryPhase.DELIVERED, KoreanCarrierCatalog.inferPhaseFromText(label))
        }
    }

    @Test
    fun `waybill detector filters safe numbers timestamps regional phones and false carrier hints`() {
        listOf(
            "0502-1234-5678",
            "050712345678",
            "0504-123-4567",
            "050512345678",
            "0508-1234-5678",
            "202611170830",
            "20261117083045",
            "031-123-4567",
            "051-1234-5678",
            "0641234567"
        ).forEach { noise ->
            val parsed = WaybillDetector.parseNotificationText("안내 연락처 $noise")
            assertEquals("Expected '$noise' to be filtered", "", parsed.waybillNumber)
        }

        assertNull(WaybillDetector.parseNotificationText("문앞 대신 경비실에 놔주세요").carrierHintId)
        assertNull(WaybillDetector.parseNotificationText("배송 알리미 서비스").carrierHintId)
        assertNull(WaybillDetector.parseNotificationText("도착 시 알리겠습니다").carrierHintId)
        assertNull(WaybillDetector.parseNotificationText("b2c 주문 완료").carrierHintId)

        assertEquals("", WaybillDetector.parseNotificationText("ORDER12345").waybillNumber)
        assertEquals("", WaybillDetector.parseNotificationText("SAVE2026NOW").waybillNumber)
        assertEquals("", WaybillDetector.parseNotificationText("AB12CD34EF").waybillNumber)
    }

    @Test
    fun `csv exporter escapes formula injection prefixes`() {
        assertEquals("'=1+1", ShipmentCsvExporter.escapeCsv("=1+1"))
        assertEquals("'+SUM(A1:A2)", ShipmentCsvExporter.escapeCsv("+SUM(A1:A2)"))
        assertEquals("'-cmd", ShipmentCsvExporter.escapeCsv("-cmd"))
        assertEquals("'@IMPORTXML", ShipmentCsvExporter.escapeCsv("@IMPORTXML"))
        assertEquals("'\t=1+1", ShipmentCsvExporter.escapeCsv("\t=1+1"))
        assertEquals("' =1+1", ShipmentCsvExporter.escapeCsv("\r=1+1"))
        assertEquals("\"'=1,2\"", ShipmentCsvExporter.escapeCsv("=1,2"))

        val csv = ShipmentCsvExporter.buildCsvContent(
            listOf(
                ShipmentRecord(
                    id = "1",
                    waybillNumber = "566820864724",
                    carrierId = "kr.cjlogistics",
                    customTitle = "=HYPERLINK(\"http://example.com\")"
                )
            )
        )
        assertTrue(csv.contains("\"'=HYPERLINK(\"\"http://example.com\"\")\""))
    }

    @Test
    fun `cvsnet parser handles minified and crlf js and rejects empty tracking details`() {
        val gs = KoreanCarrierCatalog.findById("kr.cvsnet")!!
        val minified = """<script>var trackingInfo={"code":200,"goodsName":"도서","serviceName":"반값택배","trackingDetails":[{"transTime":"2026-11-17T09:00:00","transWhere":"GS25역삼점","transCode":"C10","transKind":"점포도착"}]};</script>"""
        val res = ConvenienceStoreAdapter.parseCvsnetHtml(gs, "390481920144", minified)
        assertNotNull(res)
        assertEquals(1, res!!.events.size)

        val crlf = "<script>\r\nvar trackingInfo = {\"code\":200,\"goodsName\":\"도서\",\"trackingDetails\":[{\"transTime\":\"2026-11-17T09:00:00\",\"transWhere\":\"GS25역삼점\",\"transCode\":\"C10\",\"transKind\":\"점포도착\"}]};\r\n</script>"
        assertNotNull(ConvenienceStoreAdapter.parseCvsnetHtml(gs, "390481920144", crlf))

        val empty = """<script>var trackingInfo={"code":200,"goodsName":"도서","trackingDetails":[]};</script>"""
        assertNull(ConvenienceStoreAdapter.parseCvsnetHtml(gs, "390481920144", empty))
    }

    @Test
    fun `chunil parser returns null when events are empty`() {
        val chunil = KoreanCarrierCatalog.findById("kr.chunilps")!!
        val html = """
            <table cellspacing="1"><tr><td>보낸이</td><td>홍길동</td></tr></table>
            <table cellspacing="1"><tr><td>받는이</td><td>김철수</td></tr></table>
            <table cellspacing="1"><tr><td>품명</td><td>부품</td><td>수량</td><td>1</td></tr></table>
            <table cellspacing="1"><tr><td>기타</td></tr></table>
            <table cellspacing="1"><tr><th>일시</th><th>위치</th><th>전화</th><th>상태</th></tr></table>
        """.trimIndent()
        assertNull(ChunilAdapter.parseHtml(chunil, "12345678901", html))
    }

    @Test
    fun `hidden webview scraper avoids nav login false positive and infers year boundary`() {
        val cj = KoreanCarrierCatalog.findById("kr.cjlogistics")!!
        val janRef = Calendar.getInstance(Locale.KOREA).apply {
            clear()
            set(2027, Calendar.JANUARY, 3, 10, 0, 0)
        }.timeInMillis
        val navJson = JSONObject.quote(
            """{"body":"로그인 후 마이페이지에서 혜택을 확인하세요","rows":["12.31 23:10 간선상차","01.02 09:15 배달출발"]}"""
        )
        val outcome = HiddenWebViewScraper.parseEvaluatedOutcome(navJson, cj, "566820864724", nowEpochMs = janRef)
        assertTrue(outcome is WebViewScrapeOutcome.Success)
        val events = (outcome as WebViewScrapeOutcome.Success).result.events
        assertEquals("2027.01.02 09:15", events[0].displayTime)
        assertEquals("2026.12.31 23:10", events[1].displayTime)
    }
}
