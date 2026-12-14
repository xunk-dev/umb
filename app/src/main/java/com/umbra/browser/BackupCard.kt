package com.umbra.browser

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.umbra.browser.backup.BackupZip
import com.umbra.browser.designsystem.components.AppText
import com.umbra.browser.designsystem.components.GroupLabel
import com.umbra.browser.designsystem.components.HubRow
import com.umbra.browser.designsystem.components.HubRows
import com.umbra.browser.designsystem.icons.AppIcon
import com.umbra.browser.designsystem.theme.AppSpace
import com.umbra.browser.designsystem.theme.AppType
import com.umbra.browser.designsystem.theme.Theme

private const val BACKUP_NAME = "umbra-backup.zip"

@Composable
fun BackupCard(modifier: Modifier = Modifier) {
    val context = LocalContext.current.applicationContext
    var message by remember { mutableStateOf<Int?>(null) }
    var armed by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    val exporter = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        if (uri != null) runBackup(busy, { busy = it }) {
            message = if (exportTo(context, uri)) R.string.backup_exported else R.string.backup_export_failed
        }
    }
    val importer = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) runBackup(busy, { busy = it }) {
            message = if (importFrom(context, uri)) R.string.backup_imported else R.string.backup_import_failed
        }
    }
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(AppSpace.Gap)) {
        GroupLabel(stringResource(R.string.backup_title))
        HubRows {
            HubRow(AppIcon.ARCHIVE, stringResource(R.string.backup_export), onClick = { if (!busy) exporter.launch(BACKUP_NAME) })
            HubRow(
                if (armed) AppIcon.WARN else AppIcon.IMPORT,
                stringResource(if (armed) R.string.backup_import_confirm else R.string.backup_import),
                divider = false,
                onClick = {
                    if (!armed) {
                        armed = true
                    } else {
                        armed = false
                        if (!busy) importer.launch(arrayOf("application/zip", "application/octet-stream", "*/*"))
                    }
                },
            )
        }
        if (armed) AppText(stringResource(R.string.backup_import_warning), style = AppType.small, color = Theme.colors.accentBright, maxLines = 4)
        message?.let { AppText(stringResource(it), style = AppType.small, color = Theme.colors.accentBright, maxLines = 4) }
        AppText(stringResource(R.string.backup_hint), style = AppType.small, color = Theme.colors.textMuted, maxLines = 8)
    }
}

private fun runBackup(busy: Boolean, setBusy: (Boolean) -> Unit, work: () -> Unit) {
    if (busy) return
    setBusy(true)
    Thread {
        try {
            work()
        } finally {
            setBusy(false)
        }
    }.start()
}

private fun exportTo(context: Context, uri: Uri): Boolean = try {
    context.contentResolver.openOutputStream(uri, "wt")?.use { BackupZip.write(context, it) } == true
} catch (e: java.io.IOException) {
    false
} catch (e: RuntimeException) {
    false
}

private fun importFrom(context: Context, uri: Uri): Boolean = try {
    context.contentResolver.openInputStream(uri)?.use { BackupZip.read(context, it) } == true
} catch (e: java.io.IOException) {
    false
} catch (e: RuntimeException) {
    false
}
