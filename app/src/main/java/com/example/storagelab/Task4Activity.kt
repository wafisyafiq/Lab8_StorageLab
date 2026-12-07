package com.example.storagelab

import android.content.Context
import android.os.Bundle
import android.util.Log
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.edit
import com.example.storagelab.databinding.ActivityTask4Binding

class Task4Activity : AppCompatActivity() {

    private lateinit var b: ActivityTask4Binding

    private val prefs by lazy {
        getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
    }

    private fun show(msg: String) {
        b.tvOutput.append(msg + "\n")
        Log.d("LAB", msg)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityTask4Binding.inflate(layoutInflater)
        setContentView(b.root)

        // Make phase: Increment screen open counter once in onCreate
        val count = prefs.getInt("open_count", 0) + 1
        prefs.edit { putInt("open_count", count) }
        b.tvOpenCount.text = "Screen opened: $count times"

        // Make phase: Restore remembered username if ticked
        val remembered = prefs.getBoolean("remember_me", false)
        b.cbRemember.isChecked = remembered
        if (remembered) {
            b.etUsername.setText(prefs.getString("remembered_user", ""))
        }

        // Step 2: Save with apply()
        b.btnSave.setOnClickListener {
            val name = b.etName.text.toString()
            val age = b.etAge.text.toString().toIntOrNull() ?: 0
            prefs.edit()
                .putString("name", name)
                .putInt("age", age)
                .apply()
            show("Saved (apply): $name, $age")
        }

        // Step 5: Save with commit()
        b.btnCommit.setOnClickListener {
            val ok = prefs.edit()
                .putString("name", b.etName.text.toString())
                .commit()
            show("commit succeeded = $ok")
        }

        // Step 2 & Step 6: Load values + inspect all keys & Java types
        b.btnLoad.setOnClickListener {
            val name = prefs.getString("name", "")
            val age = prefs.getInt("age", 0)
            show("Loaded: name=$name, age=$age")
            prefs.all.forEach { (k, v) ->
                show("  $k = $v (${v?.javaClass?.simpleName})")
            }
        }

        // Modify A: Remove single key ("age")
        b.btnRemoveAge.setOnClickListener {
            prefs.edit { remove("age") }
            show("Removed 'age' key")
        }

        // Modify A: Clear all keys
        b.btnClear.setOnClickListener {
            prefs.edit { clear() }
            show("Cleared all preferences")
        }

        // Make phase: Save or remove username based on checkbox
        b.btnSaveRemember.setOnClickListener {
            val user = b.etUsername.text.toString().trim()
            val isChecked = b.cbRemember.isChecked
            prefs.edit {
                putBoolean("remember_me", isChecked)
                if (isChecked) {
                    putString("remembered_user", user)
                } else {
                    remove("remembered_user")
                }
            }
            show(if (isChecked) "Remembered user: $user" else "Cleared remembered user")
        }
    }
}