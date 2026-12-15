package com.nexus.desktop.domain

/** Snap target as fractions of the window area. */
enum class SnapZone(val label: String, val l: Float, val t: Float, val r: Float, val b: Float) {
    Maximize("Maximize", 0f, 0f, 1f, 1f),
    LeftHalf("Left half", 0f, 0f, 0.5f, 1f),
    RightHalf("Right half", 0.5f, 0f, 1f, 1f),
    TopHalf("Top half", 0f, 0f, 1f, 0.5f),
    BottomHalf("Bottom half", 0f, 0.5f, 1f, 1f),
    LeftThird("Left third", 0f, 0f, 1f / 3, 1f),
    CenterThird("Center third", 1f / 3, 0f, 2f / 3, 1f),
    RightThird("Right third", 2f / 3, 0f, 1f, 1f),
    LeftTwoThirds("Left two-thirds", 0f, 0f, 2f / 3, 1f),
    RightTwoThirds("Right two-thirds", 1f / 3, 0f, 1f, 1f),
    TopLeft("Top left", 0f, 0f, 0.5f, 0.5f),
    TopRight("Top right", 0.5f, 0f, 1f, 0.5f),
    BottomLeft("Bottom left", 0f, 0.5f, 0.5f, 1f),
    BottomRight("Bottom right", 0.5f, 0.5f, 1f, 1f),
}

/** A row in the snap-layout chooser: zones that tile the area together. */
data class SnapLayout(val name: String, val zones: List<SnapZone>)

object SnapLayouts {
    const val THIRDS_MIN_W = 900f
    const val QUARTERS_MIN_W = 640f
    const val QUARTERS_MIN_H = 440f
    /** Pointer distance from an edge (dp) that triggers drag-to-edge snapping. */
    const val EDGE = 18f
    /** Corner size (dp) that snaps to a quarter instead of a half. */
    const val CORNER = 64f

    fun portrait(area: Area) = area.h > area.w

    /** Layouts that make sense for this area: halves always, thirds on wide, quarters on large screens. */
    fun layoutsFor(area: Area): List<SnapLayout> = buildList {
        if (portrait(area)) add(SnapLayout("Top and bottom", listOf(SnapZone.TopHalf, SnapZone.BottomHalf)))
        add(SnapLayout("Halves", listOf(SnapZone.LeftHalf, SnapZone.RightHalf)))
        if (area.w >= THIRDS_MIN_W) {
            add(SnapLayout("Two-thirds left", listOf(SnapZone.LeftTwoThirds, SnapZone.RightThird)))
            add(SnapLayout("Thirds", listOf(SnapZone.LeftThird, SnapZone.CenterThird, SnapZone.RightThird)))
        }
        if (area.w >= QUARTERS_MIN_W && area.h >= QUARTERS_MIN_H) {
            add(SnapLayout("Quarters", listOf(SnapZone.TopLeft, SnapZone.TopRight, SnapZone.BottomLeft, SnapZone.BottomRight)))
        }
    }

    fun quartersAvailable(area: Area) = area.w >= QUARTERS_MIN_W && area.h >= QUARTERS_MIN_H

    /** Frame (dp) of a zone, with a small inner gap between snapped windows. */
    fun frame(zone: SnapZone, area: Area, gap: Float = 0f): WindowFrame {
        val x = area.w * zone.l
        val y = area.h * zone.t
        val w = area.w * (zone.r - zone.l)
        val h = area.h * (zone.b - zone.t)
        val gl = if (zone.l > 0f) gap / 2 else 0f
        val gt = if (zone.t > 0f) gap / 2 else 0f
        val gr = if (zone.r < 1f) gap / 2 else 0f
        val gb = if (zone.b < 1f) gap / 2 else 0f
        return WindowFrame(x + gl, y + gt, (w - gl - gr).coerceAtLeast(1f), (h - gt - gb).coerceAtLeast(1f))
    }

    /**
     * Drag-to-edge: where a window would snap if released with the pointer at (x, y) in area dp.
     * Top edge maximizes; left/right edges snap halves; corners snap quarters when available.
     */
    fun edgeZone(x: Float, y: Float, area: Area): SnapZone? {
        val left = x <= EDGE
        val right = x >= area.w - EDGE
        val top = y <= EDGE
        val bottom = y >= area.h - EDGE
        val q = quartersAvailable(area)
        return when {
            q && left && y <= CORNER -> SnapZone.TopLeft
            q && left && y >= area.h - CORNER -> SnapZone.BottomLeft
            q && right && y <= CORNER -> SnapZone.TopRight
            q && right && y >= area.h - CORNER -> SnapZone.BottomRight
            left -> SnapZone.LeftHalf
            right -> SnapZone.RightHalf
            top -> SnapZone.Maximize
            bottom && portrait(area) -> SnapZone.BottomHalf
            else -> null
        }
    }
}
