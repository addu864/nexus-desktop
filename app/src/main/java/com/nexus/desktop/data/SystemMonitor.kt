package com.nexus.desktop.data

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.database.ContentObserver
import android.media.AudioManager
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.provider.Settings
import android.util.Log
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.nexus.desktop.domain.BluetoothPower
import com.nexus.desktop.domain.NetworkKind
import com.nexus.desktop.domain.NetworkState
import com.nexus.desktop.domain.PowerState
import com.nexus.desktop.domain.TrayRules
import com.nexus.desktop.domain.TrayState
import com.nexus.desktop.domain.VolumeState
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged

/** Media session currently shown in Quick Settings. */
data class MediaInfo(
    val title: String,
    val artist: String,
    val playing: Boolean,
    val appLabel: String,
    val canPrevious: Boolean,
    val canNext: Boolean,
)

/**
 * Real system state for the tray and Quick Settings. Every flow registers its listener only while
 * collected (the UI collects with lifecycle awareness), so nothing runs while Nexus is hidden.
 */
class SystemMonitor(private val context: Context) {
    private val main = Handler(Looper.getMainLooper())
    private val audio = context.getSystemService(AudioManager::class.java)

    fun tray(): Flow<TrayState> = combine(
        network(), bluetooth(), power(), volume(), airplane(),
    ) { n, b, p, v, a -> TrayState(n, b, p, v, a) }.distinctUntilChanged()

