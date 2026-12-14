package com.umbra.browser.web

import com.umbra.browser.camera.CameraStore

internal object CameraConfig {
    fun prefix(store: CameraStore): String {
        val entry = store.entry()
        if (entry == null || !store.enabled()) return ""
        val kind = AdapterScript.quote(entry.kind.key)
        val id = AdapterScript.quote(entry.id)
        val mime = AdapterScript.quote(entry.mime)
        val look = store.look()
        val shape = "mirror:${look.mirror},zoom:${look.zoom},turn:${look.turn},loop:${look.loop},speed:${look.speed}"
        return "window.__mxCam={on:true,kind:$kind,id:$id,mime:$mime,$shape};\n"
    }
}
