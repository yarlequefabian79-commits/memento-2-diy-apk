package com.example.alarm

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.media.MediaPlayer
import android.media.Ringtone
import android.media.RingtoneManager
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.util.Log
import com.example.R
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.atomic.AtomicBoolean

data class SoundPlaybackResult(
    val started: Boolean,
    val streamVolume: Int,
    val maxStreamVolume: Int,
    val warningMessage: String? = null
)

/**
 * Plays Memento alarm and notification tones reliably across Android devices and emulators.
 *
 * All in-app previews play through USAGE_MEDIA so they are audible even when the phone is on
 * Vibrate/DND or alarm volume is muted (and inside browser/emulator previews where only media
 * audio is routed). Real background alarms continue to use USAGE_ALARM.
 *
 * Uses a multi-layer fallback for bundled res/raw WAV files:
 *   1. MediaPlayer with AssetFileDescriptor
 *   2. MediaPlayer.setDataSource(context, uri)
 *   3. Direct PCM AudioTrack streaming (works even if MediaPlayer codecs fail)
 *   4. RingtoneManager fallback for external/system URIs
 */
object MementoSoundPlayer {

    private const val TAG = "MementoSoundPlayer"

    private var activePlayer: MediaPlayer? = null
    private var activeRingtone: Ringtone? = null
    private var activeAudioTrack: AudioTrack? = null
    private var activeTrackStopFlag: AtomicBoolean? = null
    private val mainHandler = Handler(Looper.getMainLooper())
    private var autoStopRunnable: Runnable? = null

    fun resolveRawResId(context: Context, uriString: String?): Int? {
        if (uriString.isNullOrBlank()) return null
        val pkg = context.packageName
        val prefix = "android.resource://$pkg/"
        if (!uriString.startsWith(prefix)) return null
        val tail = uriString.removePrefix(prefix)
        tail.toIntOrNull()?.let { return it }
        val resName = tail.removePrefix("raw/").substringBefore('.')
        val id = context.resources.getIdentifier(resName, "raw", pkg)
        return id.takeIf { it != 0 }
    }

    fun getStreamVolume(context: Context, streamType: Int): Pair<Int, Int> {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            ?: return 1 to 1
        val current = runCatching { audioManager.getStreamVolume(streamType) }.getOrDefault(1)
        val max = runCatching { audioManager.getStreamMaxVolume(streamType) }.getOrDefault(1)
        return current to max
    }

    fun getStreamVolume(context: Context, isAlarm: Boolean): Pair<Int, Int> =
        getStreamVolume(
            context,
            if (isAlarm) AudioManager.STREAM_ALARM else AudioManager.STREAM_NOTIFICATION
        )

    fun playAlarm(
        context: Context,
        soundUriString: String?,
        looping: Boolean = false,
        maxDurationMs: Long? = null,
        isPreview: Boolean = false
    ): SoundPlaybackResult {
        val appContext = context.applicationContext
        val effectiveUri = soundUriString?.takeIf { it.isNotBlank() }
            ?: AlarmScheduler.defaultMementoAlarmUriString(appContext)
        return playInternal(
            context = appContext,
            uriString = effectiveUri,
            isAlarm = true,
            looping = looping,
            maxDurationMs = maxDurationMs,
            isPreview = isPreview
        )
    }

    fun playNotification(
        context: Context,
        soundUriString: String? = null
    ): SoundPlaybackResult {
        val appContext = context.applicationContext
        // Default to the user's bundled Campana Zen WAV so notification tests are always audible
        val effectiveUri = soundUriString?.takeIf { it.isNotBlank() }
            ?: "android.resource://${appContext.packageName}/${R.raw.alarm_campana_zen}"
        return playInternal(
            context = appContext,
            uriString = effectiveUri,
            isAlarm = false,
            looping = false,
            maxDurationMs = 7_000L,
            isPreview = true
        )
    }

    fun stop() {
        autoStopRunnable?.let { mainHandler.removeCallbacks(it) }
        autoStopRunnable = null

        activeTrackStopFlag?.set(true)
        activeTrackStopFlag = null
        val track = activeAudioTrack
        activeAudioTrack = null
        if (track != null) {
            runCatching { track.pause() }
            runCatching { track.flush() }
            runCatching { track.stop() }
            runCatching { track.release() }
        }

        val player = activePlayer
        activePlayer = null
        if (player != null) {
            runCatching { if (player.isPlaying) player.stop() }
            runCatching { player.reset() }
            runCatching { player.release() }
        }

        val ringtone = activeRingtone
        activeRingtone = null
        if (ringtone != null) {
            runCatching { ringtone.stop() }
        }
    }

