package com.nexus.desktop.data

import com.nexus.desktop.domain.Shortcut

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
