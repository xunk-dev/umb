package com.zerox00.browser.web

import android.content.ClipData
import android.os.PersistableBundle

internal fun sensitiveClip(label: String, text: String): ClipData = ClipData.newPlainText(label, text).apply {
    description.extras = PersistableBundle().apply { putBoolean("android.content.extra.IS_SENSITIVE", true) }
}
