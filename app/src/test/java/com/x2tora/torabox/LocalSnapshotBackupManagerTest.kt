package com.x2tora.torabox

import com.x2tora.torabox.data.LocalSnapshotBackupManager
import com.x2tora.torabox.model.AppSettings
import com.x2tora.torabox.model.ShipmentRecord
import com.x2tora.torabox.model.ToraBoxDataState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class LocalSnapshotBackupManagerTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun `creates rolling sanitized snapshots prunes beyond max and restores cleanly`() {
        val dir = tempFolder.newFolder("snapshots")
        val manager = LocalSnapshotBackupManager(dir, maxSnapshots = 3)
        val baseTime = 1_797_000_000_000L

        val state = ToraBoxDataState(
            shipments = listOf(
                ShipmentRecord(
                    id = "s1",
                    waybillNumber = "566820864724",
                    carrierId = "kr.cjlogistics",
                    itemName = "기계식 키보드"
                )
            ),
            settings = AppSettings(
                sweetTrackerApiKey = "SECRET_API_KEY",
                personalCustomsCode = "P123456789012"
            )
        )

        // Create 4 snapshots over time -> should prune down to 3
        for (i in 0 until 4) {
            val snap = manager.createSnapshot(state, nowEpochMs = baseTime + i * 10_000L)
            assertNotNull(snap)
        }
        val listed = manager.listSnapshots()
        assertEquals(3, listed.size)
        assertEquals(1, listed.first().shipmentCount)

        // Restored snapshot must strip secrets and preserve shipments
        val restored = manager.readSnapshot(listed.first().fileName).getOrThrow()
        assertEquals(1, restored.shipments.size)
        assertEquals("기계식 키보드", restored.shipments.first().itemName)
        assertEquals("", restored.settings.sweetTrackerApiKey)
        assertEquals("", restored.settings.personalCustomsCode)

        // Auto snapshot respects minimum interval
        assertNull(
            manager.saveSnapshotIfDue(
                state = state,
                nowEpochMs = baseTime + 35_000L,
                minIntervalMs = 60_000L
            )
        )
        assertNotNull(
            manager.saveSnapshotIfDue(
                state = state,
                nowEpochMs = baseTime + 200_000L,
                minIntervalMs = 60_000L
            )
        )

        // Reject path traversal
        assertTrue(manager.readSnapshot("../secret.json").isFailure)
    }
}
