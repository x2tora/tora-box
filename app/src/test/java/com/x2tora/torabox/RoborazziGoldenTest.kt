package com.x2tora.torabox

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.captureRoboImage
import com.x2tora.torabox.domain.KoreanCarrierCatalog
import com.x2tora.torabox.model.AppSettings
import com.x2tora.torabox.model.ShipmentRecord
import com.x2tora.torabox.model.StandardDeliveryPhase
import com.x2tora.torabox.model.ThemeOption
import com.x2tora.torabox.model.ToraBoxDataState
import com.x2tora.torabox.model.TrackingEvent
import com.x2tora.torabox.ui.components.AppUpdateDialog
import com.x2tora.torabox.ui.components.AppUpdatePhase
import com.x2tora.torabox.ui.components.AppUpdateUiState
import com.x2tora.torabox.ui.screens.HomeScreen
import com.x2tora.torabox.ui.screens.ShipmentDetailScreen
import com.x2tora.torabox.ui.theme.ToraBoxTheme
import com.x2tora.torabox.update.ReleaseApkAsset
import com.x2tora.torabox.update.RemoteReleaseInfo
import dev.irisui.core.IrisTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w412dp-h915dp-xxhdpi")
class RoborazziGoldenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val cjCarrier = KoreanCarrierCatalog.findById("kr.cjlogistics")!!
    private val epostCarrier = KoreanCarrierCatalog.findById("kr.epost")!!
    private val gsCarrier = KoreanCarrierCatalog.findById("kr.cvsnet")!!

    // Fixed timestamps with empty timeIso + zero epoch millis avoid System.currentTimeMillis() drift in anomaly detection.
    private val fixedCjShipment = ShipmentRecord(
        id = "golden-cj-1",
        waybillNumber = "566820864724",
        carrierId = cjCarrier.id,
        itemName = "루헨스 정수기 필터 외 1건",
        itemQuantity = "1",
        senderName = "이*호 (루헨스공식스토어)",
        recipientName = "최*우",
        serviceType = "일반택배",
        currentStatusLabel = "배달출발",
        currentPhase = StandardDeliveryPhase.OUT_FOR_DELIVERY,
        currentCarrierStageIndex = 4,
        estimatedDeliveryLabel = "오늘 도착 예상",
        isPinned = true,
        iconKey = "box",
        colorHex = cjCarrier.accentColorHex,
        groupTag = "생활",
        createdAtEpochMs = 0L,
        lastUpdatedEpochMs = 0L,
        lastSyncSource = "직접 조회",
        lastLatencyMs = 142L,
        events = listOf(
            TrackingEvent(
                timeIso = "",
                displayTime = "2026.12.30 08:15",
                statusName = "배달출발",
                phase = StandardDeliveryPhase.OUT_FOR_DELIVERY,
                carrierStageIndex = 4,
                location = "서울강남대리점",
                driverName = "김배송",
                driverPhone = "010-1234-5678",
                description = "고객님께 12시~14시 사이 배송 예정입니다."
            ),
            TrackingEvent(
                timeIso = "",
                displayTime = "2026.12.30 05:22",
                statusName = "간선하차",
                phase = StandardDeliveryPhase.ARRIVED_AT_BRANCH,
                carrierStageIndex = 3,
                location = "강남Sub",
                description = "배달 대리점에 도착했습니다."
            ),
            TrackingEvent(
                timeIso = "",
                displayTime = "2026.12.29 22:10",
                statusName = "간선상차",
                phase = StandardDeliveryPhase.IN_TRANSIT,
                carrierStageIndex = 2,
                location = "곤지암Hub",
                description = "허브 터미널에서 이동중입니다."
            ),
            TrackingEvent(
                timeIso = "",
                displayTime = "2026.12.29 17:40",
                statusName = "집화처리",
                phase = StandardDeliveryPhase.PICKED_UP,
                carrierStageIndex = 1,
                location = "경기용인집배점",
                description = "보내는 분으로부터 상품을 인수받았습니다."
            )
        )
    )

    private val fixedEpostShipment = ShipmentRecord(
        id = "golden-epost-2",
        waybillNumber = "6091234567890",
        carrierId = epostCarrier.id,
        itemName = "기계식 키보드 저소음 적축",
        itemQuantity = "1",
        senderName = "토라기어",
        recipientName = "김*라",
        serviceType = "우체국소포",
        currentStatusLabel = "발송",
        currentPhase = StandardDeliveryPhase.IN_TRANSIT,
        currentCarrierStageIndex = 2,
        estimatedDeliveryLabel = "내일 도착 예상",
        iconKey = "mail",
        colorHex = epostCarrier.accentColorHex,
        groupTag = "전자",
        createdAtEpochMs = 0L,
        lastUpdatedEpochMs = 0L,
        lastSyncSource = "직접 조회",
        events = listOf(
            TrackingEvent(
                timeIso = "",
                displayTime = "2026.12.30 02:35",
                statusName = "발송",
                phase = StandardDeliveryPhase.IN_TRANSIT,
                carrierStageIndex = 2,
                location = "대전우편집중국",
                description = "발송 - 대전우편집중국"
            )
        )
    )

    private val fixedGsShipment = ShipmentRecord(
        id = "golden-gs-3",
        waybillNumber = "390481920144",
        carrierId = gsCarrier.id,
        itemName = "잡화/서적 (중고거래)",
        itemQuantity = "1",
        senderName = "박*민",
        recipientName = "최*우",
        serviceType = "반값택배",
        accepterName = "GS25 역삼센트럴점 픽업완료",
        currentStatusLabel = "고객전달",
        currentPhase = StandardDeliveryPhase.DELIVERED,
        currentCarrierStageIndex = 5,
        iconKey = "store",
        colorHex = gsCarrier.accentColorHex,
        createdAtEpochMs = 0L,
        lastUpdatedEpochMs = 0L,
        lastSyncSource = "직접 조회",
        events = listOf(
            TrackingEvent(
                timeIso = "",
                displayTime = "2026.12.28 19:40",
                statusName = "고객전달",
                phase = StandardDeliveryPhase.DELIVERED,
                carrierStageIndex = 5,
                location = "GS25 역삼센트럴점",
                description = "고객전달 하였습니다."
            )
        )
    )

    private fun goldenDataState(
        themeOption: ThemeOption,
        amoledBlack: Boolean = false
    ) = ToraBoxDataState(
        shipments = listOf(fixedCjShipment, fixedEpostShipment, fixedGsShipment),
        settings = AppSettings(
            themeOption = themeOption,
            amoledBlackEnabled = amoledBlack,
            doorLockHint = "공동현관 #1234*"
        )
    )

    @Test
    fun home_light() {
        captureHome(ThemeOption.LIGHT, amoledBlack = false, filePath = "src/test/screenshots/home_light.png")
    }

    @Test
    fun home_dark() {
        captureHome(ThemeOption.DARK, amoledBlack = false, filePath = "src/test/screenshots/home_dark.png")
    }

    @Test
    fun home_amoled() {
        captureHome(ThemeOption.DARK, amoledBlack = true, filePath = "src/test/screenshots/home_amoled.png")
    }

    @Test
    fun detail_ticket() {
        composeRule.setContent {
            ThemedCanvas(themeOption = ThemeOption.DARK, amoledBlack = false) {
                ShipmentDetailScreen(
                    shipment = fixedCjShipment,
                    isRefreshing = false,
                    onBack = {},
                    onRefresh = {},
                    onUpdateRecord = {},
                    onTogglePin = {},
                    onToggleArchive = {},
                    onDelete = {},
                    onNotify = {},
                    doorLockHint = "공동현관 #1234*",
                    allShipments = listOf(fixedCjShipment, fixedEpostShipment, fixedGsShipment)
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onRoot().captureRoboImage("src/test/screenshots/detail_ticket.png")
    }

    @Test
    fun update_dialog_markdown() {
        val sampleNotes = """
            # 토라박스 v5.3.0
            ## 주요 변경 사항
            - **성능 최적화**: SQLite 증분 저장 및 Baseline Profile 적용
            - `torabox-arm64-v8a.apk` 맞춤 패키지 선택 개선
            - 자세한 내역은 [릴리즈 노트](https://github.com/x2tora/tora-box/releases)에서 확인하세요.
        """.trimIndent()
        val release = RemoteReleaseInfo(
            versionName = "5.3.0",
            releaseTitle = "v5.3.0",
            releaseNotes = sampleNotes,
            htmlUrl = "https://github.com/x2tora/tora-box/releases/tag/v5.3.0",
            selectedAsset = ReleaseApkAsset(
                name = "torabox-arm64-v8a.apk",
                downloadUrl = "https://example.com/torabox-arm64-v8a.apk",
                sizeBytes = 12_845_056L
            ),
            matchedAbiLabel = "arm64-v8a"
        )
        composeRule.setContent {
            ThemedCanvas(themeOption = ThemeOption.DARK, amoledBlack = false) {
                AppUpdateDialog(
                    uiState = AppUpdateUiState(
                        currentVersionName = "5.2.0",
                        showDialog = true,
                        phase = AppUpdatePhase.Available(release)
                    ),
                    onDismiss = {},
                    onStartDownload = {},
                    onRetryInstall = {},
                    onOpenPermissionSettings = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onRoot().captureRoboImage("src/test/screenshots/update_dialog_markdown.png")
    }

    private fun captureHome(
        themeOption: ThemeOption,
        amoledBlack: Boolean,
        filePath: String
    ) {
        val state = goldenDataState(themeOption, amoledBlack)
        composeRule.setContent {
            ThemedCanvas(themeOption = themeOption, amoledBlack = amoledBlack) {
                val listState = rememberLazyListState()
                HomeScreen(
                    listState = listState,
                    scaffoldPadding = PaddingValues(top = 16.dp, bottom = 24.dp),
                    state = state,
                    refreshingIds = emptySet(),
                    isProbing = false,
                    clipboardCandidateWaybill = null,
                    onDismissClipboardBanner = {},
                    onQuickTrackAndAdd = { _, _ -> },
                    onOpenAddWithPrefill = { _, _ -> },
                    onOpenShipmentDetail = {},
                    onRefreshAllActive = {},
                    onLoadSampleShipments = {},
                    onNotify = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onRoot().captureRoboImage(filePath)
    }

    @Composable
    private fun ThemedCanvas(
        themeOption: ThemeOption,
        amoledBlack: Boolean,
        content: @Composable () -> Unit
    ) {
        ToraBoxTheme(themeOption = themeOption, amoledBlack = amoledBlack) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(IrisTheme.colors.background)
            ) {
                content()
            }
        }
    }
}
