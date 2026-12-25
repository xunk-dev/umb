package com.zerox00.browser.web

object ClearSession {
    fun run(onDone: () -> Unit) {
        val stores = SiteProfile.stores()
        stores.forEach { it.second.deleteAllData() }
        var left = stores.size
        stores.forEach { (cookies, _) ->
            cookies.removeAllCookies {
                left--
                if (left == 0) {
                    stores.forEach { it.first.flush() }
                    onDone()
                }
            }
        }
    }
}
