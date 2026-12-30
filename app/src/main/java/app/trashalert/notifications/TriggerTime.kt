package app.trashalert.notifications

import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

fun computeTriggerMillis(
    pickupDate: LocalDate,
    notificationTime: LocalTime,
    zoneId: ZoneId = ZoneId.systemDefault(),
): Long {
    val triggerDateTime = pickupDate.minusDays(1).atTime(notificationTime)
    return triggerDateTime.atZone(zoneId).toInstant().toEpochMilli()
}
