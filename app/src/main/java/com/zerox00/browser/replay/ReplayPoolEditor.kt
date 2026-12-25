package com.zerox00.browser.replay

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.zerox00.browser.R
import com.zerox00.browser.designsystem.components.AppText
import com.zerox00.browser.designsystem.components.GlassButton
import com.zerox00.browser.designsystem.icons.AppIcon
import com.zerox00.browser.designsystem.theme.AppType
import com.zerox00.browser.designsystem.theme.Theme

@Composable
internal fun PoolEditor(step: ReplayStep, onPool: (List<String>) -> Unit) {
    if (step.type != "input") return
    val context = LocalContext.current
    var bad by remember { mutableStateOf(false) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val text = runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { reader ->
                    val buffer = CharArray(ReplayPool.MAX_FILE)
                    var size = 0
                    while (size < buffer.size) {
                        val read = reader.read(buffer, size, buffer.size - size)
                        if (read < 0) break
                        size += read
                    }
                    String(buffer, 0, size)
                }
            }.getOrNull()
            val values = ReplayPool.parse(text.orEmpty())
            bad = values.isEmpty()
            if (!bad) onPool(values)
        }
    }
    val count = ReplayPool.values(step.data).size
    val label = if (count == 0) stringResource(R.string.replay_pool_none) else stringResource(R.string.replay_pool_count, count)
    AppText(label, style = AppType.caption, color = Theme.colors.accentBright, maxLines = 3)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        GlassButton(stringResource(R.string.replay_pool_file), { picker.launch(arrayOf("text/*")) }, icon = AppIcon.FILE)
        if (count > 0) GlassButton(stringResource(R.string.replay_vary_remove), { onPool(emptyList()) }, icon = AppIcon.TRASH, iconOnly = true)
    }
    if (bad) AppText(stringResource(R.string.replay_pool_bad), style = AppType.caption, color = Theme.colors.accentBright)
}
