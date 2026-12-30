package com.x2tora.torabox.domain

import com.x2tora.torabox.model.ShipmentRecord
import com.x2tora.torabox.model.StandardDeliveryPhase
import com.x2tora.torabox.model.TrackingResult
import com.x2tora.torabox.notification.PhaseChangeNotice

/**
 * Shared domain helpers for merging tracking updates and maintaining archived shipments.
 */
object ShipmentMaintenance {
    private const val DAY_MS = 86_400_000L

    fun applyTrackingResult(
        base: ShipmentRecord,
        tr: TrackingResult,
        nowEpochMs: Long = System.currentTimeMillis(),
        historicalSameCarrierHours: Double? = null
    ): ShipmentRecord {
        val updated = base.copy(
            carrierId = tr.carrierId.ifBlank { base.carrierId },
            itemName = base.itemName.ifBlank { tr.itemName },
            itemQuantity = base.itemQuantity.ifBlank { tr.itemQuantity },
            senderName = base.senderName.ifBlank { tr.senderName },
            senderPhone = base.senderPhone.ifBlank { tr.senderPhone },
            senderAddress = base.senderAddress.ifBlank { tr.senderAddress },
            recipientName = base.recipientName.ifBlank { tr.recipientName },
            recipientPhone = base.recipientPhone.ifBlank { tr.recipientPhone },
            recipientAddress = base.recipientAddress.ifBlank { tr.recipientAddress },
            accepterName = base.accepterName.ifBlank { tr.accepterName },
            serviceType = base.serviceType.ifBlank { tr.serviceType },
            originWaybill = base.originWaybill.ifBlank { tr.originWaybill },
            returnWaybill = base.returnWaybill.ifBlank { tr.returnWaybill },
            linkedDomesticWaybill = base.linkedDomesticWaybill.ifBlank { tr.linkedDomesticWaybill },
            linkedDomesticCarrierId = base.linkedDomesticCarrierId.ifBlank { tr.linkedDomesticCarrierId },
            currentStatusLabel = tr.currentStatusLabel.ifBlank { base.currentStatusLabel },
            currentPhase = tr.currentPhase,
            currentCarrierStageIndex = tr.currentCarrierStageIndex,
            events = if (tr.events.isNotEmpty()) tr.events else base.events,
            lastUpdatedEpochMs = nowEpochMs,
            lastSyncSource = tr.syncSource,
            lastLatencyMs = if (tr.latencyMs > 0L) tr.latencyMs else base.lastLatencyMs,
            lastSyncError = ""
        )
        return updated.copy(
            anomalyType = DeliveryIntelligence.detectAnomaly(updated, nowEpochMs),
            estimatedDeliveryLabel = DeliveryIntelligence.estimateDeliveryLabel(updated, historicalSameCarrierHours)
        )
    }

    /**
     * Merges asynchronously fetched tracking results onto the latest persisted shipment list
     * so concurrent user edits, additions, or deletions are never overwritten.
     */
    fun mergeBackgroundTrackingResults(
        latestShipments: List<ShipmentRecord>,
        trackingMap: Map<String, TrackingResult?>,
        nowEpochMs: Long = System.currentTimeMillis()
    ): Pair<List<ShipmentRecord>, List<PhaseChangeNotice>> {
        val phaseChanges = mutableListOf<PhaseChangeNotice>()
        val avgHoursByCarrier = mutableMapOf<String, Double?>()
        val merged = latestShipments.map { current ->
            val result = trackingMap[current.id] ?: return@map current
            val avgHours = avgHoursByCarrier.getOrPut(result.carrierId) {
                DeliveryIntelligence.computeAverageDeliveryHours(latestShipments, result.carrierId)
            }
            val updated = applyTrackingResult(
                base = current,
                tr = result,
                nowEpochMs = nowEpochMs,
                historicalSameCarrierHours = avgHours
            )
            if (updated.currentPhase != current.currentPhase) {
                val carrierShort = KoreanCarrierCatalog.findById(updated.carrierId)?.shortName ?: updated.carrierId
                phaseChanges += PhaseChangeNotice(
                    shipmentId = updated.id,
                    title = updated.displayTitle(carrierShort),
                    carrierShortName = carrierShort,
                    previousPhase = current.currentPhase,
                    newPhase = updated.currentPhase,
                    statusLabel = updated.currentStatusLabel,
                    location = updated.events.firstOrNull()?.location.orEmpty()
                )
            }
            updated
        }
        return merged to phaseChanges
    }

    /**
     * Finds an already-registered related shipment matching a linked ID or related waybill number.
     */
    fun findLinkedShipment(
        targetWaybill: String,
        allShipments: List<ShipmentRecord>,
        excludeId: String,
        linkedIdHint: String? = null
    ): ShipmentRecord? {
        if (!linkedIdHint.isNullOrBlank()) {
            allShipments.firstOrNull { it.id == linkedIdHint && it.id != excludeId }?.let { return it }
        }
        val normalized = WaybillDetector.normalizeWaybill(targetWaybill)
        if (normalized.length < 6) return null
        return allShipments.firstOrNull {
            it.id != excludeId && WaybillDetector.normalizeWaybill(it.waybillNumber) == normalized
        }
    }

    /**
     * Automatically archives DELIVERED shipments whose reference timestamp is at least [days] old.
     * Pinned shipments are kept active unless manually archived.
     */
    fun applyAutoArchive(
        shipments: List<ShipmentRecord>,
        days: Int,
        nowEpochMs: Long = System.currentTimeMillis()
    ): Pair<List<ShipmentRecord>, Int> {
        if (days <= 0) return shipments to 0
        val cutoffMs = days.toLong() * DAY_MS
        var archivedCount = 0
        val updated = shipments.map { record ->
            val refMs = maxOf(record.lastUpdatedEpochMs, record.createdAtEpochMs)
            val isExpiredDelivered = !record.isArchived &&
                !record.isPinned &&
                record.currentPhase == StandardDeliveryPhase.DELIVERED &&
                refMs > 0L &&
                (nowEpochMs - refMs) >= cutoffMs
            if (isExpiredDelivered) {
                archivedCount++
                record.copy(isArchived = true)
            } else {
                record
            }
        }
        return updated to archivedCount
    }
}
