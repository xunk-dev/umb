package com.zerox00.browser.designsystem.theme

enum class ThemeMode(val key: String) {
    DARK("dark"),
    LIGHT("light"),
    SYSTEM("system"),
    ;

    fun dark(systemDark: Boolean): Boolean = when (this) {
        DARK -> true
        LIGHT -> false
        SYSTEM -> systemDark
    }

    companion object {
        fun of(key: String?): ThemeMode = entries.firstOrNull { it.key == key } ?: DARK
    }
}
