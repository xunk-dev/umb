package com.zerox00.browser.web

import com.zerox00.browser.ghost.GhostPresets
import com.zerox00.browser.ghost.GhostProfile
import com.zerox00.browser.sites.AgentKind
import com.zerox00.browser.sites.Site
import com.zerox00.browser.sites.mode

internal object PageViewport {
    private const val DESKTOP_WIDTH = 1024
    private const val DESKTOP_PLATFORM = "\n(function(){try{var p=Navigator.prototype," +
        "d=Object.getOwnPropertyDescriptor(p,'platform');d.get=new Proxy(d.get,{apply:function(f,s,a){" +
        "Reflect.apply(f,s,a);return 'Linux x86_64';}});Object.defineProperty(p,'platform',d);}catch(e){}})();"

    fun platformScript(site: Site, ghost: GhostProfile): String {
        val spoofed = ghost.on && ghost.effective().platform.isNotEmpty()
        return if (!spoofed && site.mode == AgentKind.DESKTOP) DESKTOP_PLATFORM else ""
    }

    fun width(site: Site, ghost: GhostProfile): Int {
        val spoof = if (ghost.on) ghost.effective() else GhostProfile()
        val desktop = if (spoof.platform.isEmpty()) site.mode == AgentKind.DESKTOP else GhostPresets.isDesktop(spoof.platform)
        if (desktop) return if (spoof.width > 0) minOf(spoof.width, DESKTOP_WIDTH) else DESKTOP_WIDTH
        return spoof.width
    }

    fun config(site: Site, ghost: GhostProfile): String {
        val spoof = if (ghost.on) ghost.effective() else GhostProfile()
        val width = width(site, ghost)
        val sized = spoof.width > 0 && spoof.height > 0
        val phone = sized && !GhostPresets.isDesktop(spoof.platform)
        val screen = !sized && spoof.platform.isEmpty() && site.mode == AgentKind.DESKTOP
        val cap = if (sized) spoof.width else 0
        return "{base:$width,fit:${!phone},screen:$screen,cap:$cap}"
    }
}
