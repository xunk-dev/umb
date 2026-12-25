package com.zerox00.browser.web

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MicSignalTest {
    @Test
    fun parsesEventsAndDetail() {
        assertEquals(MicEvent.OPEN, MicSignal.parse("open")?.event)
        assertEquals(MicEvent.CLOSE, MicSignal.parse("close")?.event)
        assertEquals(MicEvent.END, MicSignal.parse("end")?.event)
        val play = MicSignal.parse("play|1.500")
        assertEquals(MicEvent.PLAY, play?.event)
        assertEquals("1.500", play?.detail)
        assertEquals("decode", MicSignal.parse("error|decode")?.detail)
        assertEquals(MicEvent.SENT, MicSignal.parse("sent")?.event)
        assertEquals(MicEvent.MISS, MicSignal.parse("miss|send")?.event)
        assertEquals("send", MicSignal.parse("miss|send")?.detail)
    }

    @Test
    fun parsesCameraEvents() {
        assertEquals(MicEvent.CAM_OPEN, MicSignal.parse("camopen")?.event)
        assertEquals(MicEvent.CAM_CLOSE, MicSignal.parse("camclose")?.event)
    }

    @Test
    fun rejectsUnknownText() {
        assertNull(MicSignal.parse("hello"))
        assertNull(MicSignal.parse(""))
    }

    @Test
    fun configPrefixMatchesWhatTheScriptReads() {
        assertEquals(
            "window.__mxConfig={lead:0.3,tail:0.25,autoStop:false,auto:false,gain:1.0,from:0.0,to:0.0};\n",
            MicConfig().prefix(),
        )
        assertEquals(
            "window.__mxConfig={lead:0.5,tail:0.1,autoStop:true,auto:true,gain:0.7,from:1.5,to:4.0};\n",
            MicConfig(500, 100, autoStop = true, auto = true, gain = 0.7, fromMs = 1500, toMs = 4000).prefix(),
        )
    }
}
