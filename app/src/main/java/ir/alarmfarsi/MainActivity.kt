package ir.alarmfarsi

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import android.os.Bundle
import android.os.CountDownTimer
import android.os.SystemClock
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.CheckBox
import android.widget.Chronometer
import android.widget.EditText
import android.view.inputmethod.InputMethodManager
import android.content.Context
import android.widget.LinearLayout
import android.widget.NumberPicker
import android.widget.ScrollView
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import java.util.Calendar

class MainActivity : Activity() {
    private lateinit var hourInput: EditText
    private lateinit var minuteInput: EditText
    private lateinit var note: EditText
    private lateinit var repeat: Spinner
    private val dayChecks = mutableListOf<CheckBox>()
    private var selectedSoundUri: String = ""
    private lateinit var soundLabel: TextView
    private lateinit var alarmList: LinearLayout
    private lateinit var chequeRemindersList: LinearLayout
    private lateinit var watch: Chronometer
    private lateinit var timerLabel: TextView
    private lateinit var selectedDateLabel: TextView
    private lateinit var chequeHourInput: EditText
    private lateinit var chequeMinuteInput: EditText
    private lateinit var mainScroll: ScrollView
    private lateinit var homePanel: View
    private lateinit var sectionPanels: List<View>
    private lateinit var chequeSection: View
    private lateinit var alarmSection: View
    private lateinit var watchSection: View
    private lateinit var timerSection: View
    private var selectedDate: Calendar? = null
    private var watchRunning = false
    private var countdown: CountDownTimer? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildScreen()
        renderAlarms()
        renderChequeReminders()
    }

    private fun buildScreen() {
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(22, 24, 22, 28)
        }
        content.addView(ArtworkView(this, "alarm"), LinearLayout.LayoutParams(78, 78).apply { gravity = Gravity.CENTER })
        content.addView(TextView(this).apply {
            text = "یادآور فارسی"
            textSize = 25f
            gravity = Gravity.CENTER
        }, matchWidth())
        content.addView(TextView(this).apply {
            text = jalaliToday()
            textSize = 16f
            gravity = Gravity.CENTER
        }, matchWidth())

                val alarmPanel = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        addBackButton(alarmPanel)
