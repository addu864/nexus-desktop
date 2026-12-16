package com.nexus.desktop.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class MenuPlacementTest {
    @Test fun belowAnchorWhenItFits() =
        assertEquals(100f to 60f, MenuPlacement.place(100f, 40f, 140f, 60f, 200f, 300f, 1000f, 800f))

    @Test fun flipsAboveNearBottom() =
        assertEquals(100f to 400f, MenuPlacement.place(100f, 700f, 140f, 720f, 200f, 300f, 1000f, 800f))

    @Test fun clampsHorizontallyAndAlignsEnd() {
        assertEquals(800f to 60f, MenuPlacement.place(950f, 40f, 990f, 60f, 200f, 300f, 1000f, 800f))
        assertEquals(790f to 60f, MenuPlacement.place(900f, 40f, 990f, 60f, 200f, 300f, 1000f, 800f, alignEnd = true))
    }

    @Test fun tallMenuPinnedToBottom() =
        assertEquals(0f to 100f, MenuPlacement.place(0f, 300f, 0f, 300f, 200f, 700f, 1000f, 800f))
}
