package com.example.storagelab

import android.os.Bundle
import android.os.Environment
import android.util.Log
import androidx.appcompat.app.AppCompatActivity
import com.example.storagelab.databinding.ActivityTask2Binding
import java.io.File
import java.io.FileNotFoundException
import java.util.Scanner

class Task2Activity : AppCompatActivity() {

    private lateinit var b: ActivityTask2Binding

    private fun show(msg: String) {
        b.tvOutput.append(msg + "\n")
        Log.d("LAB", msg)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityTask2Binding.inflate(layoutInflater)
        setContentView(b.root)

        // Step 2: Write to note.txt
        b.btnWrite.setOnClickListener {
            val text = b.etInput.text.toString()
            openFileOutput("note.txt", MODE_PRIVATE).use {
                it.write(text.toByteArray())
            }
            show("Written: $text")
        }

        // Step 3: Read note.txt
        b.btnRead.setOnClickListener {
            try {
                val text = openFileInput("note.txt").bufferedReader().use { it.readText() }
                show("Read: $text")
            } catch (e: FileNotFoundException) {
                show("note.txt does not exist yet")
            }
        }

        // Step 5: File locations & info
        b.btnInfo.setOnClickListener {
            val f = File(filesDir, "note.txt")
            show("filesDir = ${filesDir.absolutePath}")
            show("cacheDir = ${cacheDir.absolutePath}")
            show("exists = ${f.exists()}")
            show("length = ${f.length()} bytes")
        }

        // Step 6: Cache & External app-specific storage
        b.btnCache.setOnClickListener {
            File(cacheDir, "temp.txt").writeText("temporary data")
            show("Written to cacheDir")
        }

        b.btnExternal.setOnClickListener {
            if (Environment.getExternalStorageState() == Environment.MEDIA_MOUNTED) {
                val dir = getExternalFilesDir(null)
                File(dir, "ext.txt").writeText("external app-specific data")
                show("Written to: ${dir?.absolutePath}")
            } else {
                show("External storage is not available")
            }
        }

        // Modification C: Read res/raw/sample.txt
        b.btnRaw.setOnClickListener {
            Scanner(resources.openRawResource(R.raw.sample)).use { sc ->
                while (sc.hasNextLine()) {
                    show(sc.nextLine())
                }
            }
        }

        // Make phase: Mini Note Manager
        b.btnSaveNote.setOnClickListener {
            val name = b.etFileName.text.toString().trim()
            val content = b.etInput.text.toString()
            if (name.isBlank()) {
                show("File name cannot be blank")
                return@setOnClickListener
            }
            openFileOutput(name, MODE_PRIVATE).use {
                it.write(content.toByteArray())
            }
            show("Saved: $name")
        }

        b.btnListNotes.setOnClickListener {
            val files = fileList()
            show(if (files.isEmpty()) "No files found" else "Files: ${files.joinToString(", ")}")
        }

        b.btnDeleteNote.setOnClickListener {
            val name = b.etFileName.text.toString().trim()
            if (name.isBlank()) {
                show("File name cannot be blank")
                return@setOnClickListener
            }
            val ok = deleteFile(name)
            show(if (ok) "Deleted: $name" else "Failed to delete: $name")
        }
    }
}