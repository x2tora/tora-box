package com.x2tora.torabox.domain.tracking

import com.x2tora.torabox.model.CarrierInfo
import com.x2tora.torabox.model.TrackingResult

/**
 * Modular carrier-specific direct tracking adapter contract.
 */
interface CarrierTrackerAdapter {
    val supportedCarrierIds: Set<String>
    suspend fun query(carrier: CarrierInfo, waybill: String): TrackingResult?
}

/**
 * Registry mapping Korean and international carrier IDs to modular direct-query adapters.
 */
object CarrierTrackerRegistry {
    private val adapters: List<CarrierTrackerAdapter> = listOf(
        CjLogisticsAdapter,
        KoreaPostAdapter,
        HanjinAdapter,
        LotteAdapter,
        LogenAdapter,
        ConvenienceStoreAdapter,
        CoupangClsAdapter,
        KyungdongAdapter,
        DaesinAdapter,
        ChunilAdapter,
        IlyangAdapter,
        HapdongAdapter,
        KunyoungAdapter,
        SlxAdapter,
        HomepickAdapter,
        TodayPickupAdapter,
        YongmaAdapter,
        HonamAdapter,
        CwayAdapter,
        GoodsToLuckAdapter,
        PantosAdapter
    )

    private val byCarrierId: Map<String, CarrierTrackerAdapter> = buildMap {
        for (adapter in adapters) {
            for (id in adapter.supportedCarrierIds) {
                put(id, adapter)
            }
        }
    }

    val registeredCarrierIds: Set<String>
        get() = byCarrierId.keys

    fun findAdapter(carrierId: String): CarrierTrackerAdapter? = byCarrierId[carrierId]

    suspend fun queryDirect(carrier: CarrierInfo, waybill: String): TrackingResult? =
        byCarrierId[carrier.id]?.query(carrier, waybill)
}
