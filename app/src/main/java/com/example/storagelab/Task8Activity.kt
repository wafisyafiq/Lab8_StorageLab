package com.example.storagelab

import android.content.ContentValues
import android.os.Bundle
import android.util.Log
import android.widget.ArrayAdapter
import androidx.appcompat.app.AppCompatActivity
import com.example.storagelab.databinding.ActivityTask8Binding

class Task8Activity : AppCompatActivity() {

    private lateinit var b: ActivityTask8Binding
    private val helper by lazy { DbHelper(this) }
    private val db by lazy { helper.writableDatabase }

    private fun show(msg: String) {
        b.tvOutput.append(msg + "\n")
        Log.d("LAB", msg)
    }

    // Step 1: Seed 4 rows if students table is empty
    private fun seedIfEmpty() {
        val empty = db.rawQuery("SELECT COUNT(*) FROM students", null).use {
            it.moveToFirst() && it.getInt(0) == 0
        }
        if (!empty) return

        listOf(
            "Bart" to "bart@fox.com",
            "Lisa" to "lisa@fox.com",
            "Milhouse" to "milhouse@fox.com",
            "Ralph" to "ralph@fox.com"
        ).forEach { (n, e) ->
            db.insert("students", null, ContentValues().apply {
                put("name", n)
                put("email", e)
            })
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityTask8Binding.inflate(layoutInflater)
        setContentView(b.root)

        seedIfEmpty()

        // Step 2: Standard do-while Cursor loop
        b.btnLoop.setOnClickListener {
            val cr = db.rawQuery("SELECT id, email FROM students", null)
            cr.use {
                if (it.moveToFirst()) {
                    do {
                        val id = it.getInt(it.getColumnIndexOrThrow("id"))
                        val email = it.getString(it.getColumnIndexOrThrow("email"))
                        show("$id: $email")
                    } while (it.moveToNext())
                } else {
                    show("No rows")
                }
            }
        }

        // Step 3: Trace Cursor positions and bounds
        b.btnTrace.setOnClickListener {
            db.rawQuery("SELECT id, email FROM students", null).use { c ->
                show("count=${c.count} pos=${c.position} beforeFirst=${c.isBeforeFirst}")
                show("moveToFirst=${c.moveToFirst()} pos=${c.position} isFirst=${c.isFirst}")
                show("moveToLast=${c.moveToLast()} pos=${c.position} isLast=${c.isLast}")
                if (c.moveToPosition(2)) {
                    show("moveToPosition(2)=true email=${c.getString(1)}")
                } else {
                    show("moveToPosition(2)=false (kurang dari 3 baris!)")
                }
                show("moveToPosition(99)=${c.moveToPosition(99)} pos=${c.position}")
                show("column 0 name = ${c.getColumnName(0)}")
            }
        }

        // Step 4: Deliberate Cursor errors
        b.btnCrash.setOnClickListener {
            db.rawQuery("SELECT id, email FROM students", null).use { c ->
                try {
                    show(c.getString(1))
                } catch (e: Exception) {
                    show("${e.javaClass.simpleName}: ${e.message}")
                }
                try {
                    c.getColumnIndexOrThrow("nama")
                } catch (e: Exception) {
                    show("${e.javaClass.simpleName}: ${e.message}")
                }
            }
        }

        // Make phase: Map Cursor rows to Student objects & display in ListView
        b.btnSearch.setOnClickListener {
            val term = b.etSearch.text.toString().trim()
            val results = helper.search(term)
            if (results.isEmpty()) {
                show("No results (count = 0)")
                b.lvStudents.adapter = ArrayAdapter(
                    this,
                    android.R.layout.simple_list_item_1,
                    listOf("No results")
                )
            } else {
                show("Found ${results.size} student(s)")
                val displayItems = results.map { "${it.name} (${it.email})" }
                b.lvStudents.adapter = ArrayAdapter(
                    this,
                    android.R.layout.simple_list_item_1,
                    displayItems
                )
            }
        }
    }

    override fun onDestroy() {
        helper.close()
        super.onDestroy()
    }
}