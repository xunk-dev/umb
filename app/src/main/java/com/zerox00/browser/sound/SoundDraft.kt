package com.zerox00.browser.sound

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

class SoundDraft(entry: SoundEntry) {
    var name by mutableStateOf(entry.name)
    var gain by mutableIntStateOf(entry.gain)
    var range by mutableStateOf(entry.rangeStartMs to entry.rangeEndMs)

    val valid: Boolean get() = name.isNotBlank()
}
