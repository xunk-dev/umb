package com.umbra.browser

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import com.umbra.browser.designsystem.components.AppText
import com.umbra.browser.designsystem.components.BackHeader
import com.umbra.browser.designsystem.components.FieldRow
import com.umbra.browser.designsystem.components.GroupLabel
import com.umbra.browser.designsystem.components.HubButton
import com.umbra.browser.designsystem.components.HubRows
import com.umbra.browser.designsystem.components.HubToggleRow
import com.umbra.browser.designsystem.components.SegmentedControl
import com.umbra.browser.designsystem.components.StatusPill
import com.umbra.browser.designsystem.icons.AppIcon
import com.umbra.browser.designsystem.theme.AppType
import com.umbra.browser.designsystem.theme.Theme
import com.umbra.browser.web.ProxyApply
import com.umbra.browser.web.ProxyResult
import com.umbra.browser.web.ProxyStore

@Composable
fun ProxyCard(onBack: () -> Unit) {
    val context = LocalContext.current.applicationContext
    val form = remember { ProxyForm(ProxyStore(context)) }
    BackHeader(stringResource(R.string.proxy_title), stringResource(R.string.common_back), onBack) {
        StatusPill(stringResource(if (form.on) R.string.state_on else R.string.state_off), form.on)
    }
    ProxyFlow(form.on, form.fields.scheme.uppercase())
    HubRows { HubToggleRow(AppIcon.GLOBE, stringResource(R.string.proxy_toggle), form.on, { form.submit(it) }, divider = false) }
    ProxyInputs(form)
    ProxyGeo()
    form.status?.let { AppText(stringResource(it), style = AppType.label, color = Theme.colors.accentBright, maxLines = 3) }
    AppText(stringResource(R.string.proxy_hint), style = AppType.small, color = Theme.colors.textMuted)
    HubButton(stringResource(R.string.proxy_apply), { form.submit(form.on) }, Modifier.fillMaxWidth(), icon = AppIcon.CHECK)
}

private class ProxyForm(private val store: ProxyStore) {
    var on by mutableStateOf(store.on)
    var fields by mutableStateOf(ProxyFields.of(store.url))
    var user by mutableStateOf(store.user)
    var password by mutableStateOf("")
    var saved by mutableStateOf(store.hasPassword)
    var status by mutableStateOf(ProxyApply.last?.let(::statusText))

    fun submit(want: Boolean) {
        val url = fields.url()
        if (!store.save(want, url, user, password.ifEmpty { null })) {
            status = R.string.proxy_secret_failed
        } else {
            ProxyApply.apply(store) { result ->
                if (want && result != ProxyResult.APPLIED) {
                    store.save(false, url, user)
                    ProxyApply.apply(store) { }
                }
                on = store.on
                status = statusText(result)
            }
        }
        password = ""
        user = store.user
        saved = store.hasPassword
    }
}

@Composable
private fun ProxyInputs(form: ProxyForm) {
    val fields = form.fields
    GroupLabel(stringResource(R.string.proxy_type))
    SegmentedControl(
        ProxyFields.SCHEMES.map { it.uppercase() },
        ProxyFields.SCHEMES.indexOf(fields.scheme).coerceAtLeast(0),
        { form.fields = form.fields.copy(scheme = ProxyFields.SCHEMES[it]) },
        ltr = true,
    )
    HubRows {
        FieldRow(AppIcon.SERVER, stringResource(R.string.proxy_host), fields.host, { form.fields = form.fields.withHost(it) }, hint = stringResource(R.string.proxy_host_hint))
        FieldRow(
            AppIcon.PLUG, stringResource(R.string.proxy_port), fields.port,
            { form.fields = form.fields.copy(port = it.filter(Char::isDigit).take(MAX_PORT_DIGITS)) },
            hint = stringResource(R.string.proxy_port_hint), keyboardType = KeyboardType.Number,
        )
        FieldRow(AppIcon.USER, stringResource(R.string.proxy_user), form.user, { form.user = it.take(MAX_USER) }, hint = stringResource(R.string.proxy_optional))
        FieldRow(
            AppIcon.KEY, stringResource(R.string.proxy_pass), form.password, { form.password = it.take(MAX_PASSWORD) },
            hint = stringResource(R.string.proxy_optional), divider = false, password = true,
        )
    }
    if (form.saved && form.user.isNotEmpty()) AppText(stringResource(R.string.proxy_pass_saved), style = AppType.small, color = Theme.colors.accentBright)
    AppText(stringResource(R.string.proxy_user_hint), style = AppType.small, color = Theme.colors.textMuted)
    AppText(stringResource(R.string.proxy_pass_hint), style = AppType.small, color = Theme.colors.textMuted)
}

private const val MAX_PORT_DIGITS = 5
private const val MAX_USER = 100
private const val MAX_PASSWORD = 200

private fun statusText(result: ProxyResult): Int = when (result) {
    ProxyResult.APPLIED -> R.string.proxy_applied
    ProxyResult.CLEARED -> R.string.proxy_cleared
    ProxyResult.UNSUPPORTED -> R.string.proxy_unsupported
    ProxyResult.INVALID -> R.string.proxy_invalid
}
