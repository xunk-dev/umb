package com.zerox00.browser.web

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.webkit.WebViewCompat
import com.zerox00.browser.BottomSheet
import com.zerox00.browser.R
import com.zerox00.browser.designsystem.components.AppText
import com.zerox00.browser.designsystem.components.GlassButton
import com.zerox00.browser.designsystem.theme.AppType
import com.zerox00.browser.designsystem.theme.Theme
import com.zerox00.browser.ghost.GhostStore
import com.zerox00.browser.sites.Site
import com.zerox00.browser.sites.mode

@Composable
internal fun TraceSheet(controller: BrowserController, site: Site, onClose: () -> Unit) {
    val context = LocalContext.current
    var tick by remember { mutableStateOf(0) }
    val lines = tick.let { PageTrace.of(site.id) }
    val safe = PageTrace.safe(site.id)
    val report = header(context, site, safe) + "\n" + lines.joinToString("\n") { "[${it.first}] ${it.second}" }
    BottomSheet(onClose) {
        Column {
            AppText(stringResource(R.string.trace_title))
            hints(lines.map { it.first }.toSet()).forEach { AppText("• " + stringResource(it), color = Theme.colors.accentBright) }
            GlassButton(stringResource(if (safe) R.string.trace_safe_off else R.string.trace_safe_on), {
                PageTrace.toggleSafe(site.id)
                onClose()
                controller.refreshGhost(true)
            })
            AppText(stringResource(R.string.trace_safe_note), style = AppType.small, color = Theme.colors.textMuted)
            GlassButton(stringResource(R.string.trace_copy), { copy(context, report) })
            GlassButton(stringResource(R.string.trace_refresh), { tick++ })
            AppText(report, style = AppType.small)
        }
    }
}

private fun hints(kinds: Set<TraceKind>): List<Int> {
    val found = listOf(
        TraceKind.CRASH to R.string.trace_hint_crash,
        TraceKind.SSL to R.string.trace_hint_ssl,
        TraceKind.NET to R.string.trace_hint_net,
        TraceKind.HTTP to R.string.trace_hint_http,
        TraceKind.JS to R.string.trace_hint_js,
        TraceKind.BLOCK to R.string.trace_hint_block,
        TraceKind.BLANK to R.string.trace_hint_blank,
    ).filter { it.first in kinds }.map { it.second }
    return found.ifEmpty { listOf(R.string.trace_hint_none) }
}

private fun header(context: Context, site: Site, safe: Boolean): String {
    val web = WebViewCompat.getCurrentWebViewPackage(context)?.versionName
    val ghost = GhostStore(context).loadFor(site.key).on
    return "site=${site.key} webview=$web agent=${site.mode} ghost=$ghost " +
        "stealth=${Stealth.enabled(context, site.key)} proxy=${ProxyRoute.wanted()} safe=$safe\n" +
        "ua=${WebSetup.agentFor(context, site)}"
}

private fun copy(context: Context, text: String) {
    val board = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    board.setPrimaryClip(ClipData.newPlainText("trace", text))
}
