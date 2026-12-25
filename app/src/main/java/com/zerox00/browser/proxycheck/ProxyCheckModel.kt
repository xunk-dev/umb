package com.zerox00.browser.proxycheck

import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import com.zerox00.browser.web.sensitiveClip
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.zerox00.browser.R
import com.zerox00.browser.web.ProxyApply
import com.zerox00.browser.web.ProxyResult
import com.zerox00.browser.web.ProxyStore
import com.zerox00.browser.web.VpnGuard
import java.io.IOException

internal class ProxyCheckModel(private val context: Context) {
    var text by mutableStateOf("")
    var entries by mutableStateOf<List<ProxyEntry>>(emptyList())
    var skipped by mutableIntStateOf(0)
    var message by mutableStateOf<String?>(null)
    var snapshot by mutableStateOf<CheckSnapshot?>(null)
    var running by mutableStateOf(false)
    var timeoutIdx by mutableIntStateOf(1)
    var workersIdx by mutableIntStateOf(1)
    var roundsIdx by mutableIntStateOf(0)
    var fastIdx by mutableIntStateOf(1)
    private var run: CheckRun? = null
    private var saveFast = false

    fun paste() {
        val clip = context.getSystemService(ClipboardManager::class.java)?.primaryClip
        if (clip == null || clip.itemCount == 0) {
            message = context.getString(R.string.proxycheck_none)
            return
        }
        val joined = (0 until clip.itemCount).joinToString("\n") { clip.getItemAt(it).coerceToText(context).toString() }
        Thread { merge(ProxyListParser.parse(joined)) }.start()
    }

    fun loadFile(uri: Uri) {
        Thread {
            val loaded = try {
                context.contentResolver.openInputStream(uri)?.use { ProxyText.decode(ProxyText.read(it)) }
            } catch (e: IOException) {
                null
            } catch (e: SecurityException) {
                null
            }
            if (loaded == null) message = context.getString(R.string.proxycheck_read_failed) else merge(ProxyListParser.parse(loaded))
        }.start()
    }

    fun clear() {
        if (running) return
        entries = emptyList()
        skipped = 0
        snapshot = null
        run = null
        message = null
        text = ""
    }

    fun start() {
        if (running) return
        merge(ProxyListParser.parse(text))
        text = ""
        val all = entries
        if (all.isEmpty()) {
            message = context.getString(R.string.proxycheck_none)
            return
        }
        if (VpnGuard.blocks()) {
            message = context.getString(R.string.proxycheck_vpn_blocked)
            return
        }
        val settings = CheckSettings(TIMEOUTS[timeoutIdx] * 1000, ROUNDS[roundsIdx], WORKERS[workersIdx])
        val next = CheckRun(all, settings)
        run = next
        message = null
        snapshot = next.snapshot(FASTS[fastIdx])
        running = true
        next.start()
    }

    fun stop() {
        run?.stop()
    }

    fun refresh() {
        val current = run ?: return
        val snap = current.snapshot(FASTS[fastIdx])
        snapshot = snap
        if (snap.finished) running = false
    }

    fun prepareSave(fast: Boolean): Boolean {
        saveFast = fast
        val chosen = ProxyExport.pick(run?.results().orEmpty(), if (fast) FASTS[fastIdx] else null)
        if (chosen.isEmpty()) message = context.getString(R.string.proxycheck_nothing)
        return chosen.isNotEmpty()
    }

    fun copyWorking() {
        val chosen = ProxyExport.pick(run?.results().orEmpty(), null)
        if (chosen.isEmpty()) {
            message = context.getString(R.string.proxycheck_nothing)
            return
        }
        val clipboard = context.getSystemService(ClipboardManager::class.java) ?: return
        clipboard.setPrimaryClip(sensitiveClip("proxies", ProxyExport.text(chosen)))
        message = context.getString(R.string.proxycheck_copied, chosen.size)
    }

    fun save(uri: Uri) {
        val chosen = ProxyExport.pick(run?.results().orEmpty(), if (saveFast) FASTS[fastIdx] else null)
        Thread {
            val saved = write(uri, ProxyExport.text(chosen))
            message = if (saved) context.getString(R.string.proxycheck_saved, chosen.size) else context.getString(R.string.proxycheck_save_failed)
        }.start()
    }

    fun useFastest(onUsed: () -> Unit) {
        val pick = run?.results().orEmpty().firstNotNullOfOrNull { found -> ProxyExport.appUrl(found)?.let { found to it } }
        if (pick == null) {
            message = context.getString(R.string.proxycheck_use_none)
            return
        }
        val store = ProxyStore(context)
        val entry = pick.first.entry
        if (!store.save(true, pick.second, entry.user, entry.pass.ifEmpty { null })) {
            message = context.getString(R.string.proxycheck_use_failed)
            return
        }
        ProxyApply.apply(store) { result -> finishUse(store, pick.second, result, entry.label(), onUsed) }
    }

    private fun finishUse(store: ProxyStore, url: String, result: ProxyResult, label: String, onUsed: () -> Unit) {
        if (result == ProxyResult.APPLIED) {
            message = context.getString(R.string.proxycheck_used, label)
            onUsed()
            return
        }
        store.save(false, url)
        ProxyApply.apply(store) { }
        message = context.getString(R.string.proxycheck_use_failed)
    }

    @Synchronized
    private fun merge(parsed: ParsedList) {
        val known = entries.mapTo(HashSet()) { it.key }
        val fresh = parsed.entries.filter { known.add(it.key) }
        entries = entries + fresh
        skipped += parsed.skipped
        message = if (parsed.entries.isEmpty()) context.getString(R.string.proxycheck_none) else null
    }

    private fun write(uri: Uri, content: String): Boolean = try {
        context.contentResolver.openOutputStream(uri, "wt")?.use { it.write(content.toByteArray(Charsets.UTF_8)) } != null
    } catch (e: IOException) {
        false
    } catch (e: SecurityException) {
        false
    }

    fun labelOf(failure: Failure): Int = when (failure) {
        Failure.TIMEOUT -> R.string.proxycheck_f_timeout
        Failure.REFUSED -> R.string.proxycheck_f_refused
        Failure.UNREACHABLE -> R.string.proxycheck_f_unreachable
        Failure.DNS -> R.string.proxycheck_f_dns
        Failure.PROTOCOL -> R.string.proxycheck_f_protocol
        Failure.AUTH -> R.string.proxycheck_f_auth
        Failure.DENIED -> R.string.proxycheck_f_denied
        Failure.TLS -> R.string.proxycheck_f_tls
        Failure.BAD_REPLY -> R.string.proxycheck_f_reply
        Failure.OTHER -> R.string.proxycheck_f_other
    }

    companion object {
        val TIMEOUTS = intArrayOf(5, 8, 12, 20)
        val WORKERS = intArrayOf(25, 50, 100, 200)
        val ROUNDS = intArrayOf(1, 2, 3)
        val FASTS = intArrayOf(500, 1000, 2000, 3000)
    }
}
