package com.zerox00.browser.web

import android.content.ContentValues
import android.content.Context
import android.media.MediaScannerConnection
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.webkit.MimeTypeMap
import java.io.File
import kotlin.concurrent.thread

internal object Gallery {
    fun publish(context: Context, file: File) {
        RecordPrefs.load(context)
        if (!RecordPrefs.gallery) return
        thread { runCatching { if (Build.VERSION.SDK_INT >= 29) insert(context, file) else copy(context, file) } }
    }

    private fun mime(file: File): String =
        MimeTypeMap.getSingleton().getMimeTypeFromExtension(file.extension) ?: "video/mp4"

    private fun insert(context: Context, file: File) {
        if (Build.VERSION.SDK_INT < 29) return
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, file.name)
            put(MediaStore.MediaColumns.MIME_TYPE, mime(file))
            put(MediaStore.MediaColumns.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/0x00")
        }
        val resolver = context.contentResolver
        val target = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values) ?: return
        val done = runCatching {
            resolver.openOutputStream(target)?.use { out -> file.inputStream().use { it.copyTo(out) } } != null
        }.getOrDefault(false)
        if (!done) resolver.delete(target, null, null)
    }

    @Suppress("DEPRECATION")
    private fun copy(context: Context, file: File) {
        val folder = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MOVIES), "0x00")
        folder.mkdirs()
        val target = file.copyTo(File(folder, file.name), overwrite = true)
        MediaScannerConnection.scanFile(context, arrayOf(target.path), arrayOf(mime(file)), null)
    }
}
