package com.zerox00.browser.lock

import android.app.Activity
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat

fun Activity.dropKeyboard() {
    currentFocus?.clearFocus()
    WindowCompat.getInsetsController(window, window.decorView).hide(WindowInsetsCompat.Type.ime())
}
