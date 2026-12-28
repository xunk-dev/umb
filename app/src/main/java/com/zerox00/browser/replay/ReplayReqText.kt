package com.zerox00.browser.replay

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.zerox00.browser.R

@Composable
internal fun reqStateLabel(state: ReqState): String = stringResource(
    when (state) {
        ReqState.READY -> R.string.replay_state_ready
        ReqState.LIVE -> R.string.replay_state_live
        ReqState.NATIVE -> R.string.replay_state_native
        ReqState.MANUAL -> R.string.replay_state_manual
        ReqState.CANT -> R.string.replay_state_cant
    },
)

@Composable
internal fun bindLabel(state: BindState): String = stringResource(
    when (state) {
        BindState.BOUND -> R.string.replay_bind_bound
        BindState.GENERATED -> R.string.replay_bind_generated
        BindState.FORMULA -> R.string.replay_bind_formula
        BindState.MANUAL -> R.string.replay_bind_manual
    },
)

@Composable
internal fun whereLabel(where: String): String = stringResource(
    when (where) {
        "q" -> R.string.replay_where_q
        "h" -> R.string.replay_where_h
        "j" -> R.string.replay_where_j
        "f" -> R.string.replay_where_f
        "p" -> R.string.replay_where_p
        else -> R.string.replay_where_m
    },
)

@Composable
internal fun reqReason(status: ReqStatus): String = when (status.state) {
    ReqState.READY, ReqState.LIVE -> ""
    ReqState.MANUAL -> stringResource(R.string.replay_rr_manual, status.why)
    else -> stringResource(reasonRes(status.why.substringBefore(':')))
}

@Composable
internal fun reqStatusText(ui: ReplayUi, failText: String): String = when (ui.mode) {
    ReplayMode.RECORDING -> stringResource(R.string.replay_recording_req, ui.recorded, ui.recordedReqs)
    ReplayMode.PLAYING -> sendingText(ui)
    ReplayMode.PAUSED -> if (ui.manual) manualText(ui) else stringResource(R.string.replay_req_paused, ui.index + 1, ui.total)
    ReplayMode.FAILED -> stringResource(R.string.replay_req_failed, ui.failIndex + 1, failWhy(ui), failText)
    ReplayMode.DONE -> stringResource(R.string.replay_done)
    ReplayMode.IDLE -> ""
}

@Composable
private fun sendingText(ui: ReplayUi): String =
    if (ui.status > 0) {
        stringResource(R.string.replay_req_sending_last, ui.index + 1, ui.total, ui.status)
    } else {
        stringResource(R.string.replay_req_sending, ui.index + 1, ui.total)
    }

@Composable
private fun manualText(ui: ReplayUi): String = when (ui.field) {
    "" -> stringResource(R.string.replay_manual)
    "challenge" -> stringResource(R.string.replay_req_manual_challenge)
    "page" -> stringResource(R.string.replay_req_manual_page)
    "nosocket" -> stringResource(R.string.replay_req_manual_socket)
    else -> stringResource(R.string.replay_req_manual_field, ui.field)
}

@Composable
private fun failWhy(ui: ReplayUi): String = when (ui.failWhy) {
    "status" -> stringResource(R.string.replay_rwhy_status, ui.failStatus)
    "rule" -> stringResource(R.string.replay_rwhy_rule)
    "branch" -> stringResource(R.string.replay_rwhy_branch)
    "extract" -> stringResource(R.string.replay_rwhy_extract)
    "session" -> stringResource(R.string.replay_rwhy_session)
    "challenge" -> stringResource(R.string.replay_rwhy_challenge)
    "network" -> stringResource(R.string.replay_rwhy_network)
    "manual" -> stringResource(R.string.replay_rwhy_manual)
    "native" -> stringResource(R.string.replay_rwhy_native)
    "cant" -> stringResource(R.string.replay_rwhy_cant)
    "foreign" -> stringResource(R.string.replay_rwhy_foreign)
    "noresponse" -> stringResource(R.string.replay_why_noresponse)
    "refused" -> stringResource(R.string.replay_why_refused)
    else -> stringResource(dynWhyRes(ui.failWhy) ?: R.string.replay_why_unknown)
}

@StringRes
private fun reasonRes(code: String): Int = when (code) {
    "foreign" -> R.string.replay_rr_foreign
    "binary" -> R.string.replay_rr_binary
    "big" -> R.string.replay_rr_big
    "nobody" -> R.string.replay_rr_nobody
    "url" -> R.string.replay_rr_url
    "payment" -> R.string.replay_rr_payment
    "sign" -> R.string.replay_rr_sign
    "unbound" -> R.string.replay_rr_unbound
    "unsignable" -> R.string.replay_rr_unsignable
    "error" -> R.string.replay_rr_error
    "sens" -> R.string.replay_rr_sens
    "ad" -> R.string.replay_rr_ad
    "dep" -> R.string.replay_rr_dep
    "ws" -> R.string.replay_rr_ws
    else -> R.string.replay_rr_other
}
