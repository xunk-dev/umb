package com.zerox00.browser.web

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

    @Test
    fun refererIsTheHttpsOriginOnly() {
        assertEquals("https://a.test/", FileFetch.origin("https://a.test/chat?token=1"))
        assertEquals("https://a.test:8443/", FileFetch.origin("https://u:p@a.test:8443/x"))
        assertNull(FileFetch.origin("http://a.test/"))
        assertNull(FileFetch.origin(null))
    }
}
