package ir.alarmfarsi

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import android.os.Bundle
import android.os.CountDownTimer
import android.os.SystemClock
import android.os.Handler
import android.os.Looper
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
import android.widget.HorizontalScrollView
import android.widget.NumberPicker
import android.widget.ScrollView
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import java.util.Calendar
import java.io.File
import java.text.SimpleDateFormat
import java.util.Locale
import org.json.JSONArray
import org.json.JSONObject

class MainActivity : Activity() {
    private lateinit var hourInput: EditText
    private lateinit var minuteInput: EditText
    private lateinit var note: EditText
    private lateinit var repeat: Spinner
    private lateinit var monthDayInput: EditText
    private val monthChecks = mutableListOf<CheckBox>()
    private val dayChecks = mutableListOf<CheckBox>()
    private var selectedSoundUri: String = ""
    private var recordBlink: android.animation.ObjectAnimator? = null
    private lateinit var soundLabel: TextView
    private lateinit var alarmList: LinearLayout
    private lateinit var chequeRemindersList: LinearLayout
    private lateinit var watch: TextView
    private lateinit var lapList: LinearLayout
    private val lapTimes = mutableListOf<Long>()
    private var watchElapsed = 0L
    private var watchStartedAt = 0L
    private val watchHandler = Handler(Looper.getMainLooper())
    private val watchTicker = object : Runnable { override fun run() { if (watchRunning) { updateWatchDisplay(); watchHandler.postDelayed(this, 100L) } } }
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
    private lateinit var birthdayPanel: LinearLayout
    private lateinit var sportPanel: LinearLayout
    private var sportDay = 1
    private var birthdaySoundUri = ""
    private lateinit var timerContainer: LinearLayout
    private data class MultiTimer(var id:Int,var name:String,var remaining:Long,var endAt:Long=0L,var running:Boolean=false,var duration:Long=0L)
    private val multiTimers = mutableListOf<MultiTimer>()
    private val timerValueViews = mutableMapOf<Int, TextView>()
    private val timerUiHandler = Handler(Looper.getMainLooper())
    private val timerUiTick = object:Runnable { override fun run(){ refreshMultiTimers(); timerUiHandler.postDelayed(this,500L) } }
    private lateinit var birthdaySoundLabel: TextView
    private lateinit var friendsPanel: LinearLayout
    private lateinit var tripsPanel: LinearLayout
    private lateinit var calculatorPanel: LinearLayout
    private lateinit var financePanel: LinearLayout
    private var voiceRecorder: android.media.MediaRecorder? = null
    private var activeRecordButton: Button? = null
    private var activeRecordSection: String = ""
    private var alarmVoicePlayButton: View? = null
    private var alarmVoiceDeleteButton: View? = null
    private var birthdayPlaybackButton: Button? = null
    private var chequeVoiceRowView: View? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ensureAppFolders()
        loadMultiTimers()
        buildScreen()
        applySavedSettings()
        timerUiHandler.post(timerUiTick)
        renderAlarms()
        renderChequeReminders()
    }

    private fun buildScreen() {
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(22, 24, 22, 28)
        }


                val alarmPanel = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
alarmPanel.addView(TextView(this).apply {
            text = "تنظیم آلارم جدید"
            textSize = 19f
        }, matchWidth())
        val timeRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER; layoutDirection = View.LAYOUT_DIRECTION_LTR }
        hourInput = visibleTimeField("ساعت", "08")
        minuteInput = visibleTimeField("دقیقه", "00")
        timeRow.addView(hourInput, LinearLayout.LayoutParams(82, 58))
        timeRow.addView(TextView(this).apply { text = ":"; textSize = 28f; gravity = Gravity.CENTER; setTextColor(0xFF102A43.toInt()) }, LinearLayout.LayoutParams(34, 58))
        timeRow.addView(minuteInput, LinearLayout.LayoutParams(82, 58))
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
        val noteBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val noteFrame = android.widget.FrameLayout(this)
        note.setPadding(12, 12, 68, 12)
        noteFrame.addView(note, android.widget.FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        val alarmRecordCircle = Button(this).apply {
            text = "●"; textSize = 24f; gravity = Gravity.CENTER; contentDescription = "ضبط صدای یادداشت آلارم"
            setTextColor(0xFFFFFFFF.toInt())
            background = android.graphics.drawable.GradientDrawable().apply { shape = android.graphics.drawable.GradientDrawable.OVAL; setColor(0xFFD32F2F.toInt()); setStroke(2,0xFF9B1C1C.toInt()) }
            setOnClickListener { toggleVoiceRecording("آلارم", this) }
        }
        noteFrame.addView(alarmRecordCircle, android.widget.FrameLayout.LayoutParams(52,52,Gravity.TOP or Gravity.END).apply { setMargins(0,6,6,0) })
        noteBox.addView(noteFrame, matchWidth())
        val alarmVoiceRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.RIGHT or Gravity.CENTER_VERTICAL; visibility = View.GONE }
        val alarmVoicePlay = recorderCircle("sound") {
            val p=settingsPrefs().getString("recorded_آلارم","") ?: ""
            if(File(p).exists()) try { android.media.MediaPlayer().apply { setDataSource(p); setOnPreparedListener { it.start() }; setOnCompletionListener { it.release() }; prepareAsync() } }
            catch(_:Exception) { Toast.makeText(this@MainActivity,"پخش صدا ممکن نیست.",Toast.LENGTH_SHORT).show() }
        }
        val alarmVoiceDelete = recorderCircle("trash") {
            val path=settingsPrefs().getString("recorded_آلارم","") ?: ""
            if(path.isNotBlank()) File(path).delete()
            settingsPrefs().edit().remove("recorded_آلارم").apply()
            selectedSoundUri=""; soundLabel.text="آهنگ: صدای پیش‌فرض گوشی"
            alarmVoiceRow.visibility=View.GONE
            Toast.makeText(this@MainActivity,"صدای ضبط‌شده حذف شد.",Toast.LENGTH_SHORT).show()
        }
        alarmVoicePlayButton = alarmVoicePlay
        alarmVoiceDeleteButton = alarmVoiceDelete
        alarmVoiceRow.addView(alarmVoicePlay, LinearLayout.LayoutParams(52, 52).apply { setMargins(4,4,4,4) })
        alarmVoiceRow.addView(alarmVoiceDelete, LinearLayout.LayoutParams(52, 52).apply { setMargins(4,4,4,4) })
        val existingAlarmVoice=settingsPrefs().getString("recorded_آلارم","") ?: ""
        if(existingAlarmVoice.isNotBlank() && File(existingAlarmVoice).exists()) alarmVoiceRow.visibility=View.VISIBLE
        noteBox.addView(alarmVoiceRow, matchWidth())
        alarmPanel.addView(noteBox, matchWidth())

        repeat = Spinner(this).apply {
            adapter = ArrayAdapter(
                this@MainActivity,
                android.R.layout.simple_spinner_dropdown_item,
                listOf("فقط یک‌بار", "روزهای هفته", "روز مشخص ماه")
            )
        }
        alarmPanel.addView(repeat, matchWidth())
        val daysTitle = TextView(this).apply { text = "روزهای فعال آلارم:"; textSize = 15f; visibility = View.GONE }
        alarmPanel.addView(daysTitle, matchWidth())
        val daysRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER }
        repeat(7) { index ->
            val cb = CheckBox(this).apply { text = (index + 1).toString(); isChecked = true; textSize = 13f; gravity = Gravity.CENTER; buttonDrawable = null; background = squareToggleBackground(true) }
            cb.setOnCheckedChangeListener { button, checked -> button.background = squareToggleBackground(checked) }
            dayChecks.add(cb)
            daysRow.addView(cb, LinearLayout.LayoutParams(38, 38).apply { setMargins(2, 3, 2, 3) })
        }
        daysRow.visibility = View.GONE
        alarmPanel.addView(daysRow, matchWidth())
        val monthDayTitle = TextView(this).apply { text = "روز ماه برای تکرار:"; textSize = 15f; visibility = View.GONE }
        val monthlyRow = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER }
        monthDayInput = visibleTimeField("روز", "1").apply { filters = arrayOf(android.text.InputFilter.LengthFilter(2)); textSize = 22f }
        monthlyRow.addView(monthDayInput, LinearLayout.LayoutParams(58, 58))
        val monthGrid = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER }
        repeat(2) { rowIndex ->
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER }
            repeat(6) { col ->
                val month = rowIndex * 6 + col + 1
                val cb = CheckBox(this).apply { text = month.toString(); isChecked = true; textSize = 13f; gravity = Gravity.CENTER; buttonDrawable = null; background = squareToggleBackground(true) }
                cb.setOnCheckedChangeListener { button, checked -> button.background = squareToggleBackground(checked) }
                monthChecks.add(cb)
                row.addView(cb, LinearLayout.LayoutParams(38, 38).apply { setMargins(2, 3, 2, 3) })
            }
            monthGrid.addView(row)
        }
        monthlyRow.addView(monthGrid)
        monthlyRow.visibility = View.GONE
        alarmPanel.addView(monthDayTitle, matchWidth())
        alarmPanel.addView(monthlyRow, matchWidth())
        repeat.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) {}
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: View?, position: Int, id: Long) {
                val visible = if (position == 1) View.VISIBLE else View.GONE
                daysTitle.visibility = visible
                daysRow.visibility = visible
                monthDayTitle.visibility = if (position == 2) View.VISIBLE else View.GONE
                monthlyRow.visibility = if (position == 2) View.VISIBLE else View.GONE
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
        chequeSection = sectionTitle("یادآوری چک‌ها")
        chequePanel.addView(chequeSection)
        val chequeBank = EditText(this).apply { hint = "نام بانک"; textSize = 16f }
        chequePanel.addView(chequeBank, matchWidth())
        val savedBanksRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.RIGHT or Gravity.CENTER_VERTICAL; layoutDirection = View.LAYOUT_DIRECTION_RTL }
        fun refreshSavedBanks() {
            savedBanksRow.removeAllViews()
            val banks = try { JSONArray(settingsPrefs().getString("chequeBanks", "[]")) } catch (_: Exception) { JSONArray() }
            for (i in 0 until banks.length()) {
                val bankName = banks.optString(i).trim()
                if (bankName.isNotBlank()) savedBanksRow.addView(TextView(this).apply {
                    text = bankName; textSize = 13f; gravity = Gravity.CENTER; setPadding(12, 8, 12, 8); setTextColor(0xFF17324D.toInt())
                    background = android.graphics.drawable.GradientDrawable().apply { setColor(0xFFEAF2F7.toInt()); cornerRadius = 9f; setStroke(1, 0xFF8DAFC2.toInt()) }
                    setOnClickListener { chequeBank.setText(bankName); chequeBank.setSelection(chequeBank.text.length) }
                }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { setMargins(3, 4, 3, 4) })
            }
        }
        refreshSavedBanks()
        chequePanel.addView(savedBanksRow, matchWidth())

        val chequeTitle = EditText(this).apply { hint = "توضیحات چک"; textSize = 16f; minLines = 2; maxLines = 4; gravity = Gravity.TOP or Gravity.RIGHT }
        val chequeNoteFrame = android.widget.FrameLayout(this).apply {
            background = android.graphics.drawable.GradientDrawable().apply { setColor(android.graphics.Color.WHITE); cornerRadius = 10f; setStroke(1, 0xFFB7C9D4.toInt()) }
        }
        chequeTitle.setPadding(12, 12, 68, 12)
        chequeNoteFrame.addView(chequeTitle, android.widget.FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        val chequeRecordButton = Button(this).apply {
            text = "●"; textSize = 24f; gravity = Gravity.CENTER; contentDescription = "ضبط صدای یادآوری چک"
            setTextColor(0xFFFFFFFF.toInt())
            background = android.graphics.drawable.GradientDrawable().apply { shape = android.graphics.drawable.GradientDrawable.OVAL; setColor(0xFFD32F2F.toInt()); setStroke(2, 0xFF9B1C1C.toInt()) }
            setOnClickListener { toggleVoiceRecording("یادآوری چک", this) }
        }
        chequeNoteFrame.addView(chequeRecordButton, android.widget.FrameLayout.LayoutParams(52, 52, Gravity.TOP or Gravity.END).apply { setMargins(0, 6, 6, 0) })
        chequePanel.addView(chequeNoteFrame, matchWidth())

        val chequeVoiceRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.RIGHT or Gravity.CENTER_VERTICAL; visibility = View.GONE }
        chequeVoiceRow.addView(recorderCircle("sound") {
            val p = settingsPrefs().getString("recorded_یادآوری چک", "") ?: ""
            if (p.isNotBlank() && File(p).exists()) try { android.media.MediaPlayer().apply { setDataSource(p); setOnPreparedListener { it.start() }; setOnCompletionListener { it.release() }; prepareAsync() } } catch (_: Exception) { Toast.makeText(this@MainActivity, "پخش صدا ممکن نیست.", Toast.LENGTH_SHORT).show() }
        }, LinearLayout.LayoutParams(52, 52).apply { setMargins(4, 4, 4, 4) })
        chequeVoiceRow.addView(recorderCircle("trash") {
            val p = settingsPrefs().getString("recorded_یادآوری چک", "") ?: ""
            if (p.isNotBlank()) File(p).delete()
            settingsPrefs().edit().remove("recorded_یادآوری چک").apply()
            chequeVoiceRow.visibility = View.GONE
        }, LinearLayout.LayoutParams(52, 52).apply { setMargins(4, 4, 4, 4) })
        chequeVoiceRowView = chequeVoiceRow
        val existingChequeVoice = settingsPrefs().getString("recorded_یادآوری چک", "") ?: ""
        if (existingChequeVoice.isNotBlank() && File(existingChequeVoice).exists()) chequeVoiceRow.visibility = View.VISIBLE
        chequePanel.addView(chequeVoiceRow, matchWidth())

        val chequeAmount = EditText(this).apply { hint = "مبلغ چک"; inputType = android.text.InputType.TYPE_CLASS_NUMBER; textSize = 16f }
        chequeAmount.addTextChangedListener(object : android.text.TextWatcher {
            private var changing = false
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(editable: android.text.Editable?) {
                if (changing) return
                val digits = editable?.toString()?.replace(",", "")?.filter { it.isDigit() } ?: return
                val formatted = digits.reversed().chunked(3).joinToString(",").reversed()
                if (formatted != editable.toString()) { changing = true; chequeAmount.setText(formatted); chequeAmount.setSelection(formatted.length); changing = false }
            }
        })
        chequePanel.addView(chequeAmount, matchWidth())
        val chequeDateLabel = TextView(this).apply { text = "تاریخ سررسید انتخاب نشده"; textSize = 15f; gravity = Gravity.CENTER }
        chequePanel.addView(chequeDateLabel, matchWidth())
        var chequeDate: Calendar? = null
        chequePanel.addView(Button(this).apply {
            text = "انتخاب تاریخ چک (شمسی)"
            setOnClickListener { chooseChequeDate { chosen, jalali -> chequeDate = chosen; chequeDateLabel.text = "سررسید چک: $jalali شمسی" } }
        }, matchWidth())
        val chequeTimeRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER; layoutDirection = View.LAYOUT_DIRECTION_LTR }
        chequeHourInput = visibleTimeField("ساعت", "09")
        chequeMinuteInput = visibleTimeField("دقیقه", "00")
        chequeTimeRow.addView(chequeHourInput, LinearLayout.LayoutParams(82, 58))
        chequeTimeRow.addView(TextView(this).apply { text = ":"; textSize = 28f; gravity = Gravity.CENTER; setTextColor(0xFF102A43.toInt()) }, LinearLayout.LayoutParams(34, 58))
        chequeTimeRow.addView(chequeMinuteInput, LinearLayout.LayoutParams(82, 58))
        chequePanel.addView(TextView(this).apply { text = "ساعت هشدار (یک روز قبل از سررسید)"; gravity = Gravity.CENTER; textSize = 14f }, matchWidth())
        chequePanel.addView(chequeTimeRow, matchWidth())
        chequePanel.addView(Button(this).apply {
            text = "ثبت یادآوری چک"
            setOnClickListener {
                val bank = chequeBank.text.toString().trim()
                val title = chequeTitle.text.toString().trim()
                val date = chequeDate
                val amount = chequeAmount.text.toString().trim()
                if (bank.isBlank() || title.isBlank() || date == null) { Toast.makeText(this@MainActivity, "نام بانک، توضیحات و تاریخ چک را وارد کن.", Toast.LENGTH_SHORT).show(); return@setOnClickListener }
                val ch = chequeHourInput.text.toString().toIntOrNull()
                val cm = chequeMinuteInput.text.toString().toIntOrNull()
                if (ch == null || ch !in 0..23 || cm == null || cm !in 0..59) { Toast.makeText(this@MainActivity, "ساعت هشدار معتبر نیست.", Toast.LENGTH_SHORT).show(); return@setOnClickListener }
                val due = (date.clone() as Calendar).apply { set(Calendar.HOUR_OF_DAY, ch); set(Calendar.MINUTE, cm); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0) }
                val alertAt = (due.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, -1) }
                if (alertAt.timeInMillis <= System.currentTimeMillis()) { Toast.makeText(this@MainActivity, "برای هشدار یک روز قبل، سررسید باید بیش از یک روز آینده باشد.", Toast.LENGTH_LONG).show(); return@setOnClickListener }
                val banks = try { JSONArray(settingsPrefs().getString("chequeBanks", "[]")) } catch (_: Exception) { JSONArray() }
                val known = (0 until banks.length()).map { banks.optString(it) }.toMutableList()
                if (known.none { it.equals(bank, true) }) known.add(bank)
                settingsPrefs().edit().putString("chequeBanks", JSONArray(known).toString()).apply()
                refreshSavedBanks()
                val entries = ChequeReminderStore.load(this@MainActivity)
                val id = (entries.maxOfOrNull { it.id } ?: 0) + 1
                val voicePath = settingsPrefs().getString("recorded_یادآوری چک", "") ?: ""
                val voiceInfo = if (voicePath.isNotBlank() && File(voicePath).exists()) " · صدا: $voicePath" else ""
                val j = gregorianToJalali(due.get(Calendar.YEAR), due.get(Calendar.MONTH) + 1, due.get(Calendar.DAY_OF_MONTH))
                val details = "بانک: $bank · مبلغ: $amount · سررسید: %04d/%02d/%02d".format(j[0], j[1], j[2])
                val reminder = ChequeReminder(id, "$details · $title$voiceInfo", alertAt.timeInMillis)
                entries.add(reminder); ChequeReminderStore.save(this@MainActivity, entries); ChequeReminderStore.schedule(this@MainActivity, reminder)
                chequeTitle.setText(""); chequeBank.setText(""); chequeAmount.setText(""); chequeDate = null
                chequeDateLabel.text = "تاریخ سررسید انتخاب نشده"
                settingsPrefs().edit().remove("recorded_یادآوری چک").apply()
                chequeVoiceRow.visibility = View.GONE
                renderChequeReminders()
                Toast.makeText(this@MainActivity, "هشدار برای یک روز قبل از سررسید تنظیم شد.", Toast.LENGTH_SHORT).show()
            }
        }, matchWidth())
        chequeRemindersList = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        chequePanel.addView(chequeRemindersList, matchWidth())

        val alarmsPanel = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
