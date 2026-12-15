package com.nexus.desktop.data

/** A desktop shortcut persisted at a grid cell. component = ComponentName.flattenToString(). */
data class Shortcut(val component: String, val col: Int, val row: Int)

/** Plain-text codecs for DataStore values (kept pure for unit tests). */
object LayoutCodec {
    fun encodeShortcuts(list: List<Shortcut>): String =
        list.joinToString("\n") { it.component + "\t" + it.col + "\t" + it.row }

    fun decodeShortcuts(raw: String?): List<Shortcut> =
        raw.orEmpty().lineSequence().mapNotNull { line ->
            val p = line.split('\t')
            if (p.size != 3 || p[0].isBlank()) return@mapNotNull null
            val c = p[1].toIntOrNull() ?: return@mapNotNull null
            val r = p[2].toIntOrNull() ?: return@mapNotNull null
            Shortcut(p[0], c, r)
        }.distinctBy { it.component }.toList()

    fun encodeList(list: List<String>): String = list.joinToString("\n")

    fun decodeList(raw: String?): List<String> =
        raw.orEmpty().lines().filter { it.isNotBlank() }.distinct()
}

object GridMath {
    /** First free cell, filling each column top-to-bottom, then left-to-right (desktop style). */
    fun firstFreeCell(occupied: Set<Pair<Int, Int>>, columns: Int, rows: Int): Pair<Int, Int>? {
        for (c in 0 until columns) for (r in 0 until rows) {
            if ((c to r) !in occupied) return c to r
        }
        return null
    }

    /**
     * Positions to show for the current grid size: in-bounds, non-colliding shortcuts keep
     * their cell; others (e.g. after rotating to a smaller grid) take the next free cell.
     * Shortcuts that do not fit at all are omitted.
     */
    fun resolveForDisplay(list: List<Shortcut>, columns: Int, rows: Int): List<Shortcut> {
        val occupied = HashSet<Pair<Int, Int>>()
        val result = ArrayList<Shortcut>(list.size)
        val pending = ArrayList<Shortcut>()
        for (s in list) {
            if (s.col in 0 until columns && s.row in 0 until rows && occupied.add(s.col to s.row)) result += s
            else pending += s
        }
        for (s in pending) {
            val cell = firstFreeCell(occupied, columns, rows) ?: break
            occupied += cell
            result += s.copy(col = cell.first, row = cell.second)
        }
        return result
    }

    /** Move a shortcut to a cell; if occupied, the two shortcuts swap places. */
    fun move(list: List<Shortcut>, component: String, col: Int, row: Int): List<Shortcut> {
        val moving = list.firstOrNull { it.component == component } ?: return list
        if (moving.col == col && moving.row == row) return list
        val occupant = list.firstOrNull { it.col == col && it.row == row && it.component != component }
        return list.map {
            when {
                it.component == component -> it.copy(col = col, row = row)
                occupant != null && it.component == occupant.component -> it.copy(col = moving.col, row = moving.row)
                else -> it
            }
        }
    }
}
