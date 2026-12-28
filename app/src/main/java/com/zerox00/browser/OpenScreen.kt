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
import com.zerox00.browser.designsystem.components.Mascot
import androidx.compose.foundation.layout.size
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

import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.zerox00.browser.designsystem.icons.AppIcon
import com.zerox00.browser.designsystem.icons.AppIconView
@Composable
fun OpenScreen(sites: SitesState, onAdd: () -> Unit) {
    val context = LocalContext.current
    val store = remember { PinStore(context) }
    var pinned by remember { mutableStateOf(store.load()) }
    var query by remember { mutableStateOf("") }
    var menu by remember { mutableStateOf(false) }
    val current = OpenSites.current()?.let { accountKey(it.first, it.second) }
    val entries = openEntries(sites)
    val shown = OpenOps.groups(OpenOps.filter(entries, query), pinned)
    val colors = Theme.colors
    Box(Modifier.fillMaxSize()) {
    Column(
        Modifier
            .fillMaxSize()
            .padding(top = 12.dp)
            .clip(AppShape.Sheet)
            .background(colors.surface.copy(alpha = 0.92f))
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 92.dp + LocalDockInset.current),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        OpenHeader { menu = !menu }
        if (menu) {
            CloseUnpinned(Modifier.align(Alignment.End)) {
                menu = false
                OpenOps.unpinned(entries, pinned).forEach { OpenSites.close(it.id, it.slot) }
            }
        }
        GlassField(query, { query = it }, stringResource(R.string.open_search), pill = true)
        if (entries.isEmpty()) Mascot(Modifier.size(148.dp).align(Alignment.CenterHorizontally))
        if (shown.isEmpty()) {
            val text = if (entries.isEmpty()) R.string.open_empty else R.string.home_no_results
            AppText(stringResource(text), Modifier.padding(vertical = 16.dp), color = colors.textMuted)
        }
        OpenGrid(shown, sites, current, pinned, onPin = { pinned = OpenOps.toggle(pinned, it).also(store::save) })
    }
    AddButton(Modifier.align(Alignment.BottomCenter), onAdd)
    }
}

@Composable
private fun openEntries(sites: SitesState): List<OpenEntry> {
    val context = LocalContext.current
    val slots = remember { AccountSlots(context) }
    return OpenSites.accounts().mapNotNull { (id, slot) ->
        sites.find(id)?.let {
            val label = slots.name(it.key, slot) ?: stringResource(R.string.accounts_slot, slot + 1)
            OpenEntry(id, slot, it.label(context), label)
        }
    }
}

@Composable
private fun CloseUnpinned(modifier: Modifier, onClick: () -> Unit) {
    val colors = Theme.colors
    Box(
        modifier.height(44.dp).clip(CircleShape).background(colors.glassFill).press(onClick).padding(horizontal = 18.dp),
        contentAlignment = Alignment.Center,
    ) {
        AppText(stringResource(R.string.open_close_unpinned), style = AppType.label, color = colors.accentLine)
    }
}

@Composable
private fun AddButton(modifier: Modifier, onAdd: () -> Unit) {
    val add = stringResource(R.string.open_add)
    Box(
        modifier.padding(bottom = LocalDockInset.current + 12.dp)
            .size(60.dp).clip(RoundedCornerShape(20.dp)).background(Theme.colors.accentLine)
            .semantics { contentDescription = add }.press(onAdd),
        contentAlignment = Alignment.Center,
    ) {
        AppIconView(AppIcon.ADD, Color(0xFF2A070F), size = 26.dp)
    }
}

@Composable
private fun OpenHeader(onMenu: () -> Unit) {
    val colors = Theme.colors
    val more = stringResource(R.string.open_menu)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        AppText(stringResource(R.string.nav_open), style = AppType.title)
        Column(
            Modifier.size(44.dp).semantics { contentDescription = more }.press(onMenu),
            verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            repeat(3) { Box(Modifier.size(4.dp).background(colors.textPrimary, CircleShape)) }
        }
    }
}

@Composable
private fun OpenGrid(groups: List<List<OpenEntry>>, sites: SitesState, current: String?, pinned: Set<String>, onPin: (String) -> Unit) {
    val context = LocalContext.current
    val motion = rememberMotionAllowed()
    val bursts = remember { mutableStateListOf<Burst>() }
    val places = remember { HashMap<String, Rect>() }
    val slide = remember { CardSlide() }
    val scope = rememberCoroutineScope()
    BurstOnClose(places, slide, bursts, motion)
    Box {
    Column(Modifier.onGloballyPositioned { slide.grid = it }, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        groups.chunked(2).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { group ->
                    val id = group.first().id
                    val site = sites.find(id)
                    if (site != null) {
                        key(id) {
                            OpenCard(
                                group, site, current, pinned,
                                onOpen = { openAccount(context, it, site) },
                                onPin = onPin,
                                onClose = { OpenSites.close(it.id, it.slot) },
                                modifier = Modifier.weight(1f).slideFrom(slide, id, places, scope, motion),
                            )
                        }
                    }
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
    bursts.forEach { burst -> key(burst) { Shred(burst) { bursts.remove(burst) } } }
    }
}

@Composable
private fun BurstOnClose(places: HashMap<String, Rect>, slide: CardSlide, bursts: MutableList<Burst>, motion: Boolean) {
    val open = OpenSites.accounts().map { (id, _) -> id }.toSet()
    LaunchedEffect(open) {
        (places.keys - open).forEach { gone ->
            val rect = places.remove(gone)
            slide.forget(gone)
            if (motion && rect != null) bursts.add(Burst(rect))
        }
    }
}

private fun openAccount(context: android.content.Context, entry: OpenEntry, site: Site) {
    AccountSlots(context).choose(site.key, entry.slot)
    context.startActivity(BrowserActivity.intent(context, site.id))
}
