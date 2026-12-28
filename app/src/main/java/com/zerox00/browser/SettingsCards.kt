package com.zerox00.browser

import android.Manifest
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import com.zerox00.browser.designsystem.components.BellArt
import com.zerox00.browser.designsystem.components.GroupLabel
import com.zerox00.browser.designsystem.components.HubButton
import com.zerox00.browser.designsystem.components.HubRow
import com.zerox00.browser.designsystem.components.HubRows
import com.zerox00.browser.designsystem.components.HubToggleRow
import com.zerox00.browser.designsystem.icons.AppIcon
import com.zerox00.browser.designsystem.theme.AppSpace
import com.zerox00.browser.designsystem.theme.AppType
import com.zerox00.browser.designsystem.theme.Theme
import com.zerox00.browser.web.ClearSession
import com.zerox00.browser.web.Notifier

@Composable
fun NotifyCard(modifier: Modifier = Modifier) {
    val context = LocalContext.current.applicationContext
    var on by remember { mutableStateOf(Notifier.enabled(context)) }
    var denied by remember { mutableStateOf(false) }
    fun apply(value: Boolean) {
        denied = false
        Notifier.setEnabled(context, value)
        on = value
    }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        apply(it)
        denied = !it
    }
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(AppSpace.Gap)) {
        Box(Modifier.fillMaxWidth().height(96.dp)) { BellArt(on) }
        HubRows {
            HubToggleRow(AppIcon.BELL, stringResource(R.string.notify_toggle), on, { value ->
                if (value && Build.VERSION.SDK_INT >= 33 && !Notifier.allowed(context)) {
                    ask.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    apply(value)
                }
            }, divider = false)
        }
        AppText(stringResource(R.string.notify_hint), style = AppType.small, color = Theme.colors.textMuted, maxLines = 5)
        if (denied) DeniedHelp()
    }
}

@Composable
private fun DeniedHelp() {
    val context = LocalContext.current
    AppText(stringResource(R.string.notify_denied), color = Theme.colors.accentBright)
    HubButton(stringResource(R.string.notify_settings), {
        val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
            .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        context.startActivity(intent)
    }, Modifier.fillMaxWidth(), primary = false)
}

@Composable
fun SessionCard(modifier: Modifier = Modifier) {
    var confirm by remember { mutableStateOf(false) }
    var cleared by remember { mutableStateOf(false) }
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(AppSpace.Gap)) {
        GroupLabel(stringResource(R.string.session_title))
        HubRows {
            HubRow(AppIcon.COOKIE, stringResource(R.string.session_clear), divider = false, onClick = {
                confirm = true
                cleared = false
            })
        }
        AppText(stringResource(R.string.session_hint), style = AppType.small, color = Theme.colors.textMuted, maxLines = 6)
        if (confirm) {
            CapsuleConfirm(
                CapsuleIcon.BROOM, stringResource(R.string.session_clear), stringResource(R.string.session_hint),
                stringResource(R.string.session_clear),
                onYes = {
                    confirm = false
                    com.zerox00.browser.web.SiteSeen.forgetAll()
                    ClearSession.run { cleared = true }
                },
                onNo = { confirm = false },
            )
        }
        if (cleared) AppText(stringResource(R.string.session_done), color = Theme.colors.accentBright)
    }
}
