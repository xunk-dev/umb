package com.zerox00.browser.web

import java.io.InputStream

internal object RelayHead {
    private const val LIMIT = 8192
    private const val END = "\r\n\r\n"
    private const val AUTH = "proxy-authorization:"

    fun read(input: InputStream): String? {
        val head = StringBuilder()
        while (head.length < LIMIT) {
            val next = input.read()
            if (next < 0) return null
            head.append(next.toChar())
            if (head.endsWith(END)) return head.toString()
        }
        return null
    }

    fun swap(head: String, pass: String, login: String?): String? {
        val lines = head.removeSuffix(END).split("\r\n")
        val (auth, rest) = lines.partition { it.startsWith(AUTH, ignoreCase = true) }
        if (auth.none { it.substring(AUTH.length).trim() == pass }) return null
        val added = login?.let { listOf("Proxy-Authorization: $it") }.orEmpty()
        return (rest + added).joinToString("\r\n", postfix = END)
    }
}
