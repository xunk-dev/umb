package com.umbra.browser.web

import android.content.Context

internal object HookScript {
    private val before = listOf(
        "umbra/inject.js",
        "umbra/engine.js",
        "umbra/transfer.js",
        "umbra/camera_data.js",
        "umbra/camera.js",
        "umbra/hooks.js",
    )
    private val ghostParts = listOf(
        "umbra/ghost_kit.js",
        "umbra/ghost_nav.js",
        "umbra/ghost_env.js",
        "umbra/ghost_media.js",
        "umbra/ghost_device.js",
        "umbra/ghost_input.js",
        "umbra/ghost_apis.js",
        "umbra/ghost_voices.js",
        "umbra/ghost_fonts.js",
        "umbra/ghost_gl.js",
        "umbra/ghost_noise.js",
        "umbra/ghost_rects.js",
        "umbra/ghost_audio.js",
        "umbra/ghost_perm.js",
        "umbra/ghost_zone.js",
        "umbra/ghost_intl.js",
        "umbra/ghost_worker.js",
        "umbra/ghost.js",
    )
    private val after = listOf(
        "umbra/adapter.js",
        "umbra/memory.js",
        "umbra/discover.js",
        "umbra/replay_core.js",
        "umbra/replay_sel.js",
        "umbra/replay_rec.js",
        "umbra/replay_act.js",
        "umbra/replay_play.js",
        "umbra/replay_tok.js",
        "umbra/replay_dom.js",
        "umbra/replay_md5.js",
        "umbra/replay_sign.js",
        "umbra/replay_reqx.js",
        "umbra/replay_reqrec.js",
        "umbra/replay_verdict.js",
        "umbra/replay_native.js",
        "umbra/replay_wait.js",
        "umbra/replay_vary.js",
        "umbra/replay_loop.js",
        "umbra/replay_ws.js",
        "umbra/replay_wsrun.js",
        "umbra/replay_req.js",
    )
    private val cached = HashMap<Boolean, String>()
    private var ghostCached: String? = null

    fun load(context: Context, spoof: Boolean): String = cached.getOrPut(spoof) {
        val parts = if (spoof) before + ghostParts + after else before + after
        parts.joinToString("\n") { read(context, it) }
    }

    fun ghost(context: Context): String {
        ghostCached?.let { return it }
        val text = ghostParts.joinToString("\n") { read(context, it) } + "\n"
        ghostCached = text
        return text
    }

    private fun read(context: Context, name: String): String =
        context.assets.open(name).bufferedReader().use { it.readText() }
}
