package com.zerox00.browser

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.zerox00.browser.designsystem.components.AppText
import com.zerox00.browser.designsystem.components.SectionTitle
import com.zerox00.browser.designsystem.components.GlassCard
import com.zerox00.browser.designsystem.components.GlassToggle
import com.zerox00.browser.designsystem.icons.AppIcon
import com.zerox00.browser.designsystem.theme.AppType
import com.zerox00.browser.web.VpnGuard

@Composable
fun VpnCard(modifier: Modifier = Modifier) {
    val context = LocalContext.current.applicationContext
    var on by remember { mutableStateOf(VpnGuard.enabled) }
    GlassCard(modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp)) {
            SectionTitle(AppIcon.SHIELD, stringResource(R.string.vpn_title))
            GlassToggle(stringResource(R.string.vpn_toggle), on, {
                on = it
                VpnGuard.set(context, it)
            })
            AppText(stringResource(R.string.vpn_hint), style = AppType.caption, maxLines = 4)
        }
    }
}
