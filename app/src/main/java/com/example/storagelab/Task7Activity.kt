package com.example.storagelab

import android.content.ContentValues
import android.os.Bundle
import android.util.Log
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.example.storagelab.databinding.ActivityTask7Binding

class Task7Activity : AppCompatActivity() {

    private lateinit var b: ActivityTask7Binding
    private val helper by lazy { DbHelper(this) }
    private val db by lazy { helper.writableDatabase }

    private fun show(msg: String) {
        b.tvOutput.append(msg + "\n")
        Log.d("LAB", msg)
    }

    private fun refreshList(statusMsg: String? = null) {
        b.tvOutput.text = ""
        if (statusMsg != null) show(statusMsg)
        db.rawQuery("SELECT id, name, email FROM students ORDER BY id", null).use { c ->
            show("--- ${c.count} rows ---")
            while (c.moveToNext()) {
                show("${c.getInt(0)} | ${c.getString(1)} | ${c.getString(2)}")
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityTask7Binding.inflate(layoutInflater)
        setContentView(b.root)

        // Step 3 & Make Phase: Validate, check duplicate email, and insert
        b.btnInsert.setOnClickListener {
            val name = b.etName.text.toString().trim()
            val email = b.etEmail.text.toString().trim()

            if (name.isBlank() || !email.contains("@")) {
                show("Validation error: Enter a non-blank name and valid email containing '@'")
                return@setOnClickListener
            }

            // Check duplicate email
            val exists = db.rawQuery("SELECT id FROM students WHERE email = ?", arrayOf(email)).use {
                it.count > 0
            }
            if (exists) {
                show("Insert blocked: Email '$email' already exists")
                return@setOnClickListener
            }

            val cv = ContentValues().apply {
                put("name", name)
                put("email", email)
            }
            val rowId = db.insert("students", null, cv)
            val msg = if (rowId == -1L) "Insert failed" else "New row, id = $rowId"
            refreshList(msg)
        }

        // Step 4: Read all rows
        b.btnList.setOnClickListener {
            refreshList()
        }

        // Step 5: Update email by ID
        b.btnUpdate.setOnClickListener {
            val id = b.etId.text.toString().trim()
            val email = b.etEmail.text.toString().trim()
            if (id.isBlank() || !email.contains("@")) {
                show("Enter a valid ID and email containing '@'")
                return@setOnClickListener
            }
            val cv = ContentValues().apply { put("email", email) }
            val n = db.update("students", cv, "id = ?", arrayOf(id))
            refreshList("$n rows updated")
        }

        // Step 5 & Make Phase: Delete with AlertDialog confirmation
        b.btnDelete.setOnClickListener {
            val id = b.etId.text.toString().trim()
            if (id.isBlank()) {
                show("Enter a student ID to delete")
                return@setOnClickListener
            }
            AlertDialog.Builder(this)
                .setTitle("Delete Student")
                .setMessage("Are you sure you want to delete student ID $id?")
                .setPositiveButton("Delete") { _, _ ->
                    val n = db.delete("students", "id = ?", arrayOf(id))
                    refreshList("$n rows deleted")
                }
                .setNegativeButton("Cancel", null)
                .show()
        }

        // Investigation 3a: Unsafe string concatenation search
        b.btnSearchUnsafe.setOnClickListener {
            val q = b.etName.text.toString()
            db.rawQuery("SELECT id, name FROM students WHERE name = '$q'", null).use { c ->
                show("[unsafe] ${c.count} results")
            }
        }

        // Investigation 3b: Safe parameterized search
        b.btnSearchSafe.setOnClickListener {
            val q = b.etName.text.toString()
            db.rawQuery("SELECT id, name FROM students WHERE name = ?", arrayOf(q)).use { c ->
                show("[safe] ${c.count} results")
            }
        }
    }

    override fun onDestroy() {
        helper.close()
        super.onDestroy()
    }
}