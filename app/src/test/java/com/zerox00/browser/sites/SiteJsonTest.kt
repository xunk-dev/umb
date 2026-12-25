package com.zerox00.browser.sites

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SiteJsonTest {
    private val good = """{"id":"a","key":"k","name":"A","url":"https://a.test/","color":0}"""

    @Test
    fun aBrokenEntryDoesNotDropTheOthers() {
        val list = SiteJson.decode("[$good,{\"name\":\"no id\"},$good]")!!
        assertEquals(2, list.size)
    }

    @Test
    fun aListWhereEveryEntryIsBrokenIsTreatedAsCorrupt() {
        assertNull(SiteJson.decode("[{\"name\":\"x\"}]"))
    }

    @Test
    fun anEmptyListStaysEmpty() {
        assertEquals(0, SiteJson.decode("[]")!!.size)
    }

    @Test
    fun textThatIsNotJsonIsCorrupt() {
        assertNull(SiteJson.decode("not json"))
    }
}
