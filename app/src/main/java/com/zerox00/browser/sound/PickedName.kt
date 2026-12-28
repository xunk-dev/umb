package com.zerox00.browser.sound

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns

object PickedName {
    fun of(context: Context, uri: Uri): String? = try {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0) else null
        }
    } catch (e: Exception) {
        null
    }
}
