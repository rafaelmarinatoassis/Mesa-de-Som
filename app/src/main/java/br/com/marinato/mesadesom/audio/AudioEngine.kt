package br.com.marinato.mesadesom.audio

import android.content.*
import android.media.AudioAttributes as PlatformAudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.AudioDeviceInfo
import android.media.AudioDeviceCallback
import android.os.Handler
import android.os.Looper
import androidx.core.content.ContextCompat
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import android.net.Uri
import br.com.marinato.mesadesom.data.PadWithAsset
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File

/** Main-thread-owned engine. One music channel plus up to three overlay channels. */
@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
class AudioEngine(private val context: Context, private val onError: (String) -> Unit) {
    data class Playing(val positionMs: Long, val durationMs: Long, val paused: Boolean = false, val loading: Boolean = false, val volume: Float = 1f)
    private data class Session(val item: PadWithAsset, val player: ExoPlayer, var gain: Float = item.pad.volume)
    private val sessions = linkedMapOf<String, Session>()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val manager = context.getSystemService(AudioManager::class.java)
    private val _playing = MutableStateFlow<Map<String, Playing>>(emptyMap())
    val playing = _playing.asStateFlow()
    private val _master = MutableStateFlow(0.8f)
    val master = _master.asStateFlow()
    private val _output = MutableStateFlow("Saída do sistema")
    val output = _output.asStateFlow()
    private fun refreshOutput() {
        val devices = manager.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
        _output.value = when {
            devices.any { it.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP || it.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO } -> "Bluetooth disponível"
            devices.any { it.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES || it.type == AudioDeviceInfo.TYPE_WIRED_HEADSET || it.type == AudioDeviceInfo.TYPE_USB_DEVICE || it.type == AudioDeviceInfo.TYPE_USB_HEADSET } -> "Saída externa disponível"
            else -> "Saída do sistema"
        }
    }
    private val deviceCallback = object : AudioDeviceCallback() {
        override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>) { refreshOutput() }
        override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>) { refreshOutput() }
    }
    private var hasFocus = false
    private val focus = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
        .setAudioAttributes(PlatformAudioAttributes.Builder().setUsage(PlatformAudioAttributes.USAGE_MEDIA).setContentType(PlatformAudioAttributes.CONTENT_TYPE_MUSIC).build())
        .setOnAudioFocusChangeListener { change -> if (change < 0) scope.launch { stopAll() } }
        .build()
    private val noisy = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) { if (intent?.action == AudioManager.ACTION_AUDIO_BECOMING_NOISY) stopAll() }
    }
    init {
        refreshOutput()
        manager.registerAudioDeviceCallback(deviceCallback, Handler(Looper.getMainLooper()))
        ContextCompat.registerReceiver(context, noisy, IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY), ContextCompat.RECEIVER_NOT_EXPORTED)
        scope.launch {
            while (isActive) {
                if (sessions.isNotEmpty()) {
                    val progress = mutableMapOf<String, Playing>()
                    sessions.forEach { (id, session) ->
                        val pad = session.item.pad
                        val pos = session.player.currentPosition.coerceAtLeast(0)
                        val duration = pad.endMs - pad.startMs
                        session.player.volume = PlaybackRules.gain(pos, duration, session.gain, _master.value, pad.fadeInMs, pad.fadeOutMs)
                        progress[id] = Playing(pos.coerceAtMost(duration), duration, !session.player.playWhenReady, session.player.playbackState == Player.STATE_BUFFERING, session.gain)
                    }
                    _playing.value = progress
                }
                delay(50)
            }
        }
    }
    fun pauseOrResume(id: String) { sessions[id]?.player?.let { it.playWhenReady = !it.playWhenReady } }
    fun setChannelVolume(id: String, value: Float) { sessions[id]?.gain = value.coerceIn(0f, 1f) }
    fun setMaster(value: Float) { _master.value = value.coerceIn(0f, 1f) }
    fun toggle(item: PadWithAsset, file: File) {
        if (sessions.containsKey(item.pad.id)) stop(item.pad.id) else play(item, file)
    }
    fun play(item: PadWithAsset, file: File) {
        val pad = item.pad
        if (!file.isFile || !PlaybackRules.validClip(pad.startMs, pad.endMs, item.asset.durationMs)) {
            onError("Áudio indisponível ou trecho inválido"); return
        }
        if (!pad.overlay) sessions.values.filter { !it.item.pad.overlay }.map { it.item.pad.id }.forEach(::stop)
        stop(pad.id)
        if (sessions.size >= 4) { onError("Limite de quatro sons simultâneos"); return }
        if (!hasFocus) {
            hasFocus = manager.requestAudioFocus(focus) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
            if (!hasFocus) { onError("O Android não liberou a saída de áudio"); return }
        }
        val player = ExoPlayer.Builder(context).build()
        sessions[pad.id] = Session(item, player)
        try {
            val clip = MediaItem.ClippingConfiguration.Builder().setStartPositionMs(pad.startMs).setEndPositionMs(pad.endMs).build()
            player.setAudioAttributes(AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_MUSIC).build(), false)
            player.setMediaItem(MediaItem.Builder().setUri(Uri.fromFile(file)).setClippingConfiguration(clip).build())
            player.repeatMode = if (pad.loop) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
            player.volume = PlaybackRules.gain(0, pad.endMs-pad.startMs, pad.volume, _master.value, pad.fadeInMs, pad.fadeOutMs)
            player.addListener(object : Player.Listener {
                override fun onPlaybackStateChanged(state: Int) {
                    if (state == Player.STATE_ENDED) scope.launch { if (sessions[pad.id]?.player === player) stop(pad.id) }
                }
                override fun onPlayerError(error: PlaybackException) {
                    scope.launch { if (sessions[pad.id]?.player === player) { stop(pad.id); onError("Não foi possível reproduzir ${pad.name}") } }
                }
            })
            player.prepare()
            player.playWhenReady = true
            _playing.value = _playing.value + (pad.id to Playing(0, pad.endMs-pad.startMs, loading = true, volume = pad.volume))
        } catch (e: Exception) { stop(pad.id); onError("Falha ao iniciar o áudio") }
    }
    fun stop(id: String) {
        sessions.remove(id)?.player?.release()
        _playing.value = _playing.value - id
        if (sessions.isEmpty() && hasFocus) { manager.abandonAudioFocusRequest(focus); hasFocus = false }
    }
    fun stopAll() { sessions.keys.toList().forEach(::stop) }
    fun close() { stopAll(); manager.unregisterAudioDeviceCallback(deviceCallback); context.unregisterReceiver(noisy); scope.cancel() }
}
