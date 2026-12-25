package ir.alarmfarsi

import android.app.Activity
import android.app.AlertDialog
import android.app.DatePickerDialog
import android.os.Bundle
import android.os.CountDownTimer
import android.os.SystemClock
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.Chronometer
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Spinner
import android.widget.TextView
import android.widget.TimePicker
import android.widget.Toast
import java.util.Calendar

class MainActivity : Activity() {
    private lateinit var picker: TimePicker
    private lateinit var note: EditText
    private lateinit var repeat: Spinner
    private lateinit var alarmList: LinearLayout
    private lateinit var watch: Chronometer
    private lateinit var timerLabel: TextView
    private lateinit var selectedDateLabel: TextView
    private var selectedDate: Calendar? = null
    private var watchRunning = false
    private var countdown: CountDownTimer? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildScreen()
        renderAlarms()
    }

    private fun buildScreen() {
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(22, 24, 22, 28)
        }
        content.addView(TextView(this).apply {
            text = "یادآور فارسی"
            textSize = 27f
            gravity = Gravity.CENTER
        }, matchWidth())
        content.addView(TextView(this).apply {
            text = jalaliToday()
            textSize = 16f
            gravity = Gravity.CENTER
        }, matchWidth())

        content.addView(TextView(this).apply {
            text = "تنظیم آلارم جدید"
            textSize = 19f
        }, matchWidth())
        picker = TimePicker(this).apply { setIs24HourView(true) }
        content.addView(picker, matchWidth())

        selectedDateLabel = TextView(this).apply {
            text = "تاریخ انتخاب نشده؛ آلارم برای نزدیک‌ترین نوبت تنظیم می‌شود."
            textSize = 14f
            gravity = Gravity.CENTER
        }
        content.addView(selectedDateLabel, matchWidth())
        content.addView(Button(this).apply {
            text = "انتخاب تاریخ در ماه‌های آینده"
            setOnClickListener { chooseDate() }
        }, matchWidth())
        content.addView(Button(this).apply {
            text = "پاک کردن تاریخ انتخابی"
            setOnClickListener {
                selectedDate = null
                selectedDateLabel.text = "تاریخ انتخاب نشده؛ آلارم برای نزدیک‌ترین نوبت تنظیم می‌شود."
            }
        }, matchWidth())

        note = EditText(this).apply {
            hint = "یادداشت آلارم…"
            minLines = 2
            maxLines = 4
            gravity = Gravity.TOP or Gravity.RIGHT
            textSize = 17f
        }
        content.addView(note, matchWidth())

        repeat = Spinner(this).apply {
            adapter = ArrayAdapter(
                this@MainActivity,
                android.R.layout.simple_spinner_dropdown_item,
                listOf("فقط یک‌بار", "هر روز", "هر هفته")
            )
        }
        content.addView(repeat, matchWidth())

        content.addView(Button(this).apply {
            text = "ثبت آلارم"
            setOnClickListener { addAlarm() }
        }, matchWidth())

        content.addView(sectionTitle("آلارم‌های ثبت‌شده"))
        alarmList = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        content.addView(alarmList, matchWidth())

        content.addView(sectionTitle("کرنومتر"))
        watch = Chronometer(this).apply {
            textSize = 25f
            gravity = Gravity.CENTER
            setBase(SystemClock.elapsedRealtime())
        }
        content.addView(watch, matchWidth())
        val watchButtons = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        watchButtons.addView(Button(this).apply {
            text = "شروع / توقف"
            setOnClickListener {
                if (watchRunning) watch.stop() else watch.start()
                watchRunning = !watchRunning
            }
        }, LinearWeight())
        watchButtons.addView(Button(this).apply {
            text = "صفر کردن"
            setOnClickListener {
                watch.stop()
                watch.base = SystemClock.elapsedRealtime()
                watchRunning = false
            }
        }, LinearWeight())
        content.addView(watchButtons, matchWidth())

        content.addView(sectionTitle("تایمر"))
        timerLabel = TextView(this).apply {
            text = "تایمر آماده است"
            textSize = 18f
            gravity = Gravity.CENTER
        }
        content.addView(timerLabel, matchWidth())
        content.addView(Button(this).apply {
            text = "تنظیم تایمر (دقیقه)"
            setOnClickListener { showTimerDialog() }
        }, matchWidth())

        setContentView(ScrollView(this).apply { addView(content) })
    }

    private fun chooseDate() {
        val initial = selectedDate ?: Calendar.getInstance()
        val dialog = DatePickerDialog(
            this,
            { _, year, month, day ->
                selectedDate = Calendar.getInstance().apply {
                    set(Calendar.YEAR, year)
                    set(Calendar.MONTH, month)
                    set(Calendar.DAY_OF_MONTH, day)
                    set(Calendar.HOUR_OF_DAY, 0)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                val c = selectedDate!!
                val jalali = gregorianToJalali(year, month + 1, day)
                selectedDateLabel.text = "میلادی: %04d/%02d/%02d   |   شمسی: %04d/%02d/%02d".format(
                    year, month + 1, day, jalali[0], jalali[1], jalali[2]
                )
            },
            initial.get(Calendar.YEAR),
            initial.get(Calendar.MONTH),
            initial.get(Calendar.DAY_OF_MONTH)
        )
        dialog.datePicker.minDate = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        dialog.setTitle("انتخاب تاریخ میلادی (معادل شمسی نمایش داده می‌شود)")
        dialog.show()
    }

    private fun addAlarm() {
        val now = Calendar.getInstance()
        val at = (selectedDate?.clone() as? Calendar) ?: Calendar.getInstance()
        at.set(Calendar.HOUR_OF_DAY, picker.hour)
        at.set(Calendar.MINUTE, picker.minute)
        at.set(Calendar.SECOND, 0)
        at.set(Calendar.MILLISECOND, 0)
        if (at.timeInMillis <= now.timeInMillis) {
            if (selectedDate != null) {
                Toast.makeText(this, "تاریخ و ساعت انتخابی باید در آینده باشد.", Toast.LENGTH_LONG).show()
                return
            }
            at.add(Calendar.DAY_OF_YEAR, 1)
        }

        val mode = when (repeat.selectedItemPosition) {
            1 -> "daily"
            2 -> "weekly"
            else -> "once"
        }
        val items = AlarmStore.load(this)
        val id = (items.maxOfOrNull { it.id } ?: 0) + 1
        val item = AlarmItem(id, picker.hour, picker.minute, mode, note.text.toString().trim(), at.timeInMillis)
        items.add(item)
        AlarmStore.save(this, items)
        AlarmStore.schedule(this, item)
        note.setText("")
        selectedDate = null
        selectedDateLabel.text = "تاریخ انتخاب نشده؛ آلارم برای نزدیک‌ترین نوبت تنظیم می‌شود."
        Toast.makeText(this, "آلارم ثبت شد", Toast.LENGTH_SHORT).show()
        renderAlarms()
    }

    private fun renderAlarms() {
        alarmList.removeAllViews()
        val items = AlarmStore.load(this).sortedBy { it.at }
        if (items.isEmpty()) {
            alarmList.addView(TextView(this).apply { text = "هنوز آلارمی ثبت نشده است" })
            return
        }
        items.forEach { item ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(0, 8, 0, 8)
            }
            val label = TextView(this).apply {
                val mode = when (item.repeat) {
                    "daily" -> "روزانه"
                    "weekly" -> "هفتگی"
                    else -> "یک‌باره"
                }
                val date = Calendar.getInstance().apply { timeInMillis = item.at }
                val j = gregorianToJalali(
                    date.get(Calendar.YEAR), date.get(Calendar.MONTH) + 1,
                    date.get(Calendar.DAY_OF_MONTH)
                )
                text = "%02d:%02d · %04d/%02d/%02d شمسی · %s\\n%s".format(
                    item.hour, item.minute, j[0], j[1], j[2], mode, item.note
                )
                textSize = 15f
            }
            row.addView(label, LinearWeight(1f))
            row.addView(Button(this).apply {
                text = "حذف"
                setOnClickListener {
                    AlarmStore.cancel(this@MainActivity, item.id)
                    val current = AlarmStore.load(this@MainActivity)
                    current.removeAll { it.id == item.id }
                    AlarmStore.save(this@MainActivity, current)
                    renderAlarms()
                }
            })
            alarmList.addView(row, matchWidth())
            alarmList.addView(View(this).apply { setBackgroundColor(0x22000000) },
                LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 1))
        }
    }

    private fun showTimerDialog() {
        val input = EditText(this).apply {
            hint = "مثلاً ۱۰"
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
        }
        AlertDialog.Builder(this)
            .setTitle("مدت تایمر به دقیقه")
            .setView(input)
            .setNegativeButton("لغو", null)
            .setPositiveButton("شروع") { _, _ ->
                val minutes = input.text.toString().toLongOrNull() ?: 0L
                if (minutes <= 0L || minutes > 24L * 60L) {
                    Toast.makeText(this, "مدت معتبر وارد کن", Toast.LENGTH_SHORT).show()
                } else {
                    countdown?.cancel()
                    countdown = object : CountDownTimer(minutes * 60_000L, 1000L) {
                        override fun onTick(ms: Long) {
                            timerLabel.text = String.format("%02d:%02d", ms / 60_000, (ms / 1000) % 60)
                        }
                        override fun onFinish() {
                            timerLabel.text = "زمان تایمر تمام شد"
                            Toast.makeText(this@MainActivity, "تایمر تمام شد", Toast.LENGTH_LONG).show()
                        }
                    }.start()
                }
            }.show()
    }

    private fun sectionTitle(value: String) = TextView(this).apply {
        text = value
        textSize = 19f
        setPadding(0, 24, 0, 8)
    }

    private fun matchWidth() = LinearLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
    ).apply { bottomMargin = 10 }

    private fun LinearWeight(weight: Float = 1f) = LinearLayout.LayoutParams(
        0, ViewGroup.LayoutParams.WRAP_CONTENT, weight
    )

    private fun jalaliToday(): String {
        val c = Calendar.getInstance()
        val j = gregorianToJalali(c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1, c.get(Calendar.DAY_OF_MONTH))
        val s = "%04d/%02d/%02d".format(j[0], j[1], j[2])
        return "امروز: " + s.map { if (it in '0'..'9') "۰۱۲۳۴۵۶۷۸۹"[it - '0'] else it }.joinToString("")
    }

    private fun gregorianToJalali(gy0: Int, gm: Int, gd: Int): IntArray {
        var gy = gy0 - 1600
        val gdm = intArrayOf(0,31,59,90,120,151,181,212,243,273,304,334)
        var day = 365 * gy + (gy + 3) / 4 - (gy + 99) / 100 + (gy + 399) / 400
        day += gdm[gm - 1] + gd - 1
        if (gm > 2 && ((gy0 % 4 == 0 && gy0 % 100 != 0) || gy0 % 400 == 0)) day++
        var jday = day - 79
        val cycle = jday / 12053
        jday %= 12053
        var jy = 979 + 33 * cycle + 4 * (jday / 1461)
        jday %= 1461
        if (jday >= 366) {
            jy += (jday - 1) / 365
            jday = (jday - 1) % 365
        }
        val jm: Int
        val jd: Int
        if (jday < 186) {
            jm = 1 + jday / 31
            jd = 1 + jday % 31
        } else {
            jm = 7 + (jday - 186) / 30
            jd = 1 + (jday - 186) % 30
        }
        return intArrayOf(jy, jm, jd)
    }
}
