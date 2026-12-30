package com.x2tora.torabox.domain

import com.x2tora.torabox.model.DeliveryAnomalyType
import com.x2tora.torabox.model.ShipmentRecord
import com.x2tora.torabox.model.StandardDeliveryPhase
import com.x2tora.torabox.model.TrackingEvent
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.ResolverStyle
import java.util.Calendar
import java.util.Locale

data class MonthlyShipmentCount(
    val monthLabel: String,
    val yearMonthKey: String,
    val count: Int
)

data class SenderShipmentCount(
    val senderName: String,
    val count: Int
)

data class CalendarDayActivity(
    val dayOfMonth: Int,
    val dateKey: String,
    val count: Int,
    val hasDelivered: Boolean
)

data class MonthCalendarGrid(
    val year: Int,
    val month: Int,
    val firstDayOfWeekOffset: Int, // 0 = Sun .. 6 = Sat
    val days: List<CalendarDayActivity>
)

object DeliveryIntelligence {
    private const val STALLED_THRESHOLD_MS = 48L * 3_600_000L

    private val returningKeywords = listOf("반송", "반품", "수취거부", "수취 거절", "주소불명", "주소 불명", "폐기", "반송출고")
    private val misroutedKeywords = listOf("오분류", "오배송", "재분류", "타지역", "잘못된 권역")
    private val customsHoldKeywords = listOf("통관보류", "통관 보류", "검사대상", "서류보완", "과세보류", "통관지연")

    private val dateFormatters: List<DateTimeFormatter> = listOf(
        DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm:ss", Locale.KOREA).withResolverStyle(ResolverStyle.STRICT),
        DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm", Locale.KOREA).withResolverStyle(ResolverStyle.STRICT),
        DateTimeFormatter.ofPattern("uuuu.MM.dd HH:mm:ss", Locale.KOREA).withResolverStyle(ResolverStyle.STRICT),
        DateTimeFormatter.ofPattern("uuuu.MM.dd HH:mm", Locale.KOREA).withResolverStyle(ResolverStyle.STRICT),
        DateTimeFormatter.ofPattern("uuuu/MM/dd HH:mm", Locale.KOREA).withResolverStyle(ResolverStyle.STRICT)
    )

    fun detectAnomaly(
        record: ShipmentRecord,
        nowEpochMs: Long = System.currentTimeMillis()
    ): DeliveryAnomalyType? {
        if (record.currentPhase == StandardDeliveryPhase.DELIVERED) return null

        val latestText = buildString {
            append(record.currentStatusLabel)
            append(' ')
            record.events.take(2).forEach { ev ->
                append(ev.statusName).append(' ').append(ev.description).append(' ')
            }
        }

        if (customsHoldKeywords.any { latestText.contains(it, ignoreCase = true) }) {
            return DeliveryAnomalyType.CUSTOMS_HOLD
        }
        if (returningKeywords.any { latestText.contains(it, ignoreCase = true) }) {
            return DeliveryAnomalyType.RETURNING
        }
        if (misroutedKeywords.any { latestText.contains(it, ignoreCase = true) }) {
            return DeliveryAnomalyType.MISROUTED
        }

        val lastEventEpochMs = record.events.firstOrNull()?.let { parseEventEpochMs(it) }
            ?: record.lastUpdatedEpochMs.takeIf { it > 0L }
            ?: record.createdAtEpochMs

        if (lastEventEpochMs > 0L && (nowEpochMs - lastEventEpochMs) >= STALLED_THRESHOLD_MS) {
            return DeliveryAnomalyType.STALLED
        }
        return null
    }

    fun estimateDeliveryLabel(
        record: ShipmentRecord,
        historicalSameCarrierHours: Double? = null
    ): String {
        return when (record.currentPhase) {
            StandardDeliveryPhase.DELIVERED -> ""
            StandardDeliveryPhase.EXCEPTION -> "확인 필요"
            StandardDeliveryPhase.OUT_FOR_DELIVERY -> "오늘 도착 예상"
            StandardDeliveryPhase.ARRIVED_AT_BRANCH -> {
                if (historicalSameCarrierHours != null && historicalSameCarrierHours <= 30.0) {
                    "오늘·내일 도착 예상"
                } else {
                    "내일 오전·오후 예상"
                }
            }
            StandardDeliveryPhase.IN_TRANSIT -> "1~2일 내 도착 예상"
            StandardDeliveryPhase.PICKED_UP -> "1~3일 내 도착 예상"
            StandardDeliveryPhase.PREPARING -> "발송 대기 중"
        }
    }

    fun computeAverageDeliveryHours(shipments: List<ShipmentRecord>, carrierId: String): Double? {
        val durations = shipments
            .filter { it.carrierId == carrierId && it.currentPhase == StandardDeliveryPhase.DELIVERED && it.events.size >= 2 }
            .mapNotNull { record ->
                val newest = parseEventEpochMs(record.events.first()) ?: return@mapNotNull null
                val oldest = parseEventEpochMs(record.events.last()) ?: return@mapNotNull null
                val diffHours = (newest - oldest).toDouble() / 3_600_000.0
                diffHours.takeIf { it in 2.0..240.0 }
            }
        return if (durations.isEmpty()) null else durations.average()
    }