    private fun playInternal(
        context: Context,
        uriString: String,
        isAlarm: Boolean,
        looping: Boolean,
        maxDurationMs: Long?,
        isPreview: Boolean = false
    ): SoundPlaybackResult {
        stop()

        val (streamVolume, maxVolume) = getStreamVolume(context, isAlarm = isAlarm)
        val (mediaVolume, _) = getStreamVolume(context, AudioManager.STREAM_MUSIC)

        // Always route in-app previews over USAGE_MEDIA so they play audibly on both real phones
        // (even in silent/vibrate/DND) and emulators where only media audio reaches the speaker.
        val useMediaStream = isPreview
        val usage = when {
            useMediaStream -> AudioAttributes.USAGE_MEDIA
            isAlarm -> AudioAttributes.USAGE_ALARM
            else -> AudioAttributes.USAGE_NOTIFICATION
        }
        val attributes = AudioAttributes.Builder()
            .setUsage(usage)
            .setContentType(
                if (useMediaStream) AudioAttributes.CONTENT_TYPE_MUSIC
                else AudioAttributes.CONTENT_TYPE_SONIFICATION
            )
            .build()

        var started = startWithMediaPlayer(
            context = context,
            uriString = uriString,
            attributes = attributes,
            looping = looping,
            preferRawFd = true
        )

        if (!started) {
            started = startWithMediaPlayer(
                context = context,
                uriString = uriString,
                attributes = attributes,
                looping = looping,
                preferRawFd = false
            )
        }

        if (!started) {
            val rawResId = resolveRawResId(context, uriString)
            if (rawResId != null) {
                started = startRawWavWithAudioTrack(
                    context = context,
                    rawResId = rawResId,
                    attributes = attributes,
                    looping = looping
                )
            }
        }

        if (!started) {
            started = startWithRingtone(
                context = context,
                uriString = uriString,
                attributes = attributes
            )
        }

        // If external URI failed completely, fall back to bundled raw Memento tone
        if (!started) {
            val fallbackResId = if (isAlarm) R.raw.alarm_pulso_memento else R.raw.alarm_campana_zen
            val fallbackUri = "android.resource://${context.packageName}/$fallbackResId"
            started = startWithMediaPlayer(
                context = context,
                uriString = fallbackUri,
                attributes = attributes,
                looping = looping,
                preferRawFd = true
            ) || startRawWavWithAudioTrack(
                context = context,
                rawResId = fallbackResId,
                attributes = attributes,
                looping = looping
            )
        }

        if (started && maxDurationMs != null && maxDurationMs > 0L) {
            val runnable = Runnable { stop() }
            autoStopRunnable = runnable
            mainHandler.postDelayed(runnable, maxDurationMs)
        }

        val warningMessage = when {
            !started -> "No se pudo reproducir el tono en este dispositivo."
            useMediaStream && mediaVolume == 0 ->
                "El volumen multimedia de tu teléfono está en 0. Súbelo para escuchar la vista previa."
            useMediaStream && isAlarm && streamVolume == 0 ->
                "Sonando en vista previa. Sube también el volumen de alarmas para que suene real."
            !useMediaStream && streamVolume == 0 && isAlarm ->
                "El volumen de alarmas de tu teléfono está en 0. Súbelo para escucharlo."
            !useMediaStream && streamVolume == 0 && !isAlarm ->
                "El volumen de notificaciones de tu teléfono está en 0 o en silencio."
            else -> null
        }

        return SoundPlaybackResult(
            started = started,
            streamVolume = if (useMediaStream) mediaVolume else streamVolume,
            maxStreamVolume = if (useMediaStream) maxOf(mediaVolume, maxVolume) else maxVolume,
            warningMessage = warningMessage
        )
    }

    private fun startWithMediaPlayer(
        context: Context,
        uriString: String,
        attributes: AudioAttributes,
        looping: Boolean,
        preferRawFd: Boolean
    ): Boolean {
        val rawResId = resolveRawResId(context, uriString)
        val player = MediaPlayer()
        return runCatching {
            player.setAudioAttributes(attributes)
            if (preferRawFd && rawResId != null) {
                val afd = context.resources.openRawResourceFd(rawResId)
                    ?: error("Missing raw resource $rawResId")
                afd.use {
                    player.setDataSource(it.fileDescriptor, it.startOffset, it.length)
                }
            } else {
                player.setDataSource(context, Uri.parse(uriString))
            }
            player.isLooping = looping
            player.setVolume(1f, 1f)
            player.setOnCompletionListener { mp ->
                if (!looping) {
                    runCatching { mp.release() }
                    if (activePlayer === mp) activePlayer = null
                }
            }
            player.setOnErrorListener { mp, what, extra ->
                Log.w(TAG, "MediaPlayer error what=$what extra=$extra uri=$uriString")
                runCatching { mp.release() }
                if (activePlayer === mp) activePlayer = null
                true
            }
            player.prepare()
            player.start()
            activePlayer = player
            true
        }.getOrElse { err ->
            Log.w(TAG, "MediaPlayer start failed preferRawFd=$preferRawFd uri=$uriString", err)
            runCatching { player.release() }
            false
        }
    }

