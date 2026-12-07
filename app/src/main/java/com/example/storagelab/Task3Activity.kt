package com.example.storagelab

import android.Manifest
import android.content.ContentValues
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.RequiresApi
import androidx.appcompat.app.AppCompatActivity
import com.example.storagelab.databinding.ActivityTask3Binding

class Task3Activity : AppCompatActivity() {

    private lateinit var b: ActivityTask3Binding
    private var lastPickedUri: Uri? = null
    private var lastSummaryText: String = ""

    private fun show(msg: String) {
        b.tvOutput.append(msg + "\n")
        Log.d("LAB", msg)
    }

    // Step 1: Photo Picker (registered before STARTED state)
    private val pickImage = registerForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            lastPickedUri = uri
            b.ivPreview.setImageURI(uri)
            show("Picked: $uri")
        } else {
            show("No image picked")
        }
    }

    // Step 2a: SAF CreateDocument
    private val createDoc = registerForActivityResult(
        ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->
        uri?.let {
            val contentToWrite = lastSummaryText.ifBlank {
                "Receipt #001\nTotal: RM25.00\n"
            }
            contentResolver.openOutputStream(it)?.use { os ->
                os.write(contentToWrite.toByteArray())
            }
            lastSummaryText = ""
            show("Saved doc: $it")
        }
    }

    // Step 2b: SAF OpenDocument
    private val openDoc = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let {
            val text = contentResolver.openInputStream(it)
                ?.bufferedReader()?.use { r -> r.readText() }
            show("Opened doc:\n${text ?: "Could not be read"}")
        }
    }

    // Step 5: Runtime permission launcher
    private val askPerm = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        show("READ_MEDIA_IMAGES granted = $granted")
        listImages()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityTask3Binding.inflate(layoutInflater)
        setContentView(b.root)

        // Step 1 button
        b.btnPick.setOnClickListener {
            pickImage.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
        }

        // Step 2 buttons
        b.btnSaveDoc.setOnClickListener {
            lastSummaryText = ""
            createDoc.launch("receipt.txt")
        }

        b.btnOpenDoc.setOnClickListener {
            openDoc.launch(arrayOf("text/plain"))
        }

        // Step 3 button
        b.btnSaveMedia.setOnClickListener {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                saveBitmapToPictures()
            } else {
                show("Requires Android 10 or higher")
            }
        }

        // Step 4 button
        b.btnQueryMedia.setOnClickListener {
            listImages()
        }

        // Step 5 button
        b.btnPermission.setOnClickListener {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                askPerm.launch(Manifest.permission.READ_MEDIA_IMAGES)
            } else {
                askPerm.launch(Manifest.permission.READ_EXTERNAL_STORAGE)
            }
        }

        // Make phase: Copy picked image to Pictures/StorageLab & export summary via SAF
        b.btnCopyToGallery.setOnClickListener {
            val sourceUri = lastPickedUri
            if (sourceUri == null) {
                show("Pick an image first using 'Pick Photo'")
                return@setOnClickListener
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                copyPickedImageAndExport(sourceUri)
            }
        }
    }

    // Step 3: Save generated cyan bitmap to Pictures/StorageLab
    @RequiresApi(Build.VERSION_CODES.Q)
    private fun saveBitmapToPictures() {
        val bmp = Bitmap.createBitmap(400, 400, Bitmap.Config.ARGB_8888)
        Canvas(bmp).drawColor(Color.CYAN)

        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, "task3_${System.currentTimeMillis()}.png")
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/StorageLab")
            put(MediaStore.Images.Media.IS_PENDING, 1)
        }

        val uri = contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
        if (uri == null) {
            show("Failed to create MediaStore entry")
            return
        }

        contentResolver.openOutputStream(uri)?.use {
            bmp.compress(Bitmap.CompressFormat.PNG, 100, it)
        }

        values.clear()
        values.put(MediaStore.Images.Media.IS_PENDING, 0)
        contentResolver.update(uri, values, null, null)
        show("Saved to gallery: $uri")
    }

    // Step 4: Query MediaStore images
    private fun listImages() {
        val proj = arrayOf(
            MediaStore.Images.Media._ID,
            MediaStore.Images.Media.DISPLAY_NAME
        )
        contentResolver.query(
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            proj,
            null,
            null,
            "${MediaStore.Images.Media.DATE_ADDED} DESC"
        )?.use { c ->
            show("Visible images: ${c.count}")
            val nameIdx = c.getColumnIndexOrThrow(MediaStore.Images.Media.DISPLAY_NAME)
            var n = 0
            while (c.moveToNext() && n < 5) {
                show(" - ${c.getString(nameIdx)}")
                n++
            }
        }
    }

    // Make phase helper
    @RequiresApi(Build.VERSION_CODES.Q)
    private fun copyPickedImageAndExport(sourceUri: Uri) {
        val rawName = b.etCopyName.text.toString().trim()
            .ifBlank { "copy_${System.currentTimeMillis()}" }
        val fileName = if (rawName.endsWith(".jpg")) rawName else "$rawName.jpg"

        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
            put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
            put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/StorageLab")
            put(MediaStore.Images.Media.IS_PENDING, 1)
        }

        val destUri = contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
        if (destUri == null) {
            show("Failed to create destination image")
            return
        }

        var bytesCopied = 0L
        contentResolver.openInputStream(sourceUri)?.use { input ->
            contentResolver.openOutputStream(destUri)?.use { output ->
                bytesCopied = input.copyTo(output)
            }
        }

        values.clear()
        values.put(MediaStore.Images.Media.IS_PENDING, 0)
        contentResolver.update(destUri, values, null, null)

        show("Copied $fileName ($bytesCopied bytes) to Pictures/StorageLab")
        lastSummaryText = "Copied File: $fileName\nSize: $bytesCopied bytes\nURI: $destUri\n"
        createDoc.launch("${rawName}_summary.txt")
    }
}