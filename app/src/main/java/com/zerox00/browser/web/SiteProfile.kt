package com.zerox00.browser.web

import android.content.Context
import android.webkit.CookieManager
import android.webkit.WebStorage
import android.webkit.WebView
import androidx.webkit.Profile
import androidx.webkit.ProfileStore
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import com.zerox00.browser.ghost.GhostStore
import java.security.MessageDigest
import java.util.Locale

internal object SiteProfile {
    fun supported(): Boolean = WebViewFeature.isFeatureSupported(WebViewFeature.MULTI_PROFILE)

    fun nameFor(context: Context, key: String): String? =
        if (GhostStore(context).isolate && supported()) nameOf(key) else null

    fun nameFor(context: Context, key: String, slot: Int): String? = when {
        slot == 0 -> nameFor(context, key)
        supported() -> nameOf(AccountSlots.profileKey(key, slot))
        else -> null
    }

    fun sharedJar(context: Context, key: String, slot: Int): Boolean = nameFor(context, key, slot) == null

    fun jarFor(context: Context, key: String, slot: Int): CookieManager? {
        val name = nameFor(context, key, slot) ?: return if (slot == 0) CookieManager.getInstance() else null
        return try {
            ProfileStore.getInstance().getOrCreateProfile(name).cookieManager
        } catch (e: IllegalStateException) {
            null
        } catch (e: IllegalArgumentException) {
            null
        } catch (e: UnsupportedOperationException) {
            null
        }
    }

    fun nameOf(key: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(key.toByteArray(Charsets.UTF_8))
        return "mx" + digest.take(NAME_BYTES).joinToString("") { "%02x".format(Locale.ROOT, it) }
    }

    fun assign(view: WebView, name: String): Boolean = try {
        ProfileStore.getInstance().getOrCreateProfile(name)
        WebViewCompat.setProfile(view, name)
        true
    } catch (e: IllegalStateException) {
        false
    } catch (e: IllegalArgumentException) {
        false
    } catch (e: UnsupportedOperationException) {
        false
    }

    fun cookies(view: WebView?): CookieManager {
        if (view == null || !supported()) return CookieManager.getInstance()
        return try {
            WebViewCompat.getProfile(view).cookieManager
        } catch (e: IllegalStateException) {
            CookieManager.getInstance()
        } catch (e: UnsupportedOperationException) {
            CookieManager.getInstance()
        }
    }

    fun stores(): List<Pair<CookieManager, WebStorage>> {
        val all = arrayListOf(CookieManager.getInstance() to WebStorage.getInstance())
        if (!supported()) return all
        val store = ProfileStore.getInstance()
        store.allProfileNames.filter { it != Profile.DEFAULT_PROFILE_NAME }.forEach { name ->
            store.getProfile(name)?.let { all += it.cookieManager to it.webStorage }
        }
        return all
    }

    private const val NAME_BYTES = 8
}
