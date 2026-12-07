package com.example.storagelab

import android.net.Uri
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.widget.doAfterTextChanged
import androidx.datastore.preferences.core.edit
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.storagelab.databinding.ActivityTask11Binding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalCoroutinesApi::class)
class Task11Activity : AppCompatActivity() {

    private lateinit var b: ActivityTask11Binding
    private val noteDao by lazy { AppDb.get(this).notes() }
    private val searchFlow = MutableStateFlow("")

    private var currentNotes: List<Note> = emptyList()
    private var selectedNote: Note? = null
    private var pendingImageUri: Uri? = null

    // M3: Photo Picker (no storage permission needed)
    private val pickPhoto = registerForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            pendingImageUri = uri
            lifecycleScope.launch {
                val previewFile = withContext(Dispatchers.IO) { createTempPreview(uri) }
                b.ivAttachment.setImageURI(Uri.fromFile(previewFile))
            }
        }
    }

    // M3: SAF CreateDocument to export selected note as .txt
    private val exportDoc = registerForActivityResult(
        ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->
        val note = selectedNote ?: return@registerForActivityResult
        if (uri != null) {
            lifecycleScope.launch(Dispatchers.IO) {
                val formattedDate = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
                    .format(Date(note.createdAt))
                val text = "Title: ${note.title}\nCreated: $formattedDate\n\n${note.body}\n"
                contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(text.toByteArray())
                }
                withContext(Dispatchers.Main) {
                    Toast.makeText(this@Task11Activity, "Exported note!", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    // M3: Temporary preview stored in cacheDir
    private fun createTempPreview(uri: Uri): File {
        val temp = File(cacheDir, "preview_temp.jpg")
        contentResolver.openInputStream(uri)?.use { input ->
            temp.outputStream().use { output -> input.copyTo(output) }
        }
        return temp
    }

    // M3: Permanent attachment copied to filesDir/attachments on Dispatchers.IO
    private fun copyToPrivate(uri: Uri): String {
        val dir = File(filesDir, "attachments").apply { mkdirs() }
        val out = File(dir, "img_${System.currentTimeMillis()}.jpg")
        contentResolver.openInputStream(uri)?.use { input ->
            out.outputStream().use { output -> input.copyTo(output) }
        }
        return out.absolutePath
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityTask11Binding.inflate(layoutInflater)
        setContentView(b.root)

        // M2: Observe DataStore settings (display name & dark mode)
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                dataStore.data.collect { prefs ->
                    val name = prefs[Keys.NAME] ?: "Student"
                    val dark = prefs[Keys.DARK] ?: false
                    b.tvWelcome.text = "CampusNotes — $name"
                    if (b.etDisplayName.text.isEmpty() && name != "Student") {
                        b.etDisplayName.setText(name)
                    }
                    if (b.swDark.isChecked != dark) {
                        b.swDark.isChecked = dark
                    }
                }
            }
        }

        b.btnSaveSettings.setOnClickListener {
            val name = b.etDisplayName.text.toString().trim().ifBlank { "Student" }
            lifecycleScope.launch {
                dataStore.edit { it[Keys.NAME] = name }
                Toast.makeText(this@Task11Activity, "Saved name: $name", Toast.LENGTH_SHORT).show()
            }
        }

        b.swDark.setOnCheckedChangeListener { _, isChecked ->
            lifecycleScope.launch {
                dataStore.edit { it[Keys.DARK] = isChecked }
            }
            AppCompatDelegate.setDefaultNightMode(
                if (isChecked) AppCompatDelegate.MODE_NIGHT_YES
                else AppCompatDelegate.MODE_NIGHT_NO
            )
        }

        // M1: Search & reactive Flow list of notes
        b.etSearchTitle.doAfterTextChanged { text ->
            searchFlow.value = text?.toString().orEmpty()
        }

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                searchFlow
                    .flatMapLatest { q ->
                        if (q.isBlank()) noteDao.getAllNotes() else noteDao.searchByTitle(q)
                    }
                    .collect { notes ->
                        currentNotes = notes
                        val labels = notes.map { n ->
                            val tag = if (n.attachmentPath != null) " [Photo]" else ""
                            "${n.title}$tag — ${n.body}"
                        }
                        b.lvNotes.adapter = ArrayAdapter(
                            this@Task11Activity,
                            android.R.layout.simple_list_item_1,
                            labels
                        )
                    }
            }
        }

        // Tap a note in ListView to load into form for editing/exporting/deleting
        b.lvNotes.setOnItemClickListener { _, _, position, _ ->
            val note = currentNotes[position]
            selectedNote = note
            pendingImageUri = null
            b.etNoteTitle.setText(note.title)
            b.etNoteBody.setText(note.body)
            if (note.attachmentPath != null && File(note.attachmentPath).exists()) {
                b.ivAttachment.setImageURI(Uri.fromFile(File(note.attachmentPath)))
            } else {
                b.ivAttachment.setImageDrawable(null)
            }
            Toast.makeText(this, "Selected: ${note.title}", Toast.LENGTH_SHORT).show()
        }

        // M3: Pick attachment
        b.btnAttach.setOnClickListener {
            pickPhoto.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        }

        // M1 + M3 + M4: Insert or Update note (copies image on Dispatchers.IO)
        b.btnSaveNote.setOnClickListener {
            val title = b.etNoteTitle.text.toString().trim()
            val body = b.etNoteBody.text.toString().trim()
            if (title.isBlank()) {
                Toast.makeText(this, "Title cannot be blank", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            lifecycleScope.launch {
                val savedPath = withContext(Dispatchers.IO) {
                    val uri = pendingImageUri
                    if (uri != null) {
                        // Delete replaced attachment file if editing
                        selectedNote?.attachmentPath?.let { File(it).delete() }
                        copyToPrivate(uri)
                    } else {
                        selectedNote?.attachmentPath
                    }
                }

                val existing = selectedNote
                if (existing == null) {
                    noteDao.insert(
                        Note(
                            title = title,
                            body = body,
                            createdAt = System.currentTimeMillis(),
                            attachmentPath = savedPath
                        )
                    )
                } else {
                    noteDao.update(
                        existing.copy(
                            title = title,
                            body = body,
                            attachmentPath = savedPath
                        )
                    )
                }
                clearForm()
            }
        }

        // M1 + M4: Delete note and clean up its attachment file on Dispatchers.IO
        b.btnDeleteNote.setOnClickListener {
            val note = selectedNote
            if (note == null) {
                Toast.makeText(this, "Tap a note in the list first", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            lifecycleScope.launch {
                withContext(Dispatchers.IO) {
                    note.attachmentPath?.let { File(it).delete() }
                }
                noteDao.delete(note)
                clearForm()
                Toast.makeText(this@Task11Activity, "Note & attachment deleted", Toast.LENGTH_SHORT).show()
            }
        }

        // M3: Export selected note via SAF
        b.btnExportNote.setOnClickListener {
            val note = selectedNote
            if (note == null) {
                Toast.makeText(this, "Tap a note in the list first", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            val safeName = note.title.replace(Regex("[^a-zA-Z0-9_-]"), "_")
            exportDoc.launch("$safeName.txt")
        }
    }

    private fun clearForm() {
        selectedNote = null
        pendingImageUri = null
        b.etNoteTitle.text.clear()
        b.etNoteBody.text.clear()
        b.ivAttachment.setImageDrawable(null)
    }
}