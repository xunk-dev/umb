package com.zerox00.browser.web

import android.content.Context
import android.net.Uri
import android.widget.VideoView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.zerox00.browser.R
import com.zerox00.browser.designsystem.components.AppText
import com.zerox00.browser.designsystem.theme.AppType
import com.zerox00.browser.designsystem.theme.Theme
import com.zerox00.browser.lock.LockGate
import java.io.File
import kotlin.concurrent.thread

@Composable
internal fun Library(close: () -> Unit) {
    if (LockGate.locked) return
    val context = LocalContext.current.applicationContext
    var files by remember { mutableStateOf(Recordings.list(context)) }
    var playing by remember { mutableStateOf<File?>(null) }
    var saving by remember { mutableStateOf<File?>(null) }
    var doomed by remember { mutableStateOf<File?>(null) }
    val target = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("video/*")) { uri ->
        val file = saving
        if (uri != null && file != null) export(context, file, uri)
    }
    Dialog(close, DialogProperties(usePlatformDefaultWidth = false)) {
        Column(Modifier.fillMaxSize().background(Theme.colors.background).systemBarsPadding().padding(16.dp)) {
            Chip("‹  " + stringResource(R.string.lib_title), false, click = close)
            AppText(stringResource(R.string.recall_used, sizeText(files.sumOf { it.length() })), Modifier.padding(vertical = 8.dp), color = Theme.colors.textSecondary)
            playing?.let { Play(it) }
            if (files.isEmpty()) AppText(stringResource(R.string.lib_empty))
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(files, key = { it.name }) { file ->
                    RecordingRow(file, doomed == file, { playing = file }, {
                        saving = file
                        target.launch(file.name)
                    }) {
                        if (doomed != file) doomed = file
                        else {
                            if (playing == file) playing = null
                            file.delete()
                            files = Recordings.list(context)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RecordingRow(file: File, sure: Boolean, play: () -> Unit, save: () -> Unit, delete: () -> Unit) {
    Column(Modifier.fillMaxWidth().background(Theme.colors.card, RoundedCornerShape(16.dp)).padding(12.dp)) {
        AppText(file.name, style = AppType.rowTitle, maxLines = 1)
        AppText(sizeText(file.length()), color = Theme.colors.textSecondary)
        Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Chip(stringResource(R.string.lib_play), false, click = play)
            Chip(stringResource(R.string.recall_to_phone), false, click = save)
            Chip(stringResource(if (sure) R.string.recall_sure else R.string.recall_delete), sure, click = delete)
        }
    }
}

@Composable
private fun Play(file: File) {
    androidx.compose.runtime.key(file) {
        AndroidView(
            factory = {
                VideoView(it).apply {
                    setVideoPath(file.path)
                    setOnPreparedListener { start() }
                    setOnClickListener { if (isPlaying) pause() else start() }
                }
            },
            modifier = Modifier.fillMaxWidth().height(220.dp),
        )
    }
}

private fun export(context: Context, file: File, target: Uri) {
    thread {
        val done = runCatching {
            context.contentResolver.openOutputStream(target)?.use { out -> file.inputStream().use { it.copyTo(out) } } != null
        }.getOrDefault(false)
        Recordings.say(context, if (done) R.string.download_saved else R.string.download_failed)
    }
}
