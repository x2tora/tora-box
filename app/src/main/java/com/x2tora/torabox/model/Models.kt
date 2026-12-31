package com.x2tora.torabox.model

import kotlinx.serialization.Serializable

@Serializable
enum class ThemeOption(val label: String) {
    SYSTEM("시스템 설정"),
    LIGHT("라이트"),
    DARK("다크")
}

@Serializable
enum class CarrierCategory(val label: String) {
    MAJOR("주요 택배사"),
    CONVENIENCE_TODAY("편의점·당일·새벽"),
    CARGO_B2B("화물·중량·특수"),
    INTERNATIONAL("국제·해외특송")
}

@Serializable
enum class StandardDeliveryPhase(val stepIndex: Int, val label: String) {
    PREPARING(0, "접수·상품준비"),
    PICKED_UP(1, "집화·발송"),
    IN_TRANSIT(2, "이동중"),
    ARRIVED_AT_BRANCH(3, "배달지점도착"),
    OUT_FOR_DELIVERY(4, "배송출발"),
    DELIVERED(5, "배송완료"),
    EXCEPTION(6, "미배달·예외")
}

@Serializable
data class CarrierStageStep(
    val index: Int,
    val stageName: String,
    val description: String,
    val mappedPhase: StandardDeliveryPhase,
    val shortName: String = ""
)

@Serializable
data class CarrierInfo(
    val id: String,
    val sweetTrackerCode: String,
    val trackerDeliveryId: String? = null,
    val nameKo: String,
    val shortName: String,
    val category: CarrierCategory,
    val phone: String = "",
    val trackingUrlTemplate: String = "",
    val accentColorHex: Long = 0xFF3482FF,
    val iconKey: String = "box",
    val waybillLengths: List<Int> = emptyList(),
    val waybillPatternHint: String = "",
    val supportsDirectItemName: Boolean = false,
    val supportsDirectSender: Boolean = false,
    val supportsDirectQuery: Boolean = false,
    val stagePipeline: List<CarrierStageStep> = emptyList()
)

@Serializable
data class TrackingEvent(
    val timeIso: String = "",
    val displayTime: String = "",
    val statusName: String = "",
    val phase: StandardDeliveryPhase = StandardDeliveryPhase.IN_TRANSIT,
    val carrierStageIndex: Int = 0,
    val location: String = "",
    val branchPhone: String = "",
    val driverName: String = "",
    val driverPhone: String = "",
    val description: String = ""
)

@Serializable
enum class DeliveryAnomalyType(val label: String, val badgeText: String) {
    STALLED("48시간 이상 정체", "정체 주의"),
    MISROUTED("오분류·경로 이탈", "오분류 주의"),
    RETURNING("반송·수취거부", "반송 주의"),
    CUSTOMS_HOLD("통관 보류·검사", "통관 보류")
}

@Serializable
enum class HomeSortOption(val label: String) {
    LATEST("최신 업데이트순"),
    OUT_FOR_DELIVERY_FIRST("배송출발 우선"),
    ETA_SOONEST("도착임박순"),
    NAME("이름순")
}

@Serializable
enum class SwipeActionOption(val label: String) {
    ARCHIVE("보관"),
    PIN("상단 고정"),
    DELETE("삭제")
}

@Serializable
data class PendingCaptureItem(
    val id: String,
    val waybillNumber: String,
    val carrierHintId: String? = null,
    val itemNameHint: String = "",
    val senderNameHint: String = "",
    val sourceAppLabel: String = "",
    val capturedAtEpochMs: Long = 0L
)

@Serializable
data class ShipmentRecord(
    val id: String,
    val waybillNumber: String,
    val carrierId: String,
    val customTitle: String = "",
    val itemName: String = "",
    val itemQuantity: String = "",
    val senderName: String = "",
    val senderPhone: String = "",
    val senderAddress: String = "",
    val recipientName: String = "",
    val recipientPhone: String = "",
    val recipientAddress: String = "",
    val accepterName: String = "",
    val serviceType: String = "",
    val originWaybill: String = "",
    val returnWaybill: String = "",
    val currentStatusLabel: String = "조회 대기",
    val currentPhase: StandardDeliveryPhase = StandardDeliveryPhase.PREPARING,
    val currentCarrierStageIndex: Int = 0,
    val events: List<TrackingEvent> = emptyList(),
    val isPinned: Boolean = false,
    val isLiveUpdatePinned: Boolean = false,
    val isArchived: Boolean = false,
    val iconKey: String = "box",
    val colorHex: Long = 0xFF3482FF,
    val memo: String = "",
    val createdAtEpochMs: Long = 0L,
    val lastUpdatedEpochMs: Long = 0L,
    val lastSyncSource: String = "",
    val groupTag: String = "",
    val linkedWaybillId: String? = null,
    val linkedDomesticWaybill: String = "",
    val linkedDomesticCarrierId: String = "",
    val photoUris: List<String> = emptyList(),
    val anomalyType: DeliveryAnomalyType? = null,
    val estimatedDeliveryLabel: String = "",
    val lastLatencyMs: Long = 0L,
    val lastSyncError: String = ""
) {
    fun displayTitle(carrierShortName: String): String =
        customTitle.trim().ifBlank {
            itemName.trim().ifBlank { "$carrierShortName 배송" }
        }
}

