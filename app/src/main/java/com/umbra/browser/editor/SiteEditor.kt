package com.umbra.browser.editor

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.umbra.browser.NEW_SITE
import com.umbra.browser.R
import com.umbra.browser.designsystem.components.AppText
import com.umbra.browser.designsystem.components.GlassButton
import com.umbra.browser.designsystem.icons.AppIcon
import com.umbra.browser.designsystem.icons.AppIconView
import com.umbra.browser.designsystem.theme.AppShape
import com.umbra.browser.designsystem.theme.AppType
import com.umbra.browser.designsystem.theme.Theme
import com.umbra.browser.press
import com.umbra.browser.sites.FetchIdentity
import com.umbra.browser.sites.IconFetcher
import com.umbra.browser.sites.IconStore
import com.umbra.browser.sites.PageName
import com.umbra.browser.sites.Site
import com.umbra.browser.sites.SiteList
import com.umbra.browser.sites.SitesState
import com.umbra.browser.sites.knownSiteName
import com.umbra.browser.web.ProxyRoute
import com.umbra.browser.web.RenderedHead
import com.umbra.browser.web.RenderedPage
import com.umbra.browser.sites.label
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

private const val TYPING_PAUSE_MS = 800L

enum class FetchPhase { IDLE, NAME, ICON, DONE, FAILED, BLOCKED }

@Composable
fun SiteEditor(sites: SitesState, id: String, onClose: () -> Unit) {
    val context = LocalContext.current
    val existing = remember(id) { sites.find(id) }
    val defaultLabel = existing?.label(context).orEmpty()
    var draft by remember(id) { mutableStateOf(SiteDraft.from(existing, sites.newId(), defaultLabel)) }
    var error by remember(id) { mutableStateOf<DraftError?>(null) }
    val url = SiteList.normalizeUrl(draft.url)
    val preview = Site(draft.id, draft.key, draft.name, url.orEmpty(), draft.color)
    var phase by remember(id) { mutableStateOf(FetchPhase.IDLE) }
    var attempt by remember(id) { mutableIntStateOf(0) }
    LaunchedEffect(url, attempt) {
        phase = FetchPhase.IDLE
        if (url == null || url == draft.originalUrl || !IconFetcher.reachable(url)) return@LaunchedEffect
        delay(TYPING_PAUSE_MS)
        val hooks = FetchHooks({ draft.wantsName() }, { draft = draft.fetchedName(it) }, { phase = it })
        fetchSite(context, url, preview, hooks)
    }
    val busy = phase == FetchPhase.NAME
    Column(Modifier.fillMaxSize()) {
        EditorForm(sites, id, draft, preview, phase, { draft = it }, { attempt++ }, onClose)
        error?.let {
            AppText(stringResource(errorText(it)), Modifier.padding(horizontal = 20.dp), color = Theme.colors.accentBright)
        }
        SaveButton(!busy) {
            val named = if (draft.name.isBlank() && url != null) draft.copy(name = PageName.host(url)) else draft
            error = named.error()
            if (error == null) {
                sites.save(named.toSite(defaultLabel))
                onClose()
            }
        }
    }
}

private class FetchHooks(
    val wantsName: () -> Boolean,
    val onName: (String) -> Unit,
    val onPhase: (FetchPhase) -> Unit,
)

