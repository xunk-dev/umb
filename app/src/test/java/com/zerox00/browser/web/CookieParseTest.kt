package com.zerox00.browser.web

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CookieParseTest {
    private val host = "www.instagram.com"
    private val now = 1_700_000_000L

    private fun parse(text: String) = CookieParse.parse(text, host, now)

    @Test
    fun netscapeLineKeepsItsAttributes() {
        val cookie = parse(".instagram.com\tTRUE\t/\tTRUE\t4102444800\tsessionid\tabc").single()
        assertEquals("sessionid", cookie.name)
        assertEquals("abc", cookie.value)
        assertTrue(cookie.secure)
        assertFalse(cookie.hostOnly)
        assertEquals(4102444800L - now, cookie.maxAge)
        assertTrue(cookie.header().contains("Domain=instagram.com"))
        assertEquals("https://instagram.com/", cookie.url())
    }

    @Test
    fun httpOnlyPrefixIsRead() {
        val cookie = parse("#HttpOnly_.instagram.com\tTRUE\t/\tTRUE\t0\tds_user_id\t42").single()
        assertTrue(cookie.httpOnly)
        assertTrue(cookie.header().endsWith("HttpOnly"))
    }

    @Test
    fun otherDomainsAreDropped() {
        val text = listOf(
            ".facebook.com\tTRUE\t/\tTRUE\t0\ta\t1",
            ".com\tTRUE\t/\tTRUE\t0\tb\t1",
            ".evilinstagram.com\tTRUE\t/\tTRUE\t0\tc\t1",
            ".instagram.com.evil.org\tTRUE\t/\tTRUE\t0\td\t1",
            "i.instagram.com\tFALSE\t/\tTRUE\t0\te\t1",
        ).joinToString("\n")
        assertEquals(listOf("e"), parse(text).map { it.name })
    }

    @Test
    fun simpleFormatIsHostOnlyOnTheSite() {
        val cookies = parse("Cookie: a=1; b=2; Path=/; Secure")
        assertEquals(listOf("a", "b"), cookies.map { it.name })
        assertTrue(cookies.all { it.hostOnly && it.domain == host && it.path == "/" })
        assertFalse(cookies[0].header().contains("Domain="))
    }

    @Test
    fun malformedLinesAreSkippedWithoutFailing() {
        val text = listOf(
            "# Netscape HTTP Cookie File",
            "garbage",
            ".instagram.com\tMAYBE\t/\tTRUE\t0\tbad\t1",
            ".instagram.com\tTRUE\tno-slash\tTRUE\t0\tbad2\t1",
            ".instagram.com\tTRUE\t/\tTRUE\tsoon\tbad3\t1",
            ".instagram.com\tTRUE\t/\tTRUE\t0\tbad;name\t1",
            ".instagram.com\tTRUE\t/\tTRUE\t0\tgood\tok",
        ).joinToString("\r\n")
        assertEquals(listOf("good"), parse(text).map { it.name })
    }

    @Test
    fun expiredCookiesAreSkippedAndMillisecondsAreRead() {
        assertTrue(parse(".instagram.com\tTRUE\t/\tTRUE\t1600000000\told\t1").isEmpty())
        val cookie = parse(".instagram.com\tTRUE\t/\tTRUE\t4102444800000\tms\t1").single()
        assertEquals(4102444800L - now, cookie.maxAge)
    }

    @Test
    fun sessionCookiesGetALongLife() {
        assertEquals(30L * 24 * 3600, parse("a=1").single().maxAge)
    }

    @Test
    fun prefixedNamesFollowTheirRules() {
        assertTrue(parse("__Secure-x=1").single().secure)
        assertTrue(parse("__Host-y=1").single().secure)
        assertTrue(parse(".instagram.com\tTRUE\t/\tTRUE\t0\t__Host-z\t1").isEmpty())
        assertTrue(parse("i.instagram.com\tFALSE\t/a\tTRUE\t0\t__Host-w\t1").isEmpty())
    }

    @Test
    fun duplicatesKeepTheLastOne() {
        assertEquals("2", parse("a=1\na=2").single().value)
    }

    @Test
    fun controlCharactersAndAttributeNamesAreRejected() {
        assertTrue(parse("a=1\u0001").isEmpty())
        assertTrue(parse("Path=/; Domain=evil.com; HttpOnly").isEmpty())
    }

    @Test
    fun noHostMeansNothing() {
        assertTrue(CookieParse.parse("a=1", "", now).isEmpty())
    }
}
