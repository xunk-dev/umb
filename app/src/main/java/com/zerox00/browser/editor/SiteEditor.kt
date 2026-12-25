package com.zerox00.browser.editor

import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.zerox00.browser.NEW_SITE
import com.zerox00.browser.R
import com.zerox00.browser.designsystem.components.ToggleSwitch
import com.zerox00.browser.designsystem.components.HubRows
import com.zerox00.browser.designsystem.components.HubRow
import com.zerox00.browser.designsystem.components.AppText
import com.zerox00.browser.designsystem.icons.AppIcon
import com.zerox00.browser.designsystem.icons.AppIconView
import com.zerox00.browser.designsystem.theme.AppShape
import com.zerox00.browser.designsystem.theme.AppType
import com.zerox00.browser.designsystem.theme.Theme
import com.zerox00.browser.press
import com.zerox00.browser.sites.FetchIdentity
import com.zerox00.browser.sites.IconFetcher
import com.zerox00.browser.sites.IconStore
import com.zerox00.browser.sites.PageName
import com.zerox00.browser.sites.Site
import com.zerox00.browser.sites.SiteList
import com.zerox00.browser.sites.SitesState
import com.zerox00.browser.sites.knownSiteName
import com.zerox00.browser.sites.label
import com.zerox00.browser.web.ProxyRoute
import com.zerox00.browser.web.RenderedHead
import com.zerox00.browser.web.RenderedPage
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
    val preview = Site(draft.id, draft.key.ifEmpty { draft.id }, draft.name, url.orEmpty(), draft.color)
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
    val leave = rememberLeaveGuard(draft, remember(id) { draft }, onClose)
    Column(Modifier.fillMaxSize()) {
        EditorForm(sites, id, draft, preview, phase, error, { draft = it }, { attempt++ }, leave, onClose)
        ErrorLine(error == DraftError.AGENT)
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

@Composable
private fun ColumnScope.ErrorLine(visible: Boolean) {
    AnimatedVisibility(
        visible = visible,
        enter = expandVertically(tween(220)) + fadeIn(tween(220)),
        exit = shrinkVertically(tween(160)) + fadeOut(tween(120)),
    ) {
        AppText(stringResource(R.string.editor_error_agent), Modifier.padding(horizontal = 20.dp, vertical = 2.dp), color = Theme.colors.accentBright)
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
    error: DraftError?,
    onDraft: (SiteDraft) -> Unit,
    onRetry: () -> Unit,
    onLeave: () -> Unit,
    onClose: () -> Unit,
) {
    Column(
        Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Reveal(0) { EditorHeader(if (id == NEW_SITE) R.string.editor_title_new else R.string.editor_title_edit, onLeave) }
        Reveal(1) { EditorHero(preview, draft.name, phase, onRetry) }
        Reveal(2) { LinkCard(draft, preview, phase, error, onDraft) }
        Reveal(3) { AgentRow(draft, onDraft) }
        Reveal(4) { BlockSection(draft.block) { onDraft(draft.copy(block = it)) } }
        Reveal(5) { PullRow(draft.pull) { onDraft(draft.copy(pull = it)) } }
        if (!draft.isNew) Reveal(6) { DeleteZone(sites, draft.id, onClose) }
    }
}

@Composable
private fun PullRow(on: Boolean, onChange: (Boolean) -> Unit) {
    val label = stringResource(R.string.editor_pull)
    HubRows {
        HubRow(AppIcon.RETRY, label, divider = false, trailing = { ToggleSwitch(on, onChange, label) })
    }
}

@Composable
private fun Reveal(index: Int, content: @Composable () -> Unit) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(index * 55L)
        progress.animateTo(1f, tween(460, easing = FastOutSlowInEasing))
    }
    Box(
        Modifier.graphicsLayer {
            alpha = progress.value
            translationY = (1f - progress.value) * 28.dp.toPx()
        },
    ) { content() }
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
