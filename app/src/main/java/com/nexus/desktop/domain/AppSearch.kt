package com.nexus.desktop.domain

/** Start-menu search rules, independent of how apps are loaded or drawn. */
object AppSearch {
    /**
     * Filters [items] by [query] (case-insensitive, matches label or package name).
     * Label-prefix matches come first, then other label matches, then package-only matches;
     * the incoming (alphabetical) order is kept within each group.
     */
    fun <T> filter(items: List<T>, query: String, label: (T) -> String, packageName: (T) -> String): List<T> {
        val q = query.trim()
        if (q.isEmpty()) return items
        val prefix = ArrayList<T>()
        val inLabel = ArrayList<T>()
        val inPackage = ArrayList<T>()
        for (item in items) {
            val l = label(item)
            when {
                l.startsWith(q, ignoreCase = true) -> prefix += item
                l.contains(q, ignoreCase = true) -> inLabel += item
                packageName(item).contains(q, ignoreCase = true) -> inPackage += item
            }
        }
        return prefix + inLabel + inPackage
    }
}
