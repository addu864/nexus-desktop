package com.nexus.desktop.domain

/** Ordered favourites list rules (component strings). Pure and unit-tested. */
object Favourites {
    fun add(list: List<String>, component: String): List<String> =
        if (component in list) list else list + component

    fun remove(list: List<String>, component: String): List<String> = list - component

    /** Moves [component] by [delta] positions (negative = up), clamped to the list bounds. */
    fun move(list: List<String>, component: String, delta: Int): List<String> {
        val from = list.indexOf(component)
        if (from < 0) return list
        val to = (from + delta).coerceIn(0, list.lastIndex)
        if (to == from) return list
        val m = list.toMutableList()
        m.removeAt(from)
        m.add(to, component)
        return m
    }

    /** Resolves components to installed items, keeping favourite order and dropping missing ones. */
    fun <T> resolve(list: List<String>, items: List<T>, component: (T) -> String): List<T> {
        val by = items.associateBy(component)
        return list.mapNotNull { by[it] }
    }
}
