package com.zerox00.browser.web

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.zerox00.browser.R
import com.zerox00.browser.designsystem.components.AppText
import com.zerox00.browser.designsystem.theme.AppType
import com.zerox00.browser.designsystem.theme.Theme
import com.zerox00.browser.lock.LockGate
import java.io.File

internal data class Entry(val gone: Gone, val file: String?, val mime: String, val size: Long)

internal enum class Kind(val label: Int) {
    ALL(R.string.recall_all), TEXT(R.string.recall_text), IMAGE(R.string.recall_images),
    VIDEO(R.string.recall_videos), AUDIO(R.string.recall_audio), FILE(R.string.recall_files)
}

internal fun kindOf(entry: Entry): Kind = when {
    entry.file == null -> Kind.TEXT
    entry.mime.startsWith("image/") -> Kind.IMAGE
    entry.mime.startsWith("video/") -> Kind.VIDEO
    entry.mime.startsWith("audio/") -> Kind.AUDIO
    else -> Kind.FILE
}

private fun entries(store: RecallStore, items: List<Gone>): List<Entry> = items.asReversed().flatMap { gone ->
    if (gone.media.isEmpty()) listOf(Entry(gone, null, "text/plain", gone.text.toByteArray().size.toLong()))
    else gone.media.map { Entry(gone, it, store.files.mime(it), store.files.size(it)) }
}

internal fun sizeText(bytes: Long): String =
    if (bytes < 1024 * 1024) "${(bytes + 1023) / 1024} KB" else "${bytes / (1024 * 1024)} MB"

@Composable
internal fun RecallButton(site: String, run: (String) -> Unit, modifier: Modifier) {
    var open by remember { mutableStateOf(false) }
    Chip(stringResource(R.string.recall_button), false, modifier) { open = true }
    if (open && !LockGate.locked) Vault(site, run) { open = false }
}

@Composable
private fun Vault(site: String, run: (String) -> Unit, close: () -> Unit) {
    val context = LocalContext.current.applicationContext
    val store = remember(site) { RecallStore(context, site) }
    var items by remember { mutableStateOf(store.all()) }
    var chat by remember { mutableStateOf<String?>(null) }
    var picked by remember { mutableStateOf(emptySet<Entry>()) }
    var viewing by remember { mutableStateOf<Entry?>(null) }
    DisposableEffect(Unit) {
        val cache = File(context.cacheDir, "recall")
        cache.deleteRecursively()
        onDispose { cache.deleteRecursively() }
    }
    fun back() {
        if (viewing != null) viewing = null
        else if (picked.isNotEmpty()) picked = emptySet()
        else if (chat != null) chat = null
        else close()
    }
    Dialog(::back, DialogProperties(usePlatformDefaultWidth = false)) {
        Column(Modifier.fillMaxSize().background(Theme.colors.background).systemBarsPadding().padding(16.dp)) {
            val all = remember(items) { entries(store, items) }
            val title = chat?.let { key -> chatName(items, key) } ?: stringResource(R.string.recall_vault)
            AppText("‹  $title", Modifier.fillMaxWidth().clickable(onClick = ::back).padding(vertical = 8.dp), AppType.title, maxLines = 1)
            AppText(stringResource(R.string.recall_used, sizeText(all.sumOf { it.size })), color = Theme.colors.textSecondary)
            val shown = viewing
            val open = chat
            when {
                shown != null -> Viewer(store, shown, { items = it; viewing = null }) { call -> run(call); close() }
                open == null -> Chats(store, all, run, close) { chat = it }
                else -> Grid(store, all.filter { it.gone.chat == open }, picked, { picked = it }, { viewing = it }) { items = it }
            }
        }
    }
}

private fun chatName(items: List<Gone>, chat: String): String =
    items.lastOrNull { it.chat == chat && it.title.isNotBlank() }?.title ?: chat

@Composable
private fun Chats(store: RecallStore, all: List<Entry>, run: (String) -> Unit, close: () -> Unit, open: (String) -> Unit) {
    var enabled by remember { mutableStateOf(store.enabled) }
    Row(Modifier.padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (!enabled) Chip(stringResource(R.string.recall_enable), true) { store.enabled = true; enabled = true }
        else Chip(stringResource(R.string.recall_teach), false) { run("teach()"); close() }
    }
    if (enabled) AppText(stringResource(R.string.recall_hint), color = Theme.colors.textSecondary)
    if (all.isEmpty()) Empty()
    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items(all.groupBy { it.gone.chat }.toList()) { (key, list) ->
            Column(Modifier.fillMaxWidth().background(Theme.colors.card, RoundedCornerShape(16.dp)).clickable { open(key) }.padding(14.dp)) {
                AppText(chatName(list.map { it.gone }.asReversed(), key), style = AppType.heading, maxLines = 1)
                AppText("${list.size}  |  ${sizeText(list.sumOf { it.size })}", color = Theme.colors.textSecondary)
            }
        }
    }
}

@Composable
private fun androidx.compose.foundation.layout.ColumnScope.Grid(
    store: RecallStore, all: List<Entry>, picked: Set<Entry>,
    pick: (Set<Entry>) -> Unit, view: (Entry) -> Unit, changed: (List<Gone>) -> Unit,
) {
    var kind by remember { mutableStateOf(Kind.ALL) }
    val shown = all.filter { kind == Kind.ALL || kindOf(it) == kind }
    Row(Modifier.horizontalScroll(rememberScrollState()).padding(vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Kind.entries.forEach { Chip(stringResource(it.label), it == kind) { kind = it; pick(emptySet()) } }
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        AppText(stringResource(R.string.recall_selected, picked.size, sizeText(picked.sumOf { it.size })), Modifier.weight(1f))
        Chip(stringResource(R.string.recall_select_all), false) { pick(shown.toSet()) }
    }
    if (shown.isEmpty()) Empty()
    LazyVerticalGrid(
        GridCells.Fixed(3), Modifier.weight(1f).padding(top = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(shown) { entry ->
            val toggle = { pick(if (entry in picked) picked - entry else picked + entry) }
            Tile(store, entry, entry in picked, { if (picked.isEmpty()) view(entry) else toggle() }, toggle)
        }
    }
    if (picked.isNotEmpty()) Actions(store, picked) { pick(emptySet()); changed(it) }
}
