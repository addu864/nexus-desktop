package com.nexus.desktop.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import androidx.compose.ui.zIndex
import com.nexus.desktop.domain.Area
import com.nexus.desktop.domain.NexusWindow
import com.nexus.desktop.domain.SettingsRules
import com.nexus.desktop.domain.SnapLayout
import com.nexus.desktop.domain.SnapLayouts
import com.nexus.desktop.domain.SnapZone
import com.nexus.desktop.domain.WindowRules
import com.nexus.desktop.domain.WindowState
import com.nexus.desktop.domain.WindowsState
import com.nexus.desktop.ui.theme.LocalNexusSettings
import com.nexus.desktop.ui.theme.Nx
import com.nexus.desktop.ui.theme.nexusTween
import kotlinx.coroutines.delay

/** Callbacks a window frame needs. */
class WindowCallbacks(
    val focus: (Int) -> Unit,
    val close: (Int) -> Unit,
    val minimize: (Int) -> Unit,
    val toggleMaximize: (Int) -> Unit,
    /** id, dx, dy (dp), grab x within the window (dp) */
    val move: (Int, Float, Float, Float?) -> Unit,
    /** id, left, top, right, bottom edge deltas (dp) */
    val resizeEdges: (Int, Float, Float, Float, Float) -> Unit,
    val snap: (Int, SnapZone) -> Unit,
)

const val TITLE_BAR_DP = 32f
private val CloseRed = Color(0xFFC42B1C)

