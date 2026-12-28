package com.zerox00.browser

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.zerox00.browser.designsystem.components.AppText
import com.zerox00.browser.designsystem.components.BackHeader
import com.zerox00.browser.designsystem.components.HubButton
import com.zerox00.browser.designsystem.icons.AppIcon
import com.zerox00.browser.designsystem.icons.AppIconView
import com.zerox00.browser.designsystem.theme.AppShape
import com.zerox00.browser.designsystem.theme.AppType
import com.zerox00.browser.designsystem.theme.Theme
import com.zerox00.browser.ghost.GhostProfile
import com.zerox00.browser.ghost.GhostStore

private const val MAX_IMPORT_BYTES = 256 * 1024
private const val EXPORT_NAME = "0x00-ghost.json"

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
    IdentityHero()
    HubButton(stringResource(R.string.ghost_new_identity), {
        reload(store.newIdentity(profile))
        message = R.string.ghost_new_identity_done
    }, Modifier.fillMaxWidth(), icon = AppIcon.SHUFFLE)
    TransferRow(
        onExport = { exporter.launch(EXPORT_NAME) },
        onImport = { importer.launch(arrayOf("application/json", "text/plain", "*/*")) },
    )
    message?.let { AppText(stringResource(it), style = AppType.small, color = Theme.colors.accentBright, maxLines = 3) }
    IdentityOptions(store)
}

@Composable
private fun TransferRow(onExport: () -> Unit, onImport: () -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        TransferTile(AppIcon.EXPORT, stringResource(R.string.ghost_export), Modifier.weight(1f), onExport)
        TransferTile(AppIcon.IMPORT, stringResource(R.string.ghost_import), Modifier.weight(1f), onImport)
    }
}

@Composable
private fun TransferTile(icon: AppIcon, label: String, modifier: Modifier, onClick: () -> Unit) {
    val colors = Theme.colors
    Row(
        modifier
            .height(72.dp)
            .clip(AppShape.Hub)
            .background(colors.card)
            .border(1.dp, colors.cardBorder, AppShape.Hub)
            .clickable(role = Role.Button, onClick = onClick),
        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AppIconView(icon, colors.accentBright, size = 24.dp)
        AppText(label, style = AppType.rowTitle, maxLines = 1)
    }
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
