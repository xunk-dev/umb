package com.zerox00.browser.replay

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zerox00.browser.R
import com.zerox00.browser.designsystem.components.AppText
import com.zerox00.browser.designsystem.components.rememberMotionAllowed
import com.zerox00.browser.designsystem.theme.AppType
import com.zerox00.browser.designsystem.theme.Palette

private const val CLOSE = "M6 6l12 12M18 6L6 18"
private const val LIST = "M4 7h16M4 12h16M4 17h10"
private const val BACK_RTL = "M9 6l6 6-6 6"
private const val BACK_LTR = "M15 6l-6 6 6 6"
private const val MORE = "M5 12h.01M12 12h.01M19 12h.01"
private const val PLAY = "M7 5l10 7-10 7z"
private const val IMPORT = "M12 4v11M7 10l5 5 5-5M4 20h16"
private const val EXPORT = "M12 16V4M7 9l5-5 5 5M4 20h16"
private const val ARCHIVE = "M4 4h16v5H4zM5 9v11h14V9M10 13h4"
private const val EDIT = "M4 20h4L19 9l-4-4L4 16z"
private const val TRASH = "M4 7h16M9 7V4h6v3M6 7l1 13h10l1-13"

private val Glass = Brush.linearGradient(listOf(Color.White.copy(alpha = .12f), Color.White.copy(alpha = .03f)))
private val GlassEdge = Color.White.copy(alpha = .12f)
private val Red = Brush.linearGradient(listOf(Palette.Ember, Palette.Crimson, Palette.CrimsonDeep))
private val Soft = Color(0xFFC9BFC2)

@Composable
internal fun ReplayPanel(
    wire: ReplayWire,
    onClose: () -> Unit,
    library: Boolean,
    onLibrary: (Boolean) -> Unit,
    onDelete: (Macro) -> Unit,
    onEdit: (String) -> Unit,
) {
    var kind by remember { mutableIntStateOf(0) }
    val record = {
        onClose()
        wire.record(if (kind == 0) MacroKind.UI else MacroKind.REQUESTS, kind == 1)
    }
    BackHandler(library) { onLibrary(false) }
    val background = Brush.verticalGradient(
        0f to Palette.Smoke, .4f to Palette.Graphite, 1f to lerp(Palette.Graphite, Palette.HeroHaloMid, .65f),
    )
    Column(
        Modifier.fillMaxSize().background(background)
            .clickable(remember { MutableInteractionSource() }, indication = null) {}
            .statusBarsPadding(),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = 24.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (library) {
                val back = if (LocalLayoutDirection.current == LayoutDirection.Rtl) BACK_RTL else BACK_LTR
                Round(back, stringResource(R.string.replay_req_back)) { onLibrary(false) }
            } else {
                Round(LIST, stringResource(R.string.replay_saved_list, wire.macros.size)) { onLibrary(true) }
            }
            AppText(stringResource(R.string.replay_title), style = AppType.section)
            Round(CLOSE, stringResource(R.string.replay_close), onClick = onClose)
        }
        wire.notice?.let {
            AppText(
                stringResource(it.res, it.a, it.b), Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 8.dp),
                AppType.caption, Palette.Ember, maxLines = 3, align = TextAlign.Center,
            )
        }
        if (library) {
            Box(Modifier.fillMaxWidth().weight(.34f), contentAlignment = Alignment.Center) { Tools(wire, round = true) }
            Sheet(Modifier.weight(.66f)) {
                if (wire.macros.isEmpty()) {
                    Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        AppText(stringResource(R.string.replay_none), style = AppType.small, color = Soft, align = TextAlign.Center)
                    }
                } else {
                    var open by remember { mutableStateOf<String?>(null) }
                    LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        items(wire.macros, key = { it.id }) { macro ->
                            MacroRow(
                                macro, macro.id == wire.macros.first().id, macro.id == open,
                                { open = if (open == macro.id) null else macro.id },
                                { onClose(); wire.play(macro.id) },
                                { onEdit(macro.id) },
                                { onDelete(macro) },
                            )
                        }
                    }
                }
                RecordButton(record)
            }
        } else {
            val hint = stringResource(if (kind == 0) R.string.replay_art_clicks else R.string.replay_art_requests)
            Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) { ReplayArt(kind == 1, hint) }
            AppText(
                hint, Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 8.dp),
                AppType.small, Palette.Pearl, align = TextAlign.Center,
            )
            Sheet {
                Kinds(kind) { kind = it }
                Tools(wire, round = false)
                RecordButton(record)
            }
        }
    }
}

@Composable
private fun Sheet(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val motion = rememberMotionAllowed()
    val hidden = remember { Animatable(if (motion) 1f else 0f) }
    LaunchedEffect(Unit) { hidden.animateTo(0f, tween(450)) }
    val shape = RoundedCornerShape(topStart = 40.dp, topEnd = 40.dp)
    val fill = Brush.linearGradient(
        0f to lerp(Palette.Smoke, Palette.Slate, .5f), .4f to Palette.Smoke,
        1f to lerp(Palette.Smoke, Palette.HeroHaloMid, .35f),
    )
    Column(
        modifier.fillMaxWidth().graphicsLayer { translationY = hidden.value * size.height }
            .clip(shape).background(fill).border(1.dp, GlassEdge, shape)
            .navigationBarsPadding().padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.size(40.dp, 4.dp).background(Palette.Dusk, CircleShape))
        content()
    }
}

