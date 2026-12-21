package com.x2tora.torabox

import com.x2tora.torabox.domain.KoreanCarrierCatalog
import com.x2tora.torabox.domain.NotificationMessageParser
import com.x2tora.torabox.model.AppSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NotificationMessageParserTest {

    @Test
    fun `all default capture packages and carrier hints are valid`() {
        val supportedPkgs = NotificationMessageParser.supportedCaptureApps.map { it.first }.toSet()
        AppSettings.DEFAULT_CAPTURE_PACKAGES.forEach { pkg ->
            assertTrue("Default capture package '$pkg' missing from supportedCaptureApps", pkg in supportedPkgs)
        }
        NotificationMessageParser.packageLabels.forEach { (pkg, pair) ->
            val carrierId = pair.second
            if (carrierId != null) {
                assertNotNull("Unknown carrierId '$carrierId' for $pkg", KoreanCarrierCatalog.findById(carrierId))
            }
        }
        assertTrue(NotificationMessageParser.supportedCaptureApps.size >= 18)
    }

    @Test
    fun `parses expanded korean commerce apps notifications`() {
        val zigzag = NotificationMessageParser.parse(
            packageName = "com.croquis.zigzag",
            title = "지그재그 배송 시작",
            text = "주문하신 의류가 출고되었습니다. 한진택배 운송장번호 401234567890"
        )
        assertNotNull(zigzag)
        assertEquals("지그재그", zigzag!!.sourceAppLabel)
        assertEquals("kr.hanjin", zigzag.notice.carrierHintId)

        val bunjang = NotificationMessageParser.parse(
            packageName = "kr.co.quicket.bunjang",
            title = "번개장터 택배 발송",
            text = "판매자가 GS25 반값택배 송장을 등록했습니다. 송장번호: 390481920144"
        )
        assertNotNull(bunjang)
        assertEquals("번개장터", bunjang!!.sourceAppLabel)
        assertEquals("kr.cvsnet", bunjang.notice.carrierHintId)

        val ohouse = NotificationMessageParser.parse(
            packageName = "net.bucketplace",
            title = "오늘의집 배송 알림",
            text = "상품이 발송되었습니다. 운송장 90123456789 로젠택배"
        )
        assertNotNull(ohouse)
        assertEquals("오늘의집", ohouse!!.sourceAppLabel)
        assertEquals("kr.logen", ohouse.notice.carrierHintId)
    }

    @Test
    fun `parses aliexpress and temu notifications with valid catalog mapping`() {
        val ali = NotificationMessageParser.parse(
            packageName = "com.alibaba.aliexpresshd",
            title = "AliExpress 배송 출발",
            text = "주문 상품이 발송되었습니다. 운송장번호: LP00612345678901"
        )
        assertNotNull(ali)
        assertEquals("cn.cainiao.global", ali!!.notice.carrierHintId)
        assertNotNull(KoreanCarrierCatalog.findById(ali.notice.carrierHintId!!))

        val temu = NotificationMessageParser.parse(
            packageName = "com.einnovation.temu",
            title = "Temu 배송 알림",
            text = "상품이 출고되었습니다. 송장번호: 566820864724"
        )
        assertNotNull(temu)
        assertEquals("566820864724", temu!!.notice.waybillNumber)
        assertNull(temu.notice.carrierHintId)
    }

    @Test
    fun `parses kakao cj tracking notification with item and carrier`() {
        val res = NotificationMessageParser.parse(
            packageName = "com.kakao.talk",
            title = "CJ대한통운 알림톡",
            text = "[CJ대한통운] 고객님의 상품이 발송되었습니다. 상품명: 무선키보드 운송장번호: 5668-2086-4724"
        )
        assertNotNull(res)
        assertEquals("566820864724", res!!.notice.waybillNumber)
        assertEquals("kr.cjlogistics", res.notice.carrierHintId)
        assertEquals("카카오톡", res.sourceAppLabel)
    }

    @Test
    fun `parses coupang shipping push notification`() {
        val res = NotificationMessageParser.parse(
            packageName = "com.coupang.mobile",
            title = "쿠팡 로켓배송 출발",
            text = "주문하신 상품(로켓배송)이 오늘 도착 예정입니다. 송장번호 123456789012"
        )
        assertNotNull(res)
        assertEquals("123456789012", res!!.notice.waybillNumber)
        assertEquals("kr.coupangls", res.notice.carrierHintId)
        assertEquals("쿠팡", res.sourceAppLabel)
    }

    @Test
    fun `rejects otp and card payment notifications`() {
        val otp = NotificationMessageParser.parse(
            packageName = "com.google.android.apps.messaging",
            title = "본인확인",
            text = "[Web발신] 인증번호 [123456]을 입력해 주세요. 본인확인 보안코드 1234567890"
        )
        assertNull(otp)

        val payment = NotificationMessageParser.parse(
            packageName = "com.kakao.talk",
            title = "카드승인",
            text = "카드승인 45,000원 일시불 잔액 1234567890"
        )
        assertNull(payment)
    }
}