@Serializable
data class AppSettings(
    val themeOption: ThemeOption = ThemeOption.SYSTEM,
    val amoledBlackEnabled: Boolean = false,
    val wideDualLayoutEnabled: Boolean = true,
    val appLanguage: String = "system",
    val autoRefreshOnLaunch: Boolean = true,
    val autoDetectClipboardWaybill: Boolean = true,
    val liveUpdatesEnabled: Boolean = true,
    val autoArchiveDeliveredDays: Int = 0,
    val backgroundSyncEnabled: Boolean = false,
    val backgroundSyncIntervalHours: Int = 3,
    val autoCaptureNotificationsEnabled: Boolean = false,
    val autoCaptureAllowedPackages: Set<String> = DEFAULT_CAPTURE_PACKAGES,
    val autoCaptureRegisterImmediately: Boolean = true,
    val quietHoursEnabled: Boolean = false,
    val quietHoursStartHour: Int = 23,
    val quietHoursEndHour: Int = 7,
    val notifyPhases: Set<StandardDeliveryPhase> = setOf(
        StandardDeliveryPhase.PICKED_UP,
        StandardDeliveryPhase.OUT_FOR_DELIVERY,
        StandardDeliveryPhase.DELIVERED,
        StandardDeliveryPhase.EXCEPTION
    ),
    val notifyAnomalies: Boolean = true,
    val personalCustomsCode: String = "",
    val biometricLockEnabled: Boolean = false,
    val homeSortOption: HomeSortOption = HomeSortOption.LATEST,
    val swipeRightAction: SwipeActionOption = SwipeActionOption.ARCHIVE,
    val swipeLeftAction: SwipeActionOption = SwipeActionOption.DELETE,
    val doorLockHint: String = "",
    val autoLocalBackupEnabled: Boolean = true,
    val autoBackupTreeUri: String = "",
    val lastAutoBackupMillis: Long = 0L,
    val sweetTrackerApiKey: String = "",
    val customTrackerEndpoint: String = "https://apis.tracker.delivery"
) {
    companion object {
        val DEFAULT_CAPTURE_PACKAGES = setOf(
            "com.kakao.talk",
            "com.google.android.apps.messaging",
            "com.samsung.android.messaging",
            "com.coupang.mobile",
            "com.nhn.android.search",
            "com.musinsa.store",
            "com.alibaba.aliexpresshd",
            "com.einnovation.temu",
            "com.oliveyoung",
            "com.kurly.android",
            "com.croquis.zigzag",
            "com.aibly.ably",
            "kr.co.ssg.app",
            "com.ebay.kr.gmarket",
            "com.elevenst",
            "kr.co.quicket.bunjang",
            "com.towneers.www",
            "net.bucketplace"
        )
    }
}

@Serializable
data class ToraBoxDataState(
    val shipments: List<ShipmentRecord> = emptyList(),
    val recentSearches: List<String> = emptyList(),
    val pendingCaptures: List<PendingCaptureItem> = emptyList(),
    val settings: AppSettings = AppSettings()
)

data class CarrierRecommendation(
    val carrier: CarrierInfo,
    val confidencePercent: Int,
    val reasonBadges: List<String>,
    val isChecksumVerified: Boolean = false
)

data class ExtractedWaybillNotice(
    val waybillNumber: String,
    val carrierHintId: String? = null,
    val itemNameHint: String = "",
    val senderNameHint: String = ""
)

data class TrackingResult(
    val carrierId: String,
    val waybillNumber: String,
    val itemName: String = "",
    val itemQuantity: String = "",
    val senderName: String = "",
    val senderPhone: String = "",
    val senderAddress: String = "",
    val recipientName: String = "",
    val recipientPhone: String = "",
    val recipientAddress: String = "",
    val accepterName: String = "",
    val serviceType: String = "",
    val originWaybill: String = "",
    val returnWaybill: String = "",
    val currentStatusLabel: String = "",
    val currentPhase: StandardDeliveryPhase = StandardDeliveryPhase.PREPARING,
    val currentCarrierStageIndex: Int = 0,
    val events: List<TrackingEvent> = emptyList(),
    val syncSource: String = "",
    val latencyMs: Long = 0L,
    val linkedDomesticWaybill: String = "",
    val linkedDomesticCarrierId: String = ""
)

sealed interface ShipmentFilter {
    data object ALL : ShipmentFilter
    data object IN_TRANSIT : ShipmentFilter
    data object OUT_FOR_DELIVERY : ShipmentFilter
    data object DELIVERED : ShipmentFilter
}
