package com.zerox00.browser.sound

class Playable(
    val id: String,
    val bytes: ByteArray,
    val gain: Int,
    val fromMs: Long,
    val toMs: Long,
)
