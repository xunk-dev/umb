package com.zerox00.browser.designsystem.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke

internal fun DrawScope.drawAppIcon(icon: AppIcon, color: Color) {
    val stroke = Stroke(width = size.minDimension * 0.085f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    drawIcon0(icon, color, stroke)
}

private fun DrawScope.drawIcon0(icon: AppIcon, color: Color, stroke: Stroke) {
    when (icon) {
        AppIcon.HOME -> drawHome(color, stroke)
        AppIcon.SOUNDS -> drawSounds(color, stroke)
        AppIcon.SETTINGS -> drawSettings(color, stroke)
        AppIcon.SEARCH -> drawSearch(color, stroke)
        AppIcon.ADD -> drawAdd(color, stroke)
        AppIcon.MIC -> drawMic(color, stroke)
        AppIcon.CAMERA -> drawCamera(color, stroke)
        AppIcon.EDIT -> drawEdit(color, stroke)
        AppIcon.CHECK -> drawCheck(color, stroke)
        AppIcon.CROSS -> drawCross(color, stroke)
        AppIcon.GHOST -> drawGhost(color, stroke)
        AppIcon.SITES -> drawSites(color, stroke)
        AppIcon.REPLAY -> drawReplay(color, stroke)
        AppIcon.RETRY -> drawRetry(color, stroke)
        AppIcon.RECORD -> drawRecord(color, stroke)
        else -> drawIcon1(icon, color, stroke)
    }
}

private fun DrawScope.drawIcon1(icon: AppIcon, color: Color, stroke: Stroke) {
    when (icon) {
        AppIcon.PLAY -> drawPlay(color, stroke)
        AppIcon.PAUSE -> drawPause(color, stroke)
        AppIcon.STOP -> drawStop(color, stroke)
        AppIcon.TRASH -> drawTrash(color, stroke)
        AppIcon.IMPORT -> drawImport(color, stroke)
        AppIcon.EXPORT -> drawExport(color, stroke)
        AppIcon.THEME -> drawTheme(color, stroke)
        AppIcon.SUN -> drawSun(color, stroke)
        AppIcon.MOON -> drawMoon(color, stroke)
        AppIcon.LOCK -> drawLock(color, stroke)
        AppIcon.MOVE -> drawMove(color, stroke)
        AppIcon.BELL -> drawBell(color, stroke)
        AppIcon.SHIELD -> drawShield(color, stroke)
        AppIcon.GLOBE -> drawGlobe(color, stroke)
        AppIcon.GAUGE -> drawGauge(color, stroke)
        else -> drawIcon2(icon, color, stroke)
    }
}

private fun DrawScope.drawIcon2(icon: AppIcon, color: Color, stroke: Stroke) {
    when (icon) {
        AppIcon.DOWNLOAD -> drawDownload(color, stroke)
        AppIcon.ARCHIVE -> drawArchive(color, stroke)
        AppIcon.COOKIE -> drawCookie(color, stroke)
        AppIcon.IMAGE -> drawImage(color, stroke)
        AppIcon.FILE -> drawFile(color, stroke)
        AppIcon.ARROW_LEFT -> drawArrowLeft(color, stroke)
        AppIcon.ARROW_RIGHT -> drawArrowRight(color, stroke)
        AppIcon.MINUS -> drawMinus(color, stroke)
        AppIcon.OPEN -> drawOpen(color, stroke)
        AppIcon.CHEVRON -> drawChevron(color, stroke)
        AppIcon.SEND -> drawSend(color, stroke)
        AppIcon.WARN -> drawWarn(color, stroke)
        AppIcon.SHUFFLE -> drawShuffle(color, stroke)
        AppIcon.WIDE -> drawWide(color, stroke)
        AppIcon.TALL -> drawTall(color, stroke)
        AppIcon.ZOOM -> drawZoom(color, stroke)
        AppIcon.MIRROR -> drawMirror(color, stroke)
        AppIcon.LOOP -> drawLoop(color, stroke)
        else -> drawIcon3(icon, color, stroke)
    }
}

private fun DrawScope.drawIcon3(icon: AppIcon, color: Color, stroke: Stroke) {
    when (icon) {
        AppIcon.ROTATE -> drawRotate(color, stroke)
        AppIcon.SERVER -> drawServer(color, stroke)
        AppIcon.PLUG -> drawPlug(color, stroke)
        AppIcon.USER -> drawUser(color, stroke)
        AppIcon.KEY -> drawKey(color, stroke)
        AppIcon.CLOCK -> drawClock(color, stroke)
        AppIcon.LANG -> drawLang(color, stroke)
        AppIcon.PHONE -> drawPhone(color, stroke)
        AppIcon.EYE -> drawEye(color, stroke)
        AppIcon.LAYERS -> drawLayers(color, stroke)
        AppIcon.DOOR -> drawDoor(color, stroke)
        AppIcon.SELF_CHECK -> drawSelfCheck(color, stroke)
        AppIcon.PIN -> drawPin(color, stroke)
        AppIcon.CALL -> drawCall(color, stroke)
        AppIcon.FINGERPRINT -> drawFingerprint(color, stroke)
        else -> Unit
    }
}
