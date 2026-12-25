package com.zerox00.browser.sound

import android.media.MediaCodec
import android.media.MediaExtractor

internal object SampleFlags {
    fun bufferFlags(extractor: MediaExtractor): Int {
        val flags = extractor.sampleFlags
        var out = 0
        if (flags and MediaExtractor.SAMPLE_FLAG_SYNC != 0) out = out or MediaCodec.BUFFER_FLAG_KEY_FRAME
        if (flags and MediaExtractor.SAMPLE_FLAG_PARTIAL_FRAME != 0) out = out or MediaCodec.BUFFER_FLAG_PARTIAL_FRAME
        return out
    }
}