/**
 * Draws internal Nexus windows over the desktop, plus the drag-to-edge snap preview. Reports the
 * available area (dp) so the window manager can keep windows on screen.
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
        val area = Area(maxWidth.value, maxHeight.value)
        LaunchedEffect(area) { onArea(area.w, area.h) }
        var preview by remember { mutableStateOf<SnapZone?>(null) }
        val previewAlpha by animateFloatAsState(if (preview != null) 1f else 0f, nexusTween(140), label = "snapPreview")
        val lastPreview = remember { mutableStateOf<SnapZone?>(null) }
        if (preview != null) lastPreview.value = preview
        lastPreview.value?.let { z ->
            if (previewAlpha > 0.01f) {
                val f = SnapLayouts.frame(z, area)
                Box(
                    Modifier.zIndex(state.windows.size + 1f).offset(f.x.dp, f.y.dp).size(f.w.dp, f.h.dp).padding(6.dp)
                        .graphicsLayer { alpha = previewAlpha }
                        .clip(RoundedCornerShape(8.dp)).background(Nx.accent.copy(alpha = 0.22f))
                        .border(1.dp, Nx.accent.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                        .semantics { contentDescription = "Snap preview " + z.label },
                )
            }
        }
        val focused = state.focusedId
        state.windows.forEachIndexed { index, win ->
            if (win.state == WindowState.Minimized) return@forEachIndexed
            key(win.id) {
                WindowFrame(win, focused == win.id, callbacks, area, { preview = it }, Modifier.zIndex(index.toFloat())) { content(win) }
            }
        }
    }
}

@Composable
private fun WindowFrame(
    win: NexusWindow,
    focused: Boolean,
    cb: WindowCallbacks,
    area: Area,
    onPreview: (SnapZone?) -> Unit,
    modifier: Modifier,
    content: @Composable () -> Unit,
) {
    val density = LocalDensity.current
    val settings = LocalNexusSettings.current
    val maximized = win.state == WindowState.Maximized
    var appeared by remember { mutableStateOf(false) }
    var leaving by remember { mutableStateOf<(() -> Unit)?>(null) }
    LaunchedEffect(Unit) { appeared = true }
    LaunchedEffect(leaving) {
        val action = leaving ?: return@LaunchedEffect
        delay(SettingsRules.durationMs(150, settings).toLong())
        action()
    }
    val visible = appeared && leaving == null
    val scale by animateFloatAsState(if (visible) 1f else 0.92f, nexusTween(if (visible) 200 else 150), label = "winScale")
    val alpha by animateFloatAsState(if (visible) 1f else 0f, nexusTween(if (visible) 180 else 140), label = "winAlpha")
    val current by rememberUpdatedState(win)
    val shape = RoundedCornerShape(if (maximized) 0.dp else 8.dp)
    val frameMod = if (maximized) Modifier.fillMaxSize()
    else Modifier.offset(win.frame.x.dp, win.frame.y.dp).size(win.frame.w.dp, win.frame.h.dp)
    val closeAnimated = { val id = current.id; leaving = { cb.close(id) } }
    val minimizeAnimated = { val id = current.id; leaving = { cb.minimize(id) } }

    Box(
        modifier.then(frameMod)
            .graphicsLayer { scaleX = scale; scaleY = scale; this.alpha = alpha }
            .shadow(if (maximized) 0.dp else if (focused) 24.dp else 8.dp, shape, clip = false)
            .semantics { contentDescription = win.title + " window" },
    ) {
        Column(
            Modifier.fillMaxSize().clip(shape).background(Nx.window)
                .border(1.dp, if (focused) Nx.stroke.copy(alpha = Nx.stroke.alpha * 1.6f) else Nx.stroke, shape)
                // Any touch inside a window focuses it, without consuming the event.
                .pointerInput(win.id) {
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                        cb.focus(current.id)
                    }
                },
        ) {
            TitleBar(win, focused, maximized, area, cb, onPreview, minimizeAnimated, closeAnimated) { current }
            Box(Modifier.weight(1f).fillMaxWidth()) { content() }
        }
        if (!maximized) ResizeHandles(cb) { current.id }
    }
}

@Composable
private fun TitleBar(
    win: NexusWindow,
    focused: Boolean,
    maximized: Boolean,
    area: Area,
    cb: WindowCallbacks,
    onPreview: (SnapZone?) -> Unit,
    minimize: () -> Unit,
    close: () -> Unit,
    current: () -> NexusWindow,
) {
    val density = LocalDensity.current
    var grabX by remember { mutableStateOf<Float?>(null) }
    var zone by remember { mutableStateOf<SnapZone?>(null) }
    Row(
        Modifier.fillMaxWidth().height(TITLE_BAR_DP.dp).background(Nx.windowAlt)
            .pointerInput(win.id) {
                detectDragGestures(
                    onDragStart = { p -> grabX = p.x / density.density },
                    onDragEnd = { zone?.let { cb.snap(current().id, it) }; zone = null; onPreview(null) },
                    onDragCancel = { zone = null; onPreview(null) },
                ) { change, drag ->
                    change.consume()
                    val w = current()
                    cb.move(w.id, drag.x / density.density, drag.y / density.density, grabX)
                    grabX = (change.position.x / density.density).coerceIn(0f, w.frame.w)
                    val ax = w.frame.x + change.position.x / density.density
                    val ay = w.frame.y + change.position.y / density.density
                    val z = SnapLayouts.edgeZone(ax, ay, area)
                    if (z != zone) { zone = z; onPreview(z) }
                }
            }
            .pointerInput(win.id) { detectTapGestures(onDoubleTap = { cb.toggleMaximize(current().id) }) }
            .padding(start = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FIcon(windowIcon(win.kind), null, size = 16.dp, tint = if (focused) Nx.accent else Nx.textTertiary)
        Spacer(Modifier.width(10.dp))
        Text(win.title, color = if (focused) Nx.text else Nx.textTertiary, style = MaterialTheme.typography.bodySmall,
            maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        CaptionButton("Minimize", minimize) { c ->
            drawLine(c, Offset(size.width * 0.4f, size.height * 0.5f), Offset(size.width * 0.6f, size.height * 0.5f), 1.dp.toPx())
        }
        MaximizeButton(win, maximized, area, cb, current)
        CaptionButton("Close", close, danger = true) { c ->
            val s = size.height * 0.15f
            val cx = size.width / 2; val cy = size.height / 2
            drawLine(c, Offset(cx - s, cy - s), Offset(cx + s, cy + s), 1.dp.toPx())
            drawLine(c, Offset(cx + s, cy - s), Offset(cx - s, cy + s), 1.dp.toPx())
        }
    }
}

/** Maximize/restore; hovering (mouse) or long-pressing shows the snap layout chooser. */
@Composable
private fun MaximizeButton(win: NexusWindow, maximized: Boolean, area: Area, cb: WindowCallbacks, current: () -> NexusWindow) {
    var chooser by remember { mutableStateOf(false) }
    val src = remember { MutableInteractionSource() }
    val hovered by src.collectIsHoveredAsState()
    LaunchedEffect(hovered) { if (hovered) { delay(500); chooser = true } }
    Box {
        CaptionButton(
            if (maximized) "Restore" else "Maximize",
            { cb.toggleMaximize(current().id) },
            source = src,
            onLongPress = { chooser = true },
        ) { c ->
            val s = size.height * 0.3f
            val x = (size.width - s) / 2; val y = (size.height - s) / 2
            val r = androidx.compose.ui.geometry.CornerRadius(1.5.dp.toPx())
            if (maximized) {
                val o = 2.dp.toPx()
                drawRoundRect(c, Offset(x + o, y - o), Size(s, s), r, style = Stroke(1.dp.toPx()))
                drawRoundRect(c, Offset(x, y), Size(s, s), r, style = Stroke(1.dp.toPx()))
            } else drawRoundRect(c, Offset(x, y), Size(s, s), r, style = Stroke(1.dp.toPx()))
        }
        if (chooser) {
            Popup(
                alignment = Alignment.TopEnd,
                offset = IntOffset(0, with(LocalDensity.current) { TITLE_BAR_DP.dp.roundToPx() }),
                onDismissRequest = { chooser = false },
                properties = PopupProperties(focusable = true),
            ) {
                SnapChooser(SnapLayouts.layoutsFor(area)) { z -> chooser = false; cb.snap(current().id, z) }
            }
        }
    }
}

