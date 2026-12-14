package com.umbra.browser.camera

internal object CameraIndex {
    private const val FIELD = '\t'
    private const val RECORD = '\n'
    private const val FIELDS = 4
    private const val MAX_ID = 36

    fun encode(entries: List<CameraEntry>): String =
        entries.joinToString(RECORD.toString()) { entry ->
            listOf(entry.id, entry.kind.key, entry.mime, clean(entry.name)).joinToString(FIELD.toString())
        }

    fun decode(text: String?): List<CameraEntry> {
        if (text.isNullOrEmpty()) return emptyList()
        return text.split(RECORD).mapNotNull(::parse).distinctBy { it.id }
    }

    fun validId(id: String): Boolean = id.isNotEmpty() && id.length <= MAX_ID && id.all { it.isLetterOrDigit() || it == '-' }

    private fun parse(line: String): CameraEntry? {
        val parts = line.split(FIELD)
        if (parts.size != FIELDS || !validId(parts[0])) return null
        val kind = CameraKind.of(parts[1]) ?: return null
        return CameraEntry(kind, parts[3], parts[0], parts[2])
    }

    private fun clean(name: String): String = name.map { if (it.isISOControl()) ' ' else it }.joinToString("")
}