alarmPanel.addView(TextView(this).apply {
            text = "تنظیم آلارم جدید"
            textSize = 19f
        }, matchWidth())
        val timeRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER; layoutDirection = View.LAYOUT_DIRECTION_LTR }
        hourInput = EditText(this).apply { hint = "ساعت"; inputType = android.text.InputType.TYPE_CLASS_NUMBER; textSize = 20f; gravity = Gravity.CENTER; setSingleLine(true); setText("08"); textDirection = View.TEXT_DIRECTION_LTR; layoutDirection = View.LAYOUT_DIRECTION_LTR }
        minuteInput = EditText(this).apply { hint = "دقیقه"; inputType = android.text.InputType.TYPE_CLASS_NUMBER; textSize = 20f; gravity = Gravity.CENTER; setSingleLine(true); setText("00"); textDirection = View.TEXT_DIRECTION_LTR; layoutDirection = View.LAYOUT_DIRECTION_LTR }
        timeRow.addView(hourInput, LinearLayout.LayoutParams(0, 48, 1f))
        timeRow.addView(TextView(this).apply { text = ":"; textSize = 24f; gravity = Gravity.CENTER })
        timeRow.addView(minuteInput, LinearLayout.LayoutParams(0, 48, 1f))
        alarmPanel.addView(timeRow, matchWidth())

        selectedDateLabel = TextView(this).apply {
            text = "تاریخ انتخاب نشده؛ آلارم برای نزدیک‌ترین نوبت تنظیم می‌شود."
            textSize = 14f
            gravity = Gravity.CENTER
        }
        alarmPanel.addView(selectedDateLabel, matchWidth())
        alarmPanel.addView(Button(this).apply {
            text = "انتخاب تاریخ در ماه‌های آینده"
            setOnClickListener { chooseJalaliDate() }
        }, matchWidth())
        alarmPanel.addView(Button(this).apply {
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
        alarmPanel.addView(note, matchWidth())

        repeat = Spinner(this).apply {
            adapter = ArrayAdapter(
                this@MainActivity,
                android.R.layout.simple_spinner_dropdown_item,
                listOf("فقط یک‌بار", "روزهای هفته")
            )
        }
        alarmPanel.addView(repeat, matchWidth())
        val daysTitle = TextView(this).apply { text = "روزهای فعال آلارم:"; textSize = 15f; visibility = View.GONE }
        alarmPanel.addView(daysTitle, matchWidth())
        val daysRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER }
        val dayNames = listOf("ش", "ی", "د", "س", "چ", "پ", "ج")
        val dayValues = listOf(Calendar.SATURDAY, Calendar.SUNDAY, Calendar.MONDAY, Calendar.TUESDAY, Calendar.WEDNESDAY, Calendar.THURSDAY, Calendar.FRIDAY)
        dayNames.forEachIndexed { index, name ->
            val cb = CheckBox(this).apply { text = name; isChecked = true; textSize = 12f }
            dayChecks.add(cb)
            daysRow.addView(cb, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        }
        daysRow.visibility = View.GONE
        alarmPanel.addView(daysRow, matchWidth())
        repeat.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) {}
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: View?, position: Int, id: Long) {
                val visible = if (position == 1) View.VISIBLE else View.GONE
                daysTitle.visibility = visible
                daysRow.visibility = visible
            }
        }
        soundLabel = TextView(this).apply { text = "آهنگ: صدای پیش‌فرض گوشی"; textSize = 15f }
        alarmPanel.addView(soundLabel, matchWidth())
        alarmPanel.addView(Button(this).apply {
            text = "انتخاب آهنگ این آلارم"
            setOnClickListener {
                val pick = Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply {
                    putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_ALARM)
                    putExtra(RingtoneManager.EXTRA_RINGTONE_TITLE, "انتخاب صدای آلارم")
                    putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, if (selectedSoundUri.isBlank()) null else Uri.parse(selectedSoundUri))
                    putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, false)
                    putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
                }
                startActivityForResult(pick, 731)
            }
        }, matchWidth())

        alarmPanel.addView(Button(this).apply { text = "ثبت آلارم"; setOnClickListener { addAlarm() } }, matchWidth())
        
        val chequePanel = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        addBackButton(chequePanel)
