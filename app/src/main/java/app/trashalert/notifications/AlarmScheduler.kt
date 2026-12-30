package app.trashalert.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import app.trashalert.data.PickupWithType
import java.time.LocalTime

const val EXTRA_DATE_ID = "date_id"
const val EXTRA_TYPE_NAME = "type_name"
const val EXTRA_REQUIRES_PUT_OUT = "requires_put_out"

object AlarmScheduler {

    fun schedule(context: Context, pickup: PickupWithType, notificationTime: LocalTime) {
        val triggerMillis = computeTriggerMillis(pickup.date, notificationTime)
        if (triggerMillis <= System.currentTimeMillis()) {
            cancel(context, pickup.dateId)
            return
        }

        val alarmManager = context.getSystemService(AlarmManager::class.java)
        val pendingIntent = pendingIntentFor(context, pickup.dateId, pickup.typeName, pickup.requiresPutOut)!!
        alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, pendingIntent)
    }

    fun cancel(context: Context, dateId: String) {
        val alarmManager = context.getSystemService(AlarmManager::class.java)
        val pendingIntent = pendingIntentFor(context, dateId, "", false, create = false) ?: return
        alarmManager.cancel(pendingIntent)
        pendingIntent.cancel()
    }

    private fun pendingIntentFor(
        context: Context,
        dateId: String,
        typeName: String,
        requiresPutOut: Boolean,
        create: Boolean = true,
    ): PendingIntent? {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            putExtra(EXTRA_DATE_ID, dateId)
            putExtra(EXTRA_TYPE_NAME, typeName)
            putExtra(EXTRA_REQUIRES_PUT_OUT, requiresPutOut)
        }
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE or
            if (!create) PendingIntent.FLAG_NO_CREATE else 0
        return PendingIntent.getBroadcast(context, dateId.hashCode(), intent, flags)
    }
}
