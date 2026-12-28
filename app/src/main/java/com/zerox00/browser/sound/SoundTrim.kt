package com.zerox00.browser.sound

import java.io.File

internal class Trimmed(val bytes: ByteArray, val offsetMs: Long)

internal object SoundTrim {
    fun cut(file: File, whole: ByteArray, startMs: Long, endMs: Long, scratch: File): Trimmed? {
        WavCut.cut(whole, startMs, endMs)?.let { return Trimmed(it, 0L) }
        return MediaCut.cut(file, startMs, endMs, scratch)
    }
}
