package com.zerox00.browser.web

import android.content.Context

internal object HookScript {
    private val before = listOf(
        "zerox/inject.js",
        "zerox/engine.js",
        "zerox/transfer.js",
        "zerox/camera_data.js",
        "zerox/camera_kit.js",
        "zerox/camera.js",
        "zerox/camera_take.js",
        "zerox/hooks.js",
    )
    private val ghostParts = listOf(
        "zerox/ghost_kit.js",
        "zerox/ghost_nav.js",
        "zerox/ghost_env.js",
        "zerox/ghost_media.js",
        "zerox/ghost_device.js",
        "zerox/ghost_input.js",
        "zerox/ghost_apis.js",
        "zerox/ghost_voices.js",
        "zerox/ghost_fonts.js",
        "zerox/ghost_gl.js",
        "zerox/ghost_noise.js",
        "zerox/ghost_rects.js",
        "zerox/ghost_audio.js",
        "zerox/ghost_perm.js",
        "zerox/ghost_zone.js",
        "zerox/ghost_intl.js",
        "zerox/ghost_worker.js",
        "zerox/ghost.js",
    )
    private val after = listOf(
        "zerox/adapter.js",
        "zerox/memory.js",
        "zerox/discover.js",
        "zerox/replay_core.js",
        "zerox/replay_sel.js",
        "zerox/replay_rec.js",
        "zerox/replay_act.js",
        "zerox/replay_play.js",
        "zerox/replay_tok.js",
        "zerox/replay_dom.js",
        "zerox/replay_md5.js",
        "zerox/replay_sign.js",
        "zerox/replay_reqx.js",
        "zerox/replay_reqrec.js",
        "zerox/replay_check.js",
        "zerox/replay_extract.js",
        "zerox/replay_verdict.js",
        "zerox/replay_native.js",
        "zerox/replay_wait.js",
        "zerox/replay_vary.js",
        "zerox/replay_loop.js",
        "zerox/replay_ws.js",
        "zerox/replay_wsrun.js",
        "zerox/replay_req.js",
    )
    private val cached = HashMap<Boolean, String>()
    private var ghostCached: String? = null

    fun load(context: Context, spoof: Boolean): String = cached.getOrPut(spoof) {
        val parts = if (spoof) before + ghostParts + after else before + after
        parts.joinToString("\n") { guarded(context, it) }
    }

    fun fit(context: Context, config: String): String =
        "try {\n" + read(context, "zerox/fit.js").replace("__CFG__", config) + "\n} catch (e) { console.error('zerox/fit.js', e); }\n"

    fun ghost(context: Context): String {
        ghostCached?.let { return it }
        val text = ghostParts.joinToString("\n") { read(context, it) } + "\n"
        ghostCached = text
        return text
    }

    private fun guarded(context: Context, name: String): String =
        "try {\n" + read(context, name) + "\n} catch (e) { console.error('$name', e); }"

    private fun read(context: Context, name: String): String =
        context.assets.open(name).bufferedReader().use { it.readText() }
}
