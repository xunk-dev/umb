package com.umbra.browser.web

import android.webkit.CookieManager

internal object CookieImport {
    fun replace(jar: CookieManager, shared: Boolean, siteHost: String, cookies: List<ParsedCookie>, done: (Int) -> Unit) {
        jar.setAcceptCookie(true)
        if (shared) {
            expireSite(jar, siteHost)
            return add(jar, cookies, done)
        }
        jar.removeAllCookies { add(jar, cookies, done) }
    }

    private fun add(jar: CookieManager, cookies: List<ParsedCookie>, done: (Int) -> Unit) {
        var pending = cookies.size
        var accepted = 0
        cookies.forEach { cookie ->
            jar.setCookie(cookie.url(), cookie.header()) { ok ->
                if (ok) accepted++
                pending--
                if (pending == 0) {
                    jar.flush()
                    done(accepted)
                }
            }
        }
    }

    private fun expireSite(jar: CookieManager, host: String) {
        val url = "https://$host/"
        val base = SiteFamily.baseOf(host)
        val names = jar.getCookie(url).orEmpty().split(';').map { it.substringBefore('=').trim() }.filter { it.isNotEmpty() }
        names.forEach { name ->
            listOf("", "; Domain=$host", "; Domain=$base").forEach { scope ->
                jar.setCookie(url, "$name=; Max-Age=0; Path=/$scope")
            }
        }
    }
}
