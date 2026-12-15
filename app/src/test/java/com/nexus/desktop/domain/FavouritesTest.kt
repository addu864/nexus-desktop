package com.nexus.desktop.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class FavouritesTest {
    private val l = listOf("a", "b", "c")
    @Test fun addIsIdempotent() { assertEquals(listOf("a", "b", "c", "d"), Favourites.add(l, "d")); assertEquals(l, Favourites.add(l, "b")) }
    @Test fun remove() = assertEquals(listOf("a", "c"), Favourites.remove(l, "b"))
    @Test fun moveUpDown() {
        assertEquals(listOf("b", "a", "c"), Favourites.move(l, "b", -1))
        assertEquals(listOf("a", "c", "b"), Favourites.move(l, "b", 1))
    }
    @Test fun moveClamps() { assertEquals(l, Favourites.move(l, "a", -5)); assertEquals(listOf("b", "c", "a"), Favourites.move(l, "a", 9)) }
    @Test fun moveUnknownNoop() = assertEquals(l, Favourites.move(l, "z", 1))
    @Test fun resolveKeepsOrderDropsMissing() =
        assertEquals(listOf("c", "a"), Favourites.resolve(listOf("c", "x", "a"), listOf("a", "b", "c")) { it })
}