private suspend fun fetchSite(context: Context, url: String, preview: Site, hooks: FetchHooks) {
    hooks.onPhase(FetchPhase.NAME)
    val identity = FetchIdentity.of(context, preview)
    val page = withContext(Dispatchers.IO) { IconFetcher.page(url, identity) }
    var rendered: RenderedHead? = null
    var name = knownSiteName(context, url)
        ?: page?.let { withContext(Dispatchers.IO) { IconFetcher.name(url, it, identity) } }
    if (name == null && page != null && hooks.wantsName()) {
        rendered = RenderedPage.head(context, preview)
        name = rendered?.let { PageName.clean(it.siteName) ?: PageName.fromTitle(it.title, url) }
    }
    hooks.onName(name ?: PageName.host(url))
    if (page == null) {
        hooks.onPhase(if (ProxyRoute.blocking()) FetchPhase.BLOCKED else FetchPhase.FAILED)
        return
    }
    hooks.onPhase(FetchPhase.ICON)
    val app = context.applicationContext
    withContext(Dispatchers.IO) { IconFetcher.icon(app, preview, rendered?.icons.orEmpty() + page, identity) }
    if (rendered == null && IconStore.load(app, preview) == null && IconStore.vector(app, preview) == null) {
        RenderedPage.head(context, preview)?.let {
            withContext(Dispatchers.IO) { IconFetcher.icon(app, preview, it.icons + page, identity) }
        }
    }
    hooks.onPhase(FetchPhase.DONE)
}

@Composable
private fun ColumnScope.EditorForm(
    sites: SitesState,
    id: String,
    draft: SiteDraft,
    preview: Site,
    phase: FetchPhase,
    onDraft: (SiteDraft) -> Unit,
    onRetry: () -> Unit,
    onClose: () -> Unit,
) {
    Column(
        Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        EditorHeader(if (id == NEW_SITE) R.string.editor_title_new else R.string.editor_title_edit, onClose)
        EditorHero(preview, draft.name, phase, onRetry)
        LinkCard(draft, phase, onDraft)
        ColorRow(draft.color) { onDraft(draft.copy(color = it)) }
        AgentRow(draft, onDraft)
        BlockSection(draft.block) { onDraft(draft.copy(block = it)) }
        if (!draft.isNew) ManageRow(sites, draft.id, onClose)
    }
}

@Composable
private fun EditorHeader(title: Int, onClose: () -> Unit) {
    val colors = Theme.colors
    val close = stringResource(R.string.editor_close)
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        AppText(stringResource(title), Modifier.weight(1f), AppType.title)
        Box(
            Modifier
                .size(44.dp)
                .background(colors.card, AppShape.Round)
                .semantics { contentDescription = close }
                .press(onClose),
            contentAlignment = Alignment.Center,
        ) { AppIconView(AppIcon.CROSS, colors.textPrimary, size = 18.dp) }
    }
}

@Composable
private fun SaveButton(enabled: Boolean, onClick: () -> Unit) {
    val colors = Theme.colors
    Box(
        Modifier
            .padding(horizontal = 20.dp, vertical = 12.dp)
            .fillMaxWidth()
            .height(54.dp)
            .alpha(if (enabled) 1f else 0.45f)
            .background(Brush.verticalGradient(listOf(colors.accent, lerp(colors.accent, Color.Black, 0.3f))), AppShape.Pill)
            .press({ if (enabled) onClick() }),
        contentAlignment = Alignment.Center,
    ) {
        AppText(stringResource(R.string.editor_save), style = AppType.heading, color = colors.onAccent)
    }
}

@Composable
private fun ManageRow(sites: SitesState, id: String, onClose: () -> Unit) {
    var confirm by remember { mutableStateOf(false) }
    Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        GlassButton(stringResource(R.string.editor_move_earlier), { sites.move(id, -1) }, icon = AppIcon.ARROW_LEFT)
        GlassButton(stringResource(R.string.editor_move_later), { sites.move(id, 1) }, icon = AppIcon.ARROW_RIGHT)
    }
    GlassButton(
        text = stringResource(if (confirm) R.string.editor_delete_confirm else R.string.editor_delete),
        icon = AppIcon.TRASH,
        onClick = {
            if (confirm) {
                sites.delete(id)
                onClose()
            } else {
                confirm = true
            }
        },
        modifier = Modifier.padding(top = 10.dp),
    )
}

private fun errorText(error: DraftError): Int = when (error) {
    DraftError.NAME -> R.string.editor_error_name
    DraftError.URL -> R.string.editor_error_url
    DraftError.AGENT -> R.string.editor_error_agent
}
