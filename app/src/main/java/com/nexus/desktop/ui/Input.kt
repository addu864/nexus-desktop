package com.nexus.desktop.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.nexus.desktop.ui.theme.LocalNexusColors

/**
 * Mouse right-click (secondary button). Consumes the press so tap/long-press detectors below
 * don't also fire. [onClick] gets the pointer position within the element.
 */
fun Modifier.onSecondaryClick(onClick: (Offset) -> Unit): Modifier = composed {
    val cb by rememberUpdatedState(onClick)
    pointerInput(Unit) {
        awaitPointerEventScope {
            while (true) {
                val e = awaitPointerEvent(PointerEventPass.Initial)
                if (e.type == PointerEventType.Press && e.buttons.isSecondaryPressed) {
                    e.changes.forEach { it.consume() }
                    cb(e.changes.first().position)
                }
            }
        }
    }
}

/** Subtle background when a mouse pointer hovers the element. */
fun Modifier.hoverHighlight(shape: Shape = RoundedCornerShape(6.dp), color: Color? = null): Modifier = composed {
    val src = remember { MutableInteractionSource() }
    val hovered by src.collectIsHoveredAsState()
    val fill = color ?: LocalNexusColors.current.subtle
    this.hoverable(src).background(if (hovered) fill else Color.Transparent, shape)
}
