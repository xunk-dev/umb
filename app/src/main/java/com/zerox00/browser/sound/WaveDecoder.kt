package com.zerox00.browser.sound

import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import java.nio.ByteOrder

internal object WaveDecoder {
    private const val TIMEOUT_US = 10_000L
    private const val MAX_SPINS = 400_000

    private class Pcm(var rate: Int, var channels: Int) {
        fun read(format: MediaFormat) {
            if (format.containsKey(MediaFormat.KEY_SAMPLE_RATE)) rate = format.getInteger(MediaFormat.KEY_SAMPLE_RATE)
            if (format.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) channels = format.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
        }
    }

    fun peaks(path: String, bins: Int, knownUs: Long): FloatArray? {
        val extractor = MediaExtractor()
        var codec: MediaCodec? = null
        return try {
            extractor.setDataSource(path)
            val track = audioTrack(extractor) ?: return null
            val format = extractor.getTrackFormat(track)
            val durationUs = if (knownUs > 0L) knownUs else trackDuration(format)
            if (durationUs <= 0L) return null
            extractor.selectTrack(track)
            val started = start(format)
            codec = started
            val pcm = Pcm(0, 0)
            pcm.read(format)
            decode(extractor, started, pcm, PeakBins(bins, durationUs))
        } catch (e: Exception) {
            null
        } finally {
            runCatching { codec?.stop() }
            runCatching { codec?.release() }
            extractor.release()
        }
    }

    private fun audioTrack(extractor: MediaExtractor): Int? =
        (0 until extractor.trackCount).firstOrNull {
            extractor.getTrackFormat(it).getString(MediaFormat.KEY_MIME).orEmpty().startsWith("audio/")
        }

    private fun trackDuration(format: MediaFormat): Long =
        if (format.containsKey(MediaFormat.KEY_DURATION)) format.getLong(MediaFormat.KEY_DURATION) else 0L

    private fun start(format: MediaFormat): MediaCodec {
        val codec = MediaCodec.createDecoderByType(format.getString(MediaFormat.KEY_MIME).orEmpty())
        codec.configure(format, null, null, 0)
        codec.start()
        return codec
    }

    private fun decode(extractor: MediaExtractor, codec: MediaCodec, pcm: Pcm, bins: PeakBins): FloatArray? {
        val info = MediaCodec.BufferInfo()
        var inputDone = false
        var spins = 0
        while (spins++ < MAX_SPINS) {
            if (!inputDone) inputDone = feed(extractor, codec)
            val index = codec.dequeueOutputBuffer(info, TIMEOUT_US)
            if (index == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) pcm.read(codec.outputFormat)
            if (index < 0) continue
            take(codec, index, info, pcm, bins)
            if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) return bins.result()
        }
        return null
    }

    private fun feed(extractor: MediaExtractor, codec: MediaCodec): Boolean {
        val index = codec.dequeueInputBuffer(TIMEOUT_US)
        if (index < 0) return false
        val buffer = codec.getInputBuffer(index) ?: return false
        val size = extractor.readSampleData(buffer, 0)
        if (size < 0) {
            codec.queueInputBuffer(index, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
            return true
        }
        codec.queueInputBuffer(index, 0, size, extractor.sampleTime, 0)
        extractor.advance()
        return false
    }

    private fun take(codec: MediaCodec, index: Int, info: MediaCodec.BufferInfo, pcm: Pcm, bins: PeakBins) {
        val buffer = codec.getOutputBuffer(index)
        if (buffer != null && info.size > 0) {
            buffer.position(info.offset)
            buffer.limit(info.offset + info.size)
            val shorts = buffer.order(ByteOrder.nativeOrder()).asShortBuffer()
            val samples = ShortArray(shorts.remaining())
            shorts.get(samples)
            bins.add(info.presentationTimeUs, samples, samples.size, pcm.rate, pcm.channels)
        }
        codec.releaseOutputBuffer(index, false)
    }
}
