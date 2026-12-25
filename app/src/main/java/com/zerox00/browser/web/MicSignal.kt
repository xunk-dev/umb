package com.zerox00.browser.web

enum class MicEvent { OPEN, CLOSE, PLAY, END, ERROR, SENT, MISS, CAM_OPEN, CAM_CLOSE, UNSURE }

class MicSignal(val event: MicEvent, val detail: String) {
    companion object {
        fun parse(text: String): MicSignal? {
            val event = when (text.substringBefore('|')) {
                "open" -> MicEvent.OPEN
                "close" -> MicEvent.CLOSE
                "play" -> MicEvent.PLAY
                "end" -> MicEvent.END
                "error" -> MicEvent.ERROR
                "sent" -> MicEvent.SENT
                "miss" -> MicEvent.MISS
                "unsure" -> MicEvent.UNSURE
                "camopen" -> MicEvent.CAM_OPEN
                "camclose" -> MicEvent.CAM_CLOSE
                else -> return null
            }
            return MicSignal(event, text.substringAfter('|', ""))
        }
    }
}
