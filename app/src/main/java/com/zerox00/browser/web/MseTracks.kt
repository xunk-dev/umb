package com.zerox00.browser.web

import android.webkit.MimeTypeMap
import java.io.File
import kotlin.concurrent.thread

internal class Part(val file: File, val type: String)

internal object MseTracks {
    fun ending(type: String): String = MimeTypeMap.getSingleton().getExtensionFromMimeType(type) ?: "bin"

    fun deliver(parts: List<Part>, name: String, sink: Downloads, post: (() -> Unit) -> Unit) {
        if (parts.size < 2) {
            parts.forEach { sink.keepFile("$name.${ending(it.type)}", it.type, it.file) }
            return
        }
        val (video, audio) = parts
        thread {
            val webm = video.type.endsWith("webm") && audio.type.endsWith("webm")
            val into = File(video.file.parentFile, "${video.file.name}.joined")
            val joined = runCatching { Mux.join(video.file, audio.file, into, webm) }.isSuccess
            post {
                if (joined) {
                    parts.forEach { it.file.delete() }
                    val type = if (webm) "video/webm" else "video/mp4"
                    sink.keepFile("$name.${ending(type)}", type, into)
                } else {
                    into.delete()
                    sink.keepFile("$name-video.${ending(video.type)}", video.type, video.file)
                    sink.keepFile("$name-audio.${ending(audio.type)}", audio.type, audio.file)
                }
            }
        }
    }
}
