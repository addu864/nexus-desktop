package com.nexus.desktop.domain

/** Something opened through Nexus, shown in Start > Recommended. Stored on this device only. */
enum class RecentKind { App, File, NexusApp }

data class RecentItem(
    val kind: RecentKind,
    /** App: component. File: content URI. NexusApp: WindowKind name. */
    val id: String,
    val title: String,
    /** File: folder path or MIME type; otherwise empty. */
    val detail: String = "",
    val time: Long,
)

object History {
    const val MAX = 16

    /** Newest first, one entry per (kind, id), capped at [max]. */
    fun add(list: List<RecentItem>, item: RecentItem, max: Int = MAX): List<RecentItem> =
        (listOf(item) + list.filterNot { it.kind == item.kind && it.id == item.id }).take(max)

    fun remove(list: List<RecentItem>, kind: RecentKind, id: String): List<RecentItem> =
        list.filterNot { it.kind == kind && it.id == id }

    /** Drops apps that are no longer installed. */
    fun prune(list: List<RecentItem>, installedComponents: Set<String>): List<RecentItem> =
        list.filter { it.kind != RecentKind.App || it.id in installedComponents }

    fun recommended(list: List<RecentItem>, max: Int = 6): List<RecentItem> = list.sortedByDescending { it.time }.take(max)

    fun encode(list: List<RecentItem>): String = list.joinToString("\n") { r ->
        listOf(r.kind.name, r.id, r.title, r.detail, r.time.toString()).joinToString("\t") { clean(it) }
    }

    fun decode(raw: String?): List<RecentItem> {
        if (raw.isNullOrBlank()) return emptyList()
        return raw.split('\n').mapNotNull { line ->
            val p = line.split('\t')
            if (p.size < 5) return@mapNotNull null
            val kind = RecentKind.entries.firstOrNull { it.name == p[0] } ?: return@mapNotNull null
            val time = p[4].toLongOrNull() ?: return@mapNotNull null
            if (p[1].isBlank()) null else RecentItem(kind, p[1], p[2], p[3], time)
        }
    }

    private fun clean(s: String) = s.replace('\t', ' ').replace('\n', ' ')

    /** "Just now", "5m ago", "3h ago", "Yesterday", "4 days ago", or null for older items (caller shows a date). */
    fun relative(now: Long, time: Long): String? {
        val d = (now - time).coerceAtLeast(0) / 1000
        return when {
            d < 60 -> "Just now"
            d < 3600 -> (d / 60).toString() + "m ago"
            d < 86_400 -> (d / 3600).toString() + "h ago"
            d < 2 * 86_400 -> "Yesterday"
            d < 7 * 86_400 -> (d / 86_400).toString() + " days ago"
            else -> null
        }
    }
}

/** Splits a list into fixed-size pages (Start's pinned grid). */
object Paging {
    fun pageCount(items: Int, perPage: Int): Int = if (items <= 0 || perPage <= 0) 1 else (items + perPage - 1) / perPage
    fun <T> page(list: List<T>, index: Int, perPage: Int): List<T> =
        list.drop(index.coerceAtLeast(0) * perPage).take(perPage)
    /** Columns that fit [widthDp] with tiles of [tileDp], between [min] and [max]. */
    fun columns(widthDp: Float, tileDp: Float = 96f, min: Int = 3, max: Int = 6): Int = (widthDp / tileDp).toInt().coerceIn(min, max)
}
