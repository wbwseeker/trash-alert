package app.trashalert.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import app.trashalert.MainActivity
import app.trashalert.R
import android.app.PendingIntent
import android.content.Intent

private const val CHANNEL_ID = "pickup_reminders"

object NotificationHelper {

    fun ensureChannel(context: Context) {
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.notification_channel_name),
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = context.getString(R.string.notification_channel_description)
        }
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(channel)
    }

    fun showPickupReminder(
        context: Context,
        notificationId: Int,
        typeName: String,
        requiresPutOut: Boolean,
    ) {
        val title = if (requiresPutOut) {
            context.getString(R.string.notification_title_put_out, typeName)
        } else {
            context.getString(R.string.notification_title_no_put_out, typeName)
        }
        val text = if (requiresPutOut) {
            context.getString(R.string.notification_text_put_out)
        } else {
            context.getString(R.string.notification_text_no_put_out)
        }

        val contentIntent = PendingIntent.getActivity(
            context,
            notificationId,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(text)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(contentIntent)
            .setAutoCancel(true)
            .build()

        if (androidx.core.content.ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.POST_NOTIFICATIONS,
            ) == android.content.pm.PackageManager.PERMISSION_GRANTED
        ) {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
        }
    }
}
