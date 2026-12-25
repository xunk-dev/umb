package com.zerox00.browser.designsystem.components

import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.PathParser

class DockDot(val x: Float, val y: Float, val radius: Float, val filled: Boolean)

class DockItem(val label: String, val path: Path, val dot: DockDot?, val badge: String? = null)

object DockIcons {
    val Sites = parse("M5.5 20.5V11a6.5 6.5 0 0 1 13 0v9.5M2.5 20.5h19")
    val Open = parse("M7 8V4h14v10h-3.5M5 8h10.5a2 2 0 0 1 2 2v8a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-8a2 2 0 0 1 2-2zM3 12h14.5")
    val Media = parse("M14.5 3.5l6 3.5-6 3.5zM4 16v2M8 14.5v5M12 13v8M16 14.5v5M20 16v2")
    val Settings = parse(
        "M2.5 12s3.6-6.5 9.5-6.5S21.5 12 21.5 12s-3.6 6.5-9.5 6.5S2.5 12 2.5 12zM12 12.9v2.6",
    )
    val SitesDot = DockDot(12f, 14.2f, 1.5f, true)
    val MediaDot = DockDot(7f, 7f, 3.5f, false)
    val SettingsDot = DockDot(12f, 11f, 1.9f, false)

    private fun parse(data: String): Path = PathParser().parsePathString(data).toPath()
}
