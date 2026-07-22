package com.example.zeekymessenger

import android.content.Context
import android.os.Bundle
import android.widget.RadioGroup
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import com.google.android.material.chip.ChipGroup

class SettingsActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)

        val toolbar: androidx.appcompat.widget.Toolbar = findViewById(R.id.toolbar)
        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        toolbar.setNavigationOnClickListener { finish() }

        val prefs = getSharedPreferences("settings", Context.MODE_PRIVATE)

        val themeGroup = findViewById<RadioGroup>(R.id.themeRadioGroup)
        val currentTheme = prefs.getInt("theme", AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM)
        when (currentTheme) {
            AppCompatDelegate.MODE_NIGHT_NO -> themeGroup.check(R.id.radioLight)
            AppCompatDelegate.MODE_NIGHT_YES -> themeGroup.check(R.id.radioDark)
            else -> themeGroup.check(R.id.radioSystem)
        }

        themeGroup.setOnCheckedChangeListener { _, checkedId ->
            val mode = when (checkedId) {
                R.id.radioLight -> AppCompatDelegate.MODE_NIGHT_NO
                R.id.radioDark -> AppCompatDelegate.MODE_NIGHT_YES
                else -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
            }
            prefs.edit().putInt("theme", mode).apply()
            AppCompatDelegate.setDefaultNightMode(mode)
        }

        val fontGroup = findViewById<ChipGroup>(R.id.fontChipGroup)
        val currentFont = prefs.getString("font", "modern")
        when (currentFont) {
            "classic" -> fontGroup.check(R.id.chipClassic)
            "serif" -> fontGroup.check(R.id.chipSerif)
            else -> fontGroup.check(R.id.chipModern)
        }

        fontGroup.setOnCheckedStateChangeListener { _, checkedIds ->
            val font = when (checkedIds.firstOrNull()) {
                R.id.chipClassic -> "classic"
                R.id.chipSerif -> "serif"
                else -> "modern"
            }
            prefs.edit().putString("font", font).apply()
            Toast.makeText(this, "Font setting saved.", Toast.LENGTH_SHORT).show()
        }
    }
}
