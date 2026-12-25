package com.zerox00.browser.proxycheck

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zerox00.browser.R
import com.zerox00.browser.arabicUi
import com.zerox00.browser.designsystem.components.AppText
import com.zerox00.browser.designsystem.theme.AppShape
import com.zerox00.browser.designsystem.theme.AppType
import com.zerox00.browser.designsystem.theme.Theme
import com.zerox00.browser.localDigits

private val QuickInk = Color(0xFF2E9E6B)
private val SlowInk = Color(0xFFC98A1E)

@Composable
internal fun CheckSummary(snap: CheckSnapshot) {
    val colors = Theme.colors
    val slow = (snap.working - snap.fast).coerceAtLeast(0)
    val bad = (snap.done - snap.working).coerceAtLeast(0)
    Column(
        Modifier.fillMaxWidth().clip(AppShape.Hero).background(colors.card).border(1.dp, colors.cardBorder, AppShape.Hero).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Bottom) {
            AppText(localDigits(snap.working.toString(), arabicUi()), style = AppType.title.copy(fontSize = 52.sp, lineHeight = 60.sp))
            val of = stringResource(R.string.proxycheck_working_of, snap.done)
            AppText(localDigits(of, arabicUi()), Modifier.padding(bottom = 10.dp), color = colors.textMuted)
        }
        SplitBar(listOf(snap.fast to QuickInk, slow to SlowInk, bad to colors.accentBright))
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
            Key(R.string.proxycheck_quick, snap.fast, QuickInk)
            Key(R.string.proxycheck_slow, slow, SlowInk)
            Key(R.string.proxycheck_bad, bad, colors.accentBright)
        }
    }
}

@Composable
private fun SplitBar(parts: List<Pair<Int, Color>>) {
    val track = Theme.colors.cardBorder
    Canvas(Modifier.fillMaxWidth().height(6.dp)) {
        val round = CornerRadius(size.height / 2f)
        drawRoundRect(track, cornerRadius = round)
        val total = parts.sumOf { it.first }
        var start = 0f
        parts.filter { it.first > 0 }.forEach { (count, color) ->
            val width = size.width * count / total
            drawRoundRect(color, Offset(start, 0f), Size(width, size.height), round)
            start += width
        }
    }
}

@Composable
private fun Key(label: Int, count: Int, color: Color) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(7.dp).clip(AppShape.Round).background(color))
        AppText(stringResource(label) + " " + localDigits(count.toString(), arabicUi()), style = AppType.small, maxLines = 1)
    }
}

@Composable
internal fun SpeedBars(totalMs: Int, fastMs: Int) {
    val level = when {
        totalMs <= fastMs / 2 -> 3
        totalMs <= fastMs -> 2
        else -> 1
    }
    val ink = if (totalMs <= fastMs) QuickInk else SlowInk
    val track = Theme.colors.cardBorder
    Canvas(Modifier.width(13.dp).height(14.dp)) {
        val bar = 3.dp.toPx()
        repeat(3) {
            val tall = size.height * (it + 1) / 3f
            drawRoundRect(if (it < level) ink else track, Offset(it * (bar + 2.dp.toPx()), size.height - tall), Size(bar, tall), CornerRadius(bar / 2f))
        }
    }
}
