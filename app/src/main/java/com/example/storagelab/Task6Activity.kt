package com.example.storagelab

import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteException
import android.os.Bundle
import android.util.Log
import androidx.appcompat.app.AppCompatActivity
import com.example.storagelab.databinding.ActivityTask6Binding

class Task6Activity : AppCompatActivity() {

    private lateinit var b: ActivityTask6Binding
    private var db: SQLiteDatabase? = null

    private fun show(msg: String) {
        b.tvOutput.append(msg + "\n")
        Log.d("LAB", msg)
    }

    private fun ensureDb(): SQLiteDatabase {
        if (db == null || db?.isOpen == false) {
            db = openOrCreateDatabase("school", MODE_PRIVATE, null)
        }
        return db!!
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityTask6Binding.inflate(layoutInflater)
        setContentView(b.root)

        db = openOrCreateDatabase("school", MODE_PRIVATE, null)

        // Step 2: Create students table
        b.btnCreate.setOnClickListener {
            ensureDb().execSQL(
                "CREATE TABLE IF NOT EXISTS students (" +
                        "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                        "name TEXT, email TEXT)"
            )
            show("Table students is ready")
        }

        // Step 3: Insert 4 rows
        b.btnInsert.setOnClickListener {
            val d = ensureDb()
            d.execSQL("INSERT INTO students (name, email) VALUES ('Bart', 'bart@fox.com')")
            d.execSQL("INSERT INTO students (name, email) VALUES ('Milhouse', 'milhouse@fox.com')")
            d.execSQL("INSERT INTO students (name, email) VALUES ('Lisa', 'lisa@fox.com')")
            d.execSQL("INSERT INTO students (name, email) VALUES ('Ralph', 'ralph@fox.com')")
            show("4 rows inserted")
        }

        // Step 4: Count rows with rawQuery
        b.btnCount.setOnClickListener {
            try {
                ensureDb().rawQuery("SELECT COUNT(*) FROM students", null).use { c ->
                    if (c.moveToFirst()) show("Row count: ${c.getInt(0)}")
                }
            } catch (e: SQLiteException) {
                show("Query error: ${e.message}")
            }
        }

        // Modification A: Deliberately broken SQL
        b.btnBad.setOnClickListener {
            try {
                ensureDb().execSQL("CREAT TABLE X (id INTEGER)")
            } catch (e: SQLiteException) {
                show("SQLiteException: ${e.message}")
            }
        }

        // Modification B: Transaction rollback test
        b.btnTx.setOnClickListener {
            val d = ensureDb()
            d.beginTransaction()
            try {
                d.execSQL("INSERT INTO students (name, email) VALUES ('Homer', 'homer@fox.com')")
                d.execSQL("INSERT INTO students (name, email) VALUES ('Marge', 'marge@fox.com')")
                d.execSQL("INSER INTO students (name, email) VALUES ('Maggie', 'maggie@fox.com')") // Intentional typo
                d.setTransactionSuccessful()
                show("Transaction committed")
            } catch (e: SQLiteException) {
                show("Transaction rolled back: ${e.message}")
            } finally {
                d.endTransaction()
            }
        }

        // Modification C: Close and delete database safely
        b.btnDrop.setOnClickListener {
            db?.close()
            db = null
            val deleted = deleteDatabase("school")
            show("Database 'school' deleted = $deleted")
        }

        // Make phase: courses table & parameterized rawQuery
        b.btnCourses.setOnClickListener {
            val d = ensureDb()
            d.execSQL(
                "CREATE TABLE IF NOT EXISTS courses (" +
                        "code TEXT PRIMARY KEY, title TEXT, credit INTEGER)"
            )
            d.execSQL("INSERT OR REPLACE INTO courses VALUES ('MOB101', 'Mobile Programming', 3)")
            d.execSQL("INSERT OR REPLACE INTO courses VALUES ('WEB101', 'Web Programming', 3)")
            d.execSQL("INSERT OR REPLACE INTO courses VALUES ('PRJ401', 'Final Year Project', 6)")

            d.rawQuery("SELECT COUNT(*) FROM courses WHERE credit = ?", arrayOf("3")).use { c ->
                if (c.moveToFirst()) {
                    show("3-credit courses count: ${c.getInt(0)}")
                }
            }
        }
    }

    override fun onDestroy() {
        db?.close()
        super.onDestroy()
    }
}