package com.zerox00.browser

import androidx.compose.ui.graphics.Path
import com.zerox00.browser.designsystem.components.DockDot
import com.zerox00.browser.designsystem.components.DockIcons

enum class AppTab(val label: Int, val path: Path, val dot: DockDot?) {
    HOME(R.string.nav_home, DockIcons.Sites, DockIcons.SitesDot),
    OPEN(R.string.nav_open, DockIcons.Open, null),
    MEDIA(R.string.nav_media, DockIcons.Media, DockIcons.MediaDot),
    SETTINGS(R.string.nav_settings, DockIcons.Settings, DockIcons.SettingsDot),
}