@Composable
private fun Modifier.press(onClick: () -> Unit): Modifier {
    val source = remember { MutableInteractionSource() }
    val down by source.collectIsPressedAsState()
    val shrink by animateFloatAsState(if (down) .95f else 1f, label = "press")
    return graphicsLayer { scaleX = shrink; scaleY = shrink }
        .clickable(source, indication = null, role = Role.Button, onClick = onClick)
}

@Composable
private fun Glyph(path: String, color: Color = Palette.Snow, size: Dp = 20.dp) {
    val shape = remember(path) { PathParser().parsePathString(path).toPath() }
    Canvas(Modifier.size(size)) {
        val unit = this.size.width / 24f
        scale(unit, unit, Offset.Zero) {
            drawPath(shape, color, style = Stroke(2f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}

@Composable
private fun Round(icon: String, label: String, size: Dp = 48.dp, red: Boolean = false, onClick: () -> Unit) {
    val glow = if (red) Modifier.shadow(8.dp, CircleShape, spotColor = Palette.Crimson) else Modifier
    Box(
        Modifier.size(size).press(onClick).then(glow).clip(CircleShape)
            .background(if (red) Red else Glass)
            .border(1.dp, if (red) Color.Transparent else GlassEdge, CircleShape)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) { Glyph(icon) }
}

@Composable
private fun Kinds(selected: Int, onSelect: (Int) -> Unit) {
    val labels = listOf(stringResource(R.string.replay_kind_clicks), stringResource(R.string.replay_kind_requests_ws))
    Row(Modifier.fillMaxWidth().background(Palette.Ink, CircleShape).padding(4.dp)) {
        labels.forEachIndexed { i, label ->
            Box(
                Modifier.weight(1f).height(44.dp).clip(CircleShape)
                    .background(if (i == selected) Palette.Crimson else Color.Transparent)
                    .clickable(role = Role.Tab) { onSelect(i) },
                contentAlignment = Alignment.Center,
            ) { AppText(label, style = AppType.caption, color = if (i == selected) Palette.White else Palette.Fog, maxLines = 1) }
        }
    }
}

@Composable
private fun Tools(wire: ReplayWire, round: Boolean) {
    val tools = listOf<Triple<String, Int, () -> Unit>>(
        Triple(IMPORT, R.string.replay_import) { wire.import() },
        Triple(EXPORT, R.string.replay_export) { wire.export() },
        Triple(ARCHIVE, R.string.replay_export_bodies) { wire.askBodies() },
    )
    Row(Modifier.fillMaxWidth().padding(horizontal = if (round) 24.dp else 0.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        tools.forEach { (icon, label, action) ->
            val text = stringResource(label)
            val shape = RoundedCornerShape(20.dp)
            val tile = if (round) Modifier else Modifier.clip(shape).background(Glass).border(1.dp, GlassEdge, shape)
            Column(
                Modifier.weight(1f).heightIn(min = 72.dp).press(action).then(tile).padding(4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
            ) {
                if (round) {
                    Box(
                        Modifier.size(64.dp).background(Glass, CircleShape).border(1.dp, GlassEdge, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) { Glyph(icon) }
                } else {
                    Glyph(icon, Palette.Ember)
                }
                AppText(text, style = AppType.caption.copy(fontSize = 11.sp), color = Palette.Snow, maxLines = 2, align = TextAlign.Center)
            }
        }
    }
}

@Composable
private fun RecordButton(onClick: () -> Unit) {
    Box(
        Modifier.fillMaxWidth().height(56.dp).press(onClick)
            .shadow(8.dp, CircleShape, spotColor = Palette.Crimson).clip(CircleShape).background(Red),
        contentAlignment = Alignment.Center,
    ) { AppText(stringResource(R.string.replay_start), style = AppType.section, color = Palette.White) }
}

@Composable
private fun MacroRow(
    macro: Macro,
    first: Boolean,
    open: Boolean,
    onMore: () -> Unit,
    onPlay: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    Column(Modifier.padding(horizontal = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Round(PLAY, stringResource(R.string.replay_play), red = first, onClick = onPlay)
            Column(Modifier.weight(1f)) {
                AppText(macro.name, style = AppType.label, color = Palette.Snow, maxLines = 1)
                AppText(modeLine(macro), style = AppType.caption, color = Soft)
            }
            Round(MORE, stringResource(R.string.replay_edit), 44.dp, onClick = onMore)
        }
        if (open) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)) {
                Round(EDIT, stringResource(R.string.replay_edit), 44.dp, onClick = onEdit)
                Round(TRASH, stringResource(R.string.replay_delete), 44.dp, onClick = onDelete)
            }
        }
        val count = if (macro.kind == MacroKind.REQUESTS) macro.reqCount else macro.steps.size
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            repeat(count.coerceIn(1, 12)) { Box(Modifier.weight(1f).height(6.dp).background(Red, CircleShape)) }
        }
    }
}

@Composable
private fun modeLine(macro: Macro): String {
    val count = if (macro.kind == MacroKind.REQUESTS) {
        stringResource(R.string.replay_reqs_count, macro.reqCount)
    } else {
        stringResource(R.string.replay_steps, macro.steps.size)
    }
    val mode = stringResource(if (macro.kind == MacroKind.REQUESTS) R.string.replay_mode_requests else R.string.replay_mode_ui)
    return mode + " - " + count
}
