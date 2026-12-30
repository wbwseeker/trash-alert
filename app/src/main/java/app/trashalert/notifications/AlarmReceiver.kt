package app.trashalert.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val dateId = intent.getStringExtra(EXTRA_DATE_ID) ?: return
        val typeName = intent.getStringExtra(EXTRA_TYPE_NAME) ?: return
        val requiresPutOut = intent.getBooleanExtra(EXTRA_REQUIRES_PUT_OUT, false)

        NotificationHelper.ensureChannel(context)
        NotificationHelper.showPickupReminder(
            context = context,
            notificationId = dateId.hashCode(),
            typeName = typeName,
            requiresPutOut = requiresPutOut,
        )
    }
}
