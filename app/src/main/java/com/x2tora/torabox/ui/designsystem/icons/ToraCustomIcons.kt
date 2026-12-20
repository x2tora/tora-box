package com.x2tora.torabox.ui.designsystem.icons

import androidx.compose.ui.graphics.vector.ImageVector

/**
 * ToraBox bespoke domain icons (10 symbols), engineered on a 24dp viewport
 * to match the rounded bold 2-layer geometry of Solar Icons (Bold Duotone).
 */
object ToraCustomIcons {

    /** 1. Brand mark: rounded parcel box with diagonal waybill tape label. */
    val ToraBoxMark: ToraIconSpec by lazy {
        ToraIconSpec(
            secondary = buildToraVector(
                name = "ToraBoxMarkSec",
                paths = listOf(
                    ToraPathData("M3.5,8.2 C3.5,5.3 5.3,3.5 8.2,3.5 H15.8 C18.7,3.5 20.5,5.3 20.5,8.2 V15.8 C20.5,18.7 18.7,20.5 15.8,20.5 H8.2 C5.3,20.5 3.5,18.7 3.5,15.8 Z")
                )
            ),
            primary = buildToraVector(
                name = "ToraBoxMarkPri",
                paths = listOf(
                    ToraPathData("M9.2,3.5 H14.8 V9.2 C14.8,9.8 14.3,10.2 13.7,10.2 H10.3 C9.7,10.2 9.2,9.8 9.2,9.2 Z"),
                    ToraPathData("M7.4,14.8 C7.4,14.2 7.9,13.7 8.5,13.7 H12.5 C13.1,13.7 13.6,14.2 13.6,14.8 C13.6,15.4 13.1,15.9 12.5,15.9 H8.5 C7.9,15.9 7.4,15.4 7.4,14.8 Z"),
                    ToraPathData("M15.4,13.6 m-1.4,0 a1.4,1.4 0 1,0 2.8,0 a1.4,1.4 0 1,0 -2.8,0 Z")
                )
            )
        )
    }

    /** 2. Isometric 3D parcel box for shipment cards and Home tab. */
    val ParcelBox: ToraIconSpec by lazy {
        ToraIconSpec(
            secondary = buildToraVector(
                name = "ParcelBoxSec",
                paths = listOf(
                    ToraPathData("M12,2.4 C11.4,2.4 10.8,2.55 10.25,2.85 L4.1,6.25 C3.4,6.65 3,7.38 3,8.18 V15.82 C3,16.62 3.4,17.35 4.1,17.75 L10.25,21.15 C11.34,21.75 12.66,21.75 13.75,21.15 L19.9,17.75 C20.6,17.35 21,16.62 21,15.82 V8.18 C21,7.38 20.6,6.65 19.9,6.25 L13.75,2.85 C13.2,2.55 12.6,2.4 12,2.4 Z")
                )
            ),
            primary = buildToraVector(
                name = "ParcelBoxPri",
                paths = listOf(
                    ToraPathData("M12,11.8 L3.6,7.15 C3.3,7.45 3.1,7.8 3.1,8.18 V8.85 L11.2,13.35 V21.4 C11.73,21.52 12.27,21.52 12.8,21.4 V13.35 L20.9,8.85 V8.18 C20.9,7.8 20.7,7.45 20.4,7.15 Z"),
                    ToraPathData("M7.3,4.48 L15.65,9.12 L17.35,8.18 L9,3.54 Z")
                )
            )
        )
    }

