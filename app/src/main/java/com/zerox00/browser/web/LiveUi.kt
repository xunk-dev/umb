package com.zerox00.browser.web

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.zerox00.browser.R
import com.zerox00.browser.designsystem.components.AppText
import com.zerox00.browser.designsystem.theme.Theme
import com.zerox00.browser.lock.LockGate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
internal fun LiveButton(site: String, modifier: Modifier) {
    var open by remember { mutableStateOf(false) }
    if (LiveRecord.running) {
        Chip(stringResource(R.string.rec_stop, sizeText(LiveRecord.bytes)), true, modifier) { LiveRecord.stop() }
    } else if (RecordPrefs.videoButton) {
        Chip(stringResource(R.string.rec_start), false, modifier) { open = true }
    }
    if (open && !LockGate.locked) Qualities(site) { open = false }
}

@Composable
private fun Qualities(site: String, close: () -> Unit) {
    val sink = LiveRecord.sink
    val context = androidx.compose.ui.platform.LocalContext.current.applicationContext
    val source = remember { sink?.source() }
    val options by produceState<List<Quality>?>(null) {
        value = withContext(Dispatchers.IO) { source?.let { options(LiveRecord.found(site), it) }.orEmpty() }
    }
    Dialog(onDismissRequest = close) {
        Column(
            Modifier.fillMaxWidth().background(Theme.colors.background, RoundedCornerShape(24.dp)).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val list = options
            if (list == null) AppText(stringResource(R.string.rec_looking))
            else if (list.isEmpty()) AppText(stringResource(R.string.rec_none))
            else {
                AppText(stringResource(R.string.rec_hint), color = Theme.colors.textSecondary)
                list.forEach { quality ->
                    Chip(quality.label, false, Modifier.fillMaxWidth()) {
                        source?.let { Recordings.start(context, quality, it) }
                        close()
                    }
                }
            }
        }
    }
}

private fun options(urls: List<String>, source: Source): List<Quality> {
    val single = ArrayList<Quality>()
    for (url in urls.take(6)) {
        val path = url.substringBefore('?')
        if (path.endsWith(".flv")) {
            single += Quality("FLV ${single.size + 1}", Track(url), flv = true)
            continue
        }
        val found = runCatching {
            val body = LiveRecord.text(url, source.agent, source.cookies)
            if (path.endsWith(".mpd")) return@runCatching Dash.variants(body, url)
            val variants = Hls.variants(body, url)
            val media = Hls.media(body, url)
            if (variants.isEmpty() && "#EXT-X-STREAM-INF" !in body && !media.locked && media.parts.isNotEmpty()) {
                single += Quality("HLS ${single.size + 1}", Track(url))
            }
            variants
        }.getOrDefault(emptyList())
        if (found.isNotEmpty()) return found
    }
    return single
}
