package com.zerox00.browser.camera

enum class CameraKind(val key: String) {
    IMAGE("image"),
    VIDEO("video"),
    ;

    companion object {
        fun of(key: String?): CameraKind? = entries.firstOrNull { it.key == key }
    }
}

data class CameraEntry(val kind: CameraKind, val name: String, val id: String, val mime: String)

class CameraRemoved(val entry: CameraEntry, val index: Int, val look: CameraLook, val active: Boolean)

enum class CameraWarning { HEVC, LARGE }

enum class CameraImport { OK, NO_SPACE, FAILED, UNSUPPORTED, LIBRARY_FULL }

data class CameraLook(
    val mirror: Boolean = false,
    val zoom: Float = 1f,
    val turn: Int = 0,
    val loop: Boolean = true,
    val speed: Float = 1f,
    val tall: Boolean = true,
) {
    fun tidy(): CameraLook = copy(
        zoom = zoom.coerceIn(MIN_ZOOM, MAX_ZOOM),
        turn = ((turn / QUARTER) * QUARTER % FULL + FULL) % FULL,
        speed = speed.coerceIn(MIN_SPEED, MAX_SPEED),
    )

    fun turned(): CameraLook = copy(turn = (turn + QUARTER) % FULL)

    companion object {
        const val QUARTER = 90
        const val FULL = 360
        const val MIN_ZOOM = 1f
        const val MAX_ZOOM = 3f
        const val MIN_SPEED = 0.5f
        const val MAX_SPEED = 2f
        val ZOOMS = listOf(1f, 1.5f, 2f, 3f)
        val SPEEDS = listOf(0.5f, 1f, 1.5f, 2f)
    }
}
