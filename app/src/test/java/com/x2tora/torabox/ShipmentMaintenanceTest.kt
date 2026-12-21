package com.x2tora.torabox

import com.x2tora.torabox.domain.ShipmentMaintenance
import com.x2tora.torabox.model.ShipmentRecord
import com.x2tora.torabox.model.StandardDeliveryPhase
import com.x2tora.torabox.model.TrackingResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ShipmentMaintenanceTest {

    @Test
    fun `mergeBackgroundTrackingResults preserves concurrent edits additions and deletions`() {
        val now = 1_700_000_000_000L
        val editedOriginal = ShipmentRecord(
            id = "s1",
            waybillNumber = "566820864724",
            carrierId = "kr.cjlogistics",
            customTitle = "사용자가 방금 수정한 별칭",
            isPinned = true,
            currentPhase = StandardDeliveryPhase.IN_TRANSIT
        )
        val newlyAddedDuringSync = ShipmentRecord(
            id = "s2",
            waybillNumber = "6091234567890",
            carrierId = "kr.epost",
            currentPhase = StandardDeliveryPhase.PREPARING
        )
        val trackingMap = mapOf(
            "s1" to TrackingResult(
                carrierId = "kr.cjlogistics",
                waybillNumber = "566820864724",
                currentStatusLabel = "배달출발",
                currentPhase = StandardDeliveryPhase.OUT_FOR_DELIVERY,
                linkedDomesticWaybill = "90123456789",
                linkedDomesticCarrierId = "kr.logen",
                syncSource = "CJ대한통운 직접조회"
            ),
            "deleted_during_sync" to TrackingResult(
                carrierId = "kr.lotte",
                waybillNumber = "240864662413",
                currentStatusLabel = "배송완료",
                currentPhase = StandardDeliveryPhase.DELIVERED
            )
        )

        val (merged, changes) = ShipmentMaintenance.mergeBackgroundTrackingResults(
            latestShipments = listOf(editedOriginal, newlyAddedDuringSync),
            trackingMap = trackingMap,
            nowEpochMs = now
        )

        assertEquals(2, merged.size)
        val s1 = merged.first { it.id == "s1" }
        assertEquals("사용자가 방금 수정한 별칭", s1.customTitle)
        assertTrue(s1.isPinned)
        assertEquals(StandardDeliveryPhase.OUT_FOR_DELIVERY, s1.currentPhase)
        assertEquals("90123456789", s1.linkedDomesticWaybill)
        assertEquals("kr.logen", s1.linkedDomesticCarrierId)
        assertEquals(1, changes.size)
        assertEquals(StandardDeliveryPhase.OUT_FOR_DELIVERY, changes.first().newPhase)

        // Verify findLinkedShipment locates matching related waybill
        val found = ShipmentMaintenance.findLinkedShipment(
            targetWaybill = "6091-2345-67890",
            allShipments = merged,
            excludeId = "s1"
        )
        assertNotNull(found)
        assertEquals("s2", found!!.id)
    }

    @Test
    fun `applyAutoArchive archives expired delivered non-pinned shipments`() {
        val now = 1_700_000_000_000L
        val dayMs = 86_400_000L

        val expiredDelivered = ShipmentRecord(
            id = "expired",
            waybillNumber = "123456789012",
            carrierId = "kr.cjlogistics",
            currentPhase = StandardDeliveryPhase.DELIVERED,
            lastUpdatedEpochMs = now - 8 * dayMs
        )
        val pinnedDelivered = ShipmentRecord(
            id = "pinned",
            waybillNumber = "123456789013",
            carrierId = "kr.cjlogistics",
            currentPhase = StandardDeliveryPhase.DELIVERED,
            isPinned = true,
            lastUpdatedEpochMs = now - 10 * dayMs
        )
        val recentDelivered = ShipmentRecord(
            id = "recent",
            waybillNumber = "123456789014",
            carrierId = "kr.cjlogistics",
            currentPhase = StandardDeliveryPhase.DELIVERED,
            lastUpdatedEpochMs = now - 2 * dayMs
        )
        val inTransit = ShipmentRecord(
            id = "transit",
            waybillNumber = "123456789015",
            carrierId = "kr.cjlogistics",
            currentPhase = StandardDeliveryPhase.IN_TRANSIT,
            lastUpdatedEpochMs = now - 20 * dayMs
        )

        val (result, count) = ShipmentMaintenance.applyAutoArchive(
            shipments = listOf(expiredDelivered, pinnedDelivered, recentDelivered, inTransit),
            days = 7,
            nowEpochMs = now
        )

        assertEquals(1, count)
        assertTrue(result.first { it.id == "expired" }.isArchived)
        assertFalse(result.first { it.id == "pinned" }.isArchived)
        assertFalse(result.first { it.id == "recent" }.isArchived)
        assertFalse(result.first { it.id == "transit" }.isArchived)
    }

    @Test
    fun `applyAutoArchive does nothing when days is zero`() {
        val now = 1_700_000_000_000L
        val record = ShipmentRecord(
            id = "1",
            waybillNumber = "123456789012",
            carrierId = "kr.cjlogistics",
            currentPhase = StandardDeliveryPhase.DELIVERED,
            lastUpdatedEpochMs = now - 30 * 86_400_000L
        )
        val (result, count) = ShipmentMaintenance.applyAutoArchive(listOf(record), days = 0, nowEpochMs = now)
        assertEquals(0, count)
        assertFalse(result.first().isArchived)
    }
}
