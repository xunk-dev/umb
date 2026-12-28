package com.zerox00.browser

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.webkit.MimeTypeMap
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.zerox00.browser.designsystem.components.AppText
import com.zerox00.browser.designsystem.components.HubButton
import com.zerox00.browser.designsystem.components.HubCard
import com.zerox00.browser.designsystem.components.IconChip
import com.zerox00.browser.designsystem.icons.AppIcon
import com.zerox00.browser.designsystem.theme.AppSpace
import com.zerox00.browser.designsystem.theme.AppType
import com.zerox00.browser.designsystem.theme.Theme
import com.zerox00.browser.downloads.DownloadEntry
import com.zerox00.browser.downloads.DownloadOps
import com.zerox00.browser.downloads.DownloadStatus
import com.zerox00.browser.downloads.DownloadStore
import java.text.DateFormat
import java.util.Date
import java.util.Locale

@Composable
fun DownloadsCard(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val store = remember { DownloadStore(context.applicationContext) }
    var items by remember { mutableStateOf(store.list()) }
    DisposableEffect(store) {
        val stop = store.watch { items = store.list() }
        items = store.list()
        onDispose { stop() }
    }
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(AppSpace.Gap)) {
        if (items.isEmpty()) {
            HubCard {
                IconChip(AppIcon.DOWNLOAD)
                AppText(stringResource(R.string.downloads_empty), color = Theme.colors.textMuted, maxLines = 3)
            }
        }
        items.forEach { item ->
            DownloadRow(item, { open(context, item) }, {
                store.remove(item.id)
                items = store.list()
            })
        }
        if (items.any { it.status != DownloadStatus.RUNNING }) {
            HubButton(stringResource(R.string.downloads_clear), {
                store.clearFinished()
                items = store.list()
            }, Modifier.fillMaxWidth(), primary = false, icon = AppIcon.TRASH)
        }
    }
}

@Composable
private fun DownloadRow(item: DownloadEntry, onOpen: () -> Unit, onRemove: () -> Unit) {
    HubCard {
        Row(horizontalArrangement = Arrangement.spacedBy(AppSpace.Gap), verticalAlignment = Alignment.CenterVertically) {
            IconChip(AppIcon.FILE, on = item.status != DownloadStatus.FAILED)
            Column(Modifier.weight(1f)) {
                AppText(item.name, style = AppType.rowTitle, maxLines = 2)
                AppText(detail(item), style = AppType.caption, color = Theme.colors.textSecondary, maxLines = 2)
            }
        }
        if (item.status != DownloadStatus.RUNNING) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(AppSpace.Gap)) {
                if (item.status == DownloadStatus.DONE && item.uri.isNotEmpty()) {
                    HubButton(stringResource(R.string.downloads_open), onOpen, Modifier.weight(1f), icon = AppIcon.OPEN)
                }
                HubButton(stringResource(R.string.downloads_remove), onRemove, Modifier.weight(1f), primary = false, icon = AppIcon.TRASH)
            }
        }
    }
}

@Composable
private fun detail(item: DownloadEntry): String {
    val state = when (item.status) {
        DownloadStatus.RUNNING -> stringResource(R.string.downloads_running)
        DownloadStatus.FAILED -> stringResource(R.string.downloads_failed)
        DownloadStatus.DONE -> DownloadOps.sizeText(item.size)
    }
    val time = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT, Locale.ROOT).format(Date(item.startedMs))
    return listOf(item.site, state, time).filter { it.isNotEmpty() }.joinToString(" · ")
}

private fun open(context: Context, item: DownloadEntry) {
    val ext = item.name.substringAfterLast('.', "")
    val type = item.mime.takeIf { it.isNotEmpty() && it != "application/octet-stream" }
        ?: MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext.lowercase())
        ?: "*/*"
    val intent = Intent(Intent.ACTION_VIEW).setDataAndType(Uri.parse(item.uri), type)
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
    try {
        context.startActivity(intent)
    } catch (e: ActivityNotFoundException) {
        Toast.makeText(context, R.string.downloads_no_app, Toast.LENGTH_SHORT).show()
    } catch (e: SecurityException) {
        Toast.makeText(context, R.string.downloads_no_app, Toast.LENGTH_SHORT).show()
    }
}
