package com.umbra.browser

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
import com.umbra.browser.designsystem.components.AppText
import com.umbra.browser.designsystem.components.BellArt
import com.umbra.browser.designsystem.components.GroupLabel
import com.umbra.browser.designsystem.components.HubButton
import com.umbra.browser.designsystem.components.HubCard
import com.umbra.browser.designsystem.components.HubRow
import com.umbra.browser.designsystem.components.HubRows
import com.umbra.browser.designsystem.components.HubToggleRow
import com.umbra.browser.designsystem.components.MeterRow
import com.umbra.browser.designsystem.icons.AppIcon
import com.umbra.browser.designsystem.theme.AppSpace
import com.umbra.browser.designsystem.theme.AppType
import com.umbra.browser.designsystem.theme.Theme
import com.umbra.browser.sites.SiteStore
import com.umbra.browser.web.ClearSession
import com.umbra.browser.web.Notifier
import com.umbra.browser.web.PerfStore
import java.util.Locale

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
        AppText(stringResource(R.string.notify_hint), style = AppType.small, color = Theme.colors.textMuted, maxLines = 3)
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

private const val SLOW_MS = 10_000L

@Composable
fun PerfCard(modifier: Modifier = Modifier) {
    val context = LocalContext.current.applicationContext
    val rows = remember {
        val perf = PerfStore(context)
        SiteStore(context).load().mapNotNull { site -> perf.lastOpen(site.id)?.let { site.name to it } }
    }
    val colors = Theme.colors
    val arabic = arabicUi()
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(AppSpace.Gap)) {
        AppText(stringResource(R.string.perf_title), style = AppType.label, color = colors.textMuted)
        if (rows.isEmpty()) {
            AppText(stringResource(R.string.perf_empty))
            return@Column
        }
        val slowest = rows.maxOf { it.second }.coerceAtLeast(1L)
        HubCard {
            rows.forEach { (name, millis) ->
                val seconds = String.format(Locale.ROOT, "%.1f", millis / 1000f)
                val ink = if (millis > SLOW_MS) colors.accentBright else colors.textPrimary
                MeterRow(name, millis.toFloat() / slowest, localDigits(stringResource(R.string.perf_seconds, seconds), arabic), ink)
            }
        }
        AppText(stringResource(R.string.perf_slow_hint), style = AppType.small, color = colors.textMuted)
    }
}

@Composable
fun SessionCard(modifier: Modifier = Modifier) {
    var confirm by remember { mutableStateOf(false) }
    var cleared by remember { mutableStateOf(false) }
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(AppSpace.Gap)) {
        GroupLabel(stringResource(R.string.session_title))
        HubRows {
            HubRow(AppIcon.COOKIE, stringResource(if (confirm) R.string.session_confirm else R.string.session_clear), divider = false, onClick = {
                if (!confirm) {
                    confirm = true
                    cleared = false
                } else {
                    confirm = false
                    ClearSession.run { cleared = true }
                }
            })
        }
        AppText(stringResource(R.string.session_hint), style = AppType.small, color = Theme.colors.textMuted, maxLines = 6)
        if (cleared) AppText(stringResource(R.string.session_done), color = Theme.colors.accentBright)
    }
}
