package com.zerox00.browser.designsystem.theme

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.intl.LocaleList

object UiLocale {
    @Volatile
    var pinned: LocaleList? = null
        private set

    fun pin(tags: String) {
        if (pinned == null && tags.isNotBlank()) pinned = LocaleList(tags)
    }
}

fun TextStyle.pinned(): TextStyle = copy(localeList = UiLocale.pinned)
