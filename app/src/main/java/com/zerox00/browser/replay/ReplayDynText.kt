package com.zerox00.browser.replay

import androidx.annotation.StringRes
import com.zerox00.browser.R

@StringRes
internal fun dynWhyRes(code: String): Int? = when (code) {
    "wait_visible" -> R.string.replay_why_wait_visible
    "wait_text" -> R.string.replay_why_wait_text
    "wait_req" -> R.string.replay_why_wait_req
    "wait_resp" -> R.string.replay_why_wait_resp
    "wait_region" -> R.string.replay_why_wait_region
    "timecap" -> R.string.replay_why_timecap
    "reqcap" -> R.string.replay_why_reqcap
    "nosocket" -> R.string.replay_why_nosocket
    "wstimeout" -> R.string.replay_why_wstimeout
    "ws" -> R.string.replay_why_ws
    else -> null
}
