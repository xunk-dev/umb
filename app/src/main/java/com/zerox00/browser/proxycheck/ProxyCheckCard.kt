package com.zerox00.browser.proxycheck

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.zerox00.browser.OverlaySlot
import com.zerox00.browser.R
import com.zerox00.browser.arabicUi
import com.zerox00.browser.designsystem.components.AppText
import com.zerox00.browser.designsystem.components.BackHeader
import com.zerox00.browser.designsystem.components.HubRow
import com.zerox00.browser.designsystem.components.HubRows
import com.zerox00.browser.designsystem.components.LocalMotionPaused
import com.zerox00.browser.designsystem.components.StatusPill
import com.zerox00.browser.designsystem.icons.AppIcon
import com.zerox00.browser.designsystem.theme.AppType
import com.zerox00.browser.designsystem.theme.Theme
import com.zerox00.browser.localDigits
import com.zerox00.browser.press
import kotlinx.coroutines.delay

private const val NAME_WORKING = "0x00-proxies-working.txt"
private const val NAME_FAST = "0x00-proxies-fast.txt"

@Composable
internal fun ProxyCheckCard(onBack: () -> Unit, onUsed: () -> Unit) {
    val context = LocalContext.current.applicationContext
    val model = remember { ProxyCheckModel(context) }
    val opener = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) model.loadFile(uri)
    }
    val exporter = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri ->
        if (uri != null) model.save(uri)
    }
    LaunchedEffect(model.running) {
        while (model.running) {
            model.refresh()
            delay(400L)
        }
        model.refresh()
    }
    DisposableEffect(model) { onDispose { model.stop() } }
    var editing by remember { mutableStateOf(false) }
    var options by remember { mutableStateOf(false) }
    var help by remember { mutableStateOf(false) }
    val snap = model.snapshot
    val input = snap == null || editing
    CheckHeader(model, input, onBack) { help = !help }
    if (input && help) AppText(stringResource(R.string.proxycheck_hint), style = AppType.small, color = Theme.colors.textMuted, maxLines = 12)
    if (snap == null || editing) {
        ProxyCheckInput(model) { opener.launch(arrayOf("text/plain", "text/csv", "application/json", "*/*")) }
    } else if (model.running) {
        CompositionLocalProvider(LocalMotionPaused provides options) { ProxyCheckProgress(model, snap) }
    } else {
        ProxyCheckResults(model, snap)
    }
    CheckLinks(model, input, { editing = it }) { options = true }
    model.message?.let { AppText(it, style = AppType.label, color = Theme.colors.accentBright, maxLines = 6) }
    if (input || model.running) {
        ProxyCheckRun(model) { editing = false }
    } else {
        ProxyCheckSave(model, onUsed) { exporter.launch(if (it) NAME_FAST else NAME_WORKING) }
    }
    if (options) OverlaySlot { ProxyCheckOptions(model) { options = false } }
}

@Composable
private fun CheckHeader(model: ProxyCheckModel, input: Boolean, onBack: () -> Unit, onHelp: () -> Unit) {
    val title = when {
        input -> R.string.proxycheck_title
        model.running -> R.string.proxycheck_now
        else -> R.string.proxycheck_results
    }
    val total = model.snapshot?.total
    BackHeader(stringResource(title), stringResource(R.string.common_back), onBack) {
        if (input) {
            val help = stringResource(R.string.proxycheck_help)
            Box(Modifier.size(44.dp).semantics { contentDescription = help }.press(onHelp), Alignment.Center) {
                AppText(stringResource(R.string.proxycheck_help_mark), style = AppType.title, color = Theme.colors.textMuted)
            }
        }
        if (!input && !model.running && total != null) StatusPill(localDigits(stringResource(R.string.proxycheck_count, total), arabicUi()), true)
    }
}

@Composable
private fun CheckLinks(model: ProxyCheckModel, input: Boolean, setEditing: (Boolean) -> Unit, onOptions: () -> Unit) {
    if (input) OptionStrip(model, onOptions)
    if (model.snapshot == null) return
    HubRows {
        val label = if (input) R.string.proxycheck_show else R.string.proxycheck_edit
        HubRow(if (input) AppIcon.GAUGE else AppIcon.EDIT, stringResource(label), divider = !input, onClick = { setEditing(!input) })
        if (!input) HubRow(AppIcon.CLOCK, stringResource(R.string.proxycheck_options), divider = false, onClick = onOptions)
    }
}
