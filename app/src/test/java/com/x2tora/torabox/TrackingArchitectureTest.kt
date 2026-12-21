package com.x2tora.torabox

import com.x2tora.torabox.domain.KoreanCarrierCatalog
import com.x2tora.torabox.domain.tracking.CarrierTrackerRegistry
import com.x2tora.torabox.domain.tracking.TrackingHttpSupport
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TrackingArchitectureTest {

    @Test
    fun `carrier tracker registry registers all direct query adapters with valid catalog ids`() {
        val ids = CarrierTrackerRegistry.registeredCarrierIds
        assertTrue("Expected >= 25 registered direct carrier IDs, got ${ids.size}", ids.size >= 25)
        ids.forEach { id ->
            assertNotNull("Registered adapter carrierId '$id' missing from KoreanCarrierCatalog", KoreanCarrierCatalog.findById(id))
            assertNotNull(CarrierTrackerRegistry.findAdapter(id))
        }
        listOf(
            "kr.cjlogistics",
            "kr.epost",
            "kr.epost.ems",
            "kr.hanjin",
            "kr.lotte",
            "kr.logen",
            "kr.cvsnet",
            "kr.cupost",
            "kr.coupangls",
            "kr.kdexp",
            "kr.daesin",
            "kr.epantos"
        ).forEach { required ->
            assertNotNull("Required adapter missing for $required", CarrierTrackerRegistry.findAdapter(required))
        }
    }

    @Test
    fun `tracking http support parses entities driver info and datetime pairs accurately`() {
        assertEquals("A & B <test>", TrackingHttpSupport.decodeHtmlEntities("A &amp; B &lt;test&gt;"))
        assertEquals("2026.12.21 09:30", TrackingHttpSupport.formatDateTimePair("20261221", "093000"))
        assertEquals("", TrackingHttpSupport.cleanValue("null"))
        assertEquals("", TrackingHttpSupport.cleanValue("-"))
        val (name, phone) = TrackingHttpSupport.extractDriverInfo("배송기사 김배송 010-1234-5678 출발 예정")
        assertEquals("김배송", name)
        assertEquals("010-1234-5678", phone)
    }
}
