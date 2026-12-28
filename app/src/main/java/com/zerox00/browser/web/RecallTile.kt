package com.zerox00.browser.web

import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.widget.VideoView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.zerox00.browser.R
import com.zerox00.browser.designsystem.components.AppText
import com.zerox00.browser.designsystem.icons.AppIcon
import com.zerox00.browser.designsystem.icons.AppIconView
import com.zerox00.browser.designsystem.theme.AppType
import com.zerox00.browser.designsystem.theme.Theme
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val Icons = mapOf(
    Kind.TEXT to AppIcon.EDIT, Kind.IMAGE to AppIcon.IMAGE, Kind.VIDEO to AppIcon.PLAY,
    Kind.AUDIO to AppIcon.MIC, Kind.FILE to AppIcon.FILE,
)

@Composable
private fun plain(store: RecallStore, name: String?, tag: String): File? {
    val context = LocalContext.current.applicationContext
    val file by produceState<File?>(null, name) {
        value = withContext(Dispatchers.IO) {
            val out = File(context.cacheDir, "recall/$tag-$name").apply { parentFile?.mkdirs() }
            if (name == null) null else store.files.export(name, out)?.let { out }
        }
    }
    return file
}

private fun picture(file: File, video: Boolean, edge: Int): ImageBitmap? = runCatching {
    if (video) {
        val reader = MediaMetadataRetriever()
        try {
            reader.setDataSource(file.path)
            reader.frameAtTime?.asImageBitmap()
        } finally {
            reader.release()
        }
    } else {
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.path, options)
        options.inSampleSize = (maxOf(options.outWidth, options.outHeight) / edge).coerceAtLeast(1)
        options.inJustDecodeBounds = false
        BitmapFactory.decodeFile(file.path, options)?.asImageBitmap()
    }
}.getOrNull()

@Composable
internal fun Tile(store: RecallStore, entry: Entry, on: Boolean, click: () -> Unit, hold: () -> Unit) {
    val kind = kindOf(entry)
    val shape = RoundedCornerShape(14.dp)
    val visual = kind == Kind.IMAGE || (kind == Kind.VIDEO && entry.size < 40L * 1024 * 1024)
    val file = plain(store, entry.file.takeIf { visual }, "tile")
    val image by produceState<ImageBitmap?>(null, file) {
        value = withContext(Dispatchers.IO) { file?.let { picture(it, kind == Kind.VIDEO, 256) } }
    }
    val edge = if (on) Theme.colors.accentBright else Theme.colors.cardBorder
    Box(
        Modifier.aspectRatio(0.9f).clip(shape).background(Theme.colors.card).border(if (on) 3.dp else 1.dp, edge, shape)
            .combinedClickable(onClick = click, onLongClick = hold),
        Alignment.Center,
    ) {
        image?.let { Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
        when {
            kind == Kind.TEXT -> AppText(entry.gone.text, Modifier.padding(8.dp), AppType.small, maxLines = 5)
            kind == Kind.AUDIO -> Wave()
            image == null || kind == Kind.VIDEO -> AppIconView(Icons.getValue(kind), Theme.colors.textSecondary, size = 30.dp)
        }
        val badge = Modifier.background(Theme.colors.background.copy(alpha = 0.8f), RoundedCornerShape(8.dp)).padding(4.dp)
        Row(Modifier.align(Alignment.BottomStart).padding(5.dp).then(badge), verticalAlignment = Alignment.CenterVertically) {
            AppIconView(Icons.getValue(kind), Theme.colors.textPrimary, size = 12.dp)
            AppText(" " + sizeText(entry.size), style = AppType.caption)
        }
        if (entry.gone.kept) AppIconView(AppIcon.LOCK, Theme.colors.accentBright, Modifier.align(Alignment.TopStart).padding(6.dp), 16.dp)
        if (on) AppIconView(AppIcon.CHECK, Theme.colors.accentBright, Modifier.align(Alignment.TopEnd).padding(6.dp), 18.dp)
    }
}

@Composable
private fun Wave() {
    val color = Theme.colors.accentBright
    Canvas(Modifier.fillMaxWidth().height(40.dp).padding(horizontal = 14.dp)) {
        listOf(0.3f, 0.6f, 0.45f, 1f, 0.7f, 0.35f, 0.85f, 0.5f, 0.25f).forEachIndexed { i, h ->
            val x = size.width * (i + 0.5f) / 9
            drawLine(color, Offset(x, size.height * (1 - h) / 2), Offset(x, size.height * (1 + h) / 2), 3.dp.toPx(), StrokeCap.Round)
        }
    }
}

@Composable
internal fun Empty() {
    val color = Theme.colors.accent
    Column(Modifier.fillMaxWidth().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Canvas(Modifier.size(120.dp)) {
            val line = Stroke(3.dp.toPx())
            drawCircle(color, size.width * 0.48f, style = line)
            drawCircle(color, size.width * 0.18f, style = line)
            listOf(Offset(1f, 0f), Offset(-1f, 0f), Offset(0f, 1f), Offset(0f, -1f)).forEach {
                drawLine(color, center + it * (size.width * 0.18f), center + it * (size.width * 0.36f), 4.dp.toPx(), StrokeCap.Round)
            }
        }
        AppText(stringResource(R.string.recall_empty), Modifier.padding(top = 16.dp), color = Theme.colors.textSecondary)
    }
}

@Composable
internal fun Viewer(store: RecallStore, entry: Entry, changed: (List<Gone>) -> Unit, run: (String) -> Unit) {
    val kind = kindOf(entry)
    val file = plain(store, entry.file, "view")
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(Modifier.weight(1f).fillMaxWidth(), Alignment.Center) {
            if (kind == Kind.IMAGE && file != null) {
                remember(file) { picture(file, false, 1600) }?.let { Image(it, null, Modifier.fillMaxSize()) }
            } else if ((kind == Kind.VIDEO || kind == Kind.AUDIO) && file != null) {
                Player(file)
            } else {
                AppIconView(Icons.getValue(kind), Theme.colors.textSecondary, size = 64.dp)
            }
        }
        if (entry.gone.text.isNotBlank()) AppText(entry.gone.text, maxLines = 8)
        Chip(stringResource(R.string.recall_jump), true, Modifier.fillMaxWidth()) { run("jump(${target(entry.gone)})") }
        Actions(store, setOf(entry), changed)
    }
}

private fun target(gone: Gone): String = org.json.JSONObject()
    .put("chat", gone.chat).put("text", gone.text).put("before", gone.before).put("after", gone.after).toString()

@Composable
private fun Player(file: File) {
    AndroidView(
        factory = {
            VideoView(it).apply {
                setVideoPath(file.path)
                setOnPreparedListener { start() }
                setOnClickListener { if (isPlaying) pause() else start() }
            }
        },
        modifier = Modifier.fillMaxWidth().height(240.dp),
    )
}
