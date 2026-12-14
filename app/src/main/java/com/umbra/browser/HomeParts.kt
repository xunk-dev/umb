package com.umbra.browser

import android.content.Context
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umbra.browser.designsystem.components.AppText
import com.umbra.browser.designsystem.components.GlassButton
import com.umbra.browser.designsystem.components.GlassCard
import com.umbra.browser.designsystem.icons.AppIcon
import com.umbra.browser.designsystem.theme.AppType
import com.umbra.browser.designsystem.theme.Palette

const val NEW_SITE = ""

object HomeType {
    val cell = AppType.caption.copy(fontSize = 11.5.sp, lineHeight = 15.sp)
    val plus = AppType.body.copy(fontSize = 24.sp, lineHeight = 28.sp)
}

object Recents {
    fun load(context: Context): List<String> =
        prefs(context).getString("ids", "").orEmpty().split(",").filter { it.isNotEmpty() }

    fun push(context: Context, id: String): List<String> {
        val next = (listOf(id) + load(context)).distinct().take(2)
        prefs(context).edit().putString("ids", next.joinToString(",")).apply()
        return next
    }

    private fun prefs(context: Context) = context.getSharedPreferences("recent_sites", Context.MODE_PRIVATE)
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun Modifier.press(onClick: () -> Unit, onLong: (() -> Unit)? = null, longLabel: String? = null): Modifier = combinedClickable(
    interactionSource = remember { MutableInteractionSource() },
    indication = null,
    role = Role.Button,
    onLongClick = onLong,
    onLongClickLabel = longLabel,
    onClick = onClick,
)

@Composable
internal fun Physical(modifier: Modifier = Modifier, content: @Composable BoxScope.(LayoutDirection) -> Unit) {
    val original = LocalLayoutDirection.current
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) { Box(modifier, content = { content(original) }) }
}

@Composable
fun OpenDot(modifier: Modifier = Modifier) {
    val description = stringResource(R.string.home_open_tag)
    Box(
        modifier.size(11.dp).semantics { contentDescription = description }.drawBehind {
            val reach = size.minDimension / 2f + 10.dp.toPx()
            val glow = Brush.radialGradient(listOf(Palette.EmberDot.copy(alpha = 0.55f), Color.Transparent), center, reach)
            drawCircle(glow, reach)
            drawCircle(Palette.EmberDot, size.minDimension / 2f)
        },
    )
}

@Composable
fun EmptySites(onRestore: () -> Unit) {
    GlassCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            AppText(stringResource(R.string.home_empty_title), style = AppType.heading)
            AppText(stringResource(R.string.home_empty_body), Modifier.padding(top = 4.dp))
            GlassButton(stringResource(R.string.home_restore), onRestore, Modifier.padding(top = 12.dp), primary = true, icon = AppIcon.RETRY)
        }
    }
}
