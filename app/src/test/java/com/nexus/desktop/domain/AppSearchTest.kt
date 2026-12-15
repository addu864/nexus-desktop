package com.nexus.desktop.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class AppSearchTest {
    private data class A(val label: String, val pkg: String)
    private val apps = listOf(A("Calculator", "com.calc"), A("Chrome", "com.android.chrome"), A("Maps", "com.google.maps"), A("Photos", "com.google.photos"))
    private fun f(q: String) = AppSearch.filter(apps, q, { it.label }, { it.pkg }).map { it.label }

    @Test fun emptyQueryReturnsAll() = assertEquals(apps.map { it.label }, f("  "))
    @Test fun prefixBeforeContains() = assertEquals(listOf("Photos", "Maps"), f("p"))
    @Test fun packageMatch() = assertEquals(listOf("Maps", "Photos"), f("google"))
    @Test fun caseInsensitive() = assertEquals(listOf("Chrome"), f("CHR"))
}
