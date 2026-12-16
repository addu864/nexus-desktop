package com.nexus.desktop.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.toSize
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import com.nexus.desktop.domain.MenuPlacement
import com.nexus.desktop.domain.SettingsRules
import com.nexus.desktop.ui.theme.LocalNexusSettings
import com.nexus.desktop.ui.theme.Nx

/**
 * In-window menus and flyouts.
 *
 * Why not Material's DropdownMenu / Compose Popup: in Compose UI 1.7 an open Popup polls its
 * anchor position on every frame (withInfiniteAnimationFrameNanos). That keeps the main thread
 * busy for as long as a menu is open. On slow devices and the emulator this caused
 * "Nexus Desktop isn't responding". Nexus draws its menus inside its own window instead, so an
 * open menu costs nothing while idle.
 */
class MenuRequest(
    val key: Any,
    val anchor: Rect,
    val alignEnd: Boolean,
    val card: Boolean,
    val onDismiss: () -> Unit,
    val content: @Composable ColumnScope.() -> Unit,
)

class MenuHost {
    var active by mutableStateOf<MenuRequest?>(null)
}

val LocalMenuHost = staticCompositionLocalOf<MenuHost?> { null }

/** Drop-in replacement for DropdownMenu, anchored to its parent's bounds. */
@Composable
fun NxDropdownMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    alignEnd: Boolean = false,
    card: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    val host = LocalMenuHost.current
    if (host == null) {
        // Outside the desktop shell (isolated previews/tests): fall back to Material.
        DropdownMenu(expanded = expanded, onDismissRequest = onDismissRequest, modifier = modifier, content = content)
        return
    }
    val key = remember { Any() }
    var anchor by remember { mutableStateOf<Rect?>(null) }
    val dismiss by rememberUpdatedState(onDismissRequest)
    Box(Modifier.size(0.dp).onGloballyPositioned { c ->
        // boundsInRoot() is Rect.Zero for a zero-size anchor (e.g. a right-click point), so use position + size.
        val pc = c.parentLayoutCoordinates ?: c
        val b = Rect(pc.positionInRoot(), pc.size.toSize())
        if (b != anchor) anchor = b
    })
    val a = anchor
    if (expanded && a != null) {
        val req = MenuRequest(key, a, alignEnd, card, { dismiss() }, content)
        SideEffect { host.active = req }
    } else {
        SideEffect { if (host.active?.key === key) host.active = null }
    }
    DisposableEffect(host) { onDispose { if (host.active?.key === key) host.active = null } }
}

/** Draws the open menu (if any) above everything else. Put it last in the root Box. */
@Composable
fun MenuHostLayer(host: MenuHost) {
    val req = host.active ?: return
    BackHandler { req.onDismiss() }
    val s = LocalNexusSettings.current
    val appear = remember(req.key) { Animatable(0f) }
    LaunchedEffect(req.key) {
        val ms = SettingsRules.durationMs(120, s)
        if (ms > 0) appear.animateTo(1f, tween(ms)) else appear.snapTo(1f)
    }
    Box(Modifier.fillMaxSize().pointerInput(req.key) { detectTapGestures(onTap = { req.onDismiss() }, onLongPress = { req.onDismiss() }) })
    Layout(
        content = {
            val shape = FluentCorner
            val inner = Modifier.graphicsLayer {
                alpha = appear.value
                translationY = (1f - appear.value) * -6.dp.toPx()
            }
            if (req.card) {
                Column(
                    inner.shadow(16.dp, shape).clip(shape).background(Nx.cardSolid).border(1.dp, Nx.stroke, shape)
                        .width(IntrinsicSize.Max).widthIn(min = 180.dp, max = 340.dp)
                        .verticalScroll(rememberScrollState()).padding(vertical = 4.dp),
                    content = req.content,
                )
            } else {
                Column(inner, content = req.content)
            }
        },
    ) { measurables, constraints ->
        val p = measurables.first().measure(Constraints(maxWidth = constraints.maxWidth, maxHeight = constraints.maxHeight))
        val pos = MenuPlacement.place(
            anchorLeft = req.anchor.left, anchorTop = req.anchor.top, anchorRight = req.anchor.right, anchorBottom = req.anchor.bottom,
            menuW = p.width.toFloat(), menuH = p.height.toFloat(), screenW = constraints.maxWidth.toFloat(), screenH = constraints.maxHeight.toFloat(),
            alignEnd = req.alignEnd,
        )
        layout(constraints.maxWidth, constraints.maxHeight) { p.place(pos.first.toInt(), pos.second.toInt()) }
    }
}
