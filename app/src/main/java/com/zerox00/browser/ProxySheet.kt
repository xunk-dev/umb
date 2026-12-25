package com.zerox00.browser

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.zerox00.browser.designsystem.components.AppText
import com.zerox00.browser.designsystem.components.GlassField
import com.zerox00.browser.designsystem.components.GroupLabel
import com.zerox00.browser.designsystem.components.HubButton
import com.zerox00.browser.designsystem.components.SegmentedControl
import com.zerox00.browser.designsystem.theme.AppType
import com.zerox00.browser.designsystem.theme.Theme

private const val MAX_PORT_DIGITS = 5
private const val MAX_USER = 100
private const val MAX_PASSWORD = 200

@Composable
internal fun ProxySheet(form: ProxyForm, onClose: () -> Unit) {
    val dismiss = {
        form.restore()
        onClose()
    }
    BottomSheet(dismiss) {
        val close = LocalSheetClose.current
        var failed by remember { mutableStateOf(false) }
        AppText(stringResource(R.string.proxy_server), Modifier.fillMaxWidth(), AppType.title)
        ServerFields(form)
        if (form.fields.scheme.startsWith("http")) LoginFields(form) else Note(R.string.proxy_login_http_only)
        if (failed) {
            val reason = if (form.savable) R.string.proxy_secret_failed else R.string.proxy_invalid
            AppText(stringResource(reason), Modifier.fillMaxWidth(), AppType.small, Theme.colors.accentBright, maxLines = 5)
        }
        HubButton(stringResource(R.string.proxy_save), {
            if (form.savable && form.submit(form.on)) close(onClose) else failed = true
        }, Modifier.fillMaxWidth())
        HubButton(stringResource(R.string.proxy_cancel), { close(dismiss) }, Modifier.fillMaxWidth(), primary = false)
    }
}

@Composable
private fun ServerFields(form: ProxyForm) {
    val fields = form.fields
    SegmentedControl(
        ProxyFields.SCHEMES.map { it.uppercase() },
        ProxyFields.SCHEMES.indexOf(fields.scheme).coerceAtLeast(0),
        { form.fields = form.fields.copy(scheme = ProxyFields.SCHEMES[it]) },
        ltr = true,
    )
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
        Field(R.string.proxy_host, Modifier.weight(1f)) {
            GlassField(fields.host, { form.fields = form.fields.withHost(it) }, stringResource(R.string.proxy_host_hint), ltr = true)
        }
        Field(R.string.proxy_port, Modifier.width(96.dp)) {
            GlassField(
                fields.port, { form.fields = form.fields.copy(port = it.filter(Char::isDigit).take(MAX_PORT_DIGITS)) },
                stringResource(R.string.proxy_port_hint), ltr = true, keyboardType = KeyboardType.Number,
            )
        }
    }
}

@Composable
private fun LoginFields(form: ProxyForm) {
    var shown by remember { mutableStateOf(false) }
    Field(R.string.proxy_user) {
        GlassField(form.user, { form.user = it.take(MAX_USER) }, stringResource(R.string.proxy_optional), ltr = true)
    }
    Field(R.string.proxy_pass) {
        val hint = if (form.saved) R.string.proxy_pass_keep else R.string.proxy_optional
        GlassField(form.password, { form.password = it.take(MAX_PASSWORD) }, stringResource(hint), ltr = true, password = !shown)
    }
    HubButton(stringResource(if (shown) R.string.proxy_pass_hide else R.string.proxy_pass_show), { shown = !shown }, primary = false)
    if (form.saved && form.user.isNotEmpty()) Note(R.string.proxy_pass_saved)
    Note(R.string.proxy_login_clear)
}

@Composable
private fun Field(label: Int, modifier: Modifier = Modifier.fillMaxWidth(), content: @Composable () -> Unit) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        GroupLabel(stringResource(label))
        content()
    }
}

@Composable
private fun Note(text: Int) {
    AppText(stringResource(text), Modifier.fillMaxWidth(), AppType.small, Theme.colors.textMuted, maxLines = 3)
}
