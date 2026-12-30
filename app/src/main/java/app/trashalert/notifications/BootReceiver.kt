package app.trashalert.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import app.trashalert.data.AppDatabase
import app.trashalert.data.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return

        val pendingResult = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                rescheduleAllUpcoming(appContext)
            } finally {
                pendingResult.finish()
            }
        }
    }
}

suspend fun rescheduleAllUpcoming(context: Context) {
    val db = AppDatabase.getInstance(context)
    val settings = SettingsRepository(context)
    val notificationTime = settings.getNotificationTimeOnce()
    val today = LocalDate.now().toEpochDay()
    val upcoming = db.pickupDateDao().getUpcoming(today)
    upcoming.forEach { pickup -> AlarmScheduler.schedule(context, pickup, notificationTime) }
}
