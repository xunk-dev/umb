package com.zerox00.browser.web

import com.zerox00.browser.ghost.GhostPresets
import com.zerox00.browser.ghost.GhostProfile
import com.zerox00.browser.sites.AgentKind
import com.zerox00.browser.sites.Site

internal object PageViewport {
    private const val DESKTOP_WIDTH = 1024
    private const val SCRIPT = "\n(function(){if(window!==window.top)return;var c='width=__W__';" +
        "function put(){var all=document.querySelectorAll('meta[name=viewport]');" +
        "for(var i=0;i<all.length;i++){if(all[i].getAttribute('content')!==c)all[i].setAttribute('content',c);}" +
        "if(!all.length&&document.head){var m=document.createElement('meta');m.name='viewport';m.content=c;" +
        "document.head.appendChild(m);}}" +
        "new MutationObserver(put).observe(document,{childList:true,subtree:true,attributes:true,attributeFilter:['content']});" +
        "put();})();"

    fun width(site: Site, ghost: GhostProfile): Int {
        val spoof = if (ghost.on) ghost.clean() else GhostProfile()
        val desktop = if (spoof.platform.isEmpty()) site.agent == AgentKind.DESKTOP else GhostPresets.isDesktop(spoof.platform)
        if (desktop) return if (spoof.width > 0) minOf(spoof.width, DESKTOP_WIDTH) else DESKTOP_WIDTH
        return spoof.width
    }

    fun script(site: Site, ghost: GhostProfile): String {
        val width = width(site, ghost)
        return if (width > 0) SCRIPT.replace("__W__", width.toString()) else ""
    }
}
