package com.umbra.browser.sites

import android.content.Context
import com.umbra.browser.web.GhostWeb
import com.umbra.browser.web.WebSetup

class FetchIdentity(val agent: String, val language: String?) {
    companion object {
        fun of(context: Context, site: Site): FetchIdentity = FetchIdentity(
            WebSetup.agentFor(context, site),
            GhostWeb.headers(context, site.key)["Accept-Language"],
        )
    }
}
