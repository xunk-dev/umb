package com.zerox00.browser.web

import android.content.Context
import android.os.LocaleList
import android.webkit.WebSettings
import android.webkit.WebView
import androidx.webkit.UserAgentMetadata
import androidx.webkit.WebSettingsCompat
import androidx.webkit.WebViewFeature
import com.zerox00.browser.ghost.GhostBrands
import com.zerox00.browser.ghost.GhostHints
import com.zerox00.browser.ghost.GhostStore

internal object GhostWeb {
    private var original: UserAgentMetadata? = null
    private var systemLocales: LocaleList? = null

    fun headers(context: Context, siteKey: String): Map<String, String> =
        GhostStore(context).loadFor(siteKey).acceptLanguage()?.let { mapOf("Accept-Language" to it) }.orEmpty()

    fun applyLanguage(view: WebView, header: String?) {
        val system = systemLocales ?: LocaleList.getDefault().also { systemLocales = it }
        val tags = header?.split(',')?.joinToString(",") { it.substringBefore(';').trim() }
        val wanted = if (tags.isNullOrEmpty()) system else LocaleList.forLanguageTags(tags)
        if (LocaleList.getDefault() == wanted) return
        LocaleList.setDefault(wanted)
        view.dispatchConfigurationChanged(view.resources.configuration)
    }

    fun restoreLanguage() {
        if (OpenSites.ids().isNotEmpty()) return
        systemLocales?.let { if (LocaleList.getDefault() != it) LocaleList.setDefault(it) }
    }

    fun chromeMajor(context: Context): Int =
        Regex("Chrome/(\\d+)").find(WebSettings.getDefaultUserAgent(context))?.groupValues?.get(1)?.toIntOrNull()
            ?: GhostHints.FALLBACK_MAJOR

    fun applyHints(settings: WebSettings, hints: GhostHints?, major: Int) {
        if (!WebViewFeature.isFeatureSupported(WebViewFeature.USER_AGENT_METADATA)) return
        try {
            val base = original ?: WebSettingsCompat.getUserAgentMetadata(settings).also { original = it }
            val full = GhostBrands.fullVersion(major, base.fullVersion)
            val next = if (hints == null) base else claimChrome(UserAgentMetadata.Builder(base), hints, major, full).build()
            WebSettingsCompat.setUserAgentMetadata(settings, next)
        } catch (e: IllegalArgumentException) {
            return
        } catch (e: UnsupportedOperationException) {
            return
        }
    }

    private fun claimChrome(builder: UserAgentMetadata.Builder, hints: GhostHints, major: Int, full: String): UserAgentMetadata.Builder {
        if (WebViewFeature.isFeatureSupported(WebViewFeature.USER_AGENT_METADATA_FORM_FACTORS)) {
            builder.setFormFactors(listOf(formFactor(hints)))
        }
        return claimSystem(builder, hints, major, full)
    }

    private fun formFactor(hints: GhostHints): String =
        if (hints.mobile) UserAgentMetadata.FORM_FACTOR_MOBILE else UserAgentMetadata.FORM_FACTOR_DESKTOP

    private fun claimSystem(builder: UserAgentMetadata.Builder, hints: GhostHints, major: Int, full: String) = builder
        .setPlatform(hints.platform)
        .setPlatformVersion(hints.platformVersion)
        .setArchitecture(hints.architecture)
        .setBitness(hints.bitness)
        .setModel(hints.model)
        .setMobile(hints.mobile)
        .setWow64(false)
        .setBrandVersionList(brands(major, full))
        .setFullVersion(full)

    private fun brands(major: Int, full: String): List<UserAgentMetadata.BrandVersion> = GhostBrands.list(major, full).map {
        UserAgentMetadata.BrandVersion.Builder()
            .setBrand(it.brand)
            .setMajorVersion(it.major)
            .setFullVersion(it.full)
            .build()
    }
}
