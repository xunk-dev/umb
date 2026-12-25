package com.zerox00.browser.web

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import com.zerox00.browser.R
import java.io.File
import kotlin.concurrent.thread

internal object Recordings {
    const val RESERVE = 500L * 1024 * 1024

    fun folder(context: Context): File = File(context.filesDir, "recordings").apply { mkdirs() }

    fun create(context: Context, prefix: String, ending: String): File =
        File(folder(context), "$prefix-${System.currentTimeMillis()}.$ending")

    fun list(context: Context): List<File> = folder(context).listFiles().orEmpty().sortedByDescending { it.lastModified() }

    fun hasRoom(context: Context): Boolean = folder(context).usableSpace > RESERVE

    fun say(context: Context, text: Int) {
        Handler(Looper.getMainLooper()).post { Toast.makeText(context, text, Toast.LENGTH_LONG).show() }
    }

    fun start(context: Context, quality: Quality, from: Source) {
        if (!hasRoom(context)) return say(context, R.string.lib_full)
        RecordService.begin(context)
        thread {
            val fmp4 = !quality.flv && runCatching {
                LiveRecord.media(quality.video, from.agent, from.cookies).let { it.header != null || it.whole }
            }.getOrDefault(false)
            val ending = if (quality.flv) "flv" else if (quality.webm) "webm" else if (fmp4 || quality.audio != null) "mp4" else "ts"
            val file = create(context, "video", ending)
            val done = runCatching { file.outputStream().use { LiveRecord.record(quality, it, context, from) } }.isSuccess
            if (file.length() == 0L) {
                file.delete()
                say(context, R.string.download_failed)
            } else if (!done || LiveRecord.partial) {
                file.renameTo(File(file.parentFile, "partial-${file.name}"))
                say(context, R.string.lib_partial)
            } else {
                Gallery.publish(context, file)
                say(context, R.string.lib_saved)
            }
            RecordService.end(context)
        }
    }
}
