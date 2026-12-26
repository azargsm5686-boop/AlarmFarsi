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
        val channelId = "alarm_channel_${id}_${item.soundUri.hashCode()}"

        val birthdayParts = item.note.split("#", limit = 3)
        val isBirthday = birthdayParts.size == 3 && birthdayParts[0] == "BIRTHDAY"
        val birthdayAge = if (isBirthday) birthdayParts[1].toIntOrNull() ?: 1 else 0
        val birthdayName = if (isBirthday) birthdayParts[2] else ""
        if (item.repeat == "once") {
            items.removeAll { it.id == id }
            AlarmStore.save(context, items)
        } else {
            if (isBirthday) item.note = "BIRTHDAY#" + (birthdayAge + 1) + "#" + birthdayName
            item.at = AlarmStore.nextOccurrence(item, System.currentTimeMillis())
            AlarmStore.save(context, items)
            AlarmStore.schedule(context, item)
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val sound = if (item.soundUri.isNotBlank()) android.net.Uri.parse(item.soundUri) else RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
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

        val body = if (isBirthday) "تولدت مبارک " + birthdayName + "! ورود به سال " + birthdayAge + " زندگی." else item.note.ifBlank { "یادآور رحیمی" }
        val openIntent = Intent(context, RingActivity::class.java)
            .putExtra("alarm_id", id)
            .putExtra("alarm_note", body)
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
        val notification = builder
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(if (isBirthday) "تولد مبارک" else "زمان آلارم است")
            .setContentText(body)
            .setStyle(Notification.BigTextStyle().bigText(body))
            .setContentIntent(open)
            .setFullScreenIntent(open, true)
            .setAutoCancel(true)
            .build()
        manager.notify(id, notification)
    }
}
