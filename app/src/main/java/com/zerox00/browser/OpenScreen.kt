package com.zerox00.browser

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.zerox00.browser.designsystem.components.AppText
import com.zerox00.browser.designsystem.components.GlassField
import com.zerox00.browser.designsystem.components.sheetRim
import com.zerox00.browser.designsystem.theme.AppShape
import com.zerox00.browser.designsystem.theme.AppType
import com.zerox00.browser.designsystem.theme.Theme
import com.zerox00.browser.sites.Site
import com.zerox00.browser.sites.SitesState
import com.zerox00.browser.sites.label
import com.zerox00.browser.web.AccountSlots
import com.zerox00.browser.web.BrowserActivity
import com.zerox00.browser.web.OpenSites
import com.zerox00.browser.web.accountKey
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.onGloballyPositioned
import com.zerox00.browser.designsystem.components.rememberMotionAllowed

@Composable
fun OpenScreen(sites: SitesState) {
    val context = LocalContext.current
    val store = remember { PinStore(context) }
    var pinned by remember { mutableStateOf(store.load()) }
    var query by remember { mutableStateOf("") }
    val current = OpenSites.current()?.let { accountKey(it.first, it.second) }
    val entries = OpenSites.accounts().mapNotNull { (id, slot) ->
        sites.find(id)?.let { OpenEntry(id, slot, it.label(context), stringResource(R.string.accounts_slot, slot + 1)) }
    }
    val shown = OpenOps.filter(OpenOps.ordered(entries, pinned), query)
    val colors = Theme.colors
    Column(
        Modifier
            .fillMaxSize()
            .padding(top = 12.dp)
            .clip(AppShape.Sheet)
            .background(colors.surface.copy(alpha = 0.92f))
            .sheetRim(colors.outline)
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 16.dp + LocalDockInset.current),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        OpenHeader(entries.size) { OpenOps.unpinned(entries, pinned).forEach { OpenSites.close(it.id, it.slot) } }
        GlassField(query, { query = it }, stringResource(R.string.open_search), pill = true)
        if (shown.isEmpty()) {
            val text = if (entries.isEmpty()) R.string.open_empty else R.string.home_no_results
            AppText(stringResource(text), Modifier.padding(vertical = 16.dp), color = colors.textMuted)
        }
        OpenGrid(shown, sites, current, pinned, onPin = { pinned = OpenOps.toggle(pinned, it).also(store::save) })
    }
}

@Composable
private fun OpenHeader(count: Int, onCloseUnpinned: () -> Unit) {
    val colors = Theme.colors
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        AppText(stringResource(R.string.open_title_count, OpenCount.digits(count, arabicUi())), style = AppType.title)
        Box(Modifier.height(44.dp).press(onCloseUnpinned), contentAlignment = Alignment.Center) {
            AppText(stringResource(R.string.open_close_unpinned), style = AppType.label, color = colors.accentLine)
        }
    }
}

@Composable
private fun OpenGrid(entries: List<OpenEntry>, sites: SitesState, current: String?, pinned: Set<String>, onPin: (String) -> Unit) {
    val context = LocalContext.current
    val motion = rememberMotionAllowed()
    val bursts = remember { mutableStateListOf<Burst>() }
    val places = remember { HashMap<String, Rect>() }
    val slide = remember { CardSlide() }
    val scope = rememberCoroutineScope()
    val open = OpenSites.accounts().map { (id, slot) -> accountKey(id, slot) }.toSet()
    LaunchedEffect(open) {
        (places.keys - open).forEach { gone ->
            val rect = places.remove(gone)
            slide.forget(gone)
            if (motion && rect != null) bursts.add(Burst(rect))
        }
    }
    Box {
    Column(Modifier.onGloballyPositioned { slide.grid = it }, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        entries.chunked(2).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { entry ->
                    val site = sites.find(entry.id)
                    if (site != null) {
                        OpenCard(
                            entry, site, entry.key == current, entry.key in pinned,
                            onOpen = { openAccount(context, entry, site) },
                            onPin = { onPin(entry.key) },
                            onClose = {
                                OpenSites.close(entry.id, entry.slot)
                            },
                            modifier = Modifier.weight(1f).slideFrom(slide, entry.key, places, scope, motion),
                        )
                    }
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
    bursts.forEach { burst -> key(burst) { Shred(burst) { bursts.remove(burst) } } }
    }
}

private fun openAccount(context: android.content.Context, entry: OpenEntry, site: Site) {
    AccountSlots(context).choose(site.key, entry.slot)
    context.startActivity(BrowserActivity.intent(context, site.id))
}