    /** 3. Waybill slip ticket with barcode lines. */
    val WaybillSlip: ToraIconSpec by lazy {
        ToraIconSpec(
            secondary = buildToraVector(
                name = "WaybillSlipSec",
                paths = listOf(
                    ToraPathData("M5,4.5 C5,3.12 6.12,2 7.5,2 H16.5 C17.88,2 19,3.12 19,4.5 V19.5 C19,20.88 17.88,22 16.5,22 H7.5 C6.12,22 5,20.88 5,19.5 Z")
                )
            ),
            primary = buildToraVector(
                name = "WaybillSlipPri",
                paths = listOf(
                    ToraPathData("M8,7 C8,6.45 8.45,6 9,6 H15 C15.55,6 16,6.45 16,7 C16,7.55 15.55,8 15,8 H9 C8.45,8 8,7.55 8,7 Z"),
                    ToraPathData("M8,10.8 C8,10.25 8.45,9.8 9,9.8 H13 C13.55,9.8 14,10.25 14,10.8 C14,11.35 13.55,11.8 13,11.8 H9 C8.45,11.8 8,11.35 8,10.8 Z"),
                    ToraPathData("M8.2,14.8 H9.7 V18 H8.2 Z"),
                    ToraPathData("M11.1,14.8 H12.4 V18 H11.1 Z"),
                    ToraPathData("M13.8,14.8 H15.8 V18 H13.8 Z")
                )
            )
        )
    }

    /** 4. Delivery truck for Out-for-Delivery & transit states. */
    val DeliveryTruck: ToraIconSpec by lazy {
        ToraIconSpec(
            secondary = buildToraVector(
                name = "DeliveryTruckSec",
                paths = listOf(
                    ToraPathData("M2.2,7.2 C2.2,5.65 3.45,4.4 5,4.4 H13.4 C14.62,4.4 15.6,5.38 15.6,6.6 V16.4 H4.4 C3.18,16.4 2.2,15.42 2.2,14.2 Z")
                )
            ),
            primary = buildToraVector(
                name = "DeliveryTruckPri",
                paths = listOf(
                    ToraPathData("M15.6,8.2 H18.7 C19.52,8.2 20.28,8.64 20.68,9.35 L21.75,11.28 C21.91,11.58 22,11.91 22,12.25 V14.6 C22,15.6 21.2,16.4 20.2,16.4 H15.6 Z"),
                    ToraPathData("M7.3,17.2 m-2.3,0 a2.3,2.3 0 1,0 4.6,0 a2.3,2.3 0 1,0 -4.6,0 Z"),
                    ToraPathData("M17.3,17.2 m-2.3,0 a2.3,2.3 0 1,0 4.6,0 a2.3,2.3 0 1,0 -4.6,0 Z")
                )
            )
        )
    }

    /** 5. Hub warehouse terminal for sorting & inter-branch transit. */
    val HubWarehouse: ToraIconSpec by lazy {
        ToraIconSpec(
            secondary = buildToraVector(
                name = "HubWarehouseSec",
                paths = listOf(
                    ToraPathData("M3,9.8 L11.1,4.3 C11.65,3.92 12.35,3.92 12.9,4.3 L21,9.8 V18.6 C21,19.93 19.93,21 18.6,21 H5.4 C4.07,21 3,19.93 3,18.6 Z")
                )
            ),
            primary = buildToraVector(
                name = "HubWarehousePri",
                paths = listOf(
                    ToraPathData("M7.6,13.6 C7.6,12.72 8.32,12 9.2,12 H14.8 C15.68,12 16.4,12.72 16.4,13.6 V21 H7.6 Z"),
                    ToraPathData("M9.6,15.2 H14.4 V16.8 H9.6 Z"),
                    ToraPathData("M9.6,18.2 H14.4 V19.6 H9.6 Z")
                )
            )
        )
    }

