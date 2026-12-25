package com.zerox00.browser.web

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

internal object VpnCut {
    var lastSite: String? = null
    var lastUrl: String? = null
    var reason by mutableStateOf<Int?>(null)
}
