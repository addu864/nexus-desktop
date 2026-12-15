package com.nexus.desktop.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import com.nexus.desktop.ui.hoverHighlight
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.nexus.desktop.domain.NexusWindow
import com.nexus.desktop.domain.WindowRules
import com.nexus.desktop.domain.WindowState
import com.nexus.desktop.domain.WindowsState
import com.nexus.desktop.ui.theme.Accent
import com.nexus.desktop.ui.theme.PanelColor
import com.nexus.desktop.ui.theme.nexusTween

/** Callbacks a window frame needs. */
class WindowCallbacks(
    val focus: (Int) -> Unit,
    val close: (Int) -> Unit,
    val minimize: (Int) -> Unit,
    val toggleMaximize: (Int) -> Unit,
    val move: (Int, Float, Float) -> Unit,
    val resize: (Int, Float, Float) -> Unit,
)

/**
 * Draws internal Nexus windows over the desktop. Reports the available area (dp) so the
 * window manager can keep windows on screen.
 */
@Composable
fun WindowLayer(
    state: WindowsState,
    callbacks: WindowCallbacks,
    onArea: (Float, Float) -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable (NexusWindow) -> Unit,
) {
    BoxWithConstraints(modifier) {
        val w = maxWidth.value
        val h = maxHeight.value
        LaunchedEffect(w, h) { onArea(w, h) }
        val focused = state.focusedId
        state.windows.forEachIndexed { index, win ->
            if (win.state == WindowState.Minimized) return@forEachIndexed
            key(win.id) {
                WindowFrame(win, focused == win.id, callbacks, Modifier.zIndex(index.toFloat())) { content(win) }
            }
        }
    }
}

@Composable
private fun WindowFrame(
    win: NexusWindow,
    focused: Boolean,
    cb: WindowCallbacks,
    modifier: Modifier,
    content: @Composable () -> Unit,
) {
    val density = LocalDensity.current
    val maximized = win.state == WindowState.Maximized
    var appeared by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { appeared = true }
    val scale by animateFloatAsState(if (appeared) 1f else 0.94f, nexusTween(200), label = "open")
    val alpha by animateFloatAsState(if (appeared) 1f else 0f, nexusTween(200), label = "fade")
    val current by rememberUpdatedState(win)
    val shape = RoundedCornerShape(if (maximized) 0.dp else 12.dp)
    val frameMod = if (maximized) Modifier.fillMaxSize()
    else Modifier.offset(win.frame.x.dp, win.frame.y.dp).size(win.frame.w.dp, win.frame.h.dp)
    Column(
        modifier.then(frameMod)
            .graphicsLayer { scaleX = scale; scaleY = scale; this.alpha = alpha }
            .clip(shape)
            .background(PanelColor.copy(alpha = (PanelColor.alpha + 0.12f).coerceAtMost(1f)))
            .border(1.dp, if (focused) Accent.copy(alpha = 0.35f) else Color.White.copy(alpha = 0.08f), shape)
            // Any touch inside a window focuses it, without consuming the event.
            .pointerInput(win.id) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    cb.focus(current.id)
                }
            }
            .semantics { contentDescription = win.title + " window" },
    ) {
        // Title bar: drag to move, double-tap to maximize.
        Row(
            Modifier.fillMaxWidth().height(WindowRules.TITLE_H.dp)
                .background(if (focused) Color.White.copy(alpha = 0.05f) else Color.Transparent)
                .pointerInput(win.id) {
                    detectDragGestures { change, drag ->
                        change.consume()
                        cb.move(current.id, drag.x / density.density, drag.y / density.density)
                    }
                }
                .pointerInput(win.id) { detectTapGestures(onDoubleTap = { cb.toggleMaximize(current.id) }) }
                .padding(start = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(win.title, color = Color.White.copy(alpha = if (focused) 0.95f else 0.6f), fontSize = 13.sp,
                fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
            TitleButton("Minimize", { cb.minimize(current.id) }) { c ->
                drawLine(c, Offset(size.width * 0.3f, size.height * 0.5f), Offset(size.width * 0.7f, size.height * 0.5f), 1.5.dp.toPx())
            }
            TitleButton(if (maximized) "Restore" else "Maximize", { cb.toggleMaximize(current.id) }) { c ->
                val s = size.width * 0.36f
                drawRect(c, Offset((size.width - s) / 2, (size.height - s) / 2), androidx.compose.ui.geometry.Size(s, s),
                    style = androidx.compose.ui.graphics.drawscope.Stroke(1.5.dp.toPx()))
            }
            TitleButton("Close", { cb.close(current.id) }, hover = Color(0x33E57373)) { c ->
                val a = size.width * 0.33f; val b = size.width * 0.67f
                drawLine(c, Offset(a, a), Offset(b, b), 1.5.dp.toPx())
                drawLine(c, Offset(b, a), Offset(a, b), 1.5.dp.toPx())
            }
        }
        Box(Modifier.weight(1f).fillMaxWidth()) {
            content()
            if (!maximized) {
                // Resize handle, bottom-right corner.
                Box(
                    Modifier.align(Alignment.BottomEnd).size(28.dp)
                        .pointerInput(win.id) {
                            detectDragGestures { change, drag ->
                                change.consume()
                                cb.resize(current.id, drag.x / density.density, drag.y / density.density)
                            }
                        }
                        .semantics { contentDescription = "Resize" }
                        .pointerHoverIcon(PointerIcon.Crosshair)
                        .drawBehind {
                            val c = Color.White.copy(alpha = 0.35f)
                            for (i in 1..3) {
                                val o = size.width * (0.3f + 0.18f * i)
                                drawLine(c, Offset(o, size.height - 4.dp.toPx()), Offset(size.width - 4.dp.toPx(), o), 1.dp.toPx())
                            }
                        },
                )
            }
        }
    }
}

@Composable
private fun TitleButton(
    label: String,
    onClick: () -> Unit,
    hover: Color = Color.White.copy(alpha = 0.1f),
    draw: androidx.compose.ui.graphics.drawscope.DrawScope.(Color) -> Unit,
) {
    Box(
        Modifier.size(width = 42.dp, height = WindowRules.TITLE_H.dp)
            .hoverHighlight(androidx.compose.ui.graphics.RectangleShape, hover)
            .clickable(onClick = onClick)
            .semantics { contentDescription = label }
            .drawBehind { draw(Color.White.copy(alpha = 0.8f)) },
    ) { Spacer(Modifier) }
}
