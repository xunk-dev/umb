package com.zerox00.browser

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.zerox00.browser.designsystem.components.DeviceArtKind
import com.zerox00.browser.ghost.GhostDevices
import com.zerox00.browser.ghost.GhostPresets
import com.zerox00.browser.ghost.GhostProfile
import com.zerox00.browser.ghost.GhostStore

class GhostEditor(val store: GhostStore) {
    var profile by mutableStateOf(store.load())
        private set

    fun change(next: GhostProfile) {
        profile = next
        store.save(next)
    }

    fun reload(next: GhostProfile) {
        profile = next
    }
}

@Composable
internal fun rememberGhostEditor(): GhostEditor {
    val context = LocalContext.current.applicationContext
    return remember { GhostEditor(GhostStore(context)) }
}

internal fun artForPlatform(platform: String, kind: String = ""): DeviceArtKind = when {
    platform == "Win32" -> if (kind == "desktop") DeviceArtKind.DESKTOP else DeviceArtKind.LAPTOP
    platform == "MacIntel" -> DeviceArtKind.MAC
    platform.startsWith("Linux x86") -> DeviceArtKind.LINUX
    else -> DeviceArtKind.PHONE
}

internal fun artForPreset(id: String): DeviceArtKind = when (id) {
    "win_laptop" -> DeviceArtKind.LAPTOP
    "win_desktop" -> DeviceArtKind.DESKTOP
    "mac" -> DeviceArtKind.MAC
    "linux" -> DeviceArtKind.LINUX
    GhostPresets.RANDOM -> DeviceArtKind.RANDOM
    else -> DeviceArtKind.PHONE
}

internal fun artForProfile(profile: GhostProfile): DeviceArtKind {
    val device = GhostDevices.find(profile.preset)
    return when {
        device != null -> artForPlatform(device.preset.platform, device.kind)
        profile.preset == "win_desktop" -> DeviceArtKind.DESKTOP
        else -> artForPlatform(profile.platform)
    }
}

internal fun String.isolated(): String = buildString {
    append(ISOLATE_START)
    append(this@isolated)
    append(ISOLATE_END)
}

private const val ISOLATE_START = '\u2066'

private const val ISOLATE_END = '\u2069'

internal fun localDigits(text: String, arabic: Boolean): String {
    if (!arabic) return text
    return text.map { if (it in '0'..'9') '٠' + (it - '0') else it }.joinToString("")
}

internal fun trimmed(value: Double): String = value.toString().removeSuffix(".0")
