package com.x2tora.torabox

import com.x2tora.torabox.domain.DeliveryIntelligence
import com.x2tora.torabox.domain.ShipmentCsvExporter
import com.x2tora.torabox.model.DeliveryAnomalyType
import com.x2tora.torabox.model.ShipmentRecord
import com.x2tora.torabox.model.StandardDeliveryPhase
import com.x2tora.torabox.model.TrackingEvent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DeliveryIntelligenceTest {

    @Test
    fun `detects stalled shipment after 48 hours`() {
        val now = 1_763_568_000_000L // fixed epoch
        val record = ShipmentRecord(
            id = "s1",
            waybillNumber = "123456789012",
            carrierId = "kr.cjlogistics",
            currentStatusLabel = "간선상차",
            currentPhase = StandardDeliveryPhase.IN_TRANSIT,
            lastUpdatedEpochMs = now - (50L * 3_600_000L)
        )
        assertEquals(DeliveryAnomalyType.STALLED, DeliveryIntelligence.detectAnomaly(record, now))
    }

    @Test
    fun `detects returning, misrouted, and customs hold keywords`() {
        val now = 1_763_568_000_000L
        val returning = ShipmentRecord(
            id = "r1",
            waybillNumber = "123456789012",
            carrierId = "kr.cjlogistics",
            currentStatusLabel = "수취거부 반송출고",
            currentPhase = StandardDeliveryPhase.EXCEPTION,
            lastUpdatedEpochMs = now
        )
        val misrouted = returning.copy(id = "m1", currentStatusLabel = "오분류 재분류 이동")
        val customsHold = returning.copy(id = "c1", currentStatusLabel = "통관보류 서류보완 필요")

        assertEquals(DeliveryAnomalyType.RETURNING, DeliveryIntelligence.detectAnomaly(returning, now))
        assertEquals(DeliveryAnomalyType.MISROUTED, DeliveryIntelligence.detectAnomaly(misrouted, now))
        assertEquals(DeliveryAnomalyType.CUSTOMS_HOLD, DeliveryIntelligence.detectAnomaly(customsHold, now))
    }

    @Test
    fun `delivered shipment never reports anomaly`() {
        val now = 1_763_568_000_000L
        val delivered = ShipmentRecord(
            id = "d1",
            waybillNumber = "123456789012",
            carrierId = "kr.cjlogistics",
            currentStatusLabel = "배달완료",
            currentPhase = StandardDeliveryPhase.DELIVERED,
            lastUpdatedEpochMs = now - (90L * 3_600_000L)
        )
        assertNull(DeliveryIntelligence.detectAnomaly(delivered, now))
    }

    @Test
    fun `computes average delivery hours from completed events`() {
        val delivered = ShipmentRecord(
            id = "d2",
            waybillNumber = "123456789012",
            carrierId = "kr.cjlogistics",
            currentPhase = StandardDeliveryPhase.DELIVERED,
            events = listOf(
                TrackingEvent(timeIso = "2026-11-18 14:00"),
                TrackingEvent(timeIso = "2026-11-17 14:00")
            )
        )
        val avg = DeliveryIntelligence.computeAverageDeliveryHours(listOf(delivered), "kr.cjlogistics")
        assertEquals(24.0, avg!!, 0.1)
    }

    @Test
    fun `computes monthly counts and formats overall average duration`() {
        val decNow = 1_797_000_000_000L // Dec 2026
        val dayMs = 86_400_000L
        val shipments = listOf(
            ShipmentRecord(
                id = "m1",
                waybillNumber = "111111111111",
                carrierId = "kr.cjlogistics",
                currentPhase = StandardDeliveryPhase.DELIVERED,
                createdAtEpochMs = decNow - 2 * dayMs,
                events = listOf(
                    TrackingEvent(timeIso = "2026-12-10 16:00"),
                    TrackingEvent(timeIso = "2026-12-09 04:00")
                )
            ),
            ShipmentRecord(
                id = "m2",
                waybillNumber = "222222222222",
                carrierId = "kr.epost",
                currentPhase = StandardDeliveryPhase.DELIVERED,
                createdAtEpochMs = decNow - 35 * dayMs,
                events = listOf(
                    TrackingEvent(timeIso = "2026-11-10 18:00"),
                    TrackingEvent(timeIso = "2026-11-10 06:00")
                )
            ),
            ShipmentRecord(
                id = "m3",
                waybillNumber = "333333333333",
                carrierId = "kr.cjlogistics",
                currentPhase = StandardDeliveryPhase.IN_TRANSIT,
                createdAtEpochMs = decNow - 1 * dayMs
            )
        )

        val monthly = DeliveryIntelligence.computeMonthlyCounts(shipments, months = 6, nowEpochMs = decNow)
        assertEquals(6, monthly.size)
        assertEquals(2, monthly.last().count)
        assertEquals(1, monthly[monthly.lastIndex - 1].count)

        val overall = DeliveryIntelligence.computeOverallAverageDeliveryHours(shipments)
        assertEquals(24.0, overall!!, 0.1)
        assertEquals("약 1.0일 (24시간)", DeliveryIntelligence.formatAverageDurationKo(24.0))
        assertEquals("약 14시간", DeliveryIntelligence.formatAverageDurationKo(14.0))
    }

    @Test
    fun `builds utf8 bom csv with escaped commas and quotes`() {
        val csv = ShipmentCsvExporter.buildCsvContent(
            listOf(
                ShipmentRecord(
                    id = "c1",
                    waybillNumber = "566820864724",
                    carrierId = "kr.cjlogistics",
                    itemName = "필터, \"2개입\"",
                    senderName = "루헨스몰",
                    currentStatusLabel = "배달출발",
                    groupTag = "개인"
                )
            )
        )
        val lines = csv.trimEnd().lines()
        assertEquals(2, lines.size)
        assertEquals(true, lines[0].startsWith("\uFEFF택배사,송장번호,물품명"))
        assertEquals(true, lines[1].contains("\"필터, \"\"2개입\"\"\""))
    }

    @Test
    fun `computes top senders and monthly calendar grid accurately`() {
        val cal = java.util.Calendar.getInstance(java.util.Locale.KOREA).apply {
            clear()
            set(2026, java.util.Calendar.DECEMBER, 15, 10, 0, 0)
        }
        val dec15 = cal.timeInMillis
        cal.set(2026, java.util.Calendar.DECEMBER, 20, 14, 0, 0)
        val dec20 = cal.timeInMillis

        val shipments = listOf(
            ShipmentRecord(
                id = "1",
                waybillNumber = "111111111111",
                carrierId = "kr.cjlogistics",
                senderName = "쿠팡",
                currentPhase = StandardDeliveryPhase.DELIVERED,
                createdAtEpochMs = dec15
            ),
            ShipmentRecord(
                id = "2",
                waybillNumber = "222222222222",
                carrierId = "kr.cjlogistics",
                senderName = "쿠팡",
                currentPhase = StandardDeliveryPhase.IN_TRANSIT,
                createdAtEpochMs = dec15
            ),
            ShipmentRecord(
                id = "3",
                waybillNumber = "333333333333",
                carrierId = "kr.epost",
                senderName = "토라기어",
                currentPhase = StandardDeliveryPhase.OUT_FOR_DELIVERY,
                createdAtEpochMs = dec20
            ),
            ShipmentRecord(
                id = "4",
                waybillNumber = "444444444444",
                carrierId = "kr.logen",
                senderName = "정보 없음",
                createdAtEpochMs = dec20
            )
        )

        val topSenders = DeliveryIntelligence.computeTopSenders(shipments, limit = 5)
        assertEquals(2, topSenders.size)
        assertEquals("쿠팡", topSenders[0].senderName)
        assertEquals(2, topSenders[0].count)
        assertEquals("토라기어", topSenders[1].senderName)

        val grid = DeliveryIntelligence.computeMonthCalendarGrid(shipments, 2026, 12)
        assertEquals(31, grid.days.size)
        val d15 = grid.days.first { it.dayOfMonth == 15 }
        assertEquals(2, d15.count)
        assertEquals(true, d15.hasDelivered)
        val d20 = grid.days.first { it.dayOfMonth == 20 }
        assertEquals(2, d20.count)
        assertEquals(false, d20.hasDelivered)
    }
}
