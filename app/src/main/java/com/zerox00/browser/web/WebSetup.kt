package com.zerox00.browser.web

import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.ApplicationInfo
import android.view.View
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import androidx.compose.ui.graphics.toArgb
import androidx.webkit.ScriptHandler
import androidx.webkit.WebSettingsCompat
import androidx.webkit.WebViewAssetLoader
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import com.zerox00.browser.ThemeChoice
import com.zerox00.browser.designsystem.theme.AppColors
import com.zerox00.browser.ghost.GhostHints
import com.zerox00.browser.ghost.GhostStore
import com.zerox00.browser.sites.AgentKind
import com.zerox00.browser.sites.Site
import com.zerox00.browser.sites.mode

internal object WebSetup {
    private val clients = java.util.WeakHashMap<WebView, ZeroClient>()
    private val OWN_LAYER = setOf("telegram")
    private const val DESKTOP_AGENT =
        "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/${GhostHints.PLACEHOLDER} Safari/537.36"

    fun apply(
        view: WebView,
        site: Site,
        script: String,
        onGone: () -> Unit,
        onFailed: () -> Unit,
        onVisible: () -> Unit,
    ): ScriptHandler? {
        configureSettings(view, site)
        chooseLayer(view, site)
        prepareGhost(view, site)
        val cookies = SiteProfile.cookies(view)
        cookies.setAcceptCookie(true)
        cookies.setAcceptThirdPartyCookies(view, true)
        view.setBackgroundColor(AppColors.of(ThemeChoice.darkNow(view.context)).background.toArgb())
        if (view.context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0) {
            WebView.setWebContentsDebuggingEnabled(true)
        }
        val handler = installScript(view, script)
        val fallback = if (handler == null) script else null
        val client = ZeroClient(view.context.applicationContext, assetLoader(view.context), fallback, site, onGone, onFailed, onVisible)
        clients[view] = client
        view.webViewClient = client
        view.webChromeClient = WebChromeClient()
        return handler
    }

    private fun chooseLayer(view: WebView, site: Site) {
        view.setLayerType(if (site.key in OWN_LAYER) View.LAYER_TYPE_HARDWARE else View.LAYER_TYPE_NONE, null)
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun configureSettings(view: WebView, site: Site) {
        val settings = view.settings
        settings.javaScriptEnabled = true
        settings.domStorageEnabled = true
        settings.useWideViewPort = true
        settings.loadWithOverviewMode = true
        settings.builtInZoomControls = true
        settings.displayZoomControls = false
        settings.mediaPlaybackRequiresUserGesture = false
        settings.allowFileAccess = false
        settings.allowContentAccess = false
        settings.javaScriptCanOpenWindowsAutomatically = false
        settings.setSupportMultipleWindows(true)
        settings.blockNetworkImage = false
        val agent = agentFor(view.context, site)
        settings.userAgentString = agent
        val major = GhostHints.majorOf(agent) ?: GhostWeb.chromeMajor(view.context)
        GhostWeb.applyHints(settings, hintsFor(view.context, site, agent), major)
        hideAppName(settings)
        keepPageColors(settings)
    }

    @Suppress("DEPRECATION")
    private fun keepPageColors(settings: WebSettings) {
        try {
            if (WebViewFeature.isFeatureSupported(WebViewFeature.ALGORITHMIC_DARKENING)) {
                WebSettingsCompat.setAlgorithmicDarkeningAllowed(settings, false)
            }
            if (WebViewFeature.isFeatureSupported(WebViewFeature.FORCE_DARK_STRATEGY)) {
                WebSettingsCompat.setForceDarkStrategy(settings, WebSettingsCompat.DARK_STRATEGY_WEB_THEME_DARKENING_ONLY)
            }
        } catch (e: IllegalArgumentException) {
            return
        } catch (e: UnsupportedOperationException) {
            return
        }
    }

    fun refresh(view: WebView, site: Site, script: String): ScriptHandler? {
        configureSettings(view, site)
        prepareGhost(view, site)
        val handler = installScript(view, script)
        clients[view]?.fallbackScript = if (handler == null) script else null
        return handler
    }

    private fun prepareGhost(view: WebView, site: Site) {
        val ghost = GhostStore(view.context).loadFor(site.key)
        GhostWeb.applyLanguage(view, ghost.acceptLanguage())
        GhostWorkers.register(view.context, site.key, bases(site), ghost, view.settings.userAgentString, SiteProfile.cookies(view))
    }

    private fun bases(site: Site): Set<String> = SiteFamily.bases(SiteFamily.hostOf(site.url), site.key)

    @SuppressLint("RestrictedApi")
    private fun hideAppName(settings: WebSettings) {
        if (!WebViewFeature.isFeatureSupported(WebViewFeature.REQUESTED_WITH_HEADER_ALLOW_LIST)) return
        try {
            WebSettingsCompat.setRequestedWithHeaderOriginAllowList(settings, emptySet())
        } catch (e: IllegalArgumentException) {
            return
        }
    }

    fun agentFor(context: Context, site: Site): String {
        GhostStore(context).loadFor(site.key).agentOverride(GhostWeb.chromeMajor(context))?.let { return it }
        return agentOf(context, site)
    }

    private fun hintsFor(context: Context, site: Site, agent: String): GhostHints {
        val ghost = GhostStore(context).loadFor(site.key)
        ghost.hints()?.let { return it }
        return GhostHints.forAgent(agent)
    }

    private fun agentOf(context: Context, site: Site): String = when (site.mode) {
        AgentKind.DESKTOP -> DESKTOP_AGENT.replace(GhostHints.PLACEHOLDER, "${GhostWeb.chromeMajor(context)}.0.0.0")
        AgentKind.CUSTOM -> site.customAgent.ifBlank { mobileAgent(context) }
        AgentKind.MOBILE -> mobileAgent(context)
    }

    private fun mobileAgent(context: Context): String = GhostHints.phoneAgent(GhostWeb.chromeMajor(context))

    private fun installScript(view: WebView, script: String): ScriptHandler? {
        if (!WebViewFeature.isFeatureSupported(WebViewFeature.DOCUMENT_START_SCRIPT)) return null
        return WebViewCompat.addDocumentStartJavaScript(view, script, setOf("*"))
    }

    private fun assetLoader(context: Context): WebViewAssetLoader =
        WebViewAssetLoader.Builder()
            .addPathHandler("/assets/", WebViewAssetLoader.AssetsPathHandler(context))
            .build()
}
