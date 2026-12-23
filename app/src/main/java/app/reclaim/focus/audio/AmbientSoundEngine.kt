package app.reclaim.focus.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.MediaPlayer
import app.reclaim.focus.R
import app.reclaim.focus.data.AmbientSound
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

/**
 * Dual-engine ambient audio player:
 * - MediaPlayer (looping stereo WAV assets in res/raw/) for rich curated music & nature ambience
 * - Real-time AudioTrack for precision White/Pink/Brown noise & Gamma/Alpha/Theta binaural beats
 * Zero copyrighted assets, zero network needed, 100% free & offline.
 */
class AmbientSoundEngine(private val context: Context) {

    @Volatile
    private var isPlaying = false
    private var audioThread: Thread? = null
    private var mediaPlayer: MediaPlayer? = null
    private var currentSound: AmbientSound = AmbientSound.OFF

    fun play(sound: AmbientSound) {
        if (sound == AmbientSound.OFF) {
            stop()
            return
        }
        if (isPlaying && currentSound == sound) return
        stop()
        currentSound = sound
        isPlaying = true

        val rawResId = when (sound) {
            AmbientSound.LOFI_BEATS -> R.raw.music_lofi_beats
            AmbientSound.CAFE_JAZZ -> R.raw.music_cafe_jazz
            AmbientSound.DEEP_FOCUS -> R.raw.music_deep_focus
            AmbientSound.RAIN -> R.raw.music_rain_ambience
            AmbientSound.OCEAN_WAVES -> R.raw.music_ocean_waves
            AmbientSound.FIREPLACE -> R.raw.music_fireplace
            else -> null
        }

        if (rawResId != null) {
            runCatching {
                mediaPlayer = MediaPlayer.create(context, rawResId)?.apply {
                    isLooping = true
                    setVolume(0.85f, 0.85f)
                    start()
                }
            }
            return
        }

        // Real-time procedural engine for precision noise & binaural beats
        audioThread = Thread {
            val sampleRate = 22050
            val channelConfig = AudioFormat.CHANNEL_OUT_STEREO
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                channelConfig,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(4096)

            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(channelConfig)
                        .build()
                )
                .setBufferSizeInBytes(minBuf * 2)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()

            val frames = 1024
            val buffer = ShortArray(frames * 2)
            var brown = 0.0
            var brownR = 0.0
            var b0 = 0.0; var b1 = 0.0; var b2 = 0.0
            var t = 0L

            runCatching {
                track.play()
                while (isPlaying) {
                    for (i in 0 until frames) {
                        val sec = t.toDouble() / sampleRate.toDouble()
                        val white = Random.nextDouble(-1.0, 1.0)
                        val whiteR = Random.nextDouble(-1.0, 1.0)
                        var left = 0.0
                        var right = 0.0

                        when (sound) {
                            AmbientSound.WHITE_NOISE -> {
                                left = white * 0.14
                                right = whiteR * 0.14
                            }
                            AmbientSound.PINK_NOISE -> {
                                b0 = 0.997 * b0 + white * 0.029
                                b1 = 0.985 * b1 + white * 0.032
                                b2 = 0.950 * b2 + white * 0.048
                                val v = ((b0 + b1 + b2 + white * 0.015) * 0.62).coerceIn(-0.48, 0.48)
                                left = v; right = v
                            }
                            AmbientSound.BROWN_NOISE -> {
                                brown = (brown + 0.02 * white) / 1.02
                                brownR = (brownR + 0.02 * whiteR) / 1.02
                                left = (brown * 2.25).coerceIn(-0.48, 0.48)
                                right = (brownR * 2.25).coerceIn(-0.48, 0.48)
                            }
                            AmbientSound.BINAURAL_GAMMA -> {
                                left = sin(2.0 * PI * 200.0 * sec) * 0.12
                                right = sin(2.0 * PI * 240.0 * sec) * 0.12
                            }
                            AmbientSound.BINAURAL_ALPHA -> {
                                left = sin(2.0 * PI * 200.0 * sec) * 0.12
                                right = sin(2.0 * PI * 210.0 * sec) * 0.12
                            }
                            AmbientSound.BINAURAL_THETA -> {
                                left = sin(2.0 * PI * 180.0 * sec) * 0.12
                                right = sin(2.0 * PI * 186.0 * sec) * 0.12
                            }
                            else -> Unit
                        }

                        buffer[i * 2] = (left * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
                        buffer[i * 2 + 1] = (right * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
                        t++
                    }
                    track.write(buffer, 0, buffer.size)
                }
                track.stop()
                track.release()
            }
        }.apply {
            isDaemon = true
            name = "ReClaimNoiseAudio"
            start()
        }
    }

    fun stop() {
        isPlaying = false
        currentSound = AmbientSound.OFF
        audioThread?.interrupt()
        audioThread = null
        runCatching {
            mediaPlayer?.stop()
            mediaPlayer?.release()
        }
        mediaPlayer = null
    }
}
