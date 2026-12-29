package ir.alarmfarsi

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar

data class AlarmItem(
    val id: Int,
    val hour: Int,
    val minute: Int,
    val repeat: String,
    var note: String,
    var at: Long,
    val days: List<Int> = emptyList(),
    val soundUri: String = "",
    val months: List<Int> = (1..12).toList()
)

object AlarmStore {
    private const val PREFS = "alarm_store"
    private const val KEY = "items"

    fun load(context: Context): MutableList<AlarmItem> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY, "[]") ?: "[]"
        val result = mutableListOf<AlarmItem>()
        return try {
            val array = JSONArray(raw)
            for (i in 0 until array.length()) {
                val o = array.getJSONObject(i)
                result.add(AlarmItem(
                    o.getInt("id"), o.getInt("hour"), o.getInt("minute"),
                    o.optString("repeat", "once"), o.optString("note", ""),
                    o.getLong("at"),
                    (o.optJSONArray("days")?.let { a -> (0 until a.length()).map { a.getInt(it) } } ?: emptyList()),
                    o.optString("soundUri", ""),
                    (o.optJSONArray("months")?.let { a -> (0 until a.length()).map { a.getInt(it) } } ?: (1..12).toList())
                ))
            }
            result
        } catch (_: Exception) { mutableListOf() }
    }

    fun save(context: Context, items: List<AlarmItem>) {
        val array = JSONArray()
        items.forEach { item ->
            array.put(JSONObject().apply {
                put("id", item.id); put("hour", item.hour); put("minute", item.minute)
                put("repeat", item.repeat); put("note", item.note); put("at", item.at)
                put("days", JSONArray(item.days)); put("soundUri", item.soundUri); put("months", JSONArray(item.months))
            })
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY, array.toString()).apply()
    }

    fun schedule(context: Context, item: AlarmItem) {
        val intent = Intent(context, AlarmReceiver::class.java).putExtra("alarm_id", item.id)
        val pending = PendingIntent.getBroadcast(
            context, item.id, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val manager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, item.at, pending)
        } else {
            manager.setExact(AlarmManager.RTC_WAKEUP, item.at, pending)
        }
    }

    fun cancel(context: Context, id: Int) {
        val intent = Intent(context, AlarmReceiver::class.java).putExtra("alarm_id", id)
        val pending = PendingIntent.getBroadcast(
            context, id, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val manager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        manager.cancel(pending)
        pending.cancel()
    }

    fun nextOccurrence(item: AlarmItem, from: Long): Long {
        val next = Calendar.getInstance().apply { timeInMillis = item.at }
        when (item.repeat) {
            "weekdays" -> {
                val allowed = item.days.toSet()
                do { next.add(Calendar.DAY_OF_YEAR, 1) } while (next.timeInMillis <= from || next.get(Calendar.DAY_OF_WEEK) !in allowed)
            }
            "monthly" -> {
                val wantedDay = item.days.firstOrNull() ?: next.get(Calendar.DAY_OF_MONTH)
                val allowedMonths = item.months.ifEmpty { (1..12).toList() }.toSet()
                next.add(Calendar.DAY_OF_YEAR, 1)
                next.set(Calendar.DAY_OF_MONTH, 1)
                var attempts = 0
                while ((next.get(Calendar.MONTH) + 1) !in allowedMonths || wantedDay > next.getActualMaximum(Calendar.DAY_OF_MONTH) || next.timeInMillis <= from) {
                    next.add(Calendar.MONTH, 1)
                    next.set(Calendar.DAY_OF_MONTH, 1)
                    attempts++
                    if (attempts > 48) break
                }
                next.set(Calendar.DAY_OF_MONTH, wantedDay)
            }
            else -> {
                do {
                    when (item.repeat) {
                        "daily" -> next.add(Calendar.DAY_OF_YEAR, 1)
                        "weekly" -> next.add(Calendar.DAY_OF_YEAR, 7)
                        "annual" -> next.add(Calendar.YEAR, 1)
                        else -> next.add(Calendar.DAY_OF_YEAR, 1)
                    }
                } while (next.timeInMillis <= from)
            }
        }
        return next.timeInMillis
    }
}
