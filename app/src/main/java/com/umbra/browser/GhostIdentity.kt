package com.umbra.browser

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.umbra.browser.designsystem.components.AppText
import com.umbra.browser.designsystem.components.BackHeader
import com.umbra.browser.designsystem.components.HubButton
import com.umbra.browser.designsystem.components.HubRow
import com.umbra.browser.designsystem.components.HubRows
import com.umbra.browser.designsystem.icons.AppIcon
import com.umbra.browser.designsystem.theme.AppType
import com.umbra.browser.designsystem.theme.Theme
import com.umbra.browser.ghost.GhostProfile
import com.umbra.browser.ghost.GhostStore

private const val MAX_IMPORT_BYTES = 256 * 1024
private const val EXPORT_NAME = "umbra-ghost.json"

@Composable
fun GhostIdentityPage(onBack: () -> Unit) {
    val editor = rememberGhostEditor()
    BackHeader(stringResource(R.string.ghost_identity), stringResource(R.string.common_back), onBack)
    GhostIdentity(editor.store, editor.profile, editor::reload)
}

@Composable
internal fun GhostIdentity(store: GhostStore, profile: GhostProfile, reload: (GhostProfile) -> Unit) {
    val context = LocalContext.current
    var message by remember { mutableStateOf<Int?>(null) }
    val exporter = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) message = if (writeText(context, uri, store.export())) R.string.ghost_exported else R.string.ghost_export_failed
    }
    val importer = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val loaded = readText(context, uri)?.let(store::import)
            if (loaded != null) reload(loaded)
            message = if (loaded != null) R.string.ghost_imported else R.string.ghost_import_failed
        }
    }
    HubButton(stringResource(R.string.ghost_new_identity), {
        reload(store.newIdentity(profile))
        message = R.string.ghost_new_identity_done
    }, Modifier.fillMaxWidth(), icon = AppIcon.SHUFFLE)
    HubRows {
        HubRow(AppIcon.EXPORT, stringResource(R.string.ghost_export), onClick = { exporter.launch(EXPORT_NAME) })
        HubRow(AppIcon.IMPORT, stringResource(R.string.ghost_import), divider = false, onClick = {
            importer.launch(arrayOf("application/json", "text/plain", "*/*"))
        })
    }
    message?.let { AppText(stringResource(it), style = AppType.small, color = Theme.colors.accentBright, maxLines = 3) }
    AppText(stringResource(R.string.ghost_identity_hint), style = AppType.small, color = Theme.colors.textMuted)
    GhostRotationRow(store)
    GhostIsolation(store)
}

private fun writeText(context: Context, uri: Uri, text: String): Boolean = try {
    context.contentResolver.openOutputStream(uri, "wt")?.use { it.write(text.toByteArray(Charsets.UTF_8)) } != null
} catch (e: java.io.IOException) {
    false
} catch (e: SecurityException) {
    false
}

private fun readText(context: Context, uri: Uri): String? = try {
    context.contentResolver.openInputStream(uri)?.use { input ->
        val out = java.io.ByteArrayOutputStream()
        val buffer = ByteArray(8192)
        var total = 0
        var count = input.read(buffer)
        while (count >= 0 && total <= MAX_IMPORT_BYTES) {
            out.write(buffer, 0, count)
            total += count
            count = input.read(buffer)
        }
        if (total > MAX_IMPORT_BYTES) null else out.toString("UTF-8")
    }
} catch (e: java.io.IOException) {
    null
} catch (e: SecurityException) {
    null
}
