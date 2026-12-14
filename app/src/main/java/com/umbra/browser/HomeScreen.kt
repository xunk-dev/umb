package com.umbra.browser

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.dp
import com.umbra.browser.designsystem.components.Mascot
import com.umbra.browser.sites.IconFetcher
import com.umbra.browser.sites.Site
import com.umbra.browser.sites.SitesState
import com.umbra.browser.sites.label
import com.umbra.browser.web.BrowserActivity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val PANEL_TOP = 300.dp

@Composable
fun HomeScreen(sites: SitesState, onEdit: (String) -> Unit) {
    val context = LocalContext.current
    var recent by remember { mutableStateOf(Recents.load(context)) }
    val open: (Site) -> Unit = { site ->
        recent = Recents.push(context, site.id)
        context.startActivity(BrowserActivity.intent(context, site.id))
    }
    LaunchedEffect(sites.list) {
        withContext(Dispatchers.IO) { IconFetcher.refresh(context.applicationContext, sites.list) }
    }
    val first = (recent.mapNotNull { sites.find(it) } + sites.list).firstOrNull()
    Box(Modifier.fillMaxSize()) {
        Physical(Modifier.fillMaxSize()) { original ->
            HomeCharacter()
            if (first != null) {
                CompositionLocalProvider(LocalLayoutDirection provides original) {
                    ContinueBlock(
                        first, first.label(context), recent.isNotEmpty(),
                        { open(first) }, { onEdit(first.id) },
                        Modifier.align(Alignment.TopEnd).padding(end = 24.dp, top = 136.dp),
                    )
                }
            }
        }
        SitesPanel(sites.list, open, onEdit, sites::restoreDefaults, Modifier.padding(top = PANEL_TOP))
        HomeHeader({ onEdit(NEW_SITE) }, Modifier.padding(start = 22.dp, end = 22.dp, top = 16.dp))
    }
}

@Composable
private fun HomeCharacter() {
    Box(Modifier.offset((-60).dp, 60.dp).size(340.dp, 300.dp)) { MascotHalo(Modifier.fillMaxSize()) }
    Mascot(Modifier.offset((-34).dp, 66.dp).size(300.dp))
}
