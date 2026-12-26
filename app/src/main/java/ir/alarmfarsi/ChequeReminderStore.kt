package ir.alarmfarsi

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import org.json.JSONArray
import org.json.JSONObject

data class ChequeReminder(val id: Int, val title: String, val at: Long)

object ChequeReminderStore {
    private const val PREFS = "cheque_reminders"
    private const val KEY = "items"

    fun load(context: Context): MutableList<ChequeReminder> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, "[]") ?: "[]"
        return try {
            val a = JSONArray(raw)
            (0 until a.length()).map { i ->
                val o = a.getJSONObject(i)
                ChequeReminder(o.getInt("id"), o.optString("title", ""), o.getLong("at"))
            }.toMutableList()
        } catch (_: Exception) { mutableListOf() }
    }

    fun save(context: Context, items: List<ChequeReminder>) {
        val a = JSONArray()
        items.forEach { a.put(JSONObject().apply { put("id", it.id); put("title", it.title); put("at", it.at) }) }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, a.toString()).apply()
    }

    fun schedule(context: Context, item: ChequeReminder) {
        val intent = Intent(context, ChequeReminderReceiver::class.java).putExtra("reminder_id", item.id)
        val pi = PendingIntent.getBroadcast(context, 50000 + item.id, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, item.at, pi)
        else am.setExact(AlarmManager.RTC_WAKEUP, item.at, pi)
    }

    fun cancel(context: Context, id: Int) {
        val intent = Intent(context, ChequeReminderReceiver::class.java).putExtra("reminder_id", id)
        val pi = PendingIntent.getBroadcast(context, 50000 + id, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        (context.getSystemService(Context.ALARM_SERVICE) as AlarmManager).cancel(pi)
        pi.cancel()
    }
}
