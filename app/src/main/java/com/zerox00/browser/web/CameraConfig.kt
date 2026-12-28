package com.zerox00.browser.web

import com.zerox00.browser.camera.CameraStore

internal object CameraConfig {
    fun prefix(store: CameraStore): String =
        if (store.enabled() && store.entry() != null) "window.__mxCam=${state(store)};\n" else ""

    fun state(store: CameraStore): String {
        val entry = store.entry()
        if (entry == null || !store.enabled()) return "{on:false}"
        val kind = AdapterScript.quote(entry.kind.key)
        val id = AdapterScript.quote(entry.id)
        val mime = AdapterScript.quote(entry.mime)
        val look = store.look()
        val shape = "mirror:${look.mirror},zoom:${look.zoom},turn:${look.turn},loop:${look.loop},speed:${look.speed},tall:${look.tall},panX:${look.panX},panY:${look.panY},mute:${look.mute}"
        return "{on:true,kind:$kind,id:$id,mime:$mime,$shape}"
    }
}
