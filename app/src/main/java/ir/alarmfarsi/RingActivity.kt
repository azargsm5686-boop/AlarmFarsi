package ir.alarmfarsi

import android.app.Activity
import android.media.Ringtone
import android.media.RingtoneManager
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class RingActivity : Activity() {
    private var ringtone: Ringtone? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val id = intent.getIntExtra("alarm_id", -1)
        val item = AlarmStore.load(this).firstOrNull { it.id == id }
        val note = intent.getStringExtra("alarm_note") ?: item?.note.orEmpty()

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(24, 24, 24, 24)
        }
        root.addView(TextView(this).apply {
            text = "⏰ زمان آلارم است"
            textSize = 26f
            gravity = Gravity.CENTER
        })
        root.addView(TextView(this).apply {
            text = note.ifBlank { "یادآور فارسی" }
            textSize = 21f
            gravity = Gravity.CENTER
            setPadding(0, 24, 0, 24)
        })
        root.addView(Button(this).apply {
            text = "توقف آلارم"
            setOnClickListener {
                ringtone?.stop()
                finish()
            }
        })
        setContentView(root)

        val uri = item?.soundUri?.takeIf { it.isNotBlank() }?.let { android.net.Uri.parse(it) }
            ?: (RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION))
        ringtone = RingtoneManager.getRingtone(this, uri)
        ringtone?.play()
    }

    override fun onDestroy() {
        ringtone?.stop()
        ringtone = null
        super.onDestroy()
    }
}
