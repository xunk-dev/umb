package com.zerox00.browser

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.zerox00.browser.designsystem.components.AppText
import com.zerox00.browser.designsystem.components.BackHeader
import com.zerox00.browser.designsystem.components.HubRow
import com.zerox00.browser.designsystem.components.HubRows
import com.zerox00.browser.designsystem.components.ToggleSwitch
import com.zerox00.browser.designsystem.icons.AppIcon
import com.zerox00.browser.designsystem.icons.AppIconView
import com.zerox00.browser.designsystem.theme.AppShape
import com.zerox00.browser.designsystem.theme.AppType
import com.zerox00.browser.designsystem.theme.Theme
import com.zerox00.browser.web.ProxyStore

private val OnInk = Color(0xFF2E9E6B)

@Composable
fun ProxyCard(onBack: () -> Unit) {
    val context = LocalContext.current.applicationContext
    val form = remember { ProxyForm(ProxyStore(context)) }
    var editing by remember { mutableStateOf(false) }
    BackHeader(stringResource(R.string.proxy_title), stringResource(R.string.common_back), onBack)
    ProxyHero(form.on) { want ->
        if (want && !form.valid) editing = true else form.submit(want)
    }
    form.status?.let {
        AppText(stringResource(it), Modifier.fillMaxWidth(), AppType.label, Theme.colors.accentBright, maxLines = 4, align = TextAlign.Center)
    }
    HubRows { ServerRow(form) { editing = true } }
    ProxyGeo()
    ExpandNote(R.string.proxy_hint_short, listOf(R.string.proxy_hint))
    if (editing) OverlaySlot { ProxySheet(form) { editing = false } }
}

@Composable
private fun ProxyHero(on: Boolean, onChange: (Boolean) -> Unit) {
    val colors = Theme.colors
    Column(
        Modifier.fillMaxWidth().padding(vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.size(88.dp).background(if (on) OnInk.copy(alpha = 0.18f) else colors.card, AppShape.Round), Alignment.Center) {
            AppIconView(AppIcon.SHIELD, if (on) OnInk else colors.textMuted, size = 40.dp)
        }
        AppText(stringResource(if (on) R.string.proxy_state_on else R.string.proxy_state_off), style = AppType.title, color = if (on) OnInk else colors.textPrimary)
        AppText(stringResource(if (on) R.string.proxy_sees_proxy else R.string.proxy_sees_you), style = AppType.small, color = colors.textMuted, maxLines = 2)
        ToggleSwitch(on, onChange, stringResource(R.string.proxy_toggle))
    }
}

@Composable
private fun ServerRow(form: ProxyForm, onClick: () -> Unit) {
    val url = form.fields.url()
    HubRow(
        AppIcon.SERVER,
        stringResource(R.string.proxy_server),
        divider = false,
        onClick = onClick,
        subtitle = url.ifEmpty { stringResource(R.string.proxy_server_none) },
    )
}