    /** 6. Doorstep delivered box with checkmark badge. */
    val DoorDelivered: ToraIconSpec by lazy {
        ToraIconSpec(
            secondary = buildToraVector(
                name = "DoorDeliveredSec",
                paths = listOf(
                    ToraPathData("M3.2,8.4 C3.2,5.9 4.9,4.2 7.4,4.2 H14.6 C17.1,4.2 18.8,5.9 18.8,8.4 V15.6 C18.8,18.1 17.1,19.8 14.6,19.8 H7.4 C4.9,19.8 3.2,18.1 3.2,15.6 Z")
                )
            ),
            primary = buildToraVector(
                name = "DoorDeliveredPri",
                paths = listOf(
                    ToraPathData("M9,4.2 H13 V9.1 C13,9.6 12.6,10 12.1,10 H9.9 C9.4,10 9,9.6 9,9.1 Z"),
                    ToraPathData("M16.8,17.2 m-4.4,0 a4.4,4.4 0 1,0 8.8,0 a4.4,4.4 0 1,0 -8.8,0 Z"),
                    ToraPathData("M16.05,18.85 L14.55,17.35 C14.26,17.06 14.26,16.58 14.55,16.29 C14.84,16 15.32,16 15.61,16.29 L16.05,16.73 L17.99,14.79 C18.28,14.5 18.76,14.5 19.05,14.79 C19.34,15.08 19.34,15.56 19.05,15.85 Z", evenOdd = true)
                )
            )
        )
    }

    /** 7. International customs / air freight plane. */
    val CustomsPlane: ToraIconSpec by lazy {
        ToraIconSpec(
            secondary = buildToraVector(
                name = "CustomsPlaneSec",
                paths = listOf(
                    ToraPathData("M12,2.5 C6.75,2.5 2.5,6.75 2.5,12 C2.5,17.25 6.75,21.5 12,21.5 C17.25,21.5 21.5,17.25 21.5,12 C21.5,6.75 17.25,2.5 12,2.5 Z")
                )
            ),
            primary = buildToraVector(
                name = "CustomsPlanePri",
                paths = listOf(
                    ToraPathData("M18.3,8.1 C18.6,8.45 18.55,9.02 18.1,9.32 L15.4,11.15 L15.65,16.4 C15.68,16.92 15.22,17.32 14.72,17.18 L13.85,16.92 L12.15,13.25 L9.3,15.15 L9.65,17.25 C9.72,17.65 9.42,18.02 9.02,18.05 L8.25,18.12 L7.1,15.7 L4.68,14.55 L4.75,13.78 C4.78,13.38 5.15,13.08 5.55,13.15 L7.65,13.5 L9.55,10.65 L5.88,8.95 L5.62,8.08 C5.48,7.58 5.88,7.12 6.4,7.15 L11.65,7.4 L13.48,4.7 C13.78,4.25 14.35,4.2 14.7,4.5 Z")
                )
            )
        )
    }

    /** 8. Barcode scanner frame with center laser line. */
    val BarcodeFrame: ToraIconSpec by lazy {
        ToraIconSpec(
            secondary = buildToraVector(
                name = "BarcodeFrameSec",
                paths = listOf(
                    ToraPathData("M6.5,7.5 H8.2 V16.5 H6.5 Z"),
                    ToraPathData("M9.8,7.5 H11.2 V16.5 H9.8 Z"),
                    ToraPathData("M12.8,7.5 H14.8 V16.5 H12.8 Z"),
                    ToraPathData("M16.2,7.5 H17.5 V16.5 H16.2 Z")
                )
            ),
            primary = buildToraVector(
                name = "BarcodeFramePri",
                paths = listOf(
                    ToraPathData("M4,8.5 C4,6.01 6.01,4 8.5,4 H9.8 C10.35,4 10.8,4.45 10.8,5 C10.8,5.55 10.35,6 9.8,6 H8.5 C7.12,6 6,7.12 6,8.5 V9.5 C6,10.05 5.55,10.5 5,10.5 C4.45,10.5 4,10.05 4,9.5 Z"),
                    ToraPathData("M20,8.5 C20,6.01 17.99,4 15.5,4 H14.2 C13.65,4 13.2,4.45 13.2,5 C13.2,5.55 13.65,6 14.2,6 H15.5 C16.88,6 18,7.12 18,8.5 V9.5 C18,10.05 18.45,10.5 19,10.5 C19.55,10.5 20,10.05 20,9.5 Z"),
                    ToraPathData("M4,15.5 C4,17.99 6.01,20 8.5,20 H9.8 C10.35,20 10.8,19.55 10.8,19 C10.8,18.45 10.35,18 9.8,18 H8.5 C7.12,18 6,16.88 6,15.5 V14.5 C6,13.95 5.55,13.5 5,13.5 C4.45,13.5 4,13.95 4,14.5 Z"),
                    ToraPathData("M20,15.5 C20,17.99 17.99,20 15.5,20 H14.2 C13.65,20 13.2,19.55 13.2,19 C13.2,18.45 13.65,18 14.2,18 H15.5 C16.88,18 18,16.88 18,15.5 V14.5 C18,13.95 18.45,13.5 19,13.5 C19.55,13.5 20,13.95 20,14.5 Z"),
                    ToraPathData("M3.2,12 C3.2,11.45 3.65,11 4.2,11 H19.8 C20.35,11 20.8,11.45 20.8,12 C20.8,12.55 20.35,13 19.8,13 H4.2 C3.65,13 3.2,12.55 3.2,12 Z")
                )
            )
        )
    }

