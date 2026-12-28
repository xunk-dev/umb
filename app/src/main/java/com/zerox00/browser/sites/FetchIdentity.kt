package com.zerox00.browser.sites

import android.content.Context
import com.zerox00.browser.web.GhostWeb
import com.zerox00.browser.web.WebSetup

class FetchIdentity(val agent: String, val language: String?) {
    companion object {
        fun of(context: Context, site: Site): FetchIdentity = FetchIdentity(
            WebSetup.agentFor(context, site),
            GhostWeb.headers(context, site.key)["Accept-Language"],
        )
    }
}
