package com.example.shopeebot

import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.LinearLayout
import android.widget.Switch
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val statusText = TextView(this).apply {
            text = "Shopee Flash Bot Ready"
            textSize = 20f
            setPadding(48, 80, 48, 24)
        }

        val btnAccessibility = Button(this).apply {
            text = "Buka Pengaturan Aksesibilitas"
            setOnClickListener {
                startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            }
        }

        val switchBot = Switch(this).apply {
            text = "Aktifkan Auto-Click Bot"
            setPadding(48, 32, 48, 32)
            setOnCheckedChangeListener { _, isChecked ->
                ShopeeBotService.isBotActive = isChecked
            }
        }

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            addView(statusText)
            addView(btnAccessibility)
            addView(switchBot)
        }
        setContentView(layout)
    }
}
