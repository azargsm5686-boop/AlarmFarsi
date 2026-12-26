package ir.alarmfarsi

import android.content.BroadcastReceiver
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build

class ChequeReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val id = intent?.getIntExtra("reminder_id", -1) ?: -1
        if (id < 0) return
        val entries = ChequeReminderStore.load(context)
        val item = entries.firstOrNull { it.id == id } ?: return
        entries.removeAll { it.id == id }
        ChequeReminderStore.save(context, entries)

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channelId = "cheque_reminders"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(NotificationChannel(channelId, "یادآوری چک‌ها", NotificationManager.IMPORTANCE_HIGH))
        }
        val open = PendingIntent.getActivity(context, 60000 + id, Intent(context, MainActivity::class.java), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) Notification.Builder(context, channelId) else Notification.Builder(context)
        manager.notify(60000 + id, builder.setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("یادآوری سررسید چک").setContentText(item.title).setContentIntent(open).setAutoCancel(true).build())
    }
}
