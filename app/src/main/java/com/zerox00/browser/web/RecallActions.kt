package com.zerox00.browser.web

import android.content.Context
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.DocumentsContract
import android.webkit.MimeTypeMap
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.zerox00.browser.R
import com.zerox00.browser.designsystem.components.AppText
import com.zerox00.browser.designsystem.theme.AppType
import com.zerox00.browser.designsystem.theme.Theme
import java.io.File
import kotlin.concurrent.thread

@Composable
internal fun Chip(label: String, on: Boolean, modifier: Modifier = Modifier, click: () -> Unit) {
    val shape = RoundedCornerShape(22.dp)
    val fill = if (on) Theme.colors.accent else Theme.colors.surface
    AppText(label, modifier.background(fill, shape).border(1.dp, Theme.colors.accent, shape).clickable(onClick = click).padding(horizontal = 16.dp, vertical = 12.dp))
}

private fun without(items: List<Gone>, picked: Set<Entry>): List<Gone> = items.mapNotNull { gone ->
    val mine = picked.filter { it.gone.copy(kept = false, media = emptyList()) == gone.copy(kept = false, media = emptyList()) }
    if (mine.isEmpty() || gone.kept) return@mapNotNull gone
    val left = gone.media - mine.mapNotNull { it.file }.toSet()
    if (left.isEmpty()) null else gone.copy(media = left)
}

@Composable
internal fun Actions(store: RecallStore, picked: Set<Entry>, done: (List<Gone>) -> Unit) {
    val context = LocalContext.current.applicationContext
    var sure by remember { mutableStateOf(false) }
    val tree = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) export(context, store, picked.toList(), uri)
    }
    if (sure) AppText(stringResource(R.string.recall_confirm), Modifier.padding(top = 8.dp))
    Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Chip(stringResource(R.string.recall_to_phone), false, Modifier.weight(1f)) { tree.launch(null) }
        Chip(stringResource(R.string.recall_keep), false, Modifier.weight(1f)) {
            val times = picked.map { it.gone.at to it.gone.text }.toSet()
            done(store.update { rows -> rows.map { if (it.at to it.text in times) it.copy(kept = true) else it } })
        }
        Chip(stringResource(if (sure) R.string.recall_sure else R.string.recall_delete), true, Modifier.weight(1f)) {
            if (sure) done(store.update { without(it, picked) })
            sure = !sure
        }
    }
}

private fun export(context: Context, store: RecallStore, picked: List<Entry>, tree: Uri) {
    thread {
        val saved = picked.count { runCatching { write(context, store, it, tree) }.getOrDefault(false) }
        Handler(Looper.getMainLooper()).post {
            Toast.makeText(context, context.getString(R.string.recall_saved, saved, picked.size), Toast.LENGTH_LONG).show()
        }
    }
}

private fun write(context: Context, store: RecallStore, entry: Entry, tree: Uri): Boolean {
    val resolver = context.contentResolver
    val folder = DocumentsContract.buildDocumentUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree))
    val type = entry.mime.substringBefore(';').ifEmpty { "application/octet-stream" }
    val ending = MimeTypeMap.getSingleton().getExtensionFromMimeType(type) ?: "bin"
    val name = "0x00-${entry.gone.at}-${entry.file?.take(8) ?: "text"}.$ending"
    val temp = File.createTempFile("out", null, context.cacheDir)
    try {
        if (entry.file == null) temp.writeText(entry.gone.text) else store.files.export(entry.file, temp) ?: return false
        val target = DocumentsContract.createDocument(resolver, folder, type, name) ?: return false
        resolver.openOutputStream(target)?.use { out -> temp.inputStream().use { it.copyTo(out) } } ?: return false
        return true
    } finally {
        temp.delete()
    }
}
