package app.trashalert.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.time.LocalTime

private val Context.dataStore by preferencesDataStore(name = "settings")

private val HOUR_KEY = intPreferencesKey("notification_hour")
private val MINUTE_KEY = intPreferencesKey("notification_minute")

val DEFAULT_NOTIFICATION_TIME: LocalTime = LocalTime.of(19, 0)

class SettingsRepository(private val context: Context) {

    val notificationTime: Flow<LocalTime> =
        context.dataStore.data.map { prefs ->
            val hour = prefs[HOUR_KEY] ?: DEFAULT_NOTIFICATION_TIME.hour
            val minute = prefs[MINUTE_KEY] ?: DEFAULT_NOTIFICATION_TIME.minute
            LocalTime.of(hour, minute)
        }

    suspend fun setNotificationTime(time: LocalTime) {
        context.dataStore.edit { prefs ->
            prefs[HOUR_KEY] = time.hour
            prefs[MINUTE_KEY] = time.minute
        }
    }

    suspend fun getNotificationTimeOnce(): LocalTime = notificationTime.first()
}
