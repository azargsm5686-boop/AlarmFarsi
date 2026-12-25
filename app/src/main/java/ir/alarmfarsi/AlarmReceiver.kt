package ir.alarmfarsi

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import java.util.Calendar

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val id = intent?.getIntExtra("alarm_id", -1) ?: -1
        if (id < 0) return
        val items = AlarmStore.load(context)
        val item = items.firstOrNull { it.id == id } ?: return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channelId = "alarm_channel_$id"

        if (item.repeat == "once") {
            items.removeAll { it.id == id }
            AlarmStore.save(context, items)
        } else {
            val next = Calendar.getInstance().apply {
                timeInMillis = item.at
                add(Calendar.DAY_OF_YEAR, if (item.repeat == "weekly") 7 else 1)
                while (timeInMillis <= System.currentTimeMillis()) {
                    add(Calendar.DAY_OF_YEAR, if (item.repeat == "weekly") 7 else 1)
                }
            }
            item.at = next.timeInMillis
            AlarmStore.save(context, items)
            AlarmStore.schedule(context, item)
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val sound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            val audio = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            val channel = NotificationChannel(
                channelId, "آلارم $id", NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "اعلان آلارم یادآور فارسی"
                enableVibration(false)
                setSound(sound, audio)
            }
            manager.createNotificationChannel(channel)
        }

        val openIntent = Intent(context, RingActivity::class.java)\n            .putExtra("alarm_id", id)\n            .putExtra("alarm_note", item.note)
        val open = PendingIntent.getActivity(
            context, 1000 + id, openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(context, channelId)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(context)
        }
        val body = item.note.ifBlank { "یادآور فارسی" }
        val notification = builder
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("زمان آلارم است")
            .setContentText(body)
            .setStyle(Notification.BigTextStyle().bigText(body))
            .setContentIntent(open)
            .setFullScreenIntent(open, true)
            .setAutoCancel(true)
            .build()
        manager.notify(id, notification)
    }
}