    fun computeOverallAverageDeliveryHours(shipments: List<ShipmentRecord>): Double? {
        val durations = shipments
            .filter { it.currentPhase == StandardDeliveryPhase.DELIVERED && it.events.size >= 2 }
            .mapNotNull { record ->
                val newest = parseEventEpochMs(record.events.first()) ?: return@mapNotNull null
                val oldest = parseEventEpochMs(record.events.last()) ?: return@mapNotNull null
                val diffHours = (newest - oldest).toDouble() / 3_600_000.0
                diffHours.takeIf { it in 2.0..240.0 }
            }
        return if (durations.isEmpty()) null else durations.average()
    }

    fun formatAverageDurationKo(hours: Double): String {
        return if (hours >= 24.0) {
            val days = hours / 24.0
            String.format(Locale.KOREA, "약 %.1f일 (%.0f시간)", days, hours)
        } else {
            String.format(Locale.KOREA, "약 %.0f시간", hours)
        }
    }

    fun computeMonthlyCounts(
        shipments: List<ShipmentRecord>,
        months: Int = 6,
        nowEpochMs: Long = System.currentTimeMillis()
    ): List<MonthlyShipmentCount> {
        val safeMonths = months.coerceIn(1, 24)
        val cal = Calendar.getInstance(Locale.KOREA).apply {
            timeInMillis = nowEpochMs
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val bucketKeys = mutableListOf<Pair<String, String>>()
        val countsByKey = linkedMapOf<String, Int>()
        val tempCal = cal.clone() as Calendar
        tempCal.add(Calendar.MONTH, -(safeMonths - 1))
        for (i in 0 until safeMonths) {
            val y = tempCal.get(Calendar.YEAR)
            val m = tempCal.get(Calendar.MONTH) + 1
            val key = String.format(Locale.US, "%04d-%02d", y, m)
            bucketKeys += key to "${m}월"
            countsByKey[key] = 0
            tempCal.add(Calendar.MONTH, 1)
        }

        val itemCal = Calendar.getInstance(Locale.KOREA)
        for (record in shipments) {
            val epoch = record.createdAtEpochMs.takeIf { it > 0L }
                ?: record.lastUpdatedEpochMs.takeIf { it > 0L }
                ?: record.events.lastOrNull()?.let(::parseEventEpochMs)
                ?: continue
            itemCal.timeInMillis = epoch
            val y = itemCal.get(Calendar.YEAR)
            val m = itemCal.get(Calendar.MONTH) + 1
            val key = String.format(Locale.US, "%04d-%02d", y, m)
            if (key in countsByKey) {
                countsByKey[key] = (countsByKey[key] ?: 0) + 1
            }
        }

        return bucketKeys.map { (key, label) ->
            MonthlyShipmentCount(
                monthLabel = label,
                yearMonthKey = key,
                count = countsByKey[key] ?: 0
            )
        }
    }

    fun computeTopSenders(
        shipments: List<ShipmentRecord>,
        limit: Int = 5
    ): List<SenderShipmentCount> {
        if (limit <= 0) return emptyList()
        return shipments
            .map { it.senderName.trim() }
            .filter { it.isNotEmpty() && it != "정보 없음" && it != "-" }
            .groupingBy { it }
            .eachCount()
            .entries
            .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key })
            .take(limit)
            .map { SenderShipmentCount(it.key, it.value) }
    }

    fun computeMonthCalendarGrid(
        shipments: List<ShipmentRecord>,
        year: Int,
        month1Based: Int
    ): MonthCalendarGrid {
        val safeMonth = month1Based.coerceIn(1, 12)
        val cal = Calendar.getInstance(Locale.KOREA).apply {
            clear()
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, safeMonth - 1)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        val firstOffset = (cal.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY).coerceIn(0, 6)
        val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)

        val countsByDay = IntArray(daysInMonth + 1)
        val deliveredByDay = BooleanArray(daysInMonth + 1)
        val itemCal = Calendar.getInstance(Locale.KOREA)

        for (record in shipments) {
            val epoch = record.createdAtEpochMs.takeIf { it > 0L }
                ?: record.lastUpdatedEpochMs.takeIf { it > 0L }
                ?: record.events.lastOrNull()?.let(::parseEventEpochMs)
                ?: continue
            itemCal.timeInMillis = epoch
            if (itemCal.get(Calendar.YEAR) == year && (itemCal.get(Calendar.MONTH) + 1) == safeMonth) {
                val d = itemCal.get(Calendar.DAY_OF_MONTH)
                if (d in 1..daysInMonth) {
                    countsByDay[d]++
                    if (record.currentPhase == StandardDeliveryPhase.DELIVERED) {
                        deliveredByDay[d] = true
                    }
                }
            }
        }

        val days = (1..daysInMonth).map { day ->
            CalendarDayActivity(
                dayOfMonth = day,
                dateKey = String.format(Locale.US, "%04d-%02d-%02d", year, safeMonth, day),
                count = countsByDay[day],
                hasDelivered = deliveredByDay[day]
            )
        }
        return MonthCalendarGrid(
            year = year,
            month = safeMonth,
            firstDayOfWeekOffset = firstOffset,
            days = days
        )
    }

    internal fun parseEventEpochMs(event: TrackingEvent): Long? {
        val raw = event.timeIso.ifBlank { event.displayTime }.trim()
        if (raw.isEmpty()) return null
        val normalized = raw.replace('T', ' ').take(19)
        val zone = ZoneId.systemDefault()
        for (formatter in dateFormatters) {
            val parsed = runCatching {
                LocalDateTime.parse(normalized, formatter).atZone(zone).toInstant().toEpochMilli()
            }.getOrNull()
            if (parsed != null) return parsed
        }
        return null
    }
}