alarmSection = sectionTitle("آلارم‌های ثبت‌شده")
        alarmsPanel.addView(alarmSection)
        alarmList = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        alarmsPanel.addView(alarmList, matchWidth())

        
        val watchPanel = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
watchSection = sectionTitle("کرنومتر")
        watchPanel.addView(watchSection)
        watch = TextView(this).apply { textSize = 34f; gravity = Gravity.CENTER; setTypeface(null, android.graphics.Typeface.BOLD); setTextColor(0xFF102A43.toInt()); text = "00:00:00.0"; setPadding(0, 22, 0, 22); textDirection = View.TEXT_DIRECTION_LTR }
        watchPanel.addView(watch, matchWidth())
        val watchButtons = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER; weightSum = 3f }
        fun watchButton(label:String, action:()->Unit) = Button(this).apply {
            text=label; textSize=13f; setTextColor(0xFF30343B.toInt())
            setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xFFD8DDE2.toInt()))
            setOnClickListener { action() }
        }
        watchButtons.addView(watchButton("شروع / توقف") {
            if (watchRunning) { watchElapsed += SystemClock.elapsedRealtime() - watchStartedAt; watchRunning = false; watchHandler.removeCallbacks(watchTicker) }
            else { watchStartedAt = SystemClock.elapsedRealtime(); watchRunning = true; watchHandler.post(watchTicker) }
            updateWatchDisplay()
        }, LinearWeight())
        watchButtons.addView(watchButton("مقطعی") { recordLap() }, LinearWeight())
        watchButtons.addView(watchButton("صفر") { watchRunning = false; watchHandler.removeCallbacks(watchTicker); watchElapsed = 0L; watchStartedAt = 0L; lapTimes.clear(); lapList.removeAllViews(); updateWatchDisplay() }, LinearWeight())
        watchPanel.addView(watchButtons, matchWidth())
        lapList = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        watchPanel.addView(lapList, matchWidth())


        
        val timerPanel = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
timerSection = sectionTitle("تایمر")
        timerPanel.addView(timerSection)
        timerPanel.addView(Button(this).apply { text = "افزودن تایمر جدید"; setOnClickListener { createMultiTimer() } }, matchWidth())
        timerContainer = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        timerPanel.addView(timerContainer, matchWidth())
        renderMultiTimers()
        
        val aboutPanel = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
aboutPanel.addView(sectionTitle("دربارهٔ برنامه"))
        aboutPanel.addView(TextView(this).apply {
            text = "سازنده: فروشگاه رحیمی تبریز"
            textSize = 17f; gravity = Gravity.CENTER
        }, matchWidth())
        aboutPanel.addView(Button(this).apply {
            text = "www.tabvar.blogfa.com"
            textSize = 17f
            setTextColor(0xFFFFFFFF.toInt())
            setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xFF087E8B.toInt()))
            setOnClickListener { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.tabvar.blogfa.com"))) }
        }, matchWidth())

        