    private fun startRawWavWithAudioTrack(
        context: Context,
        rawResId: Int,
        attributes: AudioAttributes,
        looping: Boolean
    ): Boolean {
        return runCatching {
            val wavBytes = context.resources.openRawResource(rawResId).use { it.readBytes() }
            val parsed = parsePcmWav(wavBytes) ?: return false
            val channelMask = if (parsed.channels >= 2) {
                AudioFormat.CHANNEL_OUT_STEREO
            } else {
                AudioFormat.CHANNEL_OUT_MONO
            }
            val encoding = AudioFormat.ENCODING_PCM_16BIT
            val minBuffer = AudioTrack.getMinBufferSize(parsed.sampleRate, channelMask, encoding)
                .coerceAtLeast(4096)
            val format = AudioFormat.Builder()
                .setEncoding(encoding)
                .setSampleRate(parsed.sampleRate)
                .setChannelMask(channelMask)
                .build()
            val track = AudioTrack.Builder()
                .setAudioAttributes(attributes)
                .setAudioFormat(format)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .setBufferSizeInBytes(minBuffer)
                .build()
            track.setVolume(1f)
            val stopFlag = AtomicBoolean(false)
            activeAudioTrack = track
            activeTrackStopFlag = stopFlag
            track.play()

            Thread({
                try {
                    val data = parsed.pcmData
                    val chunkSize = 4096
                    do {
                        var offset = 0
                        while (offset < data.size && !stopFlag.get()) {
                            val toWrite = minOf(chunkSize, data.size - offset)
                            val written = track.write(data, offset, toWrite)
                            if (written <= 0) break
                            offset += written
                        }
                    } while (looping && !stopFlag.get())
                } catch (e: Exception) {
                    Log.w(TAG, "AudioTrack streaming error", e)
                } finally {
                    if (!stopFlag.get()) {
                        runCatching { track.stop() }
                        runCatching { track.release() }
                        if (activeAudioTrack === track) {
                            activeAudioTrack = null
                            activeTrackStopFlag = null
                        }
                    }
                }
            }, "memento-audio-track").apply {
                isDaemon = true
                start()
            }
            true
        }.getOrElse { err ->
            Log.w(TAG, "AudioTrack fallback failed resId=$rawResId", err)
            false
        }
    }

    private data class ParsedWav(
        val sampleRate: Int,
        val channels: Int,
        val pcmData: ByteArray
    )

    private fun parsePcmWav(bytes: ByteArray): ParsedWav? {
        if (bytes.size < 44) return null
        val buf = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        val riff = String(bytes, 0, 4, Charsets.US_ASCII)
        val wave = String(bytes, 8, 4, Charsets.US_ASCII)
        if (riff != "RIFF" || wave != "WAVE") return null

        var pos = 12
        var sampleRate = 22050
        var channels = 1
        var bitsPerSample = 16
        var pcmData: ByteArray? = null

        while (pos + 8 <= bytes.size) {
            val chunkId = String(bytes, pos, 4, Charsets.US_ASCII)
            val chunkSize = buf.getInt(pos + 4)
            val dataStart = pos + 8
            if (chunkSize < 0 || dataStart + chunkSize > bytes.size) break
            when (chunkId) {
                "fmt " -> if (chunkSize >= 16) {
                    val audioFormat = buf.getShort(dataStart).toInt() and 0xFFFF
                    if (audioFormat != 1) return null // PCM only
                    channels = buf.getShort(dataStart + 2).toInt() and 0xFFFF
                    sampleRate = buf.getInt(dataStart + 4)
                    bitsPerSample = buf.getShort(dataStart + 14).toInt() and 0xFFFF
                }
                "data" -> {
                    pcmData = bytes.copyOfRange(dataStart, dataStart + chunkSize)
                }
            }
            pos = dataStart + chunkSize + (chunkSize and 1)
        }
        val finalPcm = pcmData ?: return null
        if (bitsPerSample != 16 || sampleRate <= 0 || channels <= 0) return null
        return ParsedWav(sampleRate = sampleRate, channels = channels, pcmData = finalPcm)
    }

    private fun startWithRingtone(
        context: Context,
        uriString: String,
        attributes: AudioAttributes
    ): Boolean {
        return runCatching {
            val uri = Uri.parse(uriString)
            val ringtone = RingtoneManager.getRingtone(context, uri) ?: return false
            ringtone.audioAttributes = attributes
            ringtone.play()
            activeRingtone = ringtone
            true
        }.getOrDefault(false)
    }
}
