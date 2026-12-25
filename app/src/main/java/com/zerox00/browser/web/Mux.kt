package com.zerox00.browser.web

import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import java.io.File
import java.io.IOException
import java.nio.ByteBuffer

internal object Mux {
    fun join(video: File, audio: File, into: File, webm: Boolean) {
        val format = if (webm) MediaMuxer.OutputFormat.MUXER_OUTPUT_WEBM else MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4
        val muxer = MediaMuxer(into.path, format)
        val sources = listOf(MediaExtractor() to "video/", MediaExtractor() to "audio/")
        try {
            val targets = sources.mapIndexed { i, (source, kind) ->
                source.setDataSource(if (i == 0) video.path else audio.path)
                val index = (0 until source.trackCount).firstOrNull {
                    source.getTrackFormat(it).getString(MediaFormat.KEY_MIME).orEmpty().startsWith(kind)
                } ?: throw IOException("track")
                source.selectTrack(index)
                muxer.addTrack(source.getTrackFormat(index))
            }
            muxer.start()
            copy(sources.map { it.first }, targets, muxer)
            muxer.stop()
        } finally {
            sources.forEach { it.first.release() }
            muxer.release()
        }
    }

    private fun copy(sources: List<MediaExtractor>, targets: List<Int>, muxer: MediaMuxer) {
        val buffer = ByteBuffer.allocate(8 * 1024 * 1024)
        val info = MediaCodec.BufferInfo()
        val origin = sources.minOf { it.sampleTime }.coerceAtLeast(0)
        while (true) {
            val i = sources.indices.filter { sources[it].sampleTime >= 0 }.minByOrNull { sources[it].sampleTime } ?: return
            val source = sources[i]
            val size = source.readSampleData(buffer, 0)
            if (size < 0) return
            val key = source.sampleFlags and MediaExtractor.SAMPLE_FLAG_SYNC != 0
            info.set(0, size, source.sampleTime - origin, if (key) MediaCodec.BUFFER_FLAG_KEY_FRAME else 0)
            muxer.writeSampleData(targets[i], buffer, info)
            source.advance()
        }
    }
}
