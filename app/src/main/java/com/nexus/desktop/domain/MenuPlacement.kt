package com.nexus.desktop.domain

/** Where an in-window menu goes: below its anchor, flipped above or clamped when it doesn't fit. */
object MenuPlacement {
    fun place(
        anchorLeft: Float, anchorTop: Float, anchorRight: Float, anchorBottom: Float,
        menuW: Float, menuH: Float, screenW: Float, screenH: Float, alignEnd: Boolean = false,
    ): Pair<Float, Float> {
        var x = if (alignEnd) anchorRight - menuW else anchorLeft
        x = x.coerceIn(0f, (screenW - menuW).coerceAtLeast(0f))
        val y = when {
            anchorBottom + menuH <= screenH -> anchorBottom
            anchorTop - menuH >= 0f -> anchorTop - menuH
            else -> (screenH - menuH).coerceAtLeast(0f)
        }
        return x to y
    }
}
