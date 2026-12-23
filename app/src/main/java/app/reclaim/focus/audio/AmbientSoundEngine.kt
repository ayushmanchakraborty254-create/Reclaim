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

/**
 * Dual-engine ambient audio player (ZERO harsh white-noise / "falling sand"):
 * - MediaPlayer looping lush reverberant stereo WAV loops in res/raw/
 * - Pure smooth sine-wave AudioTrack for Binaural 40Hz/10Hz/6Hz focus beats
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
            AmbientSound.DEEP_FOCUS -> R.raw.music_deep_focus
            AmbientSound.CAFE_JAZZ -> R.raw.music_cafe_jazz
            AmbientSound.MIDNIGHT_PIANO -> R.raw.music_midnight_piano
            AmbientSound.ZEN_BOWLS -> R.raw.music_zen_bowls
            AmbientSound.AMBIENT_PAD -> R.raw.music_ambient_pad
            AmbientSound.CALM_GUITAR -> R.raw.music_calm_guitar
            AmbientSound.SOFT_BREEZE -> R.raw.music_soft_breeze
            else -> null
        }

        if (rawResId != null) {
            runCatching {
                mediaPlayer = MediaPlayer.create(context, rawResId)?.apply {
                    isLooping = true
                    setVolume(0.90f, 0.90f)
                    start()
                }
            }
            return
        }

        // Pure sine-tone binaural focus generator (zero hiss!)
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
            var t = 0L
            val (freqL, freqR) = when (sound) {
                AmbientSound.BINAURAL_GAMMA -> 200.0 to 240.0
                AmbientSound.BINAURAL_ALPHA -> 200.0 to 210.0
                AmbientSound.BINAURAL_THETA -> 180.0 to 186.0
                else -> 200.0 to 200.0
            }

            runCatching {
                track.play()
                while (isPlaying) {
                    for (i in 0 until frames) {
                        val sec = t.toDouble() / sampleRate.toDouble()
                        val left = sin(2.0 * PI * freqL * sec) * 0.14
                        val right = sin(2.0 * PI * freqR * sec) * 0.14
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
            name = "ReClaimBinauralAudio"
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
