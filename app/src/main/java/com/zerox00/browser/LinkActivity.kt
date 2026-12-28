package com.zerox00.browser

import android.app.Activity
import android.os.Bundle
import android.widget.Toast
import com.zerox00.browser.sites.SiteStore
import com.zerox00.browser.web.BrowserActivity
import com.zerox00.browser.web.openLink

class LinkActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val link = intent?.dataString.orEmpty()
        val intent = openLink(this, link, SiteStore(applicationContext).load())
        if (intent != null) startActivity(intent) else Toast.makeText(this, R.string.link_no_site, Toast.LENGTH_LONG).show()
        finish()
    }
}
