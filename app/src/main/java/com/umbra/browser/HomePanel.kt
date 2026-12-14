package com.umbra.browser

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.umbra.browser.designsystem.components.AppText
import com.umbra.browser.designsystem.components.sheetRim
import com.umbra.browser.designsystem.theme.AppShape
import com.umbra.browser.designsystem.theme.AppType
import com.umbra.browser.designsystem.theme.Palette
import com.umbra.browser.sites.Site

private val PanelBrush = Brush.verticalGradient(
    0f to Palette.GlassFillActive,
    0.4f to Palette.SheetMid,
    1f to Color.Transparent,
)

@Composable
fun SitesPanel(sites: List<Site>, onOpen: (Site) -> Unit, onEdit: (String) -> Unit, onRestore: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier
            .fillMaxSize()
            .clip(AppShape.Sheet)
            .background(PanelBrush)
            .sheetRim(Palette.GlassOutline)
            .verticalScroll(rememberScrollState())
            .padding(start = 18.dp, end = 18.dp, top = 22.dp, bottom = 22.dp + LocalDockInset.current),
    ) {
        AppText(
            stringResource(R.string.home_yours),
            Modifier.padding(start = 6.dp, end = 6.dp, bottom = 20.dp),
            style = AppType.section,
            color = Palette.Snow,
        )
        if (sites.isEmpty()) EmptySites(onRestore)
        SiteGrid(sites, onOpen, onEdit)
    }
}
