package app.trashalert

import android.app.Application
import android.content.Context
import app.trashalert.notifications.NotificationHelper

class TrashAlertApp : Application() {
    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(base.wrapWithStoredLocale())
    }

    override fun onCreate() {
        super.onCreate()
        NotificationHelper.ensureChannel(this)
    }
}
