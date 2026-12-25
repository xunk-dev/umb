package com.zerox00.browser

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.zerox00.browser.sites.IconFetcher
import com.zerox00.browser.sites.Site
import com.zerox00.browser.sites.SiteDefaults
import com.zerox00.browser.sites.SitesState
import com.zerox00.browser.web.BrowserActivity

@Composable
fun HomeScreen(sites: SitesState, onEdit: (String) -> Unit) {
    val context = LocalContext.current
    val open: (Site) -> Unit = { site -> context.startActivity(BrowserActivity.intent(context, site.id)) }
    LaunchedEffect(sites.list) {
        IconFetcher.refresh(context.applicationContext, sites.list)
    }
    val shown = sites.list.filter { it.id != SiteDefaults.CHECK }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val unit = HeroGeometry.unit(maxWidth, maxHeight)
        HeroWordmark(unit)
        SitesPanel(shown, open, onEdit, sites::reorder, sites::restoreDefaults, Modifier.padding(top = unit * HeroGeometry.PANEL_TOP).introRise())
        HeroMascot(unit, Modifier.align(Alignment.TopCenter))
        HeroEyes(unit, maxHeight, Modifier.align(Alignment.TopCenter))
        Physical(Modifier.fillMaxSize()) { HeroAddButton({ onEdit(NEW_SITE) }) }
    }
}
