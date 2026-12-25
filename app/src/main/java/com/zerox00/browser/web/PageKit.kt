package com.zerox00.browser.web

import android.content.Context

internal val MEDIA_KIT = listOf("media_guard.js", "media_overlay.js", "media_sharp.js", "media_mse.js")

internal fun kitScript(context: Context, modules: List<String>, main: String): String {
    val body = (modules + main).joinToString("\n") { name ->
        context.assets.open("zerox/$name").bufferedReader().use { it.readText() }
    }
    return "(function(){var kit={};\n$body\n})();"
}
