package com.zerox00.browser.ghost

data class GhostCountry(val code: String, val spot: String, val zone: String, val lang: String)

object GhostSpot {
    val COUNTRIES = listOf(
        GhostCountry("PS", "31.9038,35.2034", "Asia/Hebron", "ar-PS"),
        GhostCountry("JO", "31.9539,35.9106", "Asia/Amman", "ar-JO"),
        GhostCountry("SA", "24.7136,46.6753", "Asia/Riyadh", "ar-SA"),
        GhostCountry("AE", "24.4539,54.3773", "Asia/Dubai", "ar-AE"),
        GhostCountry("EG", "30.0444,31.2357", "Africa/Cairo", "ar-EG"),
        GhostCountry("TR", "39.9334,32.8597", "Europe/Istanbul", "tr-TR"),
        GhostCountry("DE", "52.5200,13.4050", "Europe/Berlin", "de-DE"),
        GhostCountry("GB", "51.5074,-0.1278", "Europe/London", "en-GB"),
        GhostCountry("US", "38.9072,-77.0369", "America/New_York", "en-US"),
    )

    fun parse(text: String): Pair<Double, Double>? {
        val parts = text.split(',').map { it.trim().toDoubleOrNull() }
        if (parts.size != 2) return null
        val lat = parts[0]?.takeIf { it in -90.0..90.0 } ?: return null
        val lon = parts[1]?.takeIf { it in -180.0..180.0 } ?: return null
        return lat to lon
    }
}
