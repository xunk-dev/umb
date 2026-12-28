package com.zerox00.browser

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.ui.Modifier
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.zerox00.browser.designsystem.components.SettingRow
import com.zerox00.browser.designsystem.components.ToggleSwitch
import com.zerox00.browser.web.RecordPrefs
import com.zerox00.browser.web.Library

@Composable
internal fun RecordRows() {
    val context = LocalContext.current.applicationContext
    var library by remember { mutableStateOf(false) }
    var asking by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { RecordPrefs.load(context) }
    Toggle(R.string.record_auto, R.string.record_auto_sub, RecordPrefs.auto) { on ->
        if (on) asking = true else RecordPrefs.set(context, "auto", false)
    }
    Toggle(R.string.record_call, R.string.record_call_sub, RecordPrefs.callButton) { RecordPrefs.set(context, "call", it) }
    Toggle(R.string.record_video, R.string.record_video_sub, RecordPrefs.videoButton) { RecordPrefs.set(context, "video", it) }
    val access = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { }
    Toggle(R.string.record_gallery, R.string.record_gallery_sub, RecordPrefs.gallery) {
        if (it && Build.VERSION.SDK_INT < 29) access.launch(arrayOf(Manifest.permission.WRITE_EXTERNAL_STORAGE))
        RecordPrefs.set(context, "gallery", it)
    }
    SettingRow(stringResource(R.string.lib_title), Modifier.clickable { library = true }, divider = false)
    if (library) Library { library = false }
    if (asking) {
        CapsuleConfirm(
            CapsuleIcon.MIC, stringResource(R.string.record_auto), stringResource(R.string.call_consent),
            stringResource(R.string.record_enable),
            onYes = {
                asking = false
                RecordPrefs.set(context, "auto", true)
            },
            onNo = { asking = false },
        )
    }
}

@Composable
private fun Toggle(title: Int, sub: Int, on: Boolean, divider: Boolean = true, change: (Boolean) -> Unit) {
    val name = stringResource(title)
    SettingRow(name, subtitle = stringResource(sub), divider = divider) { ToggleSwitch(on, change, name) }
}
