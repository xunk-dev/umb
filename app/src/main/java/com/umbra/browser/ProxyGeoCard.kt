package com.umbra.browser

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.umbra.browser.designsystem.components.AppText
import com.umbra.browser.designsystem.components.HubRow
import com.umbra.browser.designsystem.components.HubRows
import com.umbra.browser.designsystem.icons.AppIcon
import com.umbra.browser.designsystem.theme.AppType
import com.umbra.browser.designsystem.theme.Theme
import com.umbra.browser.ghost.GhostGeo
import com.umbra.browser.ghost.GhostStore
import com.umbra.browser.web.ProxyRoute
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
internal fun ProxyGeo() {
    val context = LocalContext.current.applicationContext
    val scope = rememberCoroutineScope()
    var message by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    fun match() {
        if (busy) return
        if (!ProxyRoute.active()) {
            message = context.getString(R.string.proxy_geo_need)
            return
        }
        busy = true
        scope.launch {
            val guess = withContext(Dispatchers.IO) { GhostGeo.lookup() }
            message = if (guess == null) {
                context.getString(R.string.proxy_geo_failed)
            } else {
                GhostStore(context).matchTo(guess)
                context.getString(R.string.proxy_geo_done, guess.zone, guess.lang.ifEmpty { "-" })
            }
            busy = false
        }
    }
    HubRows {
        HubRow(AppIcon.GLOBE, stringResource(R.string.proxy_geo), value = stringResource(R.string.proxy_geo_via), onClick = { match() })
        SelfCheckRow()
    }
    message?.let { AppText(it, style = AppType.small, color = Theme.colors.accentBright, maxLines = 3) }
    AppText(stringResource(R.string.proxy_geo_hint), style = AppType.small, color = Theme.colors.textMuted, maxLines = 3)
}
