package com.nexus.desktop

import android.annotation.SuppressLint
import android.content.Intent
import android.view.KeyEvent
import com.nexus.desktop.domain.KeyChord
import com.nexus.desktop.domain.NKey
import com.nexus.desktop.domain.ShortcutAction
import com.nexus.desktop.domain.ShortcutContext
import com.nexus.desktop.domain.Shortcuts
import com.nexus.desktop.domain.WindowKind
import com.nexus.desktop.ui.files.FileManagerViewModel
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.nexus.desktop.ui.DesktopViewModel
import com.nexus.desktop.ui.NexusDesktopApp
import com.nexus.desktop.ui.WorkspaceViewModel
import com.nexus.desktop.ui.theme.NexusTheme

class MainActivity : ComponentActivity() {
    private val viewModel: DesktopViewModel by viewModels()
    private val workspace: WorkspaceViewModel by viewModels()
    private val files: FileManagerViewModel by viewModels()

    /** True while Meta is held with no other key pressed, so a lone Meta tap opens Start. */
    private var metaAlone = false

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        applyImmersive()
        setContent {
            val settings by workspace.settings.collectAsStateWithLifecycle()
            NexusTheme(settings) {
                NexusDesktopApp(viewModel, workspace)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        // Pressing Home while already on the desktop closes open panels.
        if (Intent.ACTION_MAIN == intent.action) viewModel.onHomePressed()
    }

    /**
     * Hardware keyboard shortcuts. Handled before Compose so they work wherever focus is. Text
     * fields in dialogs live in their own window and never reach here.
     */
    // Lint flags super.dispatchKeyEvent in androidx ComponentActivity as restricted; it's the public
    // Activity API (known false positive).
    @SuppressLint("RestrictedApi")
    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        val code = event.keyCode
        val isMeta = code == KeyEvent.KEYCODE_META_LEFT || code == KeyEvent.KEYCODE_META_RIGHT
        if (isMeta) {
            if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) metaAlone = true
            if (event.action == KeyEvent.ACTION_UP && metaAlone) { metaAlone = false; viewModel.toggleStartMenu(); return true }
            return true
        }
        if (event.action == KeyEvent.ACTION_DOWN) metaAlone = false
        // Releasing Alt finishes an Alt+Tab switch.
        if (event.action == KeyEvent.ACTION_UP && (code == KeyEvent.KEYCODE_ALT_LEFT || code == KeyEvent.KEYCODE_ALT_RIGHT)) {
            workspace.commitSwitch()
            return super.dispatchKeyEvent(event)
        }
        if (event.action != KeyEvent.ACTION_DOWN) return super.dispatchKeyEvent(event)
        val chord = KeyChord(nKey(code), event.isCtrlPressed, event.isAltPressed, event.isShiftPressed, event.isMetaPressed)
        val menuOpen = viewModel.startMenuOpen.value || viewModel.quickSettingsOpen.value || workspace.switcherOpen.value
        val ctx = ShortcutContext(filesFocused = workspace.focusedKind() == WindowKind.Files, menuOpen = menuOpen)
        val action = Shortcuts.resolve(chord, ctx) ?: return super.dispatchKeyEvent(event)
        when (action) {
            ShortcutAction.ToggleStart -> { workspace.closeSwitcher(); viewModel.toggleStartMenu() }
            ShortcutAction.QuickSettings -> { workspace.closeSwitcher(); viewModel.toggleQuickSettings() }
            ShortcutAction.SwitchNext -> { viewModel.closeStartMenu(); workspace.switchStep(1) }
            ShortcutAction.SwitchPrevious -> { viewModel.closeStartMenu(); workspace.switchStep(-1) }
            ShortcutAction.CloseWindow -> if (!workspace.closeFocused()) return super.dispatchKeyEvent(event)
            ShortcutAction.MaximizeWindow -> workspace.maximizeFocused()
            ShortcutAction.MinimizeWindow -> workspace.minimizeFocused()
            ShortcutAction.ShowDesktop -> workspace.showDesktop()
            ShortcutAction.SnapLeft -> workspace.snapFocused(com.nexus.desktop.domain.SnapZone.LeftHalf)
            ShortcutAction.SnapRight -> workspace.snapFocused(com.nexus.desktop.domain.SnapZone.RightHalf)
            ShortcutAction.OpenSearch -> { workspace.closeSwitcher(); viewModel.openSearch() }
            ShortcutAction.TaskView -> { viewModel.closeStartMenu(); workspace.toggleTaskView() }
            ShortcutAction.OpenFiles -> { viewModel.closeStartMenu(); workspace.openWindow(WindowKind.Files) }
            ShortcutAction.OpenSettings -> { viewModel.closeStartMenu(); workspace.openWindow(WindowKind.Settings) }
            ShortcutAction.ShowShortcuts -> { viewModel.closeStartMenu(); workspace.openWindow(WindowKind.Shortcuts) }
            ShortcutAction.Escape -> {
                if (workspace.taskViewOpen.value) workspace.closeTaskView()
                else if (menuOpen || viewModel.wallpaperPickerOpen.value || viewModel.calendarOpen.value) { workspace.closeSwitcher(); viewModel.onHomePressed() }
                else return super.dispatchKeyEvent(event)
            }
            ShortcutAction.FilesCopy -> files.copySelection()
            ShortcutAction.FilesCut -> files.cutSelection()
            ShortcutAction.FilesPaste -> files.paste()
            ShortcutAction.FilesSelectAll -> files.selectAll()
            ShortcutAction.FilesRename -> files.renameSelection()
            ShortcutAction.FilesDelete -> files.deleteSelection()
            ShortcutAction.FilesUp -> files.upOrHome()
            ShortcutAction.FilesOpen -> files.openSelection()
        }
        return true
    }

    private fun nKey(code: Int): NKey = when (code) {
        KeyEvent.KEYCODE_TAB -> NKey.Tab
        KeyEvent.KEYCODE_ESCAPE -> NKey.Escape
        KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_NUMPAD_ENTER -> NKey.Enter
        KeyEvent.KEYCODE_FORWARD_DEL -> NKey.Delete
        KeyEvent.KEYCODE_DEL -> NKey.Backspace
        KeyEvent.KEYCODE_F1 -> NKey.F1
        KeyEvent.KEYCODE_F2 -> NKey.F2
        KeyEvent.KEYCODE_F4 -> NKey.F4
        KeyEvent.KEYCODE_A -> NKey.A
        KeyEvent.KEYCODE_C -> NKey.C
        KeyEvent.KEYCODE_D -> NKey.D
        KeyEvent.KEYCODE_E -> NKey.E
        KeyEvent.KEYCODE_I -> NKey.I
        KeyEvent.KEYCODE_S -> NKey.S
        KeyEvent.KEYCODE_DPAD_LEFT -> NKey.Left
        KeyEvent.KEYCODE_DPAD_RIGHT -> NKey.Right
        KeyEvent.KEYCODE_V -> NKey.V
        KeyEvent.KEYCODE_W -> NKey.W
        KeyEvent.KEYCODE_X -> NKey.X
        KeyEvent.KEYCODE_DPAD_UP -> NKey.Up
        KeyEvent.KEYCODE_DPAD_DOWN -> NKey.Down
        KeyEvent.KEYCODE_SLASH -> NKey.Slash
        KeyEvent.KEYCODE_SEARCH -> NKey.Search
        else -> NKey.Other
    }

    override fun onResume() {
        super.onResume()
        workspace.refreshSystemState()
        viewModel.refreshAccess()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) applyImmersive()
    }

    private fun applyImmersive() {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())
    }
}