@Composable
fun SnapChooser(layouts: List<SnapLayout>, onZone: (SnapZone) -> Unit) {
    AcrylicSurface(tint = com.nexus.desktop.ui.theme.PanelColor, elevation = 16.dp, shape = RoundedCornerShape(8.dp)) {
        Column(Modifier.padding(10.dp)) {
            Text("Snap layouts", color = Nx.textSecondary, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(start = 2.dp, bottom = 6.dp))
            val rows = layouts.chunked(3)
            rows.forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(bottom = 8.dp)) {
                    row.forEach { layout -> LayoutThumb(layout, onZone) }
                }
            }
        }
    }
}

@Composable
private fun LayoutThumb(layout: SnapLayout, onZone: (SnapZone) -> Unit) {
    Box(
        Modifier.size(width = 84.dp, height = 54.dp).clip(RoundedCornerShape(5.dp)).background(Nx.card)
            .border(1.dp, Nx.stroke, RoundedCornerShape(5.dp)).padding(3.dp)
            .semantics { contentDescription = layout.name + " layout" },
    ) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val w = maxWidth; val h = maxHeight
            layout.zones.forEach { z ->
                val src = remember { MutableInteractionSource() }
                val hov by src.collectIsHoveredAsState()
                val bg by animateColorAsState(if (hov) Nx.accent else Nx.textTertiary.copy(alpha = 0.35f), nexusTween(90), label = "zone")
                Box(
                    Modifier.offset(w * z.l, h * z.t).size(w * (z.r - z.l), h * (z.b - z.t)).padding(1.5.dp)
                        .clip(RoundedCornerShape(3.dp)).background(bg)
                        .hoverable(src).clickable { onZone(z) }
                        .semantics { contentDescription = "Snap " + z.label },
                )
            }
        }
    }
}

@Composable
private fun CaptionButton(
    label: String,
    onClick: () -> Unit,
    danger: Boolean = false,
    source: MutableInteractionSource = remember { MutableInteractionSource() },
    onLongPress: (() -> Unit)? = null,
    draw: DrawScope.(Color) -> Unit,
) {
    val hovered by source.collectIsHoveredAsState()
    val bg by animateColorAsState(
        when { hovered && danger -> CloseRed; hovered -> Nx.subtle; else -> Color.Transparent }, nexusTween(90), label = "caption",
    )
    val glyph = if (hovered && danger) Color.White else Nx.text
    Box(
        Modifier.size(width = 46.dp, height = TITLE_BAR_DP.dp).background(bg)
            .hoverable(source)
            .then(
                if (onLongPress != null) Modifier.pointerInput(Unit) { detectTapGestures(onLongPress = { onLongPress() }, onTap = { onClick() }) }
                else Modifier.clickable(interactionSource = source, indication = null, onClick = onClick)
            )
            .semantics { contentDescription = label }
            .drawBehind { draw(glyph) },
    )
}

/** Invisible resize handles on every edge and corner. */
@Composable
private fun ResizeHandles(cb: WindowCallbacks, id: () -> Int) {
    val d = LocalDensity.current.density
    val edge = 6.dp
    val corner = 14.dp
    @Composable
    fun Handle(m: Modifier, l: Float, t: Float, r: Float, b: Float, icon: Int, desc: String? = null) {
        Box(
            m.pointerHoverIcon(PointerIcon(icon))
                .pointerInput(Unit) {
                    detectDragGestures { change, drag ->
                        change.consume()
                        val dx = drag.x / d; val dy = drag.y / d
                        cb.resizeEdges(id(), dx * l, dy * t, dx * r, dy * b)
                    }
                }
                .then(if (desc != null) Modifier.semantics { contentDescription = desc } else Modifier),
        )
    }
    Box(Modifier.fillMaxSize()) {
        val h = android.view.PointerIcon.TYPE_HORIZONTAL_DOUBLE_ARROW
        val v = android.view.PointerIcon.TYPE_VERTICAL_DOUBLE_ARROW
        val tl = android.view.PointerIcon.TYPE_TOP_LEFT_DIAGONAL_DOUBLE_ARROW
        val tr = android.view.PointerIcon.TYPE_TOP_RIGHT_DIAGONAL_DOUBLE_ARROW
        Handle(Modifier.align(Alignment.CenterStart).width(edge).fillMaxHeight().padding(vertical = corner), 1f, 0f, 0f, 0f, h)
        Handle(Modifier.align(Alignment.CenterEnd).width(edge).fillMaxHeight().padding(vertical = corner), 0f, 0f, 1f, 0f, h)
        Handle(Modifier.align(Alignment.TopCenter).height(4.dp).fillMaxWidth().padding(horizontal = corner + 140.dp), 0f, 1f, 0f, 0f, v)
        Handle(Modifier.align(Alignment.BottomCenter).height(edge).fillMaxWidth().padding(horizontal = corner), 0f, 0f, 0f, 1f, v)
        Handle(Modifier.align(Alignment.TopStart).size(corner), 1f, 1f, 0f, 0f, tl)
        Handle(Modifier.align(Alignment.BottomEnd).size(corner + 6.dp), 0f, 0f, 1f, 1f, tl, "Resize")
        Handle(Modifier.align(Alignment.BottomStart).size(corner), 1f, 0f, 0f, 1f, tr)
    }
}
