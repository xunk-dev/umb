package com.zerox00.browser.replay

import com.zerox00.browser.web.SiteFamily

internal object ReplayReqPlan {
    private const val FIRST = 5

    fun build(macro: Macro, bases: Set<String>): ReqPlan {
        val on = macro.reqs.filter { it.enabled }
        val loop = macro.loop?.takeIf { it.optBoolean("on", true) }
        val foreign = on.map { ReplayReqOps.host(it) }
            .filter { it.isNotEmpty() && !SiteFamily.allows(bases, it) }
            .toSortedSet()
            .toList()
        return ReqPlan(
            macro = macro,
            first = on.take(FIRST).map { ReplayReqOps.line(it) },
            changing = on.count { ReplayReqOps.changing(it) },
            foreign = foreign,
            counts = ReplayReqOps.counts(macro.reqs, macro.steps.size),
            total = on.size,
            iterations = loop?.optInt("max") ?: 0,
            estimated = ReplayDyn.estimate(macro),
            gap = loop?.optInt("gap") ?: 0,
        )
    }
}
