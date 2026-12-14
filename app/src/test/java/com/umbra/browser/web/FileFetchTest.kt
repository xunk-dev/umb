package com.umbra.browser.web

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FileFetchTest {
    @Test
    fun onlyBase64DataUrlsAreDecoded() {
        assertEquals("QUI=", FileFetch.decodable("data:text/plain;base64,QUI="))
        assertNull(FileFetch.decodable("data:text/plain,AB"))
        assertNull(FileFetch.decodable(""))
    }
}
