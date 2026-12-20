package com.x2tora.torabox.ui.theme

import com.x2tora.torabox.ui.designsystem.icons.SolarBoldDuotoneIcons
import com.x2tora.torabox.ui.designsystem.icons.ToraCustomIcons
import com.x2tora.torabox.ui.designsystem.icons.ToraIconSpec

data class ToraCatalogIconItem(
    val id: String,
    val label: String,
    val icon: ToraIconSpec
)

data class ToraIconCategory(
    val label: String,
    val items: List<ToraCatalogIconItem>
)

object ToraBoxIconCatalog {

    val categories: List<ToraIconCategory> = listOf(
        ToraIconCategory(
            label = "택배·물류",
            items = listOf(
                ToraCatalogIconItem("box", "일반 택배", ToraCustomIcons.ParcelBox),
                ToraCatalogIconItem("truck", "간선·차량", ToraCustomIcons.DeliveryTruck),
                ToraCatalogIconItem("cargo", "물류·허브", ToraCustomIcons.HubWarehouse),
                ToraCatalogIconItem("mail", "우편·등기", SolarBoldDuotoneIcons.Mail),
                ToraCatalogIconItem("globe", "국제·직구", ToraCustomIcons.CustomsPlane),
                ToraCatalogIconItem("bolt", "당일·새벽", SolarBoldDuotoneIcons.Timer),
                ToraCatalogIconItem("plane", "특송·항공", ToraCustomIcons.CustomsPlane),
                ToraCatalogIconItem("scan", "송장·바코드", ToraCustomIcons.BarcodeFrame)
            )
        ),
        ToraIconCategory(
            label = "물품·쇼핑",
            items = listOf(
                ToraCatalogIconItem("store", "스토어·편의점", ToraCustomIcons.ArchiveBox),
                ToraCatalogIconItem("promotions", "쇼핑·선물", SolarBoldDuotoneIcons.Gift),
                ToraCatalogIconItem("screen_mirroring", "전자기기", ToraCustomIcons.ToraBoxMark),
                ToraCatalogIconItem("notes", "도서·문구", SolarBoldDuotoneIcons.Notes),
                ToraCatalogIconItem("favorites", "생활·뷰티", SolarBoldDuotoneIcons.Star),
                ToraCatalogIconItem("bank_cards", "중고거래", SolarBoldDuotoneIcons.Card),
                ToraCatalogIconItem("photos", "패션·잡화", SolarBoldDuotoneIcons.Bag),
                ToraCatalogIconItem("folder", "서류·계약", SolarBoldDuotoneIcons.Folder)
            )
        ),
        ToraIconCategory(
            label = "수령·위치",
            items = listOf(
                ToraCatalogIconItem("home", "집·문앞", SolarBoldDuotoneIcons.Home),
                ToraCatalogIconItem("location", "픽업·거점", SolarBoldDuotoneIcons.Location),
                ToraCatalogIconItem("tasks", "문앞 완료", ToraCustomIcons.DoorDelivered),
                ToraCatalogIconItem("alarm", "도착 알림", SolarBoldDuotoneIcons.Alarm)
            )
        )
    )

    val allSpecs: List<ToraCatalogIconItem> = categories.flatMap { it.items }
    private val byId: Map<String, ToraCatalogIconItem> = allSpecs.associateBy { it.id }

    fun normalizeId(key: String): String {
        val cleaned = key.trim().removePrefix("icon:")
        return if (byId.containsKey(cleaned)) cleaned else "box"
    }

    fun resolveIcon(key: String, fallback: ToraIconSpec = ToraCustomIcons.ParcelBox): ToraIconSpec =
        byId[key.trim()]?.icon ?: fallback

    fun resolveLabel(key: String): String =
        byId[key.trim()]?.label.orEmpty()
}
