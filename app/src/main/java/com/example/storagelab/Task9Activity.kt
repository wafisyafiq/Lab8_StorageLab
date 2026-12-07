package com.example.storagelab

import android.database.SQLException
import android.database.sqlite.SQLiteDatabase
import android.os.Bundle
import android.util.Log
import androidx.appcompat.app.AppCompatActivity
import com.example.storagelab.databinding.ActivityTask9Binding
import java.util.Scanner

class Task9Activity : AppCompatActivity() {

    private lateinit var b: ActivityTask9Binding
    private var db: SQLiteDatabase? = null

    private fun show(msg: String) {
        b.tvOutput.append(msg + "\n")
        Log.d("LAB", msg)
    }

    private fun ensureDb(): SQLiteDatabase {
        if (db == null || db?.isOpen == false) {
            db = openOrCreateDatabase("import_demo", MODE_PRIVATE, null)
        }
        return db!!
    }

    // Step 2 + Modification C: Uses StringBuilder & skips blank lines and '--' comments
    private fun importSql(database: SQLiteDatabase, resId: Int): Int {
        var count = 0
        val query = StringBuilder()
        Scanner(resources.openRawResource(resId)).use { scan ->
            while (scan.hasNextLine()) {
                val line = scan.nextLine()
                if (line.isBlank() || line.trim().startsWith("--")) continue
                query.append(line).append("\n")
                if (query.toString().trim().endsWith(";")) {
                    database.execSQL(query.toString())
                    count++
                    query.clear()
                }
            }
        }
        return count
    }

    private fun runTransactionalImport(resId: Int) {
        val d = ensureDb()
        d.beginTransaction()
        try {
            val n = importSql(d, resId)
            d.setTransactionSuccessful()
            show("$n statements executed successfully")
        } catch (e: SQLException) {
            show("Import cancelled (rolled back): ${e.message}")
        } finally {
            d.endTransaction()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityTask9Binding.inflate(layoutInflater)
        setContentView(b.root)

        db = openOrCreateDatabase("import_demo", MODE_PRIVATE, null)

        // Step 3 + Modification A: Transactional import of school_seed.sql
        b.btnImport.setOnClickListener {
            runTransactionalImport(R.raw.school_seed)
        }

        // Step 3: List courses
        b.btnList.setOnClickListener {
            try {
                ensureDb().rawQuery("SELECT code, title, credit FROM courses", null).use { c ->
                    show("--- ${c.count} courses ---")
                    while (c.moveToNext()) {
                        show("${c.getString(0)} | ${c.getString(1)} | ${c.getInt(2)}")
                    }
                }
            } catch (e: SQLException) {
                show("List error: ${e.message}")
            }
        }

        // Reset: Delete database and re-import school_seed.sql
        b.btnReset.setOnClickListener {
            db?.close()
            db = null
            deleteDatabase("import_demo")
            show("Database deleted. Re-importing school_seed.sql...")
            runTransactionalImport(R.raw.school_seed)
        }

        // Make phase: Delete DB, import university_seed.sql (2 related tables), and show row counts
        b.btnMakeImport.setOnClickListener {
            db?.close()
            db = null
            deleteDatabase("import_demo")
            show("Database reset. Importing university_seed.sql...")
            runTransactionalImport(R.raw.university_seed)

            val d = ensureDb()
            val lecturerCount = d.rawQuery("SELECT COUNT(*) FROM lecturers", null).use {
                if (it.moveToFirst()) it.getInt(0) else 0
            }
            val courseCount = d.rawQuery("SELECT COUNT(*) FROM courses", null).use {
                if (it.moveToFirst()) it.getInt(0) else 0
            }
            show("Row counts -> lecturers: $lecturerCount, courses: $courseCount")
        }
    }

    override fun onDestroy() {
        db?.close()
        super.onDestroy()
    }
}