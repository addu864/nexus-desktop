package com.nexus.desktop.domain

/** Active default network as reported by ConnectivityManager. */
enum class NetworkKind { None, Wifi, Cellular, Ethernet, Vpn, Other }

data class NetworkState(val kind: NetworkKind = NetworkKind.None, val validated: Boolean = false, val metered: Boolean = false)

/** BluetoothAdapter power state; [Unavailable] when there is no adapter or it can't be read. */
enum class BluetoothPower { Unavailable, Off, TurningOn, On, TurningOff }

data class VolumeState(val current: Int = 0, val max: Int = 15) {
    val fraction: Float get() = if (max <= 0) 0f else current.coerceIn(0, max) / max.toFloat()
    val muted: Boolean get() = current <= 0
}

data class PowerState(val percent: Int? = null, val charging: Boolean = false, val powerSave: Boolean = false)

/** Everything the taskbar tray and Quick Settings show, read from real system APIs. */
data class TrayState(
    val network: NetworkState = NetworkState(),
    val bluetooth: BluetoothPower = BluetoothPower.Unavailable,
    val power: PowerState = PowerState(),
    val volume: VolumeState = VolumeState(),
    val airplane: Boolean = false,
)

/** Which glyph the tray shows for each piece of state. */
enum class NetworkGlyph { Wifi, WifiOff, Cellular, Ethernet, Airplane, Offline }
enum class VolumeGlyph { Mute, Low, Medium, High }

object TrayRules {
    fun networkGlyph(s: TrayState): NetworkGlyph = when {
        s.network.kind == NetworkKind.Wifi -> NetworkGlyph.Wifi
        s.network.kind == NetworkKind.Cellular -> NetworkGlyph.Cellular
        s.network.kind == NetworkKind.Ethernet -> NetworkGlyph.Ethernet
        s.network.kind == NetworkKind.Vpn || s.network.kind == NetworkKind.Other -> NetworkGlyph.Wifi
        s.airplane -> NetworkGlyph.Airplane
        else -> NetworkGlyph.Offline
    }

    fun networkLabel(n: NetworkState, airplane: Boolean = false): String {
        val base = when (n.kind) {
            NetworkKind.None -> return if (airplane) "Airplane mode" else "Not connected"
            NetworkKind.Wifi -> "Wi-Fi"
            NetworkKind.Cellular -> "Mobile data"
            NetworkKind.Ethernet -> "Ethernet"
            NetworkKind.Vpn -> "VPN"
            NetworkKind.Other -> "Connected"
        }
        return base + if (n.validated) ", internet access" else ", no internet"
    }

    fun volumeGlyph(v: VolumeState): VolumeGlyph = when {
        v.muted -> VolumeGlyph.Mute
        v.fraction < 0.34f -> VolumeGlyph.Low
        v.fraction < 0.67f -> VolumeGlyph.Medium
        else -> VolumeGlyph.High
    }

    fun volumePercent(v: VolumeState): Int = (v.fraction * 100 + 0.5f).toInt()

    /** Slider fraction (0..1) to a stream index. */
    fun volumeIndex(fraction: Float, max: Int): Int = (fraction.coerceIn(0f, 1f) * max + 0.5f).toInt().coerceIn(0, max)

    fun bluetoothLabel(b: BluetoothPower): String = when (b) {
        BluetoothPower.Unavailable -> "Unavailable"
        BluetoothPower.Off -> "Off"
        BluetoothPower.TurningOn -> "Turning on…"
        BluetoothPower.On -> "On"
        BluetoothPower.TurningOff -> "Turning off…"
    }

    fun batteryLabel(p: PowerState): String = when {
        p.percent == null -> "No battery"
        p.charging -> p.percent.toString() + "% · charging"
        else -> p.percent.toString() + "% remaining"
    }

    /** Content description for the tray button (screen readers / tests). */
    fun trayDescription(s: TrayState): String = buildList {
        add(networkLabel(s.network, s.airplane))
        add("Volume " + volumePercent(s.volume) + "%")
        s.power.percent?.let { add("Battery " + it + "%" + if (s.power.charging) " charging" else "") }
    }.joinToString(", ")

    /** Brightness: system 0..255 setting to a 0..1 slider value and back. */
    fun brightnessFraction(system: Int): Float = system.coerceIn(0, 255) / 255f
    fun brightnessSystem(fraction: Float): Int = (fraction.coerceIn(0.02f, 1f) * 255).toInt()
}

/** Running indicator under a taskbar button. */
enum class TaskbarPill { None, Running, Focused }

enum class TaskbarItemKind { Start, Search, TaskView }

object TaskbarRules {
    /** Fixed system buttons in order; Search is dropped on very narrow screens. */
    fun systemButtons(compact: Boolean): List<TaskbarItemKind> =
        if (compact) listOf(TaskbarItemKind.Start, TaskbarItemKind.TaskView)
        else listOf(TaskbarItemKind.Start, TaskbarItemKind.Search, TaskbarItemKind.TaskView)

    fun windowPill(w: NexusWindow, focusedId: Int?): TaskbarPill = when {
        w.state != WindowState.Minimized && w.id == focusedId -> TaskbarPill.Focused
        else -> TaskbarPill.Running
    }

    /** Real apps only show a pill when Nexus has an honest activity hint for them. */
    fun appPill(app: TaskbarApp): TaskbarPill = if (app.activity != null) TaskbarPill.Running else TaskbarPill.None

    /** How many app buttons fit in [widthDp] next to the system buttons and tray. */
    fun maxAppButtons(widthDp: Float, buttonDp: Float = 44f, reservedDp: Float = 340f): Int =
        ((widthDp - reservedDp) / buttonDp).toInt().coerceAtLeast(0)
}