chequeSection = sectionTitle("یادآوری چک‌ها")
        chequePanel.addView(chequeSection)
        val chequeTitle = EditText(this).apply { hint = "عنوان چک یا توضیح"; textSize = 16f }
        chequePanel.addView(chequeTitle, matchWidth())
        val chequeDateLabel = TextView(this).apply { text = "تاریخ سررسید انتخاب نشده"; textSize = 15f; gravity = Gravity.CENTER }
        chequePanel.addView(chequeDateLabel, matchWidth())
        val chequeTimeRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER; layoutDirection = View.LAYOUT_DIRECTION_LTR }
        chequeHourInput = EditText(this).apply { hint = "ساعت"; inputType = android.text.InputType.TYPE_CLASS_NUMBER; textSize = 20f; gravity = Gravity.CENTER; setSingleLine(true); setText("09") }
        chequeMinuteInput = EditText(this).apply { hint = "دقیقه"; inputType = android.text.InputType.TYPE_CLASS_NUMBER; textSize = 20f; gravity = Gravity.CENTER; setSingleLine(true); setText("00") }
        chequeTimeRow.addView(chequeHourInput, LinearLayout.LayoutParams(0, 48, 1f))
        chequeTimeRow.addView(TextView(this).apply { text = ":"; textSize = 22f; gravity = Gravity.CENTER })
        chequeTimeRow.addView(chequeMinuteInput, LinearLayout.LayoutParams(0, 48, 1f))
        chequePanel.addView(TextView(this).apply { text = "ساعت یادآوری چک"; gravity = Gravity.CENTER; textSize = 14f }, matchWidth())
        chequePanel.addView(chequeTimeRow, matchWidth())
        var chequeDate: Calendar? = null
        chequePanel.addView(Button(this).apply {
            text = "انتخاب تاریخ شمسی چک"
            setOnClickListener { chooseChequeDate { chosen, jalali -> chequeDate = chosen; chequeDateLabel.text = "سررسید: " + jalali + " شمسی" } }
        }, matchWidth())
        chequePanel.addView(Button(this).apply {
            text = "ثبت یادآوری چک"
            setOnClickListener {
                val title = chequeTitle.text.toString().trim()
                val date = chequeDate
                if (title.isBlank() || date == null) Toast.makeText(this@MainActivity, "عنوان و تاریخ چک را وارد کن.", Toast.LENGTH_SHORT).show()
                else {
                    val ch = chequeHourInput.text.toString().toIntOrNull()
                    val cm = chequeMinuteInput.text.toString().toIntOrNull()
                    if (ch == null || ch !in 0..23 || cm == null || cm !in 0..59) { Toast.makeText(this@MainActivity, "ساعت یادآوری معتبر نیست.", Toast.LENGTH_SHORT).show(); return@setOnClickListener }
                    val due = (date.clone() as Calendar).apply { set(Calendar.HOUR_OF_DAY, ch); set(Calendar.MINUTE, cm); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0) }
                    if (due.timeInMillis <= System.currentTimeMillis()) { Toast.makeText(this@MainActivity, "زمان یادآوری باید در آینده باشد.", Toast.LENGTH_SHORT).show(); return@setOnClickListener }
                    val entries = ChequeReminderStore.load(this@MainActivity)
                    val id = (entries.maxOfOrNull { it.id } ?: 0) + 1
                    val reminder = ChequeReminder(id, title, due.timeInMillis)
                    entries.add(reminder); ChequeReminderStore.save(this@MainActivity, entries); ChequeReminderStore.schedule(this@MainActivity, reminder)
                    chequeTitle.setText(""); chequeDate = null; chequeDateLabel.text = "تاریخ سررسید انتخاب نشده"; renderChequeReminders()
                }
            }
        }, matchWidth())
        chequeRemindersList = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        chequePanel.addView(chequeRemindersList, matchWidth())

        
        val alarmsPanel = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        addBackButton(alarmsPanel)
alarmSection = sectionTitle("آلارم‌های ثبت‌شده")
        alarmsPanel.addView(alarmSection)
        alarmList = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        alarmsPanel.addView(alarmList, matchWidth())

        
        val watchPanel = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        addBackButton(watchPanel)
watchSection = sectionTitle("کرنومتر")
        watchPanel.addView(watchSection)
        watch = Chronometer(this).apply {
            textSize = 25f
            gravity = Gravity.CENTER
            setBase(SystemClock.elapsedRealtime())
        }
        watchPanel.addView(watch, matchWidth())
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
        watchPanel.addView(watchButtons, matchWidth())

        
        val timerPanel = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        addBackButton(timerPanel)
timerSection = sectionTitle("تایمر")
        timerPanel.addView(timerSection)
        timerLabel = TextView(this).apply {
            text = "تایمر آماده است"
            textSize = 18f
            gravity = Gravity.CENTER
        }
        timerPanel.addView(timerLabel, matchWidth())
        val timerButtons = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        timerButtons.addView(Button(this).apply { text = "تنظیم تایمر (دقیقه)"; setOnClickListener { showTimerDialog() } }, LinearWeight())
        timerButtons.addView(Button(this).apply { text = "صفر کردن تایمر"; setOnClickListener { countdown?.cancel(); countdown = null; timerLabel.text = "تایمر آماده است" } }, LinearWeight())
        timerPanel.addView(timerButtons, matchWidth())
        
        val aboutPanel = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        addBackButton(aboutPanel)
