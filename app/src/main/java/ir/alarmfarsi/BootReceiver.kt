package ir.alarmfarsi

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != Intent.ACTION_BOOT_COMPLETED) return
        val items = AlarmStore.load(context)
        val now = System.currentTimeMillis()
        val iterator = items.iterator()
        while (iterator.hasNext()) {
            val item = iterator.next()
            if (item.at <= now) {
                if (item.repeat == "once") {
                    iterator.remove()
                } else {
                    item.at = AlarmStore.nextOccurrence(item, now)
                }
            }
            AlarmStore.schedule(context, item)
        }
        AlarmStore.save(context, items)
        val reminders = ChequeReminderStore.load(context)
        val reminderIterator = reminders.iterator()
        while (reminderIterator.hasNext()) {
            val reminder = reminderIterator.next()
            if (reminder.at <= now) reminderIterator.remove()
            else ChequeReminderStore.schedule(context, reminder)
        }
        ChequeReminderStore.save(context, reminders)
        CompanionTripStore.friends(context).forEach { e -> CompanionTripStore.schedule(context, "friend", e.id, CompanionTripStore.reminderTime(e.nextMeeting, 1)) }
        CompanionTripStore.trips(context).forEach { e -> CompanionTripStore.schedule(context, "trip", e.id, CompanionTripStore.tripReminderTime(e.date, e.hour, e.minute)) }
    }
}