    fun network(): Flow<NetworkState> = callbackFlow {
        val cm = context.getSystemService(ConnectivityManager::class.java)
        if (cm == null) { trySend(NetworkState()); awaitClose { }; return@callbackFlow }
        fun map(caps: NetworkCapabilities?): NetworkState {
            if (caps == null) return NetworkState()
            val kind = when {
                caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN) -> NetworkKind.Vpn
                caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> NetworkKind.Wifi
                caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> NetworkKind.Cellular
                caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> NetworkKind.Ethernet
                else -> NetworkKind.Other
            }
            return NetworkState(
                kind,
                validated = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED),
                metered = !caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED),
            )
        }
        trySend(runCatching { map(cm.getNetworkCapabilities(cm.activeNetwork)) }.getOrDefault(NetworkState()))
        val cb = object : ConnectivityManager.NetworkCallback() {
            override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) { trySend(map(caps)) }
            override fun onLost(network: Network) { trySend(NetworkState()) }
        }
        val ok = runCatching { cm.registerDefaultNetworkCallback(cb) }.onFailure { Log.w(TAG, "network callback", it) }.isSuccess
        awaitClose { if (ok) runCatching { cm.unregisterNetworkCallback(cb) } }
    }.distinctUntilChanged()

    @SuppressLint("MissingPermission")
    fun bluetooth(): Flow<BluetoothPower> = callbackFlow {
        val adapter: BluetoothAdapter? = context.getSystemService(BluetoothManager::class.java)?.adapter
        fun map(state: Int) = when (state) {
            BluetoothAdapter.STATE_ON -> BluetoothPower.On
            BluetoothAdapter.STATE_OFF -> BluetoothPower.Off
            BluetoothAdapter.STATE_TURNING_ON -> BluetoothPower.TurningOn
            BluetoothAdapter.STATE_TURNING_OFF -> BluetoothPower.TurningOff
            else -> BluetoothPower.Unavailable
        }
        if (adapter == null) { trySend(BluetoothPower.Unavailable); awaitClose { }; return@callbackFlow }
        // getState() needs the legacy BLUETOOTH permission up to Android 11 and nothing after.
        trySend(runCatching { map(adapter.state) }.getOrDefault(BluetoothPower.Unavailable))
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context, i: Intent) {
                trySend(map(i.getIntExtra(BluetoothAdapter.EXTRA_STATE, BluetoothAdapter.ERROR)))
            }
        }
        ContextCompat.registerReceiver(context, receiver, IntentFilter(BluetoothAdapter.ACTION_STATE_CHANGED), ContextCompat.RECEIVER_EXPORTED)
        awaitClose { runCatching { context.unregisterReceiver(receiver) } }
    }.distinctUntilChanged()

    fun power(): Flow<PowerState> = combine(batteryFlow(context), powerSave()) { b, saver ->
        PowerState(b?.percent, b?.charging ?: false, saver)
    }.distinctUntilChanged()

    private fun powerSave(): Flow<Boolean> = callbackFlow {
        val pm = context.getSystemService(PowerManager::class.java)
        trySend(pm?.isPowerSaveMode ?: false)
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context, i: Intent) { trySend(pm?.isPowerSaveMode ?: false) }
        }
        ContextCompat.registerReceiver(context, receiver, IntentFilter(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED), ContextCompat.RECEIVER_NOT_EXPORTED)
        awaitClose { runCatching { context.unregisterReceiver(receiver) } }
    }.distinctUntilChanged()

    fun volume(): Flow<VolumeState> = callbackFlow {
        fun read() = VolumeState(
            audio?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: 0,
            audio?.getStreamMaxVolume(AudioManager.STREAM_MUSIC) ?: 15,
        )
        trySend(read())
        // Volume changes are written to Settings.System, which notifies observers.
        val observer = object : ContentObserver(main) { override fun onChange(selfChange: Boolean) { trySend(read()) } }
        context.contentResolver.registerContentObserver(Settings.System.CONTENT_URI, true, observer)
        awaitClose { context.contentResolver.unregisterContentObserver(observer) }
    }.distinctUntilChanged()

    fun airplane(): Flow<Boolean> = callbackFlow {
        fun read() = Settings.Global.getInt(context.contentResolver, Settings.Global.AIRPLANE_MODE_ON, 0) == 1
        trySend(read())
        val receiver = object : BroadcastReceiver() { override fun onReceive(c: Context, i: Intent) { trySend(read()) } }
        ContextCompat.registerReceiver(context, receiver, IntentFilter(Intent.ACTION_AIRPLANE_MODE_CHANGED), ContextCompat.RECEIVER_EXPORTED)
        awaitClose { runCatching { context.unregisterReceiver(receiver) } }
    }.distinctUntilChanged()

    fun setVolumeFraction(fraction: Float) {
        val a = audio ?: return
        val max = a.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
        runCatching { a.setStreamVolume(AudioManager.STREAM_MUSIC, TrayRules.volumeIndex(fraction, max), 0) }
            .onFailure { Log.w(TAG, "setStreamVolume", it) }
    }

    // --- Brightness -------------------------------------------------------------------------

    /** "Modify system settings" special access (opt-in) lets Nexus change system brightness. */
    fun canWriteSystemSettings(): Boolean = Settings.System.canWrite(context)

    fun brightness(): Flow<Float> = callbackFlow {
        fun read() = TrayRules.brightnessFraction(Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS, 128))
        trySend(read())
        val observer = object : ContentObserver(main) { override fun onChange(selfChange: Boolean) { trySend(read()) } }
        context.contentResolver.registerContentObserver(Settings.System.getUriFor(Settings.System.SCREEN_BRIGHTNESS), false, observer)
        awaitClose { context.contentResolver.unregisterContentObserver(observer) }
    }.distinctUntilChanged()

    /** Returns false if the special access isn't granted. */
    fun setSystemBrightness(fraction: Float): Boolean {
        if (!canWriteSystemSettings()) return false
        return runCatching {
            Settings.System.putInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS, TrayRules.brightnessSystem(fraction))
        }.getOrDefault(false)
    }

    // --- Media ------------------------------------------------------------------------------

    fun notificationAccessGranted(): Boolean =
        NotificationManagerCompat.getEnabledListenerPackages(context).contains(context.packageName)

    private var controller: MediaController? = null

    /** Active media session, or null when access isn't granted or nothing is playing. */
    fun media(): Flow<MediaInfo?> = callbackFlow {
        val msm = context.getSystemService(MediaSessionManager::class.java)
        if (msm == null || !notificationAccessGranted()) { trySend(null); awaitClose { }; return@callbackFlow }
        val listener = ComponentName(context, MediaListenerService::class.java)
        var current: MediaController? = null
        val cb = object : MediaController.Callback() {
            override fun onPlaybackStateChanged(state: PlaybackState?) { trySend(current?.let(::info)) }
            override fun onMetadataChanged(metadata: MediaMetadata?) { trySend(current?.let(::info)) }
            override fun onSessionDestroyed() { trySend(null) }
        }
        fun pick(list: List<MediaController>?) {
            current?.unregisterCallback(cb)
            val chosen = list.orEmpty().firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING } ?: list.orEmpty().firstOrNull()
            current = chosen
            controller = chosen
            chosen?.registerCallback(cb, main)
            trySend(chosen?.let(::info))
        }
        val sessions = MediaSessionManager.OnActiveSessionsChangedListener { pick(it) }
        try {
            pick(msm.getActiveSessions(listener))
            msm.addOnActiveSessionsChangedListener(sessions, listener, main)
        } catch (e: SecurityException) {
            trySend(null)
        }
        awaitClose {
            runCatching { msm.removeOnActiveSessionsChangedListener(sessions) }
            current?.unregisterCallback(cb)
            controller = null
        }
    }.distinctUntilChanged()

    private fun info(c: MediaController): MediaInfo? {
        val md = c.metadata
        val title = md?.getString(MediaMetadata.METADATA_KEY_TITLE) ?: md?.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)
        if (title.isNullOrBlank()) return null
        val actions = c.playbackState?.actions ?: 0L
        val label = runCatching {
            val pm = context.packageManager
            pm.getApplicationLabel(pm.getApplicationInfo(c.packageName, 0)).toString()
        }.getOrDefault(c.packageName)
        return MediaInfo(
            title = title,
            artist = md?.getString(MediaMetadata.METADATA_KEY_ARTIST) ?: md?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST) ?: "",
            playing = c.playbackState?.state == PlaybackState.STATE_PLAYING,
            appLabel = label,
            canPrevious = actions and PlaybackState.ACTION_SKIP_TO_PREVIOUS != 0L,
            canNext = actions and PlaybackState.ACTION_SKIP_TO_NEXT != 0L,
        )
    }

    fun mediaPlayPause() {
        val c = controller ?: return
        if (c.playbackState?.state == PlaybackState.STATE_PLAYING) c.transportControls.pause() else c.transportControls.play()
    }
    fun mediaNext() { controller?.transportControls?.skipToNext() }
    fun mediaPrevious() { controller?.transportControls?.skipToPrevious() }

    private companion object { const val TAG = "SystemMonitor" }
}