aboutPanel.addView(sectionTitle("دربارهٔ برنامه"))
        aboutPanel.addView(TextView(this).apply {
            text = "سازنده: فروشگاه موبایل رحیمی تبریز\nwww.tabvar.blogfa.com"
            textSize = 15f; gravity = Gravity.CENTER
            setOnClickListener { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.tabvar.blogfa.com"))) }
        }, matchWidth())

        
val dashboard = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(0, 10, 0, 18) }
        dashboard.addView(TextView(this).apply { text = "دسترسی سریع"; textSize = 18f; gravity = Gravity.CENTER; setPadding(0, 8, 0, 10) }, matchWidth())
        val firstRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER }
        firstRow.addView(homeCard("آلارم", "alarm") { showSection(alarmPanel) }, LinearWeight())
        firstRow.addView(homeCard("یادآوری چک", "cheque") { showSection(chequePanel) }, LinearWeight())
        dashboard.addView(firstRow, matchWidth())
        val secondRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER }
        secondRow.addView(homeCard("کرنومتر", "stopwatch") { showSection(watchPanel) }, LinearWeight())
        secondRow.addView(homeCard("تایمر", "timer") { showSection(timerPanel) }, LinearWeight())
        dashboard.addView(secondRow, matchWidth())
        homePanel = dashboard
        content.addView(dashboard, matchWidth())
        alarmPanel.addView(alarmsPanel, matchWidth())
        sectionPanels = listOf(alarmPanel, chequePanel, watchPanel, timerPanel, aboutPanel)
        sectionPanels.forEach { content.addView(it, matchWidth()); it.visibility = View.GONE }
        mainScroll = ScrollView(this).apply { isFillViewport = true; addView(content) }
        setContentView(mainScroll)
    }

    private fun chooseJalaliDate() {
        val today = Calendar.getInstance()
        val jToday = gregorianToJalali(
            today.get(Calendar.YEAR), today.get(Calendar.MONTH) + 1,
            today.get(Calendar.DAY_OF_MONTH)
        )
        val initial = selectedDate?.let {
            gregorianToJalali(it.get(Calendar.YEAR), it.get(Calendar.MONTH) + 1, it.get(Calendar.DAY_OF_MONTH))
        } ?: jToday

        val holder = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(8, 12, 8, 8)
        }
        val year = NumberPicker(this).apply {
            minValue = jToday[0]
            maxValue = jToday[0] + 30
            value = initial[0].coerceIn(minValue, maxValue)
            wrapSelectorWheel = false
        }
        val month = NumberPicker(this).apply {
            minValue = 1
            maxValue = 12
            value = initial[1].coerceIn(1, 12)
            displayedValues = arrayOf(
                "فروردین", "اردیبهشت", "خرداد", "تیر", "مرداد", "شهریور",
                "مهر", "آبان", "آذر", "دی", "بهمن", "اسفند"
            )
            wrapSelectorWheel = false
        }
        val day = NumberPicker(this).apply {
            minValue = 1
            maxValue = if (month.value <= 6) 31 else 30
            value = initial[2].coerceIn(1, maxValue)
            wrapSelectorWheel = false
        }
        month.setOnValueChangedListener { _, _, value ->
            day.maxValue = if (value <= 6) 31 else 30
            if (day.value > day.maxValue) day.value = day.maxValue
        }
        holder.addView(day, LinearLayout.LayoutParams(80, ViewGroup.LayoutParams.WRAP_CONTENT))
        holder.addView(month, LinearLayout.LayoutParams(120, ViewGroup.LayoutParams.WRAP_CONTENT))
        holder.addView(year, LinearLayout.LayoutParams(100, ViewGroup.LayoutParams.WRAP_CONTENT))

        AlertDialog.Builder(this)
            .setTitle("انتخاب تاریخ شمسی")
            .setView(holder)
            .setNegativeButton("لغو", null)
            .setPositiveButton("تأیید") { _, _ ->
                val g = jalaliToGregorian(year.value, month.value, day.value)
                val roundTrip = gregorianToJalali(g[0], g[1], g[2])
                if (!roundTrip.contentEquals(intArrayOf(year.value, month.value, day.value))) {
                    Toast.makeText(this, "این روز در تقویم شمسی معتبر نیست.", Toast.LENGTH_LONG).show()
                    return@setPositiveButton
                }
                val chosen = Calendar.getInstance().apply {
                    set(g[0], g[1] - 1, g[2], 0, 0, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                val startToday = Calendar.getInstance().apply {
                    set(Calendar.HOUR_OF_DAY, 0)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                if (chosen.before(startToday)) {
                    Toast.makeText(this, "تاریخ گذشته قابل انتخاب نیست.", Toast.LENGTH_LONG).show()
                    return@setPositiveButton
                }
                selectedDate = chosen
                selectedDateLabel.text = "تاریخ انتخابی: %04d/%02d/%02d شمسی  ·  %04d/%02d/%02d میلادی".format(
                    year.value, month.value, day.value, g[0], g[1], g[2]
                )
            }
            .show()
    }

    @Deprecated("Legacy ringtone picker result")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == 731 && resultCode == Activity.RESULT_OK) {
            val uri = data?.getParcelableExtra<Uri>(RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
            selectedSoundUri = uri?.toString().orEmpty()
            soundLabel.text = if (selectedSoundUri.isBlank()) "آهنگ: صدای پیش‌فرض گوشی" else "آهنگ اختصاصی انتخاب شد"
        }
    }

    private fun addAlarm() {
        val now = Calendar.getInstance()
        val at = (selectedDate?.clone() as? Calendar) ?: Calendar.getInstance()
        val hour = hourInput.text.toString().toIntOrNull()
        val minute = minuteInput.text.toString().toIntOrNull()
        if (hour == null || hour !in 0..23 || minute == null || minute !in 0..59) {
            Toast.makeText(this, "ساعت یا دقیقه معتبر نیست.", Toast.LENGTH_SHORT).show()
            return
        }
        at.set(Calendar.HOUR_OF_DAY, hour)
        at.set(Calendar.MINUTE, minute)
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
            1 -> "weekdays"
            else -> "once"
        }
        val dayValues = listOf(Calendar.SATURDAY, Calendar.SUNDAY, Calendar.MONDAY, Calendar.TUESDAY, Calendar.WEDNESDAY, Calendar.THURSDAY, Calendar.FRIDAY)
        val chosenDays = if (mode == "weekdays") dayChecks.mapIndexedNotNull { index, cb -> if (cb.isChecked) dayValues[index] else null } else emptyList()
        if (mode == "weekdays" && chosenDays.isEmpty()) {
            Toast.makeText(this, "حداقل یک روز هفته را انتخاب کن.", Toast.LENGTH_LONG).show()
            return
        }
        val items = AlarmStore.load(this)
        val id = (items.maxOfOrNull { it.id } ?: 0) + 1
        val item = AlarmItem(id, hour, minute, mode, note.text.toString().trim(), at.timeInMillis, chosenDays, selectedSoundUri)
        items.add(item)
        AlarmStore.save(this, items)
        AlarmStore.schedule(this, item)
        note.setText("")
        selectedSoundUri = ""
        soundLabel.text = "آهنگ: صدای پیش‌فرض گوشی"
        dayChecks.forEach { it.isChecked = true }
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
                    "weekdays" -> "روزهای انتخابی: " + item.days.map { d -> listOf("","یکشنبه","دوشنبه","سه‌شنبه","چهارشنبه","پنجشنبه","جمعه","شنبه")[d] }.joinToString("، ")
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


    private fun chooseChequeDate(onChosen: (Calendar, String) -> Unit) {
        val today = Calendar.getInstance()
        val jt = gregorianToJalali(today.get(Calendar.YEAR), today.get(Calendar.MONTH) + 1, today.get(Calendar.DAY_OF_MONTH))
        val holder = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER }
        val year = NumberPicker(this).apply { minValue = jt[0]; maxValue = jt[0] + 30; value = jt[0]; wrapSelectorWheel = false }
        val month = NumberPicker(this).apply { minValue = 1; maxValue = 12; value = jt[1]; wrapSelectorWheel = false; displayedValues = arrayOf("فروردین","اردیبهشت","خرداد","تیر","مرداد","شهریور","مهر","آبان","آذر","دی","بهمن","اسفند") }
        val day = NumberPicker(this).apply { minValue = 1; maxValue = if (month.value <= 6) 31 else 30; value = jt[2]; wrapSelectorWheel = false }
        month.setOnValueChangedListener { _, _, v -> day.maxValue = if (v <= 6) 31 else 30; if (day.value > day.maxValue) day.value = day.maxValue }
        holder.addView(day, LinearLayout.LayoutParams(80, ViewGroup.LayoutParams.WRAP_CONTENT))
        holder.addView(month, LinearLayout.LayoutParams(120, ViewGroup.LayoutParams.WRAP_CONTENT))
        holder.addView(year, LinearLayout.LayoutParams(100, ViewGroup.LayoutParams.WRAP_CONTENT))
        AlertDialog.Builder(this).setTitle("تاریخ شمسی سررسید").setView(holder).setNegativeButton("لغو", null)
            .setPositiveButton("تأیید") { _, _ ->
                val g = jalaliToGregorian(year.value, month.value, day.value)
                val back = gregorianToJalali(g[0], g[1], g[2])
                if (!back.contentEquals(intArrayOf(year.value, month.value, day.value))) Toast.makeText(this, "تاریخ شمسی معتبر نیست.", Toast.LENGTH_SHORT).show()
                else {
                    val c = Calendar.getInstance().apply { set(g[0], g[1]-1, g[2], 0, 0, 0); set(Calendar.MILLISECOND, 0) }
                    val midnight = Calendar.getInstance().apply { set(Calendar.HOUR_OF_DAY,0); set(Calendar.MINUTE,0); set(Calendar.SECOND,0); set(Calendar.MILLISECOND,0) }
                    if (c.before(midnight)) Toast.makeText(this, "تاریخ گذشته قابل انتخاب نیست.", Toast.LENGTH_SHORT).show()
                    else onChosen(c, "%04d/%02d/%02d".format(year.value, month.value, day.value))
                }
            }.show()
    }

    private fun renderChequeReminders() {
        if (!::chequeRemindersList.isInitialized) return
        chequeRemindersList.removeAllViews()
        val entries = ChequeReminderStore.load(this).sortedBy { it.at }
        entries.forEach { reminder ->
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
            val c = Calendar.getInstance().apply { timeInMillis = reminder.at }
            val j = gregorianToJalali(c.get(Calendar.YEAR), c.get(Calendar.MONTH)+1, c.get(Calendar.DAY_OF_MONTH))
            val dateText = "%04d/%02d/%02d".format(j[0],j[1],j[2])
            row.addView(TextView(this).apply { text = reminder.title + " · سررسید " + dateText + " · " + "%02d:%02d".format(c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE)); textSize = 15f }, LinearWeight(1f))
            row.addView(Button(this).apply {
                text = "حذف"
                setOnClickListener {
                    ChequeReminderStore.cancel(this@MainActivity, reminder.id)
                    val all = ChequeReminderStore.load(this@MainActivity)
                    all.removeAll { it.id == reminder.id }; ChequeReminderStore.save(this@MainActivity, all); renderChequeReminders()
                }
            })
            chequeRemindersList.addView(row, matchWidth())
        }
        if (entries.isEmpty()) chequeRemindersList.addView(TextView(this).apply { text = "یادآوری چکی ثبت نشده است" })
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

    private fun addBackButton(panel: LinearLayout) {
        panel.addView(Button(this).apply { text = "بازگشت به صفحهٔ اصلی"; setOnClickListener { showHome() } }, matchWidth())
    }

    private fun showHome() {
        sectionPanels.forEach { it.visibility = View.GONE }
        homePanel.visibility = View.VISIBLE
        mainScroll.post { mainScroll.scrollTo(0, 0) }
    }

    private fun showSection(panel: View) {
        homePanel.visibility = View.GONE
        sectionPanels.forEach { it.visibility = if (it === panel) View.VISIBLE else View.GONE }
        mainScroll.post { mainScroll.scrollTo(0, 0) }
    }

    private fun homeCard(label: String, kind: String, action: () -> Unit): View {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(8, 12, 8, 12)
            background = android.graphics.drawable.GradientDrawable().apply {
                cornerRadius = 24f
                setColor(0xFFE5F2F7.toInt())
                setStroke(2, 0xFF91BDCC.toInt())
            }
            elevation = 4f
            setOnClickListener { action() }
        }
        card.addView(ArtworkView(this, kind), LinearLayout.LayoutParams(72, 72))
        card.addView(TextView(this).apply { text = label; textSize = 17f; gravity = Gravity.CENTER; setTextColor(0xFF17324D.toInt()); setPadding(0, 8, 0, 0) }, matchWidth())
        return card.also { it.layoutParams = LinearLayout.LayoutParams(0, 140, 1f).apply { setMargins(6, 6, 6, 6) } }
    }

    private class ArtworkView(context: Context, private val kind: String) : View(context) {
        private val p = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
        override fun onDraw(c: android.graphics.Canvas) {
            super.onDraw(c)
            val sc = minOf(width, height) / 100f
            c.save(); c.translate(width / 2f, height / 2f); c.scale(sc, sc)
            p.style = android.graphics.Paint.Style.FILL; p.color = 0xFFEAF6F8.toInt(); c.drawCircle(0f, 0f, 45f, p)
            p.style = android.graphics.Paint.Style.STROKE; p.strokeWidth = 5f; p.strokeCap = android.graphics.Paint.Cap.ROUND; p.color = 0xFF244B63.toInt()
            when (kind) {
                "alarm" -> { c.drawCircle(0f, 0f, 29f, p); c.drawLine(0f, 0f, 0f, -18f, p); c.drawLine(0f, 0f, 17f, 8f, p); c.drawLine(-20f, -34f, -29f, -41f, p); c.drawLine(20f, -34f, 29f, -41f, p) }
                "cheque" -> { c.drawRoundRect(-27f, -36f, 27f, 36f, 7f, 7f, p); c.drawLine(-15f, -17f, 15f, -17f, p); c.drawLine(-15f, -3f, 15f, -3f, p); c.drawLine(-15f, 11f, 4f, 11f, p); p.color = 0xFF28A6A1.toInt(); c.drawCircle(17f, 23f, 12f, p) }
                "stopwatch" -> { c.drawCircle(0f, 5f, 33f, p); c.drawLine(0f, -28f, 0f, -41f, p); c.drawLine(0f, 5f, 0f, -16f, p); c.drawLine(0f, 5f, 18f, 15f, p) }
                else -> { c.drawCircle(0f, 3f, 33f, p); c.drawArc(-23f, -20f, 23f, 26f, -90f, 235f, false, p); c.drawLine(0f, -30f, 0f, -40f, p) }
            }
            c.restore()
        }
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
    private fun jalaliToGregorian(jy0: Int, jm: Int, jd: Int): IntArray {
        val jy = jy0 + 1595
        var days = -355668L + 365L * jy + (jy / 33) * 8L + ((jy % 33 + 3) / 4)
        days += jd
        days += if (jm <= 6) (jm - 1) * 31L else (jm - 7) * 30L + 186L

        var gy = 400L * (days / 146097L)
        days %= 146097L
        if (days > 36524L) {
            gy += 100L * ((days - 1L) / 36524L)
            days = (days - 1L) % 36524L
            if (days >= 365L) days++
        }
        gy += 4L * (days / 1461L)
        days %= 1461L
        if (days > 365L) {
            gy += (days - 1L) / 365L
            days = (days - 1L) % 365L
        }
        var gd = days.toInt() + 1
        val leap = (gy % 4L == 0L && gy % 100L != 0L) || gy % 400L == 0L
        val monthDays = intArrayOf(31, if (leap) 29 else 28, 31, 30, 31, 30, 31, 31, 30, 31, 30, 31)
        var gm = 1
        while (gm <= 12 && gd > monthDays[gm - 1]) {
            gd -= monthDays[gm - 1]
            gm++
        }
        return intArrayOf(gy.toInt(), gm, gd)
    }

}
