package com.zerox00.browser.sound

enum class ImportResult { OK, TOO_LARGE, TOO_LONG, FAILED, NO_AUDIO, UNSUPPORTED }

data class SoundEntry(
    val id: String,
    val name: String,
    val size: Long,
    val gain: Int = 100,
    val durationMs: Long = 0,
    val trimStartMs: Long = 0,
    val trimEndMs: Long = 0,
) {
    val canTrim: Boolean get() = durationMs >= SoundOps.MIN_TRIM_MS * 2

    val rangeStartMs: Long get() = if (canTrim) trimStartMs else 0

    val rangeEndMs: Long get() = if (canTrim && trimEndMs > 0) trimEndMs else durationMs

    val playMs: Long get() = rangeEndMs - rangeStartMs

    val isCut: Boolean get() = canTrim && (rangeStartMs > 0L || rangeEndMs < durationMs)

    val pageId: String get() = if (isCut) "$id@$rangeStartMs-$rangeEndMs" else id
}
