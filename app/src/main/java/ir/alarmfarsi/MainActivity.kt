package ir.alarmfarsi

import android.app.Activity
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.TimePicker
import android.widget.Toast
import java.util.Calendar

class MainActivity : Activity() {
    private lateinit var picker: TimePicker
    private lateinit var note: EditText

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(24, 28, 24, 24)
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        }
        root.addView(TextView(this).apply {
            text = "یادآور فارسی"
            textSize = 26f
            gravity = Gravity.CENTER
        }, matchWidth())
        root.addView(TextView(this).apply {
            text = "زمان آلارم را انتخاب کن"
            textSize = 18f
            gravity = Gravity.CENTER
        }, matchWidth())

        picker = TimePicker(this).apply { setIs24HourView(true) }
        root.addView(picker, matchWidth())

        note = EditText(this).apply {
            hint = "یادداشت آلارم را بنویس…"
            minLines = 3
            maxLines = 5
            gravity = Gravity.TOP or Gravity.RIGHT
            textSize = 17f
        }
        root.addView(note, matchWidth())

        root.addView(Button(this).apply {
            text = "ثبت آلارم"
            setOnClickListener { saveAlarm() }
        }, matchWidth())

        root.addView(TextView(this).apply {
            text = "نسخهٔ اولیه؛ آلارم یک‌باره و بدون لرزش"
            textSize = 13f
            gravity = Gravity.CENTER
        }, matchWidth())
        setContentView(root)
    }

    private fun matchWidth(): LinearLayout.LayoutParams =
        LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { bottomMargin = 14 }

    private fun saveAlarm() {
        val now = Calendar.getInstance()
        val at = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, picker.hour)
            set(Calendar.MINUTE, picker.minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= now.timeInMillis) add(Calendar.DAY_OF_YEAR, 1)
        }
        val text = note.text.toString().trim()
        getSharedPreferences("alarm", Context.MODE_PRIVATE).edit()
            .putLong("at", at.timeInMillis)
            .putString("note", text)
            .apply()

        val intent = Intent(this, AlarmReceiver::class.java)
        val pending = PendingIntent.getBroadcast(
            this, 100, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val manager = getSystemService(ALARM_SERVICE) as AlarmManager
        manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at.timeInMillis, pending)
        Toast.makeText(this, "آلارم ثبت شد", Toast.LENGTH_LONG).show()
    }
}
