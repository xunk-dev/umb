package com.zerox00.browser.sites

object SiteColors {
    val Crimson = 0xFFB3122E.toInt()
    val Wine = 0xFFA33A66.toInt()
    val Rust = 0xFFB0502B.toInt()
    val Slate = 0xFF4F6A8F.toInt()
    val Steel = 0xFF4B8A99.toInt()
    val Moss = 0xFF4F8A66.toInt()
    val Plum = 0xFF7A4F99.toInt()
    val Ash = 0xFF8E8E96.toInt()

    val All = listOf(Crimson, Wine, Rust, Slate, Steel, Moss, Plum, Ash)

    fun normalize(color: Int): Int = All.minByOrNull { distance(it, color) } ?: Ash

    private fun distance(a: Int, b: Int): Int {
        val dr = ((a shr 16) and 0xFF) - ((b shr 16) and 0xFF)
        val dg = ((a shr 8) and 0xFF) - ((b shr 8) and 0xFF)
        val db = (a and 0xFF) - (b and 0xFF)
        return dr * dr + dg * dg + db * db
    }
}