val settingsBar = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.LEFT or Gravity.CENTER_VERTICAL }
        settingsBar.addView(object : View(this) {
            private val paint=android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
            init { contentDescription="تنظیمات"; isClickable=true; setOnClickListener { showAppSettings() } }
            override fun onDraw(canvas:android.graphics.Canvas) {
                super.onDraw(canvas)
                val cx=width/2f; val cy=height/2f; val radius=minOf(width,height)*0.43f
                paint.color=0xFF17324D.toInt(); paint.style=android.graphics.Paint.Style.FILL
                canvas.drawCircle(cx,cy,radius,paint)
                paint.color=0xFF6FA8C8.toInt(); paint.style=android.graphics.Paint.Style.STROKE; paint.strokeWidth=2.5f
                canvas.drawCircle(cx,cy,radius-1f,paint)
                paint.style=android.graphics.Paint.Style.FILL; paint.color=android.graphics.Color.WHITE
                canvas.save(); canvas.translate(cx,cy)
                for(i in 0 until 8){canvas.save();canvas.rotate(i*45f);canvas.drawRoundRect(-4f,-radius*0.68f,4f,-radius*0.25f,2f,2f,paint);canvas.restore()}
                canvas.drawCircle(0f,0f,radius*0.43f,paint)
                paint.color=0xFF17324D.toInt();canvas.drawCircle(0f,0f,radius*0.19f,paint)
                canvas.restore()
            }
        }, LinearLayout.LayoutParams(58,58))
        content.addView(settingsBar, matchWidth())
        val dashboard = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(0, 10, 0, 18) }
        dashboard.addView(ArtworkView(this, "alarm"), LinearLayout.LayoutParams(60, 60).apply { gravity = Gravity.CENTER })
        dashboard.addView(TextView(this).apply { text = "آلارم رحیمی"; textSize = 19f; setTypeface(null, android.graphics.Typeface.BOLD); gravity = Gravity.CENTER; setTextColor(0xFF17324D.toInt()) }, matchWidth())
        dashboard.addView(TextView(this).apply { text = jalaliToday(); textSize = 19f; setTypeface(null, android.graphics.Typeface.BOLD); gravity = Gravity.CENTER; setTextColor(0xFF17324D.toInt()) }, matchWidth())
        dashboard.addView(TextView(this).apply { text = gregorianToday(); textSize = 15f; setTypeface(null, android.graphics.Typeface.BOLD); gravity = Gravity.CENTER; setTextColor(0xFF527080.toInt()) }, matchWidth())
        dashboard.addView(TextView(this).apply { text = "دسترسی سریع"; textSize = 15f; gravity = Gravity.CENTER; setPadding(0, 8, 0, 10) }, matchWidth())
        val firstRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER }
        firstRow.addView(homeCard("آلارم", "alarm") { showSection(alarmPanel) }, LinearWeight())
        firstRow.addView(homeCard("یادآوری چک", "cheque") { showSection(chequePanel) }, LinearWeight())
        dashboard.addView(firstRow, matchWidth())
        val secondRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER }
        secondRow.addView(homeCard("کرنومتر", "stopwatch") { showSection(watchPanel) }, LinearWeight())
        secondRow.addView(homeCard("تایمر", "timer") { showSection(timerPanel) }, LinearWeight())
        dashboard.addView(secondRow, matchWidth())
        val thirdRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER }
        thirdRow.addView(homeCard("تولد عزیزان", "birthday") { showSection(birthdayPanel) }, LinearWeight())
        thirdRow.addView(homeCard("برنامه ورزشی", "sport") { showSection(sportPanel) }, LinearWeight())
        dashboard.addView(thirdRow, matchWidth())
        val fourthRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER }
        fourthRow.addView(homeCard("دوستان", "friends") { showSection(friendsPanel) }, LinearWeight())
        fourthRow.addView(homeCard("سفر", "travel") { showSection(tripsPanel) }, LinearWeight())
        dashboard.addView(fourthRow, matchWidth())
        val fifthRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER }
        fifthRow.addView(homeCard("ماشین‌حساب", "timer") { showSection(calculatorPanel) }, LinearWeight())
        fifthRow.addView(homeCard("یادداشت مالی", "cheque") { showSection(financePanel) }, LinearWeight())
        dashboard.addView(fifthRow, matchWidth())
        dashboard.addView(TextView(this).apply { text = "سازنده: فروشگاه رحیمی تبریز"; textSize = 14f; gravity = Gravity.CENTER; setPadding(0, 14, 0, 2) }, matchWidth())
        dashboard.addView(Button(this).apply {
            text = "www.tabvar.blogfa.com"; textSize = 16f; setTextColor(0xFFFFFFFF.toInt())
            setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xFF087E8B.toInt()))
            setOnClickListener { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.tabvar.blogfa.com"))) }
        }, matchWidth())
        homePanel = dashboard
        content.addView(dashboard, matchWidth())
        alarmPanel.addView(alarmsPanel, matchWidth())
        birthdayPanel = buildBirthdayPanel()
        sportPanel = buildSportPanel()
        friendsPanel = buildFriendsPanel()
        tripsPanel = buildTripsPanel()
        calculatorPanel = buildCalculatorPanel()
        financePanel = buildFinancePanel()
        sectionPanels = listOf(alarmPanel, chequePanel, watchPanel, timerPanel, aboutPanel, birthdayPanel, sportPanel, friendsPanel, tripsPanel, calculatorPanel, financePanel)
        decorateSection(alarmPanel, "آلارم", "alarm")
        decorateSection(chequePanel, "یادآوری چک", "cheque")
        decorateSection(watchPanel, "کرنومتر", "stopwatch")
        decorateSection(timerPanel, "تایمر", "timer")
        decorateSection(aboutPanel, "درباره برنامه", "alarm")
        decorateSection(birthdayPanel, "تولد عزیزان", "birthday")
        decorateSection(sportPanel, "برنامه ورزشی", "sport")
        decorateSection(friendsPanel, "دوستان", "friends")
        decorateSection(tripsPanel, "سفر", "travel")
        decorateSection(calculatorPanel, "ماشین‌حساب", "timer")
        decorateSection(financePanel, "یادداشت مالی", "cheque")
        sectionPanels.forEach { content.addView(it, matchWidth()); it.visibility = View.GONE }
        mainScroll = ScrollView(this).apply { isFillViewport = true; addView(content) }
        setContentView(mainScroll)
    }


    private fun buildCalculatorPanel(): LinearLayout {
        val navy = 0xFF17324D.toInt()
        val blue = 0xFF5B9617.toInt()
        val green = 0xFF16833B.toInt()
        val red = 0xFFB71C1C.toInt()
        fun face(color: Int, radius: Float = 12f): android.graphics.drawable.GradientDrawable =
            android.graphics.drawable.GradientDrawable().apply { setColor(color); cornerRadius = radius }
        fun key(label: String, color: Int, action: () -> Unit): TextView =
            TextView(this).apply {
                text = label
                textSize = 25f
                gravity = Gravity.CENTER
                isClickable = true
                isFocusable = true
                importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_YES
                contentDescription = label
                setTextColor(if (color == red) android.graphics.Color.WHITE else color)
                background = android.graphics.drawable.GradientDrawable().apply {
                    shape = android.graphics.drawable.GradientDrawable.RECTANGLE
                    cornerRadius = 18f
                    setColor(if (color == red) red else 0xFFF4F7F8.toInt())
                    setStroke(1, if (color == red) red else 0xFFDCE5E9.toInt())
                }
                setPadding(2, 2, 2, 2)
                elevation = 1f
                // Handle keypad touches directly; do not rely on click dispatch through
                // nested scrolling containers on older Android Go devices.
                setOnTouchListener { view, event ->
                    when (event.actionMasked) {
                        android.view.MotionEvent.ACTION_DOWN -> {
                            view.isPressed = true
                            true
                        }
                        android.view.MotionEvent.ACTION_UP -> {
                            view.isPressed = false
                            view.performClick()
                            action()
                            true
                        }
                        android.view.MotionEvent.ACTION_CANCEL -> {
                            view.isPressed = false
                            true
                        }
                        else -> true
                    }
                }
                setOnClickListener { /* handled by the touch listener */ }
            }
        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(6, 6, 6, 8)
            setBackgroundColor(android.graphics.Color.WHITE)
        }
        var current = "0"
        var stored = java.math.BigDecimal.ZERO
        var operation = ""
        var fresh = true
        var firstNote = ""
        var secondNote = ""
        var resultNote = ""
        val display = TextView(this).apply {
            text = "0"; textSize = 34f; gravity = Gravity.CENTER_VERTICAL or Gravity.RIGHT
            isSingleLine = true; setHorizontallyScrolling(true); ellipsize = android.text.TextUtils.TruncateAt.START
            setPadding(14, 8, 14, 8); setTextColor(navy); typeface = android.graphics.Typeface.DEFAULT_BOLD
            background = android.graphics.drawable.GradientDrawable().apply {
                setColor(android.graphics.Color.WHITE); cornerRadius = 14f; setStroke(2, 0xFF78909C.toInt())
            }
        }
        panel.addView(display, LinearLayout.LayoutParams(-1, 112))
        val historyTitle = TextView(this).apply {
            text = "محاسبات؛ برای یادداشت هر عدد را لمس کنید"
            textSize = 16f; setTextColor(navy); gravity = Gravity.RIGHT or Gravity.CENTER_VERTICAL
            setPadding(4, 5, 4, 3)
        }
        val historyScroll = ScrollView(this).apply {
            isFillViewport = false
            background = face(android.graphics.Color.WHITE)
        }
        val history = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(5, 3, 5, 3) }
        historyScroll.addView(history)
        val historyArea = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(4, 2, 4, 4)
            addView(historyTitle, LinearLayout.LayoutParams(-1, 32))
            addView(historyScroll, LinearLayout.LayoutParams(-1, 170))
            visibility = View.GONE
        }
        panel.addView(historyArea, LinearLayout.LayoutParams(-1, -2))
        val records = try { JSONArray(settingsPrefs().getString("calculatorTransactions", "[]")) } catch (_: Exception) { JSONArray() }
        fun persist() { settingsPrefs().edit().putString("calculatorTransactions", records.toString()).apply() }
        var refreshHistory: () -> Unit = {}
        fun editNote(item: JSONObject, field: String, title: String) {
            val memo = EditText(this).apply {
                hint = "یادداشت این عدد"; minLines = 2; gravity = Gravity.TOP or Gravity.RIGHT
                setText(item.optString(field)); setTextColor(green)
            }
            AlertDialog.Builder(this).setTitle(title).setView(memo).setNegativeButton("انصراف", null)
                .setPositiveButton("ذخیره") { _, _ -> item.put(field, memo.text.toString().trim()); persist(); refreshHistory() }.show()
        }
        fun formatNumber(raw: String): String {
            val clean = raw.replace(",", "").replace('−', '-')
            val negative = clean.startsWith("-")
            val body = clean.removePrefix("-")
            val integer = body.substringBefore(".").reversed().chunked(3).joinToString(",").reversed()
            val fraction = body.substringAfter(".", "")
            return (if (negative) "-" else "") + integer + if (body.contains(".") && fraction.isNotEmpty()) ".$fraction" else ""
        }
        fun compactNumber(raw: String): String {
            val clean = raw.replace(",", "")
            if (clean.count { it.isDigit() } <= 9) return formatNumber(clean)
            val sign = if (clean.startsWith("-")) "-" else ""
            val body = clean.removePrefix("-")
            val integer = body.substringBefore(".")
            val fraction = body.substringAfter(".", "")
            return sign + integer.take(3) + "…" + integer.takeLast(3) + if (fraction.isNotEmpty()) ".$fraction" else ""
        }
        fun numberWords(raw: String): String {
            val u = listOf("", "یک", "دو", "سه", "چهار", "پنج", "شش", "هفت", "هشت", "نه")
            val teen = listOf("ده", "یازده", "دوازده", "سیزده", "چهارده", "پانزده", "شانزده", "هفده", "هجده", "نوزده")
            val t = listOf("", "", "بیست", "سی", "چهل", "پنجاه", "شصت", "هفتاد", "هشتاد", "نود")
            val h = listOf("", "صد", "دویست", "سیصد", "چهارصد", "پانصد", "ششصد", "هفتصد", "هشتصد", "نهصد")
            val scale = listOf("", "هزار", "میلیون", "میلیارد", "تریلیون", "کوادریلیون", "کوینتیلیون", "سکستیلیون")
            fun chunk(n: Int): String {
                val z = mutableListOf<String>()
                if (n / 100 > 0) z.add(h[n / 100])
                val r = n % 100
                if (r in 10..19) z.add(teen[r - 10]) else {
                    if (r / 10 > 1) z.add(t[r / 10])
                    if (r % 10 > 0) z.add(u[r % 10])
                }
                return z.joinToString(" و ")
            }
            val clean = raw.trim().removePrefix("-")
            val integer = clean.substringBefore(".").trimStart('0').ifEmpty { "0" }
            val groups = mutableListOf<String>()
            var end = integer.length
            var index = 0
            while (end > 0 && index < scale.size) {
                val begin = maxOf(0, end - 3)
                val n = integer.substring(begin, end).toIntOrNull() ?: 0
                if (n != 0) groups.add(chunk(n) + if (scale[index].isEmpty()) "" else " " + scale[index])
                end = begin
                index++
            }
            var result = groups.asReversed().joinToString(" و ").ifEmpty { "صفر" }
            if (raw.startsWith("-")) result = "منفی " + result
            if (clean.contains(".") && clean.substringAfter(".").isNotEmpty())
                result += " ممیز " + clean.substringAfter(".").mapNotNull { it.digitToIntOrNull()?.let { d -> u[d] } }.joinToString(" و ")
            return result
        }
        fun openNumberPopup(item: JSONObject, field: String) {
            val value = item.optString(field)
            val memo = EditText(this).apply {
                hint = "یادداشت این عدد"
                minLines = 2
                gravity = Gravity.TOP or Gravity.RIGHT
                setText(item.optString(field + "Note"))
                setTextColor(green)
            }
            val words = TextView(this).apply {
                visibility = View.VISIBLE
                textSize = 18f
                gravity = Gravity.CENTER
                setTextColor(navy)
                setPadding(8, 8, 8, 8)
            }
            val valueView = TextView(this).apply {
                text = formatNumber(value)
                textSize = 27f
                gravity = Gravity.CENTER
                setTextColor(navy)
                typeface = android.graphics.Typeface.DEFAULT_BOLD
                setPadding(8, 12, 8, 12)
            }
            val letterButton = object : View(this) {
                private val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
                init { isClickable = true; contentDescription = "نمایش عدد به حروف"; setOnClickListener {
                    words.text = numberWords(value)
                    words.visibility = if (words.visibility == View.VISIBLE) View.GONE else View.VISIBLE
                } }
                override fun onDraw(canvas: android.graphics.Canvas) {
                    val cx=width/2f; val cy=height/2f; val r=minOf(width,height)*.43f
                    paint.style=android.graphics.Paint.Style.FILL; paint.color=navy; canvas.drawCircle(cx,cy,r,paint)
                    paint.style=android.graphics.Paint.Style.STROKE; paint.strokeWidth=2f; paint.color=0xFF6FA8C8.toInt(); canvas.drawCircle(cx,cy,r-1f,paint)
                    paint.style=android.graphics.Paint.Style.FILL; paint.color=android.graphics.Color.WHITE
                    paint.textAlign=android.graphics.Paint.Align.CENTER; paint.typeface=android.graphics.Typeface.DEFAULT_BOLD; paint.textSize=r*1.05f
                    canvas.drawText("A",cx,cy-r*.0f-paint.ascent()/2f,paint)
                }
            }.apply { layoutParams=LinearLayout.LayoutParams(52,52) }
            val popup = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(14, 4, 14, 4)
                addView(words, matchWidth())
                addView(valueView, matchWidth())
                addView(letterButton, LinearLayout.LayoutParams(52,52).apply { gravity=Gravity.CENTER })
                addView(memo, matchWidth())
            }
            AlertDialog.Builder(this).setTitle("یادداشت عدد").setView(popup)
                .setNegativeButton("انصراف", null)
                .setPositiveButton("ذخیره") { _, _ ->
                    item.put(field + "Note", memo.text.toString().trim())
                    persist()
                    refreshHistory()
                }.show()
        }
        fun numberCell(item: JSONObject, field: String): View {
            val box = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setPadding(9, 12, 9, 12)
                isClickable = true
                background = android.graphics.drawable.GradientDrawable().apply {
                    setColor(0xFFFFFFFF.toInt()); cornerRadius=9f; setStroke(1,0xFFD5E0E7.toInt())
                }
                setOnClickListener { openNumberPopup(item, field) }
            }
            val longValue = item.optString(field).count { it.isDigit() } > 9
            box.addView(TextView(this).apply {
                text = compactNumber(item.optString(field))
                textSize = if (longValue) 19f else 22f
                gravity = Gravity.CENTER
                setTextColor(if (longValue) red else navy)
                setTypeface(null, android.graphics.Typeface.BOLD)
            }, matchWidth())
            val memo = item.optString(field + "Note")
            if (memo.isNotBlank()) box.addView(TextView(this).apply {
                text = memo
                textSize = 15f
                gravity = Gravity.CENTER
                setTextColor(green)
                setPadding(2,3,2,0)
            }, matchWidth())
            return box
        }
        refreshHistory = {
            history.removeAllViews()
            for (i in records.length() - 1 downTo 0) {
                val item = records.optJSONObject(i) ?: continue
                val card = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    setPadding(8, 13, 8, 13)
                    background = android.graphics.drawable.GradientDrawable().apply {
                        setColor(0xFFF7FAFC.toInt()); cornerRadius = 10f; setStroke(1, 0xFFD5E0E7.toInt())
                    }
                }
                val expressionRow = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    layoutDirection = View.LAYOUT_DIRECTION_LTR
                }
                expressionRow.addView(numberCell(item, "operand1"), LinearLayout.LayoutParams(0,-2,1f))
                val op = item.optString("expression").let { exp ->
                    when { exp.contains(" + ") -> "+"; exp.contains(" − ") -> "−"; exp.contains(" × ") -> "*"; exp.contains(" ÷ ") -> "/"; exp.contains("*") -> "*"; exp.contains("+") -> "+"; else -> "" }
                }
                expressionRow.addView(TextView(this).apply { text=op; textSize=22f; gravity=Gravity.CENTER; setPadding(5,0,5,0); setTextColor(navy); setTypeface(null,android.graphics.Typeface.BOLD) }, LinearLayout.LayoutParams(-2,-2))
                if (item.optString("operand2").isNotBlank()) {
                    expressionRow.addView(numberCell(item, "operand2"), LinearLayout.LayoutParams(0,-2,1f))
                    expressionRow.addView(TextView(this).apply { text="="; textSize=18f; gravity=Gravity.CENTER; setTextColor(navy) }, LinearLayout.LayoutParams(-2,-2))
                }
                expressionRow.addView(numberCell(item, "result"), LinearLayout.LayoutParams(0,-2,1f))
                card.addView(expressionRow, matchWidth())
                history.addView(card, LinearLayout.LayoutParams(-1,-2).apply { setMargins(2,6,2,6) })
            }
        }
        refreshHistory()
        fun showValue() {
            val digits = current.filter { it.isDigit() }
            display.text = formatNumber(current)
            display.setTextColor(if (digits.length > 9) red else navy)
            display.textSize = if (digits.length > 18) 23f else if (digits.length > 13) 27f else if (digits.length > 9) 31f else 36f
            display.post { display.scrollTo(display.width, 0) }
        }
        fun addDigit(d: String) {
            val raw = current.replace(",", "")
            val count = raw.count { it.isDigit() }
            if (fresh) { current = if (d == ".") "0." else d; fresh = false }
            else if (count < 24 || d == ".") {
                if (d != "." || !current.contains(".")) current += d
            }
            showValue()
        }
        fun saveTransaction(a: String, op: String, b: String, result: String) {
            records.put(JSONObject().put("expression", "$a $op $b =")
                .put("operand1", a).put("operand2", b).put("result", result)
                .put("operand1Note", firstNote).put("operand2Note", secondNote).put("resultNote", resultNote))
            persist(); refreshHistory()
            firstNote = ""; secondNote = ""; resultNote = ""
        }
        fun calculate() {
            if (operation.isBlank()) return
            try {
                val a = stored
                val b = java.math.BigDecimal(current)
                val result = when (operation) {
                    "+" -> a.add(b)
                    "−" -> a.subtract(b)
                    "×" -> a.multiply(b)
                    "÷" -> if (b.compareTo(java.math.BigDecimal.ZERO) == 0) throw ArithmeticException() else a.divide(b, 12, java.math.RoundingMode.HALF_UP).stripTrailingZeros()
                    "^" -> {
                        val power = b.intValueExact()
                        if (power !in 0..100) throw ArithmeticException()
                        a.pow(power, java.math.MathContext(24, java.math.RoundingMode.HALF_UP))
                    }
                    else -> b
                }
                val left = a.stripTrailingZeros().toPlainString()
                val right = b.stripTrailingZeros().toPlainString()
                current = result.stripTrailingZeros().toPlainString()
                saveTransaction(left, operation, right, current)
                operation = ""; fresh = true; showValue()
            } catch (_: Exception) {
                Toast.makeText(this, "محاسبه ممکن نیست؛ عدد یا تقسیم را بررسی کنید.", Toast.LENGTH_SHORT).show()
            }
        }
        val advancedScroll = HorizontalScrollView(this).apply { isHorizontalScrollBarEnabled = true }
        val advanced = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        val advKeys = listOf("sin", "cos", "tan", "asin", "acos", "atan", "√", "∛", "x²", "x³", "xʸ", "1/x", "%", "π", "e", "ln", "log", "abs", "±")
        advKeys.forEach { label ->
            advanced.addView(key(label, blue) {
                try {
                    val n = java.math.BigDecimal(current)
                    current = when (label) {
                        "√" -> kotlin.math.sqrt(n.toDouble()).toBigDecimal().stripTrailingZeros().toPlainString()
                        "x²" -> n.multiply(n, java.math.MathContext(24, java.math.RoundingMode.HALF_UP)).toPlainString()
                        "x³" -> n.pow(3, java.math.MathContext(24, java.math.RoundingMode.HALF_UP)).toPlainString()
                        "∛" -> kotlin.math.cbrt(n.toDouble()).toBigDecimal().stripTrailingZeros().toPlainString()
                        "1/x" -> java.math.BigDecimal.ONE.divide(n, 12, java.math.RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()
                        "%" -> n.divide(java.math.BigDecimal("100")).stripTrailingZeros().toPlainString()
                        "π" -> "3.141592653589793"
                        "e" -> "2.718281828459045"
                        "ln" -> kotlin.math.ln(n.toDouble()).toBigDecimal().stripTrailingZeros().toPlainString()
                        "log" -> kotlin.math.log10(n.toDouble()).toBigDecimal().stripTrailingZeros().toPlainString()
                        "abs" -> n.abs().toPlainString()
                        "±" -> n.negate().toPlainString()
                        "sin" -> kotlin.math.sin(n.toDouble()).toBigDecimal().stripTrailingZeros().toPlainString()
                        "cos" -> kotlin.math.cos(n.toDouble()).toBigDecimal().stripTrailingZeros().toPlainString()
                        "tan" -> kotlin.math.tan(n.toDouble()).toBigDecimal().stripTrailingZeros().toPlainString()
                        "asin" -> kotlin.math.asin(n.toDouble()).toBigDecimal().stripTrailingZeros().toPlainString()
                        "acos" -> kotlin.math.acos(n.toDouble()).toBigDecimal().stripTrailingZeros().toPlainString()
                        "atan" -> kotlin.math.atan(n.toDouble()).toBigDecimal().stripTrailingZeros().toPlainString()
                        "xʸ" -> { stored = n; operation = "^"; fresh = true; current }
                        else -> current
                    }
                    if (label != "xʸ") { if (current.filter { it.isDigit() }.length > 24) current = current.take(24); fresh = true; showValue() }
                } catch (_: Exception) { Toast.makeText(this, "عملیات برای این عدد ممکن نیست.", Toast.LENGTH_SHORT).show() }
            }, LinearLayout.LayoutParams(62, 46).apply { setMargins(3, 3, 3, 3) })
        }
        advancedScroll.addView(advanced)
        advancedScroll.visibility = View.GONE
        val toolbar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(8, 4, 8, 4)
        }
        fun tool(label: String, action: () -> Unit): TextView = TextView(this).apply {
            text = label
            textSize = 19f
            gravity = Gravity.CENTER
            setTextColor(0xFF777777.toInt())
            setPadding(8, 8, 8, 8)
            setOnClickListener { action() }
        }
        toolbar.addView(tool("◷") {
            historyArea.visibility = if (historyArea.visibility == View.VISIBLE) View.GONE else View.VISIBLE
        }, LinearLayout.LayoutParams(0, 44, 1f))
        toolbar.addView(tool("ƒx") {
            advancedScroll.visibility = if (advancedScroll.visibility == View.VISIBLE) View.GONE else View.VISIBLE
        }, LinearLayout.LayoutParams(0, 44, 1f))
        toolbar.addView(tool("⌫") {
            if (current.isNotEmpty()) {
                current = current.dropLast(1).ifEmpty { "0" }
                if (current == "-") current = "0"
                fresh = false
                showValue()
            }
        }, LinearLayout.LayoutParams(0, 44, 1f))
        panel.addView(toolbar, LinearLayout.LayoutParams(-1, 48))
        panel.addView(advancedScroll, LinearLayout.LayoutParams(-1, 54))
        val keypad = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val rows = listOf(
            listOf("7", "8", "9", "÷"),
            listOf("4", "5", "6", "×"),
            listOf("1", "2", "3", "−"),
            listOf("0", ".", "=", "+")
        )
        rows.forEach { labels ->
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            labels.forEach { label ->
                val color = if (label in listOf("+", "−", "×", "÷", "=")) blue else navy
                row.addView(key(label, color) {
                    when (label) {
                        in listOf("+", "−", "×", "÷") -> {
                            stored = try { java.math.BigDecimal(current) } catch (_: Exception) { java.math.BigDecimal.ZERO }
                            operation = label
                            fresh = true
                        }
                        "=" -> calculate()
                        "." -> addDigit(".")
                        else -> addDigit(label)
                    }
                }, LinearLayout.LayoutParams(0, 62, 1f).apply { setMargins(3, 3, 3, 3) })
            }
            keypad.addView(row, LinearLayout.LayoutParams(-1, 68))
        }
        val clear = key("🗑  صفر کردن همه", red) {
            current = "0"; stored = java.math.BigDecimal.ZERO; operation = ""; fresh = true
            records.length().let { count -> for (i in count - 1 downTo 0) records.remove(i) }
            persist(); refreshHistory(); showValue()
        }
        clear.textSize = 21f
        keypad.addView(clear, LinearLayout.LayoutParams(-1, 50).apply { setMargins(3, 4, 3, 2) })
        panel.addView(keypad, LinearLayout.LayoutParams(-1, ViewGroup.LayoutParams.WRAP_CONTENT))

        display.setOnClickListener {
            val full = TextView(this).apply {
                text = formatNumber(current); textSize = 27f; gravity = Gravity.CENTER; setTextColor(red); setPadding(12, 8, 12, 2)
            }
            val words = TextView(this).apply {
                text = numberWords(current); textSize = 16f; gravity = Gravity.CENTER; setTextColor(navy); setPadding(12, 2, 12, 12)
            }
            val content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; addView(full); addView(words) }
            AlertDialog.Builder(this).setTitle("عدد کامل و حروف فارسی").setView(content)
                .setNeutralButton("✎ یادداشت") { _, _ ->
                    val memo = EditText(this).apply { hint = "یادداشت سبز برای این عدد"; setTextColor(green); minLines = 2 }
                    AlertDialog.Builder(this).setTitle("یادداشت عدد").setView(memo)
                        .setPositiveButton("ذخیره") { _, _ ->
                            records.put(JSONObject().put("expression", "یادداشت عدد: " + current)
                                .put("operand1", current).put("operand2", "").put("result", current)
                                .put("operand1Note", memo.text.toString()).put("operand2Note", "").put("resultNote", ""))
                            persist(); refreshHistory()
                        }.setNegativeButton("انصراف", null).show()
                }.setPositiveButton("بستن", null).show()
        }
        return panel
    }

    private fun buildFinancePanel(): LinearLayout {
        val panel = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(8, 8, 8, 8) }
        val categories = listOf("درآمد", "هزینه", "پس‌انداز", "بدهی", "طلب", "سایر موارد")
        val list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        fun refresh() {
            list.removeAllViews()
            val records = try { JSONArray(settingsPrefs().getString("financeNotes", "[]")) } catch (_: Exception) { JSONArray() }
            for (i in records.length()-1 downTo 0) {
                val item = records.optJSONObject(i) ?: continue
                list.addView(TextView(this).apply {
                    text = item.optString("category") + " · " + item.optString("amount") + "\n" + item.optString("note")
                    textSize = 15f; setPadding(10, 10, 10, 10); setOnLongClickListener {
                        AlertDialog.Builder(this@MainActivity).setTitle("حذف یادداشت مالی").setMessage("این مورد حذف شود؟")
                            .setNegativeButton("انصراف", null).setPositiveButton("حذف") { _, _ ->
                                val updated = JSONArray()
                                for (j in 0 until records.length()) if (j != i) updated.put(records.getJSONObject(j))
                                settingsPrefs().edit().putString("financeNotes", updated.toString()).apply(); refresh()
                            }.show(); true
                    }
                }, matchWidth())
            }
            if (records.length() == 0) list.addView(TextView(this@MainActivity).apply { text = "هنوز یادداشت مالی ثبت نشده است"; setPadding(8, 12, 8, 12) })
        }
        categories.forEach { category ->
            panel.addView(Button(this).apply {
                text = "ثبت $category"
                setOnClickListener {
                    val form = LinearLayout(this@MainActivity).apply { orientation = LinearLayout.VERTICAL; setPadding(12, 4, 12, 4) }
                    val amount = EditText(this@MainActivity).apply { hint = "مبلغ (اختیاری)"; inputType = android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL }
                    val memo = EditText(this@MainActivity).apply { hint = "شرح یادداشت"; minLines = 2; gravity = Gravity.TOP or Gravity.RIGHT }
                    form.addView(amount, matchWidth()); form.addView(memo, matchWidth())
                    AlertDialog.Builder(this@MainActivity).setTitle(category).setView(form).setNegativeButton("لغو", null)
                        .setPositiveButton("ذخیره") { _, _ ->
                            if (amount.text.isBlank() && memo.text.isBlank()) return@setPositiveButton
                            val records = try { JSONArray(settingsPrefs().getString("financeNotes", "[]")) } catch (_: Exception) { JSONArray() }
                            records.put(JSONObject().put("category", category).put("amount", amount.text.toString().trim()).put("note", memo.text.toString().trim()).put("created", System.currentTimeMillis()))
                            settingsPrefs().edit().putString("financeNotes", records.toString()).apply(); refresh()
                        }.show()
                }
            }, matchWidth())
        }
        panel.addView(TextView(this).apply { text = "یادداشت‌های ثبت‌شده (برای حذف، مورد را چند لحظه لمس کن)"; textSize = 14f; setPadding(4, 14, 4, 8) }, matchWidth())
        panel.addView(list, matchWidth())
        refresh()
        return panel
    }

    private fun buildBirthdayPanel(): LinearLayout {
        val p=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL}
        p.addView(sectionTitle("تولد عزیزان"))
        val n=EditText(this).apply{hint="نام عزیز";textSize=17f}
        val y=EditText(this).apply{hint="سال تولد شمسی";inputType=2;textSize=17f}
        val m=EditText(this).apply{hint="ماه تولد";inputType=2;textSize=17f}
        val d=EditText(this).apply{hint="روز تولد";inputType=2;textSize=17f}
        val age=TextView(this).apply{text="سال چندم از عمر: —";gravity=Gravity.CENTER;textSize=16f}
        val h=visibleTimeField("ساعت","09");val min=visibleTimeField("دقیقه","00")
        val time=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL;gravity=Gravity.CENTER;layoutDirection=View.LAYOUT_DIRECTION_LTR}
        time.addView(h,LinearLayout.LayoutParams(82,58));time.addView(TextView(this).apply{text=":";textSize=28f;gravity=Gravity.CENTER;setTextColor(0xFF102A43.toInt())},LinearLayout.LayoutParams(34,58));time.addView(min,LinearLayout.LayoutParams(82,58))
        val soundText=TextView(this).apply{text="آهنگ مخصوص: صدای پیش‌فرض";gravity=Gravity.CENTER}
        birthdaySoundLabel=soundText
        val list=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL}
        listOf(n,y,m,d).forEach{p.addView(it,matchWidth())}
        p.addView(age,matchWidth())
        val updateAge: () -> Unit = {
            val by=y.text.toString().toIntOrNull();val mo=m.text.toString().toIntOrNull();val da=d.text.toString().toIntOrNull()
            if(by!=null&&mo!=null&&mo in 1..12&&da!=null&&da in 1..31){
                val now=Calendar.getInstance();val j=gregorianToJalali(now.get(Calendar.YEAR),now.get(Calendar.MONTH)+1,now.get(Calendar.DAY_OF_MONTH))
                val next=if(mo<j[1]||(mo==j[1]&&da<j[2]))j[0]+1 else j[0]
                age.text="سال "+(next-by+1)+" از عمر (در تولد پیش‌رو)"
            } else age.text="سال چندم از عمر: —"
        }
        listOf(y,m,d).forEach{it.addTextChangedListener(object:android.text.TextWatcher{
            override fun beforeTextChanged(s:CharSequence?,start:Int,count:Int,after:Int){}
            override fun onTextChanged(s:CharSequence?,start:Int,before:Int,count:Int){updateAge()}
            override fun afterTextChanged(s:android.text.Editable?){}
        })}
        p.addView(TextView(this).apply{text="ساعت یادآوری";gravity=Gravity.CENTER},matchWidth());p.addView(time,matchWidth())
        p.addView(soundText,matchWidth())
        p.addView(Button(this).apply{text="انتخاب آهنگ مخصوص";setOnClickListener{
            val pick=Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply{putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE,RingtoneManager.TYPE_ALARM);putExtra(RingtoneManager.EXTRA_RINGTONE_TITLE,"آهنگ تولد");putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT,false)}
            startActivityForResult(pick,732)
        }},matchWidth())
        val birthdayRecord = recordButton("تولد عزیزان").apply { textSize = 11f }
        p.addView(birthdayRecord,matchWidth())
        val birthdayPlayback = Button(this).apply { text = "▶ پخش صدای ضبط‌شده"; visibility = if (birthdaySoundUri.isBlank()) View.GONE else View.VISIBLE
            setOnClickListener { try { android.media.MediaPlayer().apply { setDataSource(this@MainActivity, Uri.parse(birthdaySoundUri)); setOnPreparedListener { it.start() }; setOnCompletionListener { it.release() }; prepareAsync() } } catch(_:Exception) { Toast.makeText(this@MainActivity,"پخش صدا ممکن نیست.",Toast.LENGTH_SHORT).show() } }
        }
        birthdayPlaybackButton = birthdayPlayback
        p.addView(birthdayPlayback,matchWidth())
        p.addView(Button(this).apply{text="ثبت تولد";setOnClickListener{
            val name=n.text.toString().trim();val by=y.text.toString().toIntOrNull();val mo=m.text.toString().toIntOrNull();val da=d.text.toString().toIntOrNull();val hh=h.text.toString().toIntOrNull();val mm=min.text.toString().toIntOrNull()
            if(name.isBlank()||by==null||by !in 1200..1600||mo==null||mo !in 1..12||da==null||da !in 1..31||hh==null||hh !in 0..23||mm==null||mm !in 0..59){Toast.makeText(this@MainActivity,"اطلاعات تولد یا ساعت معتبر نیست.",Toast.LENGTH_LONG).show();return@setOnClickListener}
            val now=Calendar.getInstance();val jy=gregorianToJalali(now.get(Calendar.YEAR),now.get(Calendar.MONTH)+1,now.get(Calendar.DAY_OF_MONTH))[0]
            var targetYear=jy;var g=jalaliToGregorian(targetYear,mo,da)
            var target=Calendar.getInstance().apply{set(g[0],g[1]-1,g[2],hh,mm,0);set(Calendar.MILLISECOND,0)}
            if(target.timeInMillis<=System.currentTimeMillis()){targetYear++;g=jalaliToGregorian(targetYear,mo,da);target=Calendar.getInstance().apply{set(g[0],g[1]-1,g[2],hh,mm,0);set(Calendar.MILLISECOND,0)}}
            if(!gregorianToJalali(g[0],g[1],g[2]).contentEquals(intArrayOf(targetYear,mo,da))){Toast.makeText(this@MainActivity,"تاریخ شمسی معتبر نیست.",Toast.LENGTH_LONG).show();return@setOnClickListener}
            val all=ExtraFeatureStore.birthdays(this@MainActivity);val id=(all.maxOfOrNull{it.id}?:0)+1
            val birthday=Birthday(id,name,by,mo,da,hh,mm,birthdaySoundUri);all.add(birthday);ExtraFeatureStore.saveBirthdays(this@MainActivity,all)
            val alarmId=500000+id;val alarms=AlarmStore.load(this@MainActivity);alarms.removeAll{it.id==alarmId};alarms.add(AlarmItem(alarmId,hh,mm,"annual","BIRTHDAY#"+(targetYear-by+1)+"#"+name,target.timeInMillis, emptyList(),birthdaySoundUri));AlarmStore.save(this@MainActivity,alarms);AlarmStore.schedule(this@MainActivity,alarms.last())
            n.setText("");y.setText("");m.setText("");d.setText("");birthdaySoundUri="";soundText.text="آهنگ مخصوص: صدای پیش‌فرض";updateAge();drawBirthdays(list)
            Toast.makeText(this@MainActivity,"تولد ثبت شد و یادآوری سالانه تنظیم شد.",Toast.LENGTH_LONG).show()
        }},matchWidth())
        drawBirthdays(list);p.addView(list,matchWidth());return p
    }
    private fun drawBirthdays(list:LinearLayout){
        list.removeAllViews()
        ExtraFeatureStore.birthdays(this).sortedWith(compareBy<Birthday>{it.birthYear}.thenBy{it.month}.thenBy{it.day}).forEach{b->
            val now=Calendar.getInstance();val j=gregorianToJalali(now.get(Calendar.YEAR),now.get(Calendar.MONTH)+1,now.get(Calendar.DAY_OF_MONTH))
            val upcoming=if(b.month<j[1]||(b.month==j[1]&&b.day<j[2]))j[0]+1 else j[0]
            val row=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(0,8,0,8)}
            row.addView(TextView(this).apply{text=b.name+"\nتولد: "+b.birthYear+"/"+b.month+"/"+b.day+"\nورود به سال "+(upcoming-b.birthYear+1)+" عمر · یادآوری "+String.format("%02d:%02d",b.hour,b.minute);textSize=15f})
            if(b.soundUri.isNotBlank()) row.addView(Button(this).apply{text="▶ پخش صدای این تولد";setOnClickListener{try{android.media.MediaPlayer().apply{setDataSource(this@MainActivity,Uri.parse(b.soundUri));setOnPreparedListener{it.start()};setOnCompletionListener{it.release()};prepareAsync()}}catch(_:Exception){Toast.makeText(this@MainActivity,"پخش صدا ممکن نیست.",Toast.LENGTH_SHORT).show()}}})
            row.addView(Button(this).apply{text="حذف";setOnClickListener{
                val aid=500000+b.id;AlarmStore.cancel(this@MainActivity,aid);val alarms=AlarmStore.load(this@MainActivity);alarms.removeAll{it.id==aid};AlarmStore.save(this@MainActivity,alarms)
                val all=ExtraFeatureStore.birthdays(this@MainActivity);all.removeAll{it.id==b.id};ExtraFeatureStore.saveBirthdays(this@MainActivity,all);drawBirthdays(list)
            }})
            list.addView(row,matchWidth())
        }
        if(list.childCount==0)list.addView(TextView(this).apply{text="تولدی ثبت نشده است"})
    }

    private fun buildFriendsPanel():LinearLayout {
        val p=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL}
        val name=EditText(this).apply{hint="نام دوست"}
        val phone=EditText(this).apply{hint="شماره موبایل (اختیاری)";inputType=3}
        val callButton=Button(this).apply{text="تماس";setOnClickListener{val number=phone.text.toString().trim();if(number.isNotBlank())startActivity(Intent(Intent.ACTION_DIAL,Uri.parse("tel:"+Uri.encode(number)))) else Toast.makeText(this@MainActivity,"شماره موبایل وارد نشده است.",Toast.LENGTH_SHORT).show()}}
        val phoneRow=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL;addView(phone,LinearLayout.LayoutParams(0,ViewGroup.LayoutParams.WRAP_CONTENT,1f));addView(callButton)}
        val last=EditText(this).apply{hint="آخرین دیدار · YYYY-MM-DD"}
        val next=EditText(this).apply{hint="دیدار بعدی · YYYY-MM-DD"}
        val list=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL}
        p.addView(name,matchWidth());p.addView(phoneRow,matchWidth());p.addView(last,matchWidth());p.addView(next,matchWidth())
        p.addView(Button(this).apply{text="ثبت دوست و هشدار یک روز قبل";setOnClickListener{
            val nm=name.text.toString().trim();val dt=next.text.toString().trim();val at=CompanionTripStore.reminderTime(dt,1)
            if(nm.isBlank()||!validIsoDate(dt)||at<=System.currentTimeMillis()){Toast.makeText(this@MainActivity,"نام و تاریخ آینده را به‌شکل YYYY-MM-DD وارد کن.",Toast.LENGTH_LONG).show();return@setOnClickListener}
            val a=CompanionTripStore.friends(this@MainActivity);val id=(a.maxOfOrNull{it.id}?:0)+1
            a.add(FriendEntry(id,nm,phone.text.toString().trim(),last.text.toString().trim(),dt));CompanionTripStore.saveFriends(this@MainActivity,a);CompanionTripStore.schedule(this@MainActivity,"friend",id,at)
            name.setText("");phone.setText("");last.setText("");next.setText("");drawFriends(list)
        }},matchWidth())
        drawFriends(list);p.addView(list,matchWidth());return p
    }
    private fun validIsoDate(v:String)=try{val a=v.split("-").map{it.toInt()};if(a.size!=3)false else Calendar.getInstance().run{clear();set(a[0],a[1]-1,a[2]);get(Calendar.YEAR)==a[0]&&get(Calendar.MONTH)==a[1]-1&&get(Calendar.DAY_OF_MONTH)==a[2]}}catch(_:Exception){false}
    private fun drawFriends(list:LinearLayout){list.removeAllViews();CompanionTripStore.friends(this).sortedBy{it.nextMeeting}.forEach{e->
        val friendRow=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL}
        friendRow.addView(TextView(this@MainActivity).apply{text="نام دوست: ${e.name}";textSize=16f},matchWidth())
        friendRow.addView(TextView(this@MainActivity).apply{text="شماره موبایل: ${e.phone}";textSize=14f;setTypeface(null,android.graphics.Typeface.BOLD)},matchWidth())
        if(e.phone.isNotBlank()) friendRow.addView(Button(this@MainActivity).apply{text="تماس";setOnClickListener{startActivity(Intent(Intent.ACTION_DIAL,Uri.parse("tel:"+Uri.encode(e.phone))))}})
        friendRow.addView(TextView(this@MainActivity).apply{text="آخرین دیدار: ${e.lastMeeting} · دیدار بعدی: ${e.nextMeeting}";textSize=16f},matchWidth())
        list.addView(friendRow,matchWidth())
        list.addView(Button(this).apply{text="حذف";setOnClickListener{CompanionTripStore.cancel(this@MainActivity,"friend",e.id);val a=CompanionTripStore.friends(this@MainActivity);a.removeAll{it.id==e.id};CompanionTripStore.saveFriends(this@MainActivity,a);drawFriends(list)}})
    };if(list.childCount==0)list.addView(TextView(this).apply{text="دوستی ثبت نشده است"})}
    private fun buildTripsPanel():LinearLayout{
        val p=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL}
        val date=EditText(this).apply{hint="تاریخ سفر · YYYY-MM-DD"}
        val dest=EditText(this).apply{hint="مقصد"}
        val days=EditText(this).apply{hint="مدت سفر به روز";inputType=2}
        val hour=visibleTimeField("ساعت","09")
        val minute=visibleTimeField("دقیقه","00")
        val timeRow=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL;gravity=Gravity.CENTER;layoutDirection=View.LAYOUT_DIRECTION_LTR
            addView(hour,LinearLayout.LayoutParams(82,58));addView(TextView(this@MainActivity).apply{text=":";textSize=26f;gravity=Gravity.CENTER},LinearLayout.LayoutParams(32,58));addView(minute,LinearLayout.LayoutParams(82,58))}
        val list=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL}
        listOf(date,dest,days).forEach{p.addView(it,matchWidth())}
        p.addView(TextView(this).apply{text="ساعت سفر";gravity=Gravity.CENTER},matchWidth())
        p.addView(timeRow,matchWidth())
        p.addView(Button(this).apply{text="ثبت سفر و هشدار روزانه از 5 روز قبل";setOnClickListener{
            val dt=date.text.toString().trim();val d=dest.text.toString().trim();val n=days.text.toString().toIntOrNull()
            val hh=hour.text.toString().toIntOrNull();val mm=minute.text.toString().toIntOrNull()
            val at=if(hh!=null&&mm!=null&&hh in 0..23&&mm in 0..59) CompanionTripStore.tripReminderTime(dt,hh,mm) else 0L
            if(!validIsoDate(dt)||d.isBlank()||n==null||n !in 1..365||hh==null||hh !in 0..23||mm==null||mm !in 0..59||at<=System.currentTimeMillis()){Toast.makeText(this@MainActivity,"تاریخ، ساعت، مقصد و مدت سفر را درست وارد کن؛ سفر باید دست‌کم 5 روز آینده باشد.",Toast.LENGTH_LONG).show();return@setOnClickListener}
            val a=CompanionTripStore.trips(this@MainActivity);val id=(a.maxOfOrNull{it.id}?:0)+1
            a.add(TripEntry(id,dt,d,n,"",hh,mm));CompanionTripStore.saveTrips(this@MainActivity,a);CompanionTripStore.schedule(this@MainActivity,"trip",id,at)
            date.setText("");dest.setText("");days.setText("");hour.setText("09");minute.setText("00");drawTrips(list)
        }},matchWidth())
        drawTrips(list);p.addView(list,matchWidth());return p
    }
    private fun drawTrips(list:LinearLayout){list.removeAllViews();CompanionTripStore.trips(this).sortedBy{it.date}.forEach{e->
        list.addView(TextView(this).apply{text="${e.destination} · ${e.date} · ${"%02d:%02d".format(e.hour,e.minute)} · ${e.days} روز";textSize=16f},matchWidth())
        list.addView(Button(this).apply{text="حذف";setOnClickListener{CompanionTripStore.cancel(this@MainActivity,"trip",e.id);val a=CompanionTripStore.trips(this@MainActivity);a.removeAll{it.id==e.id};CompanionTripStore.saveTrips(this@MainActivity,a);drawTrips(list)}})
    };if(list.childCount==0)list.addView(TextView(this).apply{text="سفری ثبت نشده است"})}
    private fun recordButton(section:String)=Button(this).apply{text="● ضبط صدا";setTextColor(0xFFFFFFFF.toInt());setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xFFD32F2F.toInt()));setOnClickListener{toggleVoiceRecording(section,this)}}
    private fun toggleVoiceRecording(section:String,button:Button){
        if(voiceRecorder!=null){try{voiceRecorder?.stop()}catch(_:Exception){};voiceRecorder?.release();voiceRecorder=null;recordBlink?.cancel();recordBlink=null;activeRecordButton?.animate()?.cancel();activeRecordButton?.alpha=1f;activeRecordButton?.text="●";activeRecordButton=null
            val path=settingsPrefs().getString("recorded_${activeRecordSection}","")?: ""
            if(File(path).exists()){
                if(activeRecordSection=="آلارم"){selectedSoundUri=Uri.fromFile(File(path)).toString();soundLabel.text="صدای ضبط‌شده انتخاب شد";alarmVoicePlayButton?.parent?.let{(it as? View)?.visibility=View.VISIBLE}}
                if(activeRecordSection=="تولد عزیزان"){birthdaySoundUri=Uri.fromFile(File(path)).toString();birthdaySoundLabel.text="صدای ضبط‌شده انتخاب شد";birthdayPlaybackButton?.visibility=View.VISIBLE}
                if(activeRecordSection=="یادآوری چک"){chequeVoiceRowView?.visibility=View.VISIBLE}
            }
            Toast.makeText(this,"ضبط در بخش ${activeRecordSection} ذخیره شد.",Toast.LENGTH_SHORT).show();return}
        if(checkSelfPermission(android.Manifest.permission.RECORD_AUDIO)!=android.content.pm.PackageManager.PERMISSION_GRANTED){requestPermissions(arrayOf(android.Manifest.permission.RECORD_AUDIO),813);Toast.makeText(this,"اجازه میکروفون را بده و دوباره ضبط را بزن.",Toast.LENGTH_LONG).show();return}
        try{val dir=File(sharedDataRoot(),section).apply{mkdirs()};val file=File(dir,"ضبط_${System.currentTimeMillis()}.m4a")
            voiceRecorder=android.media.MediaRecorder().apply{setAudioSource(android.media.MediaRecorder.AudioSource.MIC);setOutputFormat(android.media.MediaRecorder.OutputFormat.MPEG_4);setAudioEncoder(android.media.MediaRecorder.AudioEncoder.AAC);setAudioSamplingRate(44100);setAudioEncodingBitRate(192000);setAudioChannels(1);setOutputFile(file.absolutePath);prepare();start()}
            activeRecordSection=section;activeRecordButton=button;button.text="●";recordBlink=android.animation.ObjectAnimator.ofFloat(button,"alpha",1f,0.2f).apply{duration=450;repeatMode=android.animation.ValueAnimator.REVERSE;repeatCount=android.animation.ValueAnimator.INFINITE;start()};settingsPrefs().edit().putString("recorded_${section}",file.absolutePath).apply()
        }catch(e:Exception){voiceRecorder?.release();voiceRecorder=null;Toast.makeText(this,"ضبط صدا آغاز نشد.",Toast.LENGTH_LONG).show()}
    }

    private fun buildSportPanel():LinearLayout{
        val p=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL};p.addView(sectionTitle("برنامه ورزشی هفتگی"))
        val days=listOf("شنبه","یکشنبه","دوشنبه","سه‌شنبه","چهارشنبه","پنجشنبه","جمعه")
        val picker=Spinner(this).apply{adapter=ArrayAdapter(this@MainActivity,android.R.layout.simple_spinner_dropdown_item,days);onItemSelectedListener=object:android.widget.AdapterView.OnItemSelectedListener{
            override fun onNothingSelected(parent:android.widget.AdapterView<*>?){}
            override fun onItemSelected(parent:android.widget.AdapterView<*>?,v:View?,pos:Int,id:Long){sportDay=pos+1;refreshSport(p)}
        }}
        p.addView(picker,matchWidth())
        p.addView(Button(this).apply{text="تنظیم حداکثر 10 حرکت";setOnClickListener{editSport(p)}},matchWidth())
        p.addView(Button(this).apply{text="تاریخچه و نمودار پیشرفت";setOnClickListener{sportHistory()}},matchWidth())
        refreshSport(p);return p
    }
    private fun refreshSport(p:LinearLayout){
        p.findViewWithTag<View>("sports_today")?.let{p.removeView(it)}
        val box=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;tag="sports_today"}
        val moves=ExtraFeatureStore.plans(this)[sportDay]?: mutableListOf()
        box.addView(TextView(this).apply{text="حرکات امروز: "+moves.size;textSize=17f},matchWidth())
        moves.forEach{move->val row=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL}
            row.addView(TextView(this).apply{text=move.name+" · "+move.sets+" نوبت × "+move.reps;textSize=14f},LinearWeight())
            row.addView(Button(this).apply{text="ثبت";setOnClickListener{logMove(move)}});box.addView(row,matchWidth())}
        box.addView(Button(this).apply{text="انجام شد ✓";setOnClickListener{
            val a=ExtraFeatureStore.sessions(this@MainActivity);a.add(SportSession(sportDay,System.currentTimeMillis(),"__DONE__",1,1));ExtraFeatureStore.saveSessions(this@MainActivity,a)
            val next=if(sportDay==7)1 else sportDay+1;Toast.makeText(this@MainActivity,"تمرین ثبت شد. روز بعد: "+daysName(next),Toast.LENGTH_LONG).show()
        }},matchWidth())
        box.addView(TextView(this).apply{text="روز بعد در نوبت: "+daysName(if(sportDay==7)1 else sportDay+1);gravity=Gravity.CENTER},matchWidth());p.addView(box,matchWidth())
    }
    private fun daysName(d:Int)=listOf("شنبه","یکشنبه","دوشنبه","سه‌شنبه","چهارشنبه","پنجشنبه","جمعه")[d-1]
    private fun editSport(p:LinearLayout){
        val old=ExtraFeatureStore.plans(this)[sportDay]?:mutableListOf()
        val e=EditText(this).apply{hint="هر خط: نام حرکت | نوبت | تکرار هر نوبت";minLines=8;gravity=Gravity.TOP or Gravity.RIGHT;setText(old.joinToString("\n"){it.name+" | "+it.sets+" | "+it.reps})}
        AlertDialog.Builder(this).setTitle("حداکثر 10 حرکت").setView(e).setNegativeButton("لغو",null).setPositiveButton("ذخیره"){_,_->
            val lines=e.text.toString().lines().filter{it.isNotBlank()};if(lines.size>10){Toast.makeText(this,"حداکثر 10 حرکت",0).show();return@setPositiveButton}
            val moves=mutableListOf<SportMove>();for(line in lines){val x=line.split("|").map{it.trim()};val a=x.getOrNull(1)?.toIntOrNull();val b=x.getOrNull(2)?.toIntOrNull()
                if(x.size!=3||x[0].isBlank()||a==null||a !in 1..100||b==null||b !in 1..1000){Toast.makeText(this,"قالب: نام | نوبت | تکرار",1).show();return@setPositiveButton}
                moves.add(SportMove(x[0],a,b))}
            val plans=ExtraFeatureStore.plans(this);plans[sportDay]=moves;ExtraFeatureStore.savePlans(this,plans);refreshSport(p)
        }.show()
    }
    private fun logMove(move:SportMove){
        val a=EditText(this).apply{hint="تعداد نوبت";inputType=2;setText(move.sets.toString())};val b=EditText(this).apply{hint="تکرار در هر نوبت";inputType=2;setText(move.reps.toString())}
        val v=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;addView(a,matchWidth());addView(b,matchWidth())}
        AlertDialog.Builder(this).setTitle("ثبت "+move.name).setView(v).setNegativeButton("لغو",null).setPositiveButton("ثبت انجام شد"){_,_->
            val sets=a.text.toString().toIntOrNull();val reps=b.text.toString().toIntOrNull()
            if(sets==null||sets !in 1..100||reps==null||reps !in 1..1000)Toast.makeText(this,"عدد معتبر وارد کن",0).show()
            else{val all=ExtraFeatureStore.sessions(this);all.add(SportSession(sportDay,System.currentTimeMillis(),move.name,sets,reps));ExtraFeatureStore.saveSessions(this,all);Toast.makeText(this,"ثبت شد",0).show()}
        }.show()
    }
    private fun sportHistory(){
        val all=ExtraFeatureStore.sessions(this);val now=System.currentTimeMillis()
        fun sum(days:Long)=all.filter{it.moveName!="__DONE__"&&now-it.at<=days*86400000L}.sumOf{it.sets*it.reps}
        val msg="تکرار ثبت‌شده\nهفته: "+sum(7)+"\nماه: "+sum(30)+"\nسال: "+sum(365)+"\nروزهای تکمیل‌شده: "+all.count{it.moveName=="__DONE__"}
        val v=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(18,12,18,8);addView(TextView(this@MainActivity).apply{text=msg;textSize=17f},matchWidth())}
        val graph=object:View(this){val paint=android.graphics.Paint(3);override fun onDraw(c:android.graphics.Canvas){val vals=listOf(sum(7),sum(30),sum(365)).map{it.toFloat()};val max=(vals.maxOrNull()?:1f).coerceAtLeast(1f);vals.forEachIndexed{i,n->val w=width/4f;val h=(height-50)*n/max;paint.color=0xFF159A9C.toInt();c.drawRect(w*(i+1),height.toFloat()-35f-h,w*(i+2)-12f,height.toFloat()-35f,paint);paint.color=0xFF17324D.toInt();paint.textSize=22f;c.drawText(listOf("هفته","ماه","سال")[i],w*(i+1),height-5f,paint)}}}
        v.addView(graph,LinearLayout.LayoutParams(-1,220));AlertDialog.Builder(this).setTitle("پیشرفت ورزشی").setView(v).setPositiveButton("بستن",null).show()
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
                selectedDateLabel.text = "%04d/%02d/%02d\\n%04d/%02d/%02d".format(
                    year.value, month.value, day.value, g[0], g[1], g[2]
                )
                selectedDateLabel.textSize = 17f
                selectedDateLabel.setTypeface(null, android.graphics.Typeface.BOLD)
            }
            .show()
    }

    @Deprecated("Legacy ringtone picker result")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if ((requestCode == 731 || requestCode == 732) && resultCode == Activity.RESULT_OK) {
            val uri = data?.getParcelableExtra<Uri>(RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
            if (requestCode == 731) { selectedSoundUri = uri?.toString().orEmpty(); soundLabel.text = if (selectedSoundUri.isBlank()) "آهنگ: صدای پیش‌فرض گوشی" else "آهنگ اختصاصی انتخاب شد" }
            else { birthdaySoundUri = uri?.toString().orEmpty(); if (::birthdaySoundLabel.isInitialized) birthdaySoundLabel.text = if (birthdaySoundUri.isBlank()) "آهنگ مخصوص: صدای پیش‌فرض" else "آهنگ مخصوص انتخاب شد"; Toast.makeText(this, "آهنگ تولد انتخاب شد", Toast.LENGTH_SHORT).show() }
        }
    }

    private fun addAlarm() {
        val now = Calendar.getInstance()
        val at = (selectedDate?.clone() as? Calendar) ?: Calendar.getInstance()
        val wantedMonthDay = monthDayInput.text.toString().toIntOrNull() ?: 1
        val chosenMonths = monthChecks.mapIndexedNotNull { i, cb -> if (cb.isChecked) i + 1 else null }
        val hour = hourInput.text.toString().toIntOrNull()
        val minute = minuteInput.text.toString().toIntOrNull()
        if (hour == null || hour !in 0..23 || minute == null || minute !in 0..59) {
            Toast.makeText(this, "ساعت یا دقیقه معتبر نیست.", Toast.LENGTH_SHORT).show()
            return
        }
        if (repeat.selectedItemPosition == 2) {
            if (wantedMonthDay !in 1..31 || chosenMonths.isEmpty()) { Toast.makeText(this, "روز معتبر و حداقل یک ماه را انتخاب کن.", Toast.LENGTH_SHORT).show(); return }
            at.set(Calendar.DAY_OF_MONTH, 1)
            var attempts = 0
            while ((at.get(Calendar.MONTH) + 1) !in chosenMonths || wantedMonthDay > at.getActualMaximum(Calendar.DAY_OF_MONTH)) { at.add(Calendar.MONTH, 1); attempts++; if (attempts > 24) break }
            at.set(Calendar.DAY_OF_MONTH, wantedMonthDay)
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
            if (repeat.selectedItemPosition == 2) {
                at.add(Calendar.MONTH, 1); at.set(Calendar.DAY_OF_MONTH, 1)
                var attempts = 0
                while ((at.get(Calendar.MONTH) + 1) !in chosenMonths || wantedMonthDay > at.getActualMaximum(Calendar.DAY_OF_MONTH)) { at.add(Calendar.MONTH, 1); attempts++; if (attempts > 24) break }
                at.set(Calendar.DAY_OF_MONTH, wantedMonthDay)
            } else at.add(Calendar.DAY_OF_YEAR, 1)
        }

        val mode = when (repeat.selectedItemPosition) {
            1 -> "weekdays"
            2 -> "monthly"
            else -> "once"
        }
        val firstDay = settingsPrefs().getInt("firstDayOfWeek", Calendar.SATURDAY)
        val dayValues = (0..6).map { ((firstDay - 1 + it) % 7) + 1 }
        val chosenDays = when (mode) {
            "weekdays" -> dayChecks.mapIndexedNotNull { index, cb -> if (cb.isChecked) dayValues[index] else null }
            else -> emptyList()
        }
        if (mode == "weekdays" && chosenDays.isEmpty()) {
            Toast.makeText(this, "حداقل یک روز هفته را انتخاب کن.", Toast.LENGTH_LONG).show()
            return
        }
        val items = AlarmStore.load(this)
        val id = (items.maxOfOrNull { it.id } ?: 0) + 1
        val item = AlarmItem(id, hour, minute, mode, note.text.toString().trim(), at.timeInMillis, chosenDays, selectedSoundUri, if (mode == "monthly") chosenMonths else (1..12).toList())
        items.add(item)
        AlarmStore.save(this, items)
        AlarmStore.schedule(this, item)
        val nextDefault = items.filter { it.at > System.currentTimeMillis() }.maxByOrNull { it.at }
        val nextCalendar = Calendar.getInstance().apply {
            if (nextDefault != null) { timeInMillis = nextDefault.at; add(Calendar.MINUTE, 10) }
            else { set(Calendar.HOUR_OF_DAY, settingsPrefs().getInt("defaultAlarmStartHour", 9).coerceIn(0, 23)); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0) }
        }
        hourInput.setText("%02d".format(nextCalendar.get(Calendar.HOUR_OF_DAY)))
        minuteInput.setText("%02d".format(nextCalendar.get(Calendar.MINUTE)))
        if (item.note.isNotBlank()) saveTextRecord("آلارم", "یادداشت", item.note + "\nساعت: %02d:%02d".format(hour, minute))
        note.setText("")
        selectedSoundUri = ""
        soundLabel.text = "آهنگ: صدای پیش‌فرض گوشی"
        dayChecks.forEach { it.isChecked = true }
        monthChecks.forEach { it.isChecked = true }
        monthDayInput.setText("1")
        selectedDate = null
        selectedDateLabel.text = "تاریخ انتخاب نشده؛ آلارم برای نزدیک‌ترین نوبت تنظیم می‌شود."
        Toast.makeText(this, "آلارم ثبت شد", Toast.LENGTH_SHORT).show()
        renderAlarms()
    }

    private fun alarmCircle(isGear: Boolean, action: () -> Unit): View {
        return object : View(this) {
            private val p = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
            init { isClickable = true; contentDescription = if (isGear) "ویرایش آلارم" else "حذف آلارم"; setOnClickListener { action() } }
            override fun onDraw(c: android.graphics.Canvas) {
                val cx = width / 2f; val cy = height / 2f; val r = minOf(width, height) * .43f
                p.style = android.graphics.Paint.Style.FILL; p.color = 0xFF17324D.toInt(); c.drawCircle(cx, cy, r, p)
                p.style = android.graphics.Paint.Style.STROKE; p.strokeWidth = 2f; p.color = 0xFF6FA8C8.toInt(); c.drawCircle(cx, cy, r - 1f, p)
                p.style = android.graphics.Paint.Style.STROKE; p.strokeWidth = 3.2f; p.strokeCap = android.graphics.Paint.Cap.ROUND; p.color = android.graphics.Color.WHITE
                if (isGear) {
                    for (i in 0 until 8) { c.save(); c.rotate(i * 45f, cx, cy); c.drawLine(cx, cy-r*.62f, cx, cy-r*.28f, p); c.restore() }
                    p.style = android.graphics.Paint.Style.FILL; c.drawCircle(cx, cy, r*.34f, p)
                    p.color = 0xFF17324D.toInt(); c.drawCircle(cx, cy, r*.14f, p)
                } else {
                    val left = cx-r*.35f; val right = cx+r*.35f; val top=cy-r*.22f; val bottom=cy+r*.38f
                    c.drawLine(cx-r*.48f, top, cx+r*.48f, top, p); c.drawLine(cx-r*.22f, top-r*.16f, cx+r*.22f, top-r*.16f, p)
                    c.drawLine(left, top, left+r*.08f, bottom, p); c.drawLine(right, top, right-r*.08f, bottom, p)
                    c.drawLine(left+r*.08f, bottom, right-r*.08f, bottom, p)
                    c.drawLine(cx-r*.14f, top+r*.1f, cx-r*.14f, bottom-r*.08f, p); c.drawLine(cx+r*.14f, top+r*.1f, cx+r*.14f, bottom-r*.08f, p)
                }
            }
        }.apply { layoutParams = LinearLayout.LayoutParams(52, 52) }
    }

    private fun editAlarm(item: AlarmItem) {
        val panel = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(18, 8, 18, 4) }
        val hour = EditText(this).apply { hint = "ساعت"; inputType = android.text.InputType.TYPE_CLASS_NUMBER; setText("%02d".format(item.hour)) }
        val minute = EditText(this).apply { hint = "دقیقه"; inputType = android.text.InputType.TYPE_CLASS_NUMBER; setText("%02d".format(item.minute)) }
        val memo = EditText(this).apply { hint = "یادداشت آلارم"; minLines = 2; setText(item.note) }
        panel.addView(hour); panel.addView(minute); panel.addView(memo)
        AlertDialog.Builder(this).setTitle("ویرایش آلارم").setView(panel).setNegativeButton("انصراف", null)
            .setPositiveButton("ذخیره") { _, _ ->
                val h = hour.text.toString().toIntOrNull(); val m = minute.text.toString().toIntOrNull()
                if (h == null || h !in 0..23 || m == null || m !in 0..59) {
                    Toast.makeText(this, "ساعت یا دقیقه معتبر نیست.", Toast.LENGTH_SHORT).show(); return@setPositiveButton
                }
                AlarmStore.cancel(this, item.id)
                item.at = Calendar.getInstance().apply { timeInMillis = item.at; set(Calendar.HOUR_OF_DAY, h); set(Calendar.MINUTE, m); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0) }.timeInMillis
                if (item.at <= System.currentTimeMillis()) {
                    if (item.repeat == "monthly") {
                        val day = item.days.firstOrNull() ?: 1
                        val c = Calendar.getInstance(); c.add(Calendar.MONTH, 1); c.set(Calendar.DAY_OF_MONTH, minOf(day, c.getActualMaximum(Calendar.DAY_OF_MONTH)))
                        c.set(Calendar.HOUR_OF_DAY, h); c.set(Calendar.MINUTE, m); item.at = c.timeInMillis
                    } else item.at += 24L * 60L * 60L * 1000L
                }
                item.note = memo.text.toString().trim()
                val all = AlarmStore.load(this); val idx = all.indexOfFirst { it.id == item.id }
                if (idx >= 0) all[idx] = item
                AlarmStore.save(this, all); AlarmStore.schedule(this, item); renderAlarms()
            }.show()
    }

    private fun renderAlarms() {
        alarmList.removeAllViews()
        val now = System.currentTimeMillis()
        val items = AlarmStore.load(this).filterNot { it.note.startsWith("BIRTHDAY#") }
            .sortedWith(compareBy<AlarmItem> { if (it.at > now) 0 else 1 }.thenBy { if (it.at > now) it.at else -it.at })
        if (items.isEmpty()) { alarmList.addView(TextView(this).apply { text = "هنوز آلارمی ثبت نشده است" }); return }
        items.forEach { item ->
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                layoutDirection = View.LAYOUT_DIRECTION_RTL
                setPadding(8, 5, 8, 5)
                background = android.graphics.drawable.GradientDrawable().apply {
                    setColor(0xFFF4F8FA.toInt())
                    cornerRadius = 16f
                    setStroke(2, 0xFF9FB8C8.toInt())
                }
            }
            val details = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER_VERTICAL or Gravity.RIGHT
            }
            val date = Calendar.getInstance().apply { timeInMillis = item.at }
            val j = gregorianToJalali(date.get(Calendar.YEAR), date.get(Calendar.MONTH) + 1, date.get(Calendar.DAY_OF_MONTH))
            val mode = when (item.repeat) {
                "weekdays" -> "هفتگی"
                "monthly" -> "روز " + (item.days.firstOrNull() ?: 1) + " · ماه‌ها: " + item.months.joinToString("، ")
                else -> "یک‌باره"
            }
            val dateRow = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL or Gravity.RIGHT
                layoutDirection = View.LAYOUT_DIRECTION_RTL
            }
            fun datePart(value: String, size: Float) = TextView(this).apply {
                text = value
                textSize = size
                gravity = Gravity.CENTER_VERTICAL
                textDirection = View.TEXT_DIRECTION_LTR
                setTypeface(null, android.graphics.Typeface.BOLD)
                setPadding(0, 0, 24, 0)
            }
            dateRow.addView(datePart("%d:%02d".format(item.hour, item.minute), 20f))
            dateRow.addView(datePart("%02d/%02d/%02d".format(j[0] % 100, j[1], j[2]), 17f))
            dateRow.addView(datePart("%02d/%02d/%02d".format(date.get(Calendar.YEAR) % 100, date.get(Calendar.MONTH) + 1, date.get(Calendar.DAY_OF_MONTH)), 17f))
            details.addView(dateRow, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
            details.addView(TextView(this).apply { text = mode; textSize = 14f; gravity = Gravity.RIGHT })
            if (item.repeat == "weekdays") {
                val firstDay = settingsPrefs().getInt("firstDayOfWeek", Calendar.SATURDAY)
                val daysRow = LinearLayout(this@MainActivity).apply { orientation = LinearLayout.HORIZONTAL; layoutDirection = View.LAYOUT_DIRECTION_RTL }
                repeat(7) { index ->
                    val dayValue = ((firstDay - 1 + index) % 7) + 1
                    val selected = dayValue in item.days
                    daysRow.addView(TextView(this@MainActivity).apply {
                        text = (index + 1).toString(); gravity = Gravity.CENTER; textSize = 13f
                        setTextColor(if (selected) android.graphics.Color.WHITE else 0xFF388E3C.toInt())
                        background = squareToggleBackground(selected)
                    }, LinearLayout.LayoutParams(38, 38).apply { setMargins(2, 3, 2, 3) })
                }
                details.addView(daysRow)
            }
            val noteText = TextView(this).apply {
                text = item.note
                textSize = 17f
                setTextColor(android.graphics.Color.RED)
                setTypeface(null, android.graphics.Typeface.BOLD)
                gravity = Gravity.RIGHT
                setPadding(0, 2, 0, 0)
                setSingleLine(true)
                maxLines = 1
                ellipsize = android.text.TextUtils.TruncateAt.END
                if (item.note.isNotBlank()) {
                    isClickable = true
                    setOnClickListener {
                        val fullNote = TextView(this@MainActivity).apply {
                            text = item.note
                            textSize = 32f
                            gravity = Gravity.RIGHT
                            setTextColor(0xFF202020.toInt())
                            setPadding(24, 24, 24, 24)
                            textDirection = View.TEXT_DIRECTION_FIRST_STRONG_RTL
                        }
                        val noteScroll = ScrollView(this@MainActivity).apply {
                            addView(fullNote)
                        }
                        AlertDialog.Builder(this@MainActivity)
                            .setTitle("یادداشت آلارم")
                            .setView(noteScroll)
                            .setPositiveButton("بستن", null)
                            .show()
                    }
                }
            }
            details.addView(noteText)
            val actions = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL }
            actions.addView(alarmCircle(true) { editAlarm(item) })
            actions.addView(alarmCircle(false) {
                AlarmStore.cancel(this@MainActivity, item.id)
                val all = AlarmStore.load(this@MainActivity)
                all.removeAll { it.id == item.id }
                AlarmStore.save(this@MainActivity, all)
                renderAlarms()
            })
            card.addView(actions, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { gravity = Gravity.TOP })
            card.addView(details, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            alarmList.addView(card, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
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
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                layoutDirection = View.LAYOUT_DIRECTION_RTL
                setPadding(8, 5, 8, 5)
                background = android.graphics.drawable.GradientDrawable().apply {
                    setColor(0xFFF4F8FA.toInt())
                    cornerRadius = 16f
                    setStroke(2, 0xFF9FB8C8.toInt())
                }
            }
            val details = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_VERTICAL or Gravity.RIGHT }
            val alert = Calendar.getInstance().apply { timeInMillis = reminder.at }
            val alertDate = gregorianToJalali(alert.get(Calendar.YEAR), alert.get(Calendar.MONTH) + 1, alert.get(Calendar.DAY_OF_MONTH))
            val titleWithoutVoice = reminder.title.substringBefore(" · صدا:")
            val parts = titleWithoutVoice.split(" · ")
            val bankLine = parts.getOrNull(0).orEmpty()
            val amountLine = parts.getOrNull(1).orEmpty().replace(Regex("\\s*سررسید:?\\s*"), " ").trim()
            val dueLine = parts.drop(3).joinToString(" · ").ifBlank { parts.getOrNull(2).orEmpty() }
            val dateRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL or Gravity.RIGHT; layoutDirection = View.LAYOUT_DIRECTION_RTL }
            dateRow.addView(TextView(this).apply {
                text = "%02d:%02d".format(alert.get(Calendar.HOUR_OF_DAY), alert.get(Calendar.MINUTE))
                textSize = 19f; setTypeface(null, android.graphics.Typeface.BOLD); textDirection = View.TEXT_DIRECTION_LTR
                setPadding(0, 0, 18, 0)
            })
            dateRow.addView(TextView(this).apply {
                text = "%02d/%02d/%02d".format(alertDate[0] % 100, alertDate[1], alertDate[2])
                textSize = 16f; setTypeface(null, android.graphics.Typeface.BOLD); textDirection = View.TEXT_DIRECTION_LTR
                setPadding(0, 0, 18, 0)
            })
            details.addView(dateRow, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
            details.addView(TextView(this).apply {
                text = listOf(bankLine, amountLine).filter { it.isNotBlank() }.joinToString("   ")
                textSize = 16f; setTypeface(null, android.graphics.Typeface.BOLD); gravity = Gravity.RIGHT
                setSingleLine(true); ellipsize = android.text.TextUtils.TruncateAt.END
            })
            details.addView(TextView(this).apply {
                text = dueLine; textSize = 15f; setTypeface(null, android.graphics.Typeface.BOLD)
                gravity = Gravity.RIGHT; setTextColor(0xFFD32F2F.toInt())
                setSingleLine(true); ellipsize = android.text.TextUtils.TruncateAt.END
            })
            details.addView(TextView(this).apply { text = "هشدار: یک روز پیش از سررسید"; textSize = 12f; gravity = Gravity.RIGHT; setTextColor(0xFF527080.toInt()) })
            val actions = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL }
            val voicePath = reminder.title.substringAfter(" · صدا:", "").trim()
            if (voicePath.isNotBlank() && File(voicePath).exists()) {
                actions.addView(recorderCircle("sound") {
                    try { android.media.MediaPlayer().apply { setDataSource(voicePath); setOnPreparedListener { it.start() }; setOnCompletionListener { it.release() }; prepareAsync() } }
                    catch (_: Exception) { Toast.makeText(this@MainActivity, "پخش صدا ممکن نیست.", Toast.LENGTH_SHORT).show() }
                })
            }
            actions.addView(alarmCircle(false) {
                ChequeReminderStore.cancel(this@MainActivity, reminder.id)
                val all = ChequeReminderStore.load(this@MainActivity)
                all.removeAll { it.id == reminder.id }
                ChequeReminderStore.save(this@MainActivity, all)
                renderChequeReminders()
            })
            card.addView(actions, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { gravity = Gravity.TOP })
            card.addView(details, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            chequeRemindersList.addView(card, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
            chequeRemindersList.addView(View(this).apply { setBackgroundColor(0x22000000) }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 1))
        }
        if (entries.isEmpty()) chequeRemindersList.addView(TextView(this).apply { text = "یادآوری چکی ثبت نشده است" })
    }

    private fun sharedDataRoot(): File = if (settingsPrefs().getInt("storageMode",1)==0) File(filesDir,"آلارم رحیمی") else File(android.os.Environment.getExternalStorageDirectory(),"آلارم رحیمی")

    private fun ensureAppFolders() {
        if (android.os.Build.VERSION.SDK_INT >= 23 &&
            checkSelfPermission(android.Manifest.permission.WRITE_EXTERNAL_STORAGE) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(android.Manifest.permission.WRITE_EXTERNAL_STORAGE), 812)
            return
        }
        val root = sharedDataRoot()
        listOf("آلارم","یادآوری چک","کرنومتر","تایمر","تولد عزیزان","برنامه ورزشی").forEach { File(root,it).mkdirs() }
    }

    override fun onRequestPermissionsResult(requestCode:Int, permissions:Array<out String>, grantResults:IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if(requestCode==812 && grantResults.isNotEmpty() && grantResults[0]==android.content.pm.PackageManager.PERMISSION_GRANTED) {
            ensureAppFolders()
            Toast.makeText(this,"پوشهٔ اطلاعات در حافظهٔ مشترک آماده شد.",Toast.LENGTH_SHORT).show()
        }
    }

    private fun saveTextRecord(section:String, prefix:String, body:String) {
        try {
            if (android.os.Build.VERSION.SDK_INT >= 23 &&
                checkSelfPermission(android.Manifest.permission.WRITE_EXTERNAL_STORAGE) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                Toast.makeText(this,"برای ذخیره، اجازهٔ دسترسی به حافظه را فعال کن.",Toast.LENGTH_LONG).show()
                requestPermissions(arrayOf(android.Manifest.permission.WRITE_EXTERNAL_STORAGE), 812)
                return
            }
            val dir=File(sharedDataRoot(),section)
            dir.mkdirs()
            val stamp=SimpleDateFormat("yyyy-MM-dd_HH-mm-ss-SSS",Locale.US).format(java.util.Date())
            File(dir, "${prefix}_${stamp}.txt").writeText(body, Charsets.UTF_8)
            if(prefix=="یادداشت") dir.listFiles()?.filter{it.name.startsWith("یادداشت_") && it.isFile}?.sortedByDescending{it.name}?.let{files->File(dir,"فهرست_جدیدترین_یادداشت‌ها.txt").writeText(files.joinToString("\n"){it.name},Charsets.UTF_8)}
        } catch (_:Exception) { Toast.makeText(this,"ذخیره فایل انجام نشد.",Toast.LENGTH_SHORT).show() }
    }

    private fun timerPrefs() = getSharedPreferences("multi_timers", Context.MODE_PRIVATE)
    private fun loadMultiTimers() {
        try {
            val a=JSONArray(timerPrefs().getString("items","[]"))
            for(i in 0 until a.length()) {
                val o=a.getJSONObject(i)
                multiTimers.add(MultiTimer(o.getInt("id"),o.optString("name","تایمر"),o.optLong("remaining",0L),o.optLong("endAt",0L),o.optBoolean("running",false),o.optLong("duration",o.optLong("remaining",0L))))
            }
            multiTimers.filter { it.running && it.endAt <= System.currentTimeMillis() }.forEach { it.running=false;it.remaining=0L }
        } catch (_:Exception) { multiTimers.clear() }
    }
    private fun saveMultiTimers() {
        val a=JSONArray()
        multiTimers.forEach { a.put(JSONObject().put("id",it.id).put("name",it.name).put("remaining",it.remaining).put("endAt",it.endAt).put("running",it.running).put("duration",it.duration)) }
        timerPrefs().edit().putString("items",a.toString()).apply()
        val report=multiTimers.sortedBy { it.id }.joinToString("\n") { "${it.id} | ${it.name} | ${if(it.running) "در حال اجرا" else "متوقف"} | ${timerRemaining(it)}" }
        try { File(File(sharedDataRoot(),"تایمر").apply{mkdirs()},"فهرست_تایمرها.txt").writeText(report,Charsets.UTF_8) } catch (_:Exception) {}
    }
    private fun timerRemaining(t:MultiTimer):Long = if(t.running) (t.endAt-System.currentTimeMillis()).coerceAtLeast(0L) else t.remaining
    private fun timerText(ms:Long)=String.format(Locale.US,"%02d:%02d:%02d",ms/3600000L,(ms/60000L)%60,(ms/1000L)%60)
    private fun createMultiTimer() {
        val name=EditText(this).apply{hint="نام تایمر"}
        val mins=EditText(this).apply{hint="مدت به دقیقه";inputType=android.text.InputType.TYPE_CLASS_NUMBER}
        val box=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;addView(name,matchWidth());addView(mins,matchWidth())}
        AlertDialog.Builder(this).setTitle("ساخت تایمر").setView(box).setNegativeButton("لغو",null).setPositiveButton("ایجاد و شروع"){_,_->
            val m=mins.text.toString().toLongOrNull()
            if(m==null||m !in 1..1440){Toast.makeText(this,"مدت باید بین 1 تا 1440 دقیقه باشد.",Toast.LENGTH_SHORT).show();return@setPositiveButton}
            val id=(multiTimers.maxOfOrNull{it.id}?:0)+1
            val t=MultiTimer(id,name.text.toString().trim().ifBlank{"تایمر $id"},m*60000L,System.currentTimeMillis()+m*60000L,true,m*60000L)
            multiTimers.add(t);saveMultiTimers();saveTextRecord("تایمر","تایمر_${id}","${t.name}\nمدت: ${timerText(t.remaining)}");renderMultiTimers()
        }.show()
    }
    private fun renameMultiTimer(t:MultiTimer) {
        val e=EditText(this).apply{setText(t.name);selectAll()}
        AlertDialog.Builder(this).setTitle("تغییر نام تایمر").setView(e).setNegativeButton("لغو",null).setPositiveButton("ذخیره"){_,_->t.name=e.text.toString().trim().ifBlank{t.name};saveMultiTimers();renderMultiTimers()}.show()
    }
    private fun renderMultiTimers() {
        if(!::timerContainer.isInitialized)return
        timerContainer.removeAllViews(); timerValueViews.clear()
        multiTimers.sortedBy{it.id}.forEach { t ->
            val card=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(10,8,10,8);background=android.graphics.drawable.GradientDrawable().apply{setColor(0xFFEAF3F6.toInt());cornerRadius=16f;setStroke(1,0xFF9ABBC8.toInt())}}
            val head=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL;gravity=Gravity.CENTER_VERTICAL}
            head.addView(TextView(this).apply{text="${t.name}  (#${t.id})";textSize=16f;setTypeface(null,android.graphics.Typeface.BOLD)},LinearWeight())
            head.addView(Button(this).apply{text="نام";setOnClickListener{renameMultiTimer(t)}})
            card.addView(head,matchWidth())
            val value=TextView(this).apply{text=timerText(timerRemaining(t));textSize=25f;gravity=Gravity.CENTER;setTextColor(0xFF17324D.toInt())}
            timerValueViews[t.id]=value;card.addView(value,matchWidth())
            val actions=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL;weightSum=3f}
            actions.addView(Button(this).apply{text=if(t.running)"توقف" else "شروع";setOnClickListener{if(t.running){t.remaining=timerRemaining(t).coerceAtLeast(0L);t.running=false}else{if(t.remaining<=0L)t.remaining=t.duration;if(t.remaining>0L){t.endAt=System.currentTimeMillis()+t.remaining;t.running=true}};saveMultiTimers();renderMultiTimers()}},LinearLayout.LayoutParams(0,ViewGroup.LayoutParams.WRAP_CONTENT,1f))
            actions.addView(Button(this).apply{text="صفر";setOnClickListener{t.running=false;t.remaining=0L;saveMultiTimers();renderMultiTimers()}},LinearLayout.LayoutParams(0,ViewGroup.LayoutParams.WRAP_CONTENT,1f))
            actions.addView(Button(this).apply{text="حذف";setOnClickListener{multiTimers.removeAll{it.id==t.id};saveMultiTimers();renderMultiTimers()}},LinearLayout.LayoutParams(0,ViewGroup.LayoutParams.WRAP_CONTENT,1f))
            card.addView(actions,matchWidth());timerContainer.addView(card,matchWidth())
        }
        if(multiTimers.isEmpty())timerContainer.addView(TextView(this).apply{text="هنوز تایمری ساخته نشده است";gravity=Gravity.CENTER})
        refreshMultiTimers()
    }
    private fun refreshMultiTimers() {
        var changed=false
        multiTimers.forEach { t ->
            if(t.running && t.endAt<=System.currentTimeMillis()){t.running=false;t.remaining=0L;changed=true;Toast.makeText(this,"${t.name}: زمان تمام شد",Toast.LENGTH_SHORT).show()}
            timerValueViews[t.id]?.text=timerText(timerRemaining(t))
        }
        if(changed)saveMultiTimers()
    }

    private fun showTimerDialog() {
        val input = EditText(this).apply {
            hint = "مثلاً 10"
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

    private fun addBackButton(panel: LinearLayout) { }

    @Suppress("DEPRECATION")
    override fun onBackPressed() {
        if (::homePanel.isInitialized && homePanel.visibility != View.VISIBLE) showHome() else super.onBackPressed()
    }

    private fun sectionFolder(title:String):String = when(title) {
        "آلارم" -> "آلارم"
        "یادآوری چک" -> "یادآوری چک"
        "کرنومتر" -> "کرنومتر"
        "تایمر" -> "تایمر"
        "تولد عزیزان" -> "تولد عزیزان"
        "برنامه ورزشی" -> "برنامه ورزشی"
        else -> "آلارم"
    }

    private fun appendTextViews(view:View, out:MutableList<String>) {
        when(view) {
            is EditText -> view.text?.toString()?.trim()?.takeIf{it.isNotBlank()}?.let{out.add(it)}
            is Button -> Unit
            is TextView -> view.text?.toString()?.trim()?.takeIf{it.isNotBlank()}?.let{out.add(it)}
            is ViewGroup -> for(i in 0 until view.childCount) appendTextViews(view.getChildAt(i),out)
        }
    }

    private fun exportSection(panel:LinearLayout,title:String,share:Boolean) {
        val lines=mutableListOf<String>()
        lines.add("گزارش بخش: $title")
        lines.add("تاریخ ثبت: "+SimpleDateFormat("yyyy-MM-dd HH:mm:ss",Locale.US).format(java.util.Date()))
        appendTextViews(panel,lines)
        if(title=="کرنومتر") lines.add("زمان کل: "+formatWatch(currentWatchMs()))
        if(title=="تایمر") multiTimers.forEach{lines.add("${it.name} | ${if(it.running)"در حال اجرا" else "متوقف"} | ${timerText(timerRemaining(it))}")}
        val report=lines.distinct().joinToString("\n")
        saveTextRecord(sectionFolder(title),"گزارش_$title",report)
        if(share) {
            val send=Intent(Intent.ACTION_SEND).apply{type="text/plain";putExtra(Intent.EXTRA_SUBJECT,"گزارش $title");putExtra(Intent.EXTRA_TEXT,report)}
            startActivity(Intent.createChooser(send,"اشتراک‌گذاری گزارش متنی"))
        } else Toast.makeText(this,"اطلاعات در پوشهٔ آلارم رحیمی ذخیره شد.",Toast.LENGTH_SHORT).show()
    }

    private fun decorateSection(panel: LinearLayout, title: String, kind: String) {
        if (title != "ماشین‌حساب" && panel.childCount > 0 && panel.getChildAt(0) is TextView) panel.getChildAt(0).visibility = View.GONE
        if (panel.childCount > 1 && title == "درباره برنامه") panel.getChildAt(1).visibility = View.GONE
        if (panel.childCount > 2 && title == "درباره برنامه") panel.getChildAt(2).visibility = View.GONE
        panel.addView(LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER; setPadding(0, 10, 0, 14)
            addView(ArtworkView(this@MainActivity, kind), LinearLayout.LayoutParams(64, 64).apply { gravity = Gravity.CENTER })
            addView(TextView(this@MainActivity).apply { text = title; textSize = 22f; setTypeface(null, android.graphics.Typeface.BOLD); gravity = Gravity.CENTER; setTextColor(0xFF17324D.toInt()) }, matchWidth())
        }, 0)
        // Voice recording is only offered in alarm, cheque and birthday workflows.
        if(title in listOf("آلارم","یادآوری چک","کرنومتر","تایمر","تولد عزیزان","برنامه ورزشی","دوستان","سفر","درباره برنامه")) {
            val footer=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL;gravity=Gravity.CENTER;weightSum=2f}
            fun footerButton(label:String, action:()->Unit)=Button(this).apply{
                text=label; textSize=13f; isAllCaps=false
                setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xFFDCE8ED.toInt()))
                setTextColor(0xFF17324D.toInt());setOnClickListener{action()}
            }
            footer.addView(footerButton("ذخیره در حافظه"){exportSection(panel,title,false)},LinearLayout.LayoutParams(0,ViewGroup.LayoutParams.WRAP_CONTENT,1f).apply{setMargins(4,12,4,8)})
            footer.addView(footerButton("اشتراک‌گذاری"){exportSection(panel,title,true)},LinearLayout.LayoutParams(0,ViewGroup.LayoutParams.WRAP_CONTENT,1f).apply{setMargins(4,12,4,8)})
            panel.addView(footer,matchWidth())
        }
        panel.addView(TextView(this).apply { text = "سازنده: فروشگاه رحیمی تبریز"; textSize = 13f; gravity = Gravity.CENTER; setPadding(0, 18, 0, 2) }, matchWidth())
        panel.addView(Button(this).apply { text = "www.tabvar.blogfa.com"; textSize = 15f; setTextColor(0xFFFFFFFF.toInt()); setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xFF087E8B.toInt())); setOnClickListener { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.tabvar.blogfa.com"))) } }, matchWidth())
    }

    private fun visibleTimeField(hintText: String, initial: String) = EditText(this).apply {
        hint = hintText; setText(initial); inputType = android.text.InputType.TYPE_CLASS_NUMBER
        textSize = 25f; gravity = Gravity.CENTER; setSingleLine(true)
        setTextColor(0xFF101820.toInt()); setHintTextColor(0xFF526777.toInt())
        textDirection = View.TEXT_DIRECTION_LTR; layoutDirection = View.LAYOUT_DIRECTION_LTR
        setPadding(4, 4, 4, 4); includeFontPadding = true
        background = android.graphics.drawable.GradientDrawable().apply { setColor(0xFFFFFFFF.toInt()); cornerRadius = 10f; setStroke(2, 0xFF1D6A85.toInt()) }
    }

    private fun formatWatch(ms: Long): String {
        val tenth = (ms / 100L) % 10L; val sec = (ms / 1000L) % 60L
        val min = (ms / 60000L) % 60L; val hour = ms / 3600000L
        return String.format(java.util.Locale.US, "%02d:%02d:%02d.%d", hour, min, sec, tenth)
    }
    private fun currentWatchMs() = watchElapsed + if (watchRunning) SystemClock.elapsedRealtime() - watchStartedAt else 0L
    private fun updateWatchDisplay() { if (::watch.isInitialized) watch.text = formatWatch(currentWatchMs()) }
    private fun recordLap() {
        if (!watchRunning && watchElapsed == 0L) { Toast.makeText(this, "ابتدا کرنومتر را شروع کن.", Toast.LENGTH_SHORT).show(); return }
        val now = currentWatchMs(); val previous = lapTimes.lastOrNull() ?: 0L
        lapTimes.add(now)
        val index = lapTimes.size
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; setPadding(0, 6, 0, 6) }
        val label = TextView(this).apply { text = index.toString() + " · " + formatWatch(now) + " · فاصله " + formatWatch(now-previous); textSize = 14f; setTextColor(0xFF102A43.toInt()) }
        row.addView(label, LinearWeight())
        row.addView(Button(this).apply { text = "نام"; setOnClickListener {
            val edit = EditText(this@MainActivity).apply { hint = "نام ورزشکار یا ردیف" }
            AlertDialog.Builder(this@MainActivity).setTitle("نام ردیف " + index).setView(edit).setNegativeButton("لغو", null).setPositiveButton("ذخیره") { _, _ -> label.text = index.toString() + " · " + edit.text.toString() + " · " + formatWatch(now) + " · فاصله " + formatWatch(now-previous) }.show()
        } })
        lapList.addView(row, matchWidth())
    }
    private fun shareLapReport() {
        if (lapTimes.isEmpty()) { Toast.makeText(this, "هنوز زمان مقطعی ثبت نشده است.", Toast.LENGTH_SHORT).show(); return }
        val lines = (0 until lapList.childCount).map { i -> ((lapList.getChildAt(i) as? LinearLayout)?.getChildAt(0) as? TextView)?.text?.toString().orEmpty() }
        val report = "نتیجه کرنومتر - آلارم رحیمی\n" + lines.joinToString("\n") + "\nزمان کل: " + formatWatch(currentWatchMs())
        val send = Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_SUBJECT, "نتیجه کرنومتر"); putExtra(Intent.EXTRA_TEXT, report) }
        startActivity(Intent.createChooser(send, "ارسال یا ذخیره نتیجه"))
    }

    private fun showHome() {
        sectionPanels.forEach { it.visibility = View.GONE }
        homePanel.visibility = View.VISIBLE
        mainScroll.post { mainScroll.scrollTo(0, 0) }
    }

    private fun showSection(panel: View) {
        homePanel.visibility = View.GONE
        sectionPanels.forEach { it.visibility = if (it === panel) View.VISIBLE else View.GONE }
        if (panel === calculatorPanel) {
            // The calculator has no section footer; hide only its decorative heading.
            // Keep the keypad and scientific-key strip visible.
            calculatorPanel.minimumHeight = 0
            calculatorPanel.layoutParams = calculatorPanel.layoutParams.apply {
                height = ViewGroup.LayoutParams.WRAP_CONTENT
            }
            // Keep all calculator children visible, including the number display.
        }
        mainScroll.post { mainScroll.scrollTo(0, 0); mainScroll.requestLayout() }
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
        card.addView(TextView(this).apply { text = label; textSize = 14f; gravity = Gravity.CENTER; setTextColor(0xFF17324D.toInt()); setPadding(0, 8, 0, 0) }, matchWidth())
        return card.also { it.layoutParams = LinearLayout.LayoutParams(0, 116, 1f).apply { setMargins(6, 6, 6, 6) } }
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
                "alarm" -> {
                    p.color=0xFF173B52.toInt(); p.style=android.graphics.Paint.Style.FILL
                    c.drawRoundRect(-34f,-34f,34f,34f,15f,15f,p)
                    p.color=0xFFF7FBFC.toInt(); c.drawCircle(0f,0f,26f,p)
                    p.style=android.graphics.Paint.Style.STROKE; p.strokeWidth=3f; p.color=0xFF2D7185.toInt()
                    c.drawCircle(0f,0f,21f,p); c.drawLine(0f,0f,0f,-14f,p); c.drawLine(0f,0f,12f,7f,p)
                    p.style=android.graphics.Paint.Style.FILL; p.color=0xFFC69A52.toInt(); c.drawCircle(0f,0f,3.5f,p)
                }
                "cheque" -> { c.drawRoundRect(-27f, -36f, 27f, 36f, 7f, 7f, p); c.drawLine(-15f, -17f, 15f, -17f, p); c.drawLine(-15f, -3f, 15f, -3f, p); c.drawLine(-15f, 11f, 4f, 11f, p); p.color = 0xFF28A6A1.toInt(); c.drawCircle(17f, 23f, 12f, p) }
                "birthday" -> { c.drawCircle(0f,0f,28f,p); c.drawArc(-25f,-25f,25f,25f,190f,160f,false,p); c.drawLine(-16f,-35f,-25f,-43f,p); c.drawLine(16f,-35f,25f,-43f,p) }
                "sport" -> { c.drawCircle(-13f,-28f,8f,p); c.drawLine(-10f,-17f,5f,5f,p); c.drawLine(0f,-8f,-23f,8f,p); c.drawLine(4f,4f,25f,-8f,p); c.drawLine(5f,5f,20f,29f,p); c.drawLine(5f,5f,-15f,29f,p) }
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

    private fun gregorianToday(): String {
        val c = Calendar.getInstance()
        return "میلادی: %04d/%02d/%02d".format(c.get(Calendar.YEAR), c.get(Calendar.MONTH)+1, c.get(Calendar.DAY_OF_MONTH))
    }

    private fun jalaliToday(): String {
        val c = Calendar.getInstance()
        val j = gregorianToJalali(c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1, c.get(Calendar.DAY_OF_MONTH))
        val s = "%04d/%02d/%02d".format(j[0], j[1], j[2])
        return "امروز: " + s.map { if (it in '0'..'9') "0123456789"[it - '0'] else it }.joinToString("")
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



    private var lockDialogShowing = false
    override fun onStop() { super.onStop(); settingsPrefs().edit().putLong("lastBackgroundAt",System.currentTimeMillis()).apply() }
    override fun onStart() {
        super.onStart()
        if(settingsPrefs().getString("passwordHash",null)!=null) {
            val timeout=settingsPrefs().getInt("lockTimeout",0)*60000L
            val last=settingsPrefs().getLong("lastBackgroundAt",0L)
            if(pendingLockoutActive() || timeout==0L || (last>0L && System.currentTimeMillis()-last>=timeout)) showUnlockDialog()
        }
    }
    private fun pendingLockoutActive() = settingsPrefs().getLong("lockoutUntil",0L)>System.currentTimeMillis()
    private fun deriveSecret(value:String,salt:ByteArray):ByteArray {
        val spec=javax.crypto.spec.PBEKeySpec(value.toCharArray(),salt,120000,256)
        return javax.crypto.SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
    }
    private fun showUnlockDialog() {
        if(lockDialogShowing || isFinishing) return
        lockDialogShowing=true
        val p=settingsPrefs()
        val until=p.getLong("lockoutUntil",0L)
        if(until>System.currentTimeMillis()){
            val remain=until-System.currentTimeMillis()
            val msg="برای امنیت، ورود موقتاً محدود شده است.\nزمان باقی‌مانده: "+android.text.format.DateUtils.formatElapsedTime(remain/1000)
            AlertDialog.Builder(this).setTitle("ACCESS DENIED").setMessage(msg).setPositiveButton("بازیابی با سؤال امنیتی"){_,_->lockDialogShowing=false;showRecoveryDialog()}.setCancelable(false).show()
            return
        }
        val pin=p.getString("passwordMode","pin")=="pin"
        val requiredLength=if(pin) 4 else p.getInt("passwordLength",0)
        val input=EditText(this).apply{
            hint=if(pin)"پین چهاررقمی" else "رمز عبور"
            inputType=if(pin) android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_VARIATION_PASSWORD else android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD
            imeOptions=android.view.inputmethod.EditorInfo.IME_ACTION_DONE
            textSize=24f;gravity=Gravity.CENTER;setSingleLine(true)
            if(requiredLength>0) filters=arrayOf(android.text.InputFilter.LengthFilter(requiredLength))
        }
        val art=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;gravity=Gravity.CENTER;setPadding(12,10,12,8)
            addView(ArtworkView(this@MainActivity,"alarm"),LinearLayout.LayoutParams(96,96))
            addView(TextView(this@MainActivity).apply{text="🔒";textSize=30f;gravity=Gravity.CENTER},matchWidth())
        }
        val denied=TextView(this).apply{text="";textSize=16f;gravity=Gravity.CENTER;setTextColor(0xFFD32F2F.toInt())}
        val box=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;addView(art,matchWidth());addView(input,matchWidth());addView(denied,matchWidth())}
        val dialog=AlertDialog.Builder(this).setTitle("آلارم رحیمی").setView(box).setCancelable(false).setNeutralButton("بازیابی رمز",null).create()
        var checking=false
        fun verifyPassword(){
            val value=input.text.toString()
            if(checking || value.isEmpty() || (requiredLength>0 && value.length!=requiredLength)) return
            checking=true
            denied.text=""
            input.isEnabled=false
            Thread {
                val valid=try{
                    val salt=android.util.Base64.decode(p.getString("passwordSalt",""),android.util.Base64.DEFAULT)
                    val expected=android.util.Base64.decode(p.getString("passwordHash",""),android.util.Base64.DEFAULT)
                    java.security.MessageDigest.isEqual(expected,deriveSecret(value,salt))
                }catch(_:Exception){false}
                runOnUiThread {
                    if(isFinishing || !dialog.isShowing) return@runOnUiThread
                    if(valid){
                        p.edit().putLong("lastBackgroundAt",0L).putInt("failedAttempts",0).putLong("lockoutUntil",0L).apply()
                        lockDialogShowing=false;dialog.dismiss();Toast.makeText(this,"OK",Toast.LENGTH_SHORT).show()
                    }else{
                        val count=p.getInt("failedAttempts",0)+1
                        val edit=p.edit().putInt("failedAttempts",count)
                        try{android.media.RingtoneManager.getRingtone(this,android.media.RingtoneManager.getDefaultUri(android.media.RingtoneManager.TYPE_NOTIFICATION))?.play()}catch(_:Exception){}
                        denied.text="ACCESS DENIED · رمز نادرست است"
                        input.isEnabled=true;input.setText("")
                        checking=false
                        if(count>=5){
                            val stage=p.getInt("lockStage",0).coerceIn(0,3)
                            val durations=longArrayOf(1L,7L,30L,60L)
                            val untilNow=System.currentTimeMillis()+durations[stage]*86400000L
                            edit.putInt("failedAttempts",0).putLong("lockoutUntil",untilNow).putInt("lockStage",(stage+1).coerceAtMost(3))
                            edit.apply()
                            Toast.makeText(this,"پس از پنج تلاش ناموفق، ورود موقتاً محدود شد. بازیابی امن در دسترس است.",Toast.LENGTH_LONG).show()
                            dialog.dismiss();lockDialogShowing=false;showUnlockDialog()
                        }else edit.apply()
                    }
                }
            }.start()
        }
        dialog.setOnShowListener{
            dialog.window?.setSoftInputMode(android.view.WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE)
            input.requestFocus()
            input.post { (getSystemService(Context.INPUT_METHOD_SERVICE) as android.view.inputmethod.InputMethodManager).showSoftInput(input,android.view.inputmethod.InputMethodManager.SHOW_IMPLICIT) }
            dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener{dialog.dismiss();lockDialogShowing=false;showRecoveryDialog()}
            input.setOnEditorActionListener { _, actionId, event ->
                val done=actionId==android.view.inputmethod.EditorInfo.IME_ACTION_DONE || (event?.let { it.keyCode==android.view.KeyEvent.KEYCODE_ENTER && it.action==android.view.KeyEvent.ACTION_UP } == true)
                if(done && requiredLength==0) verifyPassword()
                done
            }
            input.addTextChangedListener(object:android.text.TextWatcher{
                override fun beforeTextChanged(s:CharSequence?,start:Int,count:Int,after:Int){}
                override fun onTextChanged(s:CharSequence?,start:Int,before:Int,count:Int){
                    if(requiredLength>0 && s?.length==requiredLength) verifyPassword()
                }
                override fun afterTextChanged(s:android.text.Editable?){}
            })
        }
        dialog.show()
    }
        private fun showRecoveryDialog() {
        val p=settingsPrefs(); val question=p.getString("recoveryQuestion",null)
        if(question.isNullOrBlank()) { Toast.makeText(this,"سؤال بازیابی تنظیم نشده است.",Toast.LENGTH_LONG).show(); showUnlockDialog(); return }
        val answer=EditText(this).apply { hint=question }
        AlertDialog.Builder(this).setTitle("بازیابی رمز").setView(answer).setCancelable(false).setPositiveButton("بررسی"){_,_->
            val actual=java.security.MessageDigest.getInstance("SHA-256").digest(answer.text.toString().trim().lowercase(Locale.ROOT).toByteArray()).joinToString(""){"%02x".format(it)}
            if(actual==(p.getString("recoveryHash","")?: "")) { p.edit().remove("passwordHash").remove("passwordSalt").putLong("lastBackgroundAt",0L).putInt("failedAttempts",0).putInt("lockStage",0).putLong("lockoutUntil",0L).apply(); lockDialogShowing=false; Toast.makeText(this,"رمز حذف شد؛ رمز تازه را از تنظیمات تعیین کن.",Toast.LENGTH_LONG).show() }
            else { Toast.makeText(this,"پاسخ بازیابی نادرست است.",Toast.LENGTH_LONG).show(); showUnlockDialog() }
        }.setNegativeButton("بازگشت"){_,_->showUnlockDialog()}.show()
    }
    private fun copyFolderContents(source:File,dest:File) {
        if(!source.exists()) return
        dest.mkdirs()
        source.listFiles()?.forEach { child -> val target=File(dest,child.name); if(child.isDirectory) copyFolderContents(child,target) else child.copyTo(target,true) }
    }
    private fun applySavedSettings() {
        val p=settingsPrefs()
        val colors=intArrayOf(0xFFEAF3F8.toInt(),0xFFFFF5D6.toInt(),0xFFE7F3E8.toInt(),0xFFFFEBDD.toInt(),0xFFF0EAF8.toInt(),0xFF263238.toInt())
        mainScroll.setBackgroundColor(colors[p.getInt("theme",0).coerceIn(0,5)])
        applyTextSize(mainScroll,p.getInt("fontSize",17).toFloat())
        val fonts=arrayOf(android.graphics.Typeface.DEFAULT,android.graphics.Typeface.SERIF,android.graphics.Typeface.SANS_SERIF,android.graphics.Typeface.MONOSPACE)
        applyTypeface(mainScroll,fonts[p.getInt("typeface",0).coerceIn(0,3)])
        if(::note.isInitialized) note.setBackgroundColor(p.getInt("noteColor",0xFFFFFFFF.toInt()))
    }

    private fun settingsPrefs() = getSharedPreferences("rahimi_settings", MODE_PRIVATE)
    private fun showAppSettings() {
        val options = arrayOf("انتخاب زبان", "انتخاب تم برنامه", "اندازه نوشتار", "رنگ زمینه یادداشت‌ها", "نوع قلم", "مسیر ثبت در حافظه", "امنیت و رمز ورودی", "انتخاب روز اول هفته", "ساعت پیش‌فرض شروع ثبت هشدارها")
        AlertDialog.Builder(this).setTitle("تنظیمات آلارم رحیمی").setItems(options) { _, i ->
            when(i) { 0 -> chooseAppLanguage(); 1 -> chooseAppTheme(); 2 -> chooseTextSize(); 3 -> chooseNoteColor(); 4 -> chooseTypeface(); 5 -> chooseStoragePath(); 6 -> configureSecurity(); 7 -> chooseFirstDayOfWeek(); 8 -> chooseDefaultAlarmStartHour() }
        }.setNegativeButton("بستن", null).show()
    }
    private fun chooseDefaultAlarmStartHour() {
        val current = settingsPrefs().getInt("defaultAlarmStartHour", 9).coerceIn(0, 23)
        val picker = NumberPicker(this).apply { minValue = 0; maxValue = 23; value = current; setFormatter { "%02d".format(it) } }
        AlertDialog.Builder(this).setTitle("ساعت پیش‌فرض شروع ثبت هشدارها").setView(picker)
            .setPositiveButton("ذخیره") { _, _ ->
                settingsPrefs().edit().putInt("defaultAlarmStartHour", picker.value).apply()
                Toast.makeText(this, "ساعت پیش‌فرض ذخیره شد.", Toast.LENGTH_SHORT).show()
            }.setNegativeButton("انصراف", null).show()
    }
    private fun chooseFirstDayOfWeek() {
        val values = intArrayOf(Calendar.SATURDAY, Calendar.SUNDAY, Calendar.MONDAY, Calendar.TUESDAY, Calendar.WEDNESDAY, Calendar.THURSDAY, Calendar.FRIDAY)
        val labels = arrayOf("شنبه", "یکشنبه", "دوشنبه", "سه‌شنبه", "چهارشنبه", "پنجشنبه", "جمعه")
        val current = settingsPrefs().getInt("firstDayOfWeek", Calendar.SATURDAY)
        AlertDialog.Builder(this).setTitle("روز اول هفته").setSingleChoiceItems(labels, values.indexOf(current).coerceAtLeast(0)) { d, i ->
            settingsPrefs().edit().putInt("firstDayOfWeek", values[i]).apply()
            d.dismiss()
            renderAlarms()
        }.setNegativeButton("انصراف", null).show()
    }
    private fun squareToggleBackground(selected: Boolean): android.graphics.drawable.GradientDrawable =
        android.graphics.drawable.GradientDrawable().apply { cornerRadius = 7f; setColor(if (selected) 0xFF43A047.toInt() else 0xFFEAF4EA.toInt()); setStroke(1, 0xFF43A047.toInt()) }

    private fun recorderCircle(kind: String, action: () -> Unit): View = object : View(this) {
        private val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
        init { isClickable = true; contentDescription = if (kind == "sound") "پخش صدای ضبط‌شده" else "حذف صدای ضبط‌شده"; setOnClickListener { action() } }
        override fun onDraw(canvas: android.graphics.Canvas) {
            val cx=width/2f; val cy=height/2f; val r=minOf(width,height)*.43f
            paint.style=android.graphics.Paint.Style.FILL; paint.color=0xFF17324D.toInt(); canvas.drawCircle(cx,cy,r,paint)
            paint.style=android.graphics.Paint.Style.STROKE; paint.strokeWidth=2f; paint.color=0xFF6FA8C8.toInt(); canvas.drawCircle(cx,cy,r-1f,paint)
            paint.color=android.graphics.Color.WHITE; paint.strokeWidth=3f; paint.strokeCap=android.graphics.Paint.Cap.ROUND
            if(kind=="sound") {
                paint.style=android.graphics.Paint.Style.FILL
                val path=android.graphics.Path().apply { moveTo(cx-r*.48f,cy-r*.18f); lineTo(cx-r*.2f,cy-r*.18f); lineTo(cx+r*.18f,cy-r*.43f); lineTo(cx+r*.18f,cy+r*.43f); lineTo(cx-r*.2f,cy+r*.18f); lineTo(cx-r*.48f,cy+r*.18f); close() }
                canvas.drawPath(path,paint)
                paint.style=android.graphics.Paint.Style.STROKE
                canvas.drawArc(cx-r*.05f,cy-r*.34f,cx+r*.62f,cy+r*.34f,-55f,110f,false,paint)
                canvas.drawArc(cx-r*.12f,cy-r*.48f,cx+r*.9f,cy+r*.48f,-55f,110f,false,paint)
            } else {
                val left=cx-r*.35f; val right=cx+r*.35f; val top=cy-r*.22f; val bottom=cy+r*.38f
                canvas.drawLine(cx-r*.48f,top,cx+r*.48f,top,paint); canvas.drawLine(cx-r*.22f,top-r*.16f,cx+r*.22f,top-r*.16f,paint)
                canvas.drawLine(left,top,left+r*.08f,bottom,paint); canvas.drawLine(right,top,right-r*.08f,bottom,paint)
                canvas.drawLine(left+r*.08f,bottom,right-r*.08f,bottom,paint)
                canvas.drawLine(cx-r*.14f,top+r*.1f,cx-r*.14f,bottom-r*.08f,paint); canvas.drawLine(cx+r*.14f,top+r*.1f,cx+r*.14f,bottom-r*.08f,paint)
            }
        }
    }.apply { layoutParams = LinearLayout.LayoutParams(52,52) }
    private fun chooseAppLanguage() {
        val labels=arrayOf("فارسی","English","Deutsch","العربية","Türkçe","Русский","Français","Español","中文","हिन्दी")
        val codes=arrayOf("fa","en","de","ar","tr","ru","fr","es","zh","hi")
        AlertDialog.Builder(this).setTitle("زبان برنامه").setSingleChoiceItems(labels,codes.indexOf(settingsPrefs().getString("language","fa"))) { d,i ->
            settingsPrefs().edit().putString("language",codes[i]).apply()
            d.dismiss()
            recreate()
        }.setNegativeButton("انصراف",null).show()
    }
    private fun chooseAppTheme() {
        val names=arrayOf("آرامش – آبی","شاد – زرد","طبیعت – سبز","انرژی – نارنجی","تمرکز – بنفش","شبانه – تیره")
        val colors=intArrayOf(0xFFEAF3F8.toInt(),0xFFFFF5D6.toInt(),0xFFE7F3E8.toInt(),0xFFFFEBDD.toInt(),0xFFF0EAF8.toInt(),0xFF263238.toInt())
        AlertDialog.Builder(this).setTitle("شش تم رنگی").setSingleChoiceItems(names,settingsPrefs().getInt("theme",0).coerceIn(0,5)) { d,i ->
            settingsPrefs().edit().putInt("theme",i).apply(); if(::mainScroll.isInitialized) mainScroll.setBackgroundColor(colors[i]); d.dismiss()
        }.setNegativeButton("انصراف",null).show()
    }
    private fun chooseTextSize() {
        val labels=arrayOf("کوچک","معمولی","بزرگ","خیلی بزرگ"); val sizes=intArrayOf(14,17,20,23)
        AlertDialog.Builder(this).setTitle("اندازه نوشتار").setSingleChoiceItems(labels,sizes.indexOf(settingsPrefs().getInt("fontSize",17)).coerceAtLeast(0)) { d,i ->
            settingsPrefs().edit().putInt("fontSize",sizes[i]).apply(); if(::mainScroll.isInitialized) applyTextSize(mainScroll,sizes[i].toFloat()); d.dismiss()
        }.show()
    }
    private fun applyTextSize(v:View,size:Float) {
        if(v is TextView && v !is EditText) {
            val baseSize=(v.tag as? Float) ?: v.textSize.also { v.tag=it }
            val scale=(size/17f)
            v.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, baseSize*scale)
        }
        if(v is ViewGroup) for(i in 0 until v.childCount) applyTextSize(v.getChildAt(i),size)
    }
    private fun chooseNoteColor() {
        val labels=arrayOf("سفید","کرم","آبی روشن","سبز روشن","صورتی روشن","خاکستری")
        val colors=intArrayOf(0xFFFFFFFF.toInt(),0xFFFFF3D6.toInt(),0xFFE3F2FD.toInt(),0xFFE8F5E9.toInt(),0xFFFCE4EC.toInt(),0xFFECEFF1.toInt())
        AlertDialog.Builder(this).setTitle("رنگ زمینه یادداشت‌ها").setItems(labels) { _,i -> settingsPrefs().edit().putInt("noteColor",colors[i]).apply(); if(::note.isInitialized) note.setBackgroundColor(colors[i]) }.show()
    }
    private fun chooseTypeface() {
        val labels=arrayOf("پیش‌فرض","سریف","بدون سریف","تک‌فاصله"); val choices=arrayOf(android.graphics.Typeface.DEFAULT,android.graphics.Typeface.SERIF,android.graphics.Typeface.SANS_SERIF,android.graphics.Typeface.MONOSPACE)
        AlertDialog.Builder(this).setTitle("نوع قلم").setItems(labels) { _,i -> settingsPrefs().edit().putInt("typeface",i).apply(); if(::mainScroll.isInitialized) applyTypeface(mainScroll,choices[i]) }.show()
    }
    private fun applyTypeface(v:View,f:android.graphics.Typeface) { if(v is TextView) v.typeface=f; if(v is ViewGroup) for(i in 0 until v.childCount) applyTypeface(v.getChildAt(i),f) }
    private fun chooseStoragePath() {
        val labels=arrayOf("حافظه داخلی برنامه","حافظه مشترک گوشی (پوشه آلارم رحیمی)")
        AlertDialog.Builder(this).setTitle("مسیر ذخیره اطلاعات").setSingleChoiceItems(labels,settingsPrefs().getInt("storageMode",1)) { d,i ->
            val oldRoot=sharedDataRoot()
            if(i==1 && android.os.Build.VERSION.SDK_INT>=23 && checkSelfPermission(android.Manifest.permission.WRITE_EXTERNAL_STORAGE)!=android.content.pm.PackageManager.PERMISSION_GRANTED) {
                requestPermissions(arrayOf(android.Manifest.permission.WRITE_EXTERNAL_STORAGE),812)
                Toast.makeText(this,"اجازه حافظه را بده و مسیر را دوباره انتخاب کن.",Toast.LENGTH_LONG).show()
                d.dismiss()
                return@setSingleChoiceItems
            }
            val newRoot=if(i==0) File(filesDir,"آلارم رحیمی") else File(android.os.Environment.getExternalStorageDirectory(),"آلارم رحیمی")
            try {
                if(oldRoot.absolutePath!=newRoot.absolutePath) copyFolderContents(oldRoot,newRoot)
                settingsPrefs().edit().putInt("storageMode",i).apply()
                ensureAppFolders()
                Toast.makeText(this,"مسیر ذخیره تغییر کرد و فایل‌های متنی موجود منتقل شدند.",Toast.LENGTH_LONG).show()
            } catch(e:Exception) { Toast.makeText(this,"انتقال فایل‌ها ناموفق بود.",Toast.LENGTH_LONG).show() }
            d.dismiss()
        }.show()
    }
    private fun configureSecurity() {
        val items=arrayOf("تنظیم PIN چهاررقمی یا رمز مختلط","زمان قفل خودکار","سؤال و پاسخ بازیابی رمز","غیرفعال‌کردن قفل ورودی")
        AlertDialog.Builder(this).setTitle("امنیت بیشتر").setItems(items){_,i->
            when(i){
                0->{
                    val modes=arrayOf("PIN عددی چهاررقمی","رمز مختلط با حروف و نشانه‌ها")
                    AlertDialog.Builder(this).setTitle("نوع رمز").setItems(modes){_,mode->
                        val e=EditText(this).apply{
                            hint=if(mode==0)"دقیقاً 4 رقم" else "حداقل 6 نویسه"
                            inputType=if(mode==0)android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_VARIATION_PASSWORD else android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD
                        }
                        AlertDialog.Builder(this).setTitle("تعیین رمز ورود").setView(e).setNegativeButton("لغو",null).setPositiveButton("ذخیره"){_,_->
                            val value=e.text.toString()
                            val valid=if(mode==0)value.matches(Regex("[0-9]{4}")) else value.length>=6&&value.any{it.isLetter()}&&value.any{!it.isLetterOrDigit()}
                            if(!valid)Toast.makeText(this,if(mode==0)"PIN باید دقیقاً چهار رقم باشد." else "رمز باید حداقل 6 نویسه و شامل حرف و نشانه باشد.",Toast.LENGTH_LONG).show()
                            else{
                                val salt=ByteArray(16).also{java.security.SecureRandom().nextBytes(it)}
                                val hash=deriveSecret(value,salt)
                                settingsPrefs().edit().putString("passwordMode",if(mode==0)"pin" else "mixed").putString("passwordSalt",android.util.Base64.encodeToString(salt,android.util.Base64.NO_WRAP)).putString("passwordHash",android.util.Base64.encodeToString(hash,android.util.Base64.NO_WRAP)).putInt("passwordLength",value.length).putInt("failedAttempts",0).putLong("lockoutUntil",0L).apply()
                                Toast.makeText(this,"رمز ورودی ذخیره شد.",Toast.LENGTH_SHORT).show()
                            }
                        }.show()
                    }.show()
                }
                1->{val times=arrayOf("هر بار خروج از برنامه","1 دقیقه","5 دقیقه","15 دقیقه","30 دقیقه");AlertDialog.Builder(this).setTitle("زمان قفل خودکار").setItems(times){_,n->settingsPrefs().edit().putInt("lockTimeout",intArrayOf(0,1,5,15,30)[n]).apply();Toast.makeText(this,"زمان قفل ذخیره شد.",Toast.LENGTH_SHORT).show()}.show()}
                2->{
                    val prefs=settingsPrefs()
                    val savedQuestion=prefs.getString("recoveryQuestion",null)
                    val summary=TextView(this).apply{
                        text=if(savedQuestion.isNullOrBlank()) "هنوز سؤال بازیابی ثبت نشده است." else "سؤال ثبت‌شده: " + savedQuestion + "\nپاسخ: •••••••• (مخفی)"
                        textSize=16f;setPadding(8,8,8,16)
                    }
                    val q=EditText(this).apply{hint="سؤال امنیتی";setText(savedQuestion?:"")}
                    val a=EditText(this).apply{hint=if(savedQuestion.isNullOrBlank())"پاسخ بازیابی جدید" else "پاسخ جدید (برای تغییر سؤال)"}
                    val box=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;addView(summary,matchWidth());addView(q,matchWidth());addView(a,matchWidth())}
                    val builder=AlertDialog.Builder(this).setTitle("سؤال و پاسخ بازیابی رمز").setView(box).setNegativeButton("بستن",null).setPositiveButton("ذخیره / جایگزینی",null)
                    if(!savedQuestion.isNullOrBlank()) builder.setNeutralButton("حذف سؤال و پاسخ",null)
                    val dlg=builder.create()
                    dlg.setOnShowListener{
                        dlg.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener{
                            if(q.text.isNotBlank()&&a.text.isNotBlank()){
                                val h=java.security.MessageDigest.getInstance("SHA-256").digest(a.text.toString().trim().lowercase(Locale.ROOT).toByteArray()).joinToString(""){"%02x".format(it)}
                                prefs.edit().putString("recoveryQuestion",q.text.toString().trim()).putString("recoveryHash",h).apply()
                                Toast.makeText(this,"سؤال و پاسخ بازیابی ذخیره شد؛ پاسخ مخفی می‌ماند.",Toast.LENGTH_SHORT).show()
                                dlg.dismiss()
                            }else Toast.makeText(this,"هر دو قسمت سؤال و پاسخ را وارد کن.",Toast.LENGTH_SHORT).show()
                        }
                        if(!savedQuestion.isNullOrBlank()) dlg.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener{
                            AlertDialog.Builder(this).setTitle("حذف اطلاعات بازیابی").setMessage("سؤال و پاسخ ذخیره‌شده حذف شوند؟").setNegativeButton("انصراف",null).setPositiveButton("حذف"){_,_->prefs.edit().remove("recoveryQuestion").remove("recoveryHash").apply();Toast.makeText(this,"اطلاعات بازیابی حذف شد.",Toast.LENGTH_SHORT).show()}.show()
                            dlg.dismiss()
                        }
                    }
                    dlg.show()
                }
                3->AlertDialog.Builder(this).setTitle("غیرفعال‌کردن قفل").setMessage("قفل ورود غیرفعال شود؟").setNegativeButton("انصراف",null).setPositiveButton("غیرفعال‌کردن"){_,_->
                    settingsPrefs().edit().remove("passwordHash").remove("passwordSalt").remove("passwordMode").remove("passwordLength").putInt("failedAttempts",0).putInt("lockStage",0).putLong("lockoutUntil",0L).putLong("lastBackgroundAt",0L).apply()
                    Toast.makeText(this,"قفل ورود غیرفعال شد.",Toast.LENGTH_SHORT).show()
                }.show()
            }
        }.show()
    }

}