    /** 9. SMS / notification message parser bubble. */
    val SmsParseBubble: ToraIconSpec by lazy {
        ToraIconSpec(
            secondary = buildToraVector(
                name = "SmsParseBubbleSec",
                paths = listOf(
                    ToraPathData("M12,3 C6.75,3 2.5,6.8 2.5,11.48 C2.5,13.45 3.26,15.26 4.55,16.68 L3.7,20.15 C3.54,20.8 4.18,21.35 4.8,21.08 L8.55,19.48 C9.64,19.79 10.8,19.96 12,19.96 C17.25,19.96 21.5,16.16 21.5,11.48 C21.5,6.8 17.25,3 12,3 Z")
                )
            ),
            primary = buildToraVector(
                name = "SmsParseBubblePri",
                paths = listOf(
                    ToraPathData("M7.5,9.6 C7.5,9.05 7.95,8.6 8.5,8.6 H15.5 C16.05,8.6 16.5,9.05 16.5,9.6 C16.5,10.15 16.05,10.6 15.5,10.6 H8.5 C7.95,10.6 7.5,10.15 7.5,9.6 Z"),
                    ToraPathData("M7.5,13.3 C7.5,12.75 7.95,12.3 8.5,12.3 H12.7 C13.25,12.3 13.7,12.75 13.7,13.3 C13.7,13.85 13.25,14.3 12.7,14.3 H8.5 C7.95,14.3 7.5,13.85 7.5,13.3 Z")
                )
            )
        )
    }

    /** 10. Archive storage box for Archive tab. */
    val ArchiveBox: ToraIconSpec by lazy {
        ToraIconSpec(
            secondary = buildToraVector(
                name = "ArchiveBoxSec",
                paths = listOf(
                    ToraPathData("M4,8.5 H20 V17.5 C20,19.43 18.43,21 16.5,21 H7.5 C5.57,21 4,19.43 4,17.5 Z")
                )
            ),
            primary = buildToraVector(
                name = "ArchiveBoxPri",
                paths = listOf(
                    ToraPathData("M2.6,5.5 C2.6,4.12 3.72,3 5.1,3 H18.9 C20.28,3 21.4,4.12 21.4,5.5 V7.2 C21.4,8.08 20.68,8.8 19.8,8.8 H4.2 C3.32,8.8 2.6,8.08 2.6,7.2 Z"),
                    ToraPathData("M9,13.2 C9,12.65 9.45,12.2 10,12.2 H14 C14.55,12.2 15,12.65 15,13.2 C15,13.75 14.55,14.2 14,14.2 H10 C9.45,14.2 9,13.75 9,13.2 Z")
                )
            )
        )
    }
}
