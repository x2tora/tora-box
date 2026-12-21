package com.x2tora.torabox

import com.x2tora.torabox.domain.HiddenWebViewScraper
import com.x2tora.torabox.domain.KoreanCarrierCatalog
import com.x2tora.torabox.domain.WebViewScrapeOutcome
import com.x2tora.torabox.model.StandardDeliveryPhase
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HiddenWebViewScraperTest {

    @Test
    fun `parses unicode escaped webview payload sorts descending and maps carrier stage`() {
        val cj = KoreanCarrierCatalog.findById("kr.cjlogistics")!!
        val innerJson = """{"body":"CJ대한통운 배송조회","rows":["2026-11-16 17:40 집화처리 용인집배점","2026-11-17 08:25 배달출발 서울강남대리점"]}"""
        val quotedJsReturn = JSONObject.quote(innerJson)

        val outcome = HiddenWebViewScraper.parseEvaluatedOutcome(quotedJsReturn, cj, "566820864724")
        assertTrue(outcome is WebViewScrapeOutcome.Success)
        val res = (outcome as WebViewScrapeOutcome.Success).result
        assertEquals(2, res.events.size)
        assertEquals("2026.11.17 08:25", res.events.first().displayTime)
        assertEquals(StandardDeliveryPhase.OUT_FOR_DELIVERY, res.currentPhase)
        assertEquals(4, res.currentCarrierStageIndex)
    }

    @Test
    fun `detects captcha or login wall without bypassing`() {
        val cj = KoreanCarrierCatalog.findById("kr.cjlogistics")!!
        val blockedJson = JSONObject.quote("""{"body":"자동입력방지 보안문자를 입력해 주세요","rows":["2026-11-17 08:25 배달출발"]}""")

        val outcome = HiddenWebViewScraper.parseEvaluatedOutcome(blockedJson, cj, "566820864724")
        assertTrue(outcome is WebViewScrapeOutcome.BlockedByCaptcha)
    }

    @Test
    fun `returns empty on null or unparseable js result`() {
        val cj = KoreanCarrierCatalog.findById("kr.cjlogistics")!!
        assertTrue(HiddenWebViewScraper.parseEvaluatedOutcome("null", cj, "566820864724") is WebViewScrapeOutcome.Empty)
        assertTrue(HiddenWebViewScraper.parseEvaluatedOutcome("\"\"", cj, "566820864724") is WebViewScrapeOutcome.Empty)
    }
}
