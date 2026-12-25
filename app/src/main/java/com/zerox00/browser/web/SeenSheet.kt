package com.zerox00.browser.web

import kotlinx.coroutines.delay
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import com.zerox00.browser.designsystem.components.GlassButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.zerox00.browser.BottomSheet
import com.zerox00.browser.R
import com.zerox00.browser.designsystem.components.AppText
import com.zerox00.browser.designsystem.theme.AppType
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import com.zerox00.browser.sites.Site
import com.zerox00.browser.designsystem.theme.Theme

@Composable
internal fun SeenSheet(site: Site, onClose: () -> Unit) {
    val record = SiteSeen.of(site.id)
    var tick by remember { mutableStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1000L)
            tick++
        }
    }
    tick.let { }
    val none = stringResource(R.string.seen_none)
    val sections = seenSections(record)
    BottomSheet(onClose) {
        Column(Modifier.verticalScroll(rememberScrollState())) {
            AppText(stringResource(R.string.seen_title))
            AppText(stringResource(R.string.seen_limits), style = AppType.small, color = Theme.colors.textMuted)
            GlassButton(
                stringResource(if (SiteSeen.deep) R.string.seen_deep_off else R.string.seen_deep_on),
                { SiteSeen.deep = !SiteSeen.deep },
            )
            AppText(stringResource(R.string.seen_deep_note), style = AppType.small, color = Theme.colors.textMuted)
            sections.forEach { (title, items) ->
                AppText("\n" + title, color = Theme.colors.accentBright)
                AppText(if (items.isEmpty()) none else items.joinToString("\n"), style = AppType.small)
            }
        }
    }
}

@Composable
private fun seenSections(record: SiteSeen.Record): List<Pair<String, List<String>>> {
    val asked = listOfNotNull(
        if (record.mic) stringResource(R.string.seen_mic) else null,
        if (record.camera) stringResource(R.string.seen_camera) else null,
    )
    val reads = record.reads.toList().sorted().mapNotNull { READ_NAMES[it] }.map { stringResource(it) }
    return listOf(
        stringResource(R.string.seen_reads) to reads,
        stringResource(R.string.seen_asked) to asked,
    )
}

private val READ_NAMES = mapOf(
    "canvas" to R.string.seen_canvas, "text" to R.string.seen_text, "webgl" to R.string.seen_webgl,
    "zone" to R.string.seen_zone, "agent" to R.string.seen_agent, "language" to R.string.seen_language,
    "hardware" to R.string.seen_hardware, "battery" to R.string.seen_battery, "screen" to R.string.seen_screen,
    "location" to R.string.seen_location, "audio" to R.string.seen_audio, "devices" to R.string.seen_devices,
)
