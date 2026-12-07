package com.example.storagelab

import android.os.Bundle
import android.util.Log
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.storagelab.databinding.ActivityTask5Binding
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.io.IOException

class Task5Activity : AppCompatActivity() {

    private lateinit var b: ActivityTask5Binding

    private fun show(msg: String) {
        b.tvOutput.append(msg + "\n")
        Log.d("LAB", msg)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityTask5Binding.inflate(layoutInflater)
        setContentView(b.root)

        // Step 2 & Make Phase: Write name, age, dark mode, and font size
        b.btnSave.setOnClickListener {
            val name = b.etName.text.toString()
            val age = b.etAge.text.toString().toIntOrNull() ?: 0
            val dark = b.swDark.isChecked
            val fontSize = when (b.rgFontSize.checkedRadioButtonId) {
                R.id.rbSmall -> 0
                R.id.rbLarge -> 2
                else -> 1 // Default Medium
            }

            lifecycleScope.launch {
                dataStore.edit { prefs ->
                    prefs[Keys.NAME] = name
                    prefs[Keys.AGE] = age
                    prefs[Keys.DARK] = dark
                    prefs[Keys.FONT_SIZE] = fontSize
                }
                show("Saved: name=$name, age=$age, dark=$dark, font=$fontSize")
            }
        }

        // Step 3: Read current snapshot once
        b.btnRead.setOnClickListener {
            lifecycleScope.launch {
                val prefs = dataStore.data.first()
                val name = prefs[Keys.NAME] ?: ""
                val age = prefs[Keys.AGE] ?: 0
                val dark = prefs[Keys.DARK] ?: false
                val font = prefs[Keys.FONT_SIZE] ?: 1
                show("Read: name=$name, age=$age, dark=$dark, font=$font")
            }
        }

        // Modification A: Toggle dark mode live when switch changes
        b.swDark.setOnCheckedChangeListener { _, isChecked ->
            lifecycleScope.launch {
                dataStore.edit { it[Keys.DARK] = isChecked }
            }
            AppCompatDelegate.setDefaultNightMode(
                if (isChecked) AppCompatDelegate.MODE_NIGHT_YES
                else AppCompatDelegate.MODE_NIGHT_NO
            )
        }

        // Step 4, Modification B (catch IOException) & Make Phase (refill UI live via Flow)
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                dataStore.data
                    .catch { e ->
                        if (e is IOException) emit(emptyPreferences()) else throw e
                    }
                    .collect { prefs ->
                        val name = prefs[Keys.NAME] ?: "(none yet)"
                        val age = prefs[Keys.AGE] ?: 0
                        val dark = prefs[Keys.DARK] ?: false
                        val fontSize = prefs[Keys.FONT_SIZE] ?: 1

                        Log.d("LAB", "collect: $name")
                        b.tvLive.text = "Current name: $name"

                        // Refill fields if empty (e.g., on initial open or rotation)
                        if (b.etName.text.isEmpty() && name != "(none yet)") {
                            b.etName.setText(name)
                        }
                        if (b.etAge.text.isEmpty() && age != 0) {
                            b.etAge.setText(age.toString())
                        }
                        if (b.swDark.isChecked != dark) {
                            b.swDark.isChecked = dark
                        }

                        val targetRadioId = when (fontSize) {
                            0 -> R.id.rbSmall
                            2 -> R.id.rbLarge
                            else -> R.id.rbMedium
                        }
                        if (b.rgFontSize.checkedRadioButtonId != targetRadioId) {
                            b.rgFontSize.check(targetRadioId)
                        }

                        // Apply preview text size to tvLive
                        b.tvLive.textSize = when (fontSize) {
                            0 -> 14f
                            2 -> 22f
                            else -> 18f
                        }
                    }
            }
        }
    }
}