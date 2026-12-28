package com.zerox00.browser

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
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
    LifeDriver()
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val unit = HeroGeometry.unit(maxWidth, maxHeight)
        val height = maxHeight
        val travel = with(LocalDensity.current) { (unit * HeroGeometry.MASCOT_SIZE).toPx() }
        Box(Modifier.fillMaxSize().followFinger(unit)) {
            HeroWordmark(unit)
            HeroCloak(unit)
            HeroMascot(unit, Modifier.align(Alignment.TopCenter))
            HeroEyes(unit, height, Modifier.align(Alignment.TopCenter))
            HeroEmbers(unit)
            val panel = Modifier.padding(top = unit * HeroGeometry.PANEL_TOP).cardRise { travel }
            SitesPanel(shown, open, onEdit, sites::reorder, sites::restoreDefaults, panel)
        }
    }
}
