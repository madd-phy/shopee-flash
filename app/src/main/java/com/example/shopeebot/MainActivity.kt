package com.example.shopeebot

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.text.InputType
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import java.util.Calendar
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private val handler = Handler(Looper.getMainLooper())
    private lateinit var countdownText: TextView
    private lateinit var switchBot: Switch
    private var isUpdatingFromTimer = false

    private val countdownRunnable = object : Runnable {
        override fun run() {
            updateCountdown()
            handler.postDelayed(this, 100L)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val statusText = TextView(this).apply {
            text = "Shopee Flash Bot - Target Timer"
            textSize = 20f
            setPadding(48, 64, 48, 24)
        }

        val btnAccessibility = Button(this).apply {
            text = "Buka Pengaturan Aksesibilitas"
            setOnClickListener {
                startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            }
        }

        val inputRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(48, 32, 48, 12)
        }

        val editHour = EditText(this).apply {
            hint = "JJ (00-23)"
            inputType = InputType.TYPE_CLASS_NUMBER
            setText("12")
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }

        val editMinute = EditText(this).apply {
            hint = "MM (00-59)"
            inputType = InputType.TYPE_CLASS_NUMBER
            setText("00")
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }

        val editSecond = EditText(this).apply {
            hint = "DD (00-59)"
            inputType = InputType.TYPE_CLASS_NUMBER
            setText("00")
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }

        inputRow.addView(editHour)
        inputRow.addView(editMinute)
        inputRow.addView(editSecond)

        val refreshLabel = TextView(this).apply {
            text = "Auto-Refresh Sebelum Target (ms, 500-30000):"
            textSize = 14f
            setPadding(48, 8, 48, 4)
        }

        val editRefreshMs = EditText(this).apply {
            hint = "Milidetik auto-refresh (contoh: 2500)"
            inputType = InputType.TYPE_CLASS_NUMBER
            setText(ShopeeBotService.refreshWindowStartMs.toString())
            setPadding(48, 4, 48, 12)
        }

        countdownText = TextView(this).apply {
            text = "Countdown: --:--:--.---"
            textSize = 18f
            setPadding(48, 16, 48, 16)
        }

        val btnSetTarget = Button(this).apply {
            text = "Set Waktu Target & Jadwalkan"
            setOnClickListener {
                val hour = editHour.text.toString().toIntOrNull()
                val minute = editMinute.text.toString().toIntOrNull()
                val second = editSecond.text.toString().toIntOrNull()
                val refreshMs = editRefreshMs.text.toString().toLongOrNull()

                if (hour == null || hour !in 0..23 ||
                    minute == null || minute !in 0..59 ||
                    second == null || second !in 0..59
                ) {
                    Toast.makeText(
                        this@MainActivity,
                        "Masukkan waktu valid: Jam 0-23, Menit 0-59, Detik 0-59",
                        Toast.LENGTH_SHORT
                    ).show()
                    return@setOnClickListener
                }

                if (refreshMs == null || refreshMs !in 500L..30000L) {
                    Toast.makeText(
                        this@MainActivity,
                        "Masukkan milidetik auto-refresh valid (500-30000 ms)",
                        Toast.LENGTH_SHORT
                    ).show()
                    return@setOnClickListener
                }

                val targetMillis = computeTargetEpochMillis(hour, minute, second)
                ShopeeBotService.refreshWindowStartMs = refreshMs
                ShopeeBotService.targetTimeMillis = targetMillis
                ShopeeBotService.isScheduleArmed = true
                ShopeeBotService.isBotActive = false

                isUpdatingFromTimer = true
                switchBot.isChecked = false
                isUpdatingFromTimer = false

                Toast.makeText(
                    this@MainActivity,
                    String.format(
                        Locale.US,
                        "Target %02d:%02d:%02d | Refresh -%d ms",
                        hour,
                        minute,
                        second,
                        refreshMs
                    ),
                    Toast.LENGTH_SHORT
                ).show()
            }
        }

        switchBot = Switch(this).apply {
            text = "Aktifkan Manual / Auto-Arm"
            setPadding(48, 32, 48, 32)
            setOnCheckedChangeListener { _, isChecked ->
                if (isUpdatingFromTimer) return@setOnCheckedChangeListener
                if (isChecked) {
                    if (ShopeeBotService.targetTimeMillis > 0L) {
                        ShopeeBotService.isScheduleArmed = true
                        ShopeeBotService.isBotActive = System.currentTimeMillis() >= ShopeeBotService.targetTimeMillis - ShopeeBotService.preStartLeadMs
                    } else {
                        ShopeeBotService.isScheduleArmed = false
                        ShopeeBotService.isBotActive = true
                    }
                } else {
                    ShopeeBotService.isScheduleArmed = false
                    ShopeeBotService.isBotActive = false
                }
            }
        }

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            addView(statusText)
            addView(btnAccessibility)
            addView(inputRow)
            addView(refreshLabel)
            addView(editRefreshMs)
            addView(countdownText)
            addView(btnSetTarget)
            addView(switchBot)
        }
        setContentView(layout)
    }

    private fun computeTargetEpochMillis(hour: Int, minute: Int, second: Int): Long {
        val now = System.currentTimeMillis()
        val calendar = Calendar.getInstance().apply {
            timeInMillis = now
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, second)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= now) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }
        return calendar.timeInMillis
    }

    private fun updateCountdown() {
        val target = ShopeeBotService.targetTimeMillis
        val now = System.currentTimeMillis()

        if (!ShopeeBotService.isScheduleArmed && !ShopeeBotService.isBotActive) {
            countdownText.text = if (target > 0L) {
                "Jadwal nonaktif | Bot: OFF"
            } else {
                "Countdown: --:--:--.--- | Bot: OFF"
            }
            return
        }

        if (ShopeeBotService.isScheduleArmed && target > 0L) {
            val remainingMs = (target - now).coerceAtLeast(0L)
            if (remainingMs <= ShopeeBotService.preStartLeadMs) {
                ShopeeBotService.isScheduleArmed = false
                ShopeeBotService.isBotActive = true
                isUpdatingFromTimer = true
                switchBot.isChecked = true
                isUpdatingFromTimer = false
                countdownText.text = "00:00:00.000 | Bot: AKTIF MENGEKSEKUSI"
                return
            }

            val totalSeconds = remainingMs / 1000L
            val hrs = totalSeconds / 3600L
            val mins = (totalSeconds % 3600L) / 60L
            val secs = totalSeconds % 60L
            val millis = remainingMs % 1000L
            val refreshMs = ShopeeBotService.refreshWindowStartMs
            countdownText.text = String.format(
                Locale.US,
                "Hitung mundur: %02d:%02d:%02d.%03d (-%d ms)",
                hrs,
                mins,
                secs,
                millis,
                refreshMs
            )
        } else if (ShopeeBotService.isBotActive) {
            countdownText.text = "00:00:00.000 | Bot: AKTIF"
        }
    }

    override fun onResume() {
        super.onResume()
        handler.post(countdownRunnable)
    }

    override fun onPause() {
        super.onPause()
        handler.removeCallbacks(countdownRunnable)
    }
}
