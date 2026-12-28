package com.zerox00.browser

import com.zerox00.browser.CapsuleConfirm
import com.zerox00.browser.CapsuleIcon
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.clickable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.zerox00.browser.designsystem.components.AppText
import com.zerox00.browser.designsystem.components.HubButton
import com.zerox00.browser.designsystem.components.HubRow
import com.zerox00.browser.designsystem.components.HubRows
import com.zerox00.browser.designsystem.icons.AppIcon
import com.zerox00.browser.designsystem.icons.AppIconView
import com.zerox00.browser.designsystem.theme.AppType
import com.zerox00.browser.designsystem.theme.Theme
import com.zerox00.browser.ghost.GhostFix
import com.zerox00.browser.ghost.GhostProfile
import com.zerox00.browser.ghost.GhostTemplates

@Composable
internal fun TemplateSheet(profile: GhostProfile, apply: (GhostProfile) -> Unit, onClose: () -> Unit) {
    val context = LocalContext.current
    val store = remember { GhostTemplates(context) }
    var saved by remember { mutableStateOf(store.all()) }
    var full by remember { mutableStateOf(false) }
    val fallback = stringResource(R.string.ghost_template_default)
    BottomSheet(onClose) {
        AppText(stringResource(R.string.ghost_templates), style = AppType.heading)
        HubButton(stringResource(R.string.ghost_template_save), {
            full = !store.save(profile.name.ifEmpty { "$fallback ${saved.size + 1}" }, profile)
            saved = store.all()
        }, Modifier.fillMaxWidth(), icon = AppIcon.ADD)
        AppText(
            stringResource(if (full) R.string.ghost_template_full else R.string.ghost_template_hint),
            style = AppType.small, color = Theme.colors.textMuted,
        )
        var doomed by remember { mutableStateOf<String?>(null) }
        if (saved.isNotEmpty()) {
            TemplateRows(saved, { apply(GhostFix.wearing(profile, it)); onClose() }) { doomed = it }
        }
        doomed?.let { name ->
            CapsuleConfirm(
                CapsuleIcon.TRASH, stringResource(R.string.ghost_template_delete) + ": " + name, stringResource(R.string.capsule_no_undo),
                stringResource(R.string.ghost_template_delete),
                onYes = {
                    store.delete(name)
                    saved = store.all()
                    full = false
                    doomed = null
                },
                onNo = { doomed = null },
            )
        }
    }
}

@Composable
private fun TemplateRows(saved: List<Pair<String, GhostProfile>>, onUse: (GhostProfile) -> Unit, onDelete: (String) -> Unit) {
    val remove = stringResource(R.string.ghost_template_delete)
    HubRows {
        saved.forEachIndexed { index, (name, template) ->
            HubRow(
                AppIcon.GHOST, name, divider = index < saved.lastIndex, onClick = { onUse(template) },
                trailing = {
                    AppIconView(AppIcon.TRASH, Theme.colors.textMuted, Modifier.clickable(onClickLabel = remove) { onDelete(name) }.size(44.dp), size = 20.dp)
                },
            )
        }
    }
}
