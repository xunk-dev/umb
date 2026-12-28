package com.zerox00.browser.web

import android.content.Context
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.zerox00.browser.designsystem.components.AppText
import com.zerox00.browser.designsystem.components.rememberMotionAllowed
import com.zerox00.browser.designsystem.theme.AppType
import com.zerox00.browser.designsystem.theme.Theme
import com.zerox00.browser.sound.SoundEntry
import com.zerox00.browser.sound.SoundStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

private const val BARS = 16

@Composable
internal fun SoundGrid(store: SoundStore, sounds: List<SoundEntry>, picked: String?, list: Boolean, pick: (String) -> Unit) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(if (list) 1 else 2),
        modifier = Modifier.fillMaxWidth().heightIn(max = 300.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(sounds, key = { it.id }) { sound ->
            val on = sound.id == picked
            val shape = RoundedCornerShape(18.dp)
            val card = Modifier
                .clip(shape)
                .background(Theme.colors.card)
                .border(2.dp, if (on) Theme.colors.accent else Theme.colors.cardBorder, shape)
                .semantics { selected = on }
                .clickable(role = Role.Button) { pick(sound.id) }
                .padding(8.dp)
            if (list) {
                Row(card.fillMaxWidth(), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                    Cover(store, sound.id, on, Modifier.size(56.dp))
                    MovingName(sound.name, Modifier.weight(1f))
                }
            } else {
                Column(card, Arrangement.spacedBy(8.dp), Alignment.CenterHorizontally) {
                    Cover(store, sound.id, on, Modifier.fillMaxWidth().height(80.dp))
                    MovingName(sound.name, Modifier.fillMaxWidth())
                }
            }
        }
    }
}

@Composable
private fun Cover(store: SoundStore, id: String, on: Boolean, modifier: Modifier) {
    val wave by produceState<FloatArray?>(null, id) { value = withContext(Dispatchers.IO) { store.wave(id) } }
    val back = if (on) Theme.colors.accent else Theme.colors.surface
    val bar = if (on) Theme.colors.onAccent else Theme.colors.accentBright
    Canvas(modifier.clip(RoundedCornerShape(12.dp)).background(back)) {
        val data = wave
        val step = size.width / (BARS + 2)
        val peak = data?.maxOrNull()?.takeIf { it > 0f } ?: 1f
        repeat(BARS) { i ->
            val level = if (data == null || data.isEmpty()) 0.1f else (data[i * data.size / BARS] / peak).coerceIn(0.1f, 1f)
            val h = size.height * 0.7f * level
            drawRect(
                bar,
                topLeft = androidx.compose.ui.geometry.Offset(step * (i + 1), (size.height - h) / 2),
                size = androidx.compose.ui.geometry.Size(step * 0.6f, h),
            )
        }
    }
}

@Composable
private fun MovingName(name: String, modifier: Modifier) {
    val scroll = rememberScrollState()
    val motion = rememberMotionAllowed()
    LaunchedEffect(name, scroll.maxValue, motion) {
        scroll.scrollTo(0)
        if (!motion || scroll.maxValue == 0 || scroll.maxValue == Int.MAX_VALUE) return@LaunchedEffect
        val time = (scroll.maxValue * 12).coerceAtLeast(1500)
        while (true) {
            delay(1000)
            scroll.animateScrollTo(scroll.maxValue, androidx.compose.animation.core.tween(time))
            delay(1000)
            scroll.animateScrollTo(0, androidx.compose.animation.core.tween(time))
        }
    }
    if (!motion) {
        AppText(name, modifier, AppType.label, maxLines = 2)
        return
    }
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Box(modifier.horizontalScroll(scroll, enabled = false), Alignment.Center) {
            AppText(name, style = AppType.label, maxLines = 1)
        }
    }
}

internal fun listView(context: Context): Boolean =
    context.getSharedPreferences("zerox_panel", Context.MODE_PRIVATE).getBoolean("list", false)

internal fun saveListView(context: Context, list: Boolean) =
    context.getSharedPreferences("zerox_panel", Context.MODE_PRIVATE).edit().putBoolean("list", list).apply()
