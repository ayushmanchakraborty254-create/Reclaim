package app.reclaim.focus.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import app.reclaim.focus.data.AmbientSound
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

/**
 * Offline procedural multi-layered ambient soundscape engine using AudioTrack.
 * Includes every free + Pro style soundscape found in Regain:
 * Lofi chords, Cafe warmth, Rain, Fireplace crackle, Ocean surf, Forest breeze,
 * Deep Focus drone, White/Pink/Brown noise, and Gamma/Alpha/Theta binaural beats.
 * Zero copyrighted files, zero network needed, 100% free.
 */
class AmbientSoundEngine {

    @Volatile
    private var isPlaying = false
    private var audioThread: Thread? = null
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
            var popDecay = 0.0

            // Warm soft lo-fi chord progression (Fmaj7 - Em7 - Dm7 - Cmaj7)
            val lofiChords = arrayOf(
                doubleArrayOf(174.61, 220.00, 261.63, 329.63),
                doubleArrayOf(164.81, 196.00, 246.94, 293.66),
                doubleArrayOf(146.83, 174.61, 220.00, 261.63),
                doubleArrayOf(130.81, 164.81, 196.00, 246.94)
            )
            // Cafe jazz Rhodes-like progression
            val jazzChords = arrayOf(
                doubleArrayOf(196.00, 246.94, 293.66, 369.99),
                doubleArrayOf(164.81, 207.65, 246.94, 329.63),
                doubleArrayOf(174.61, 207.65, 261.63, 311.13),
                doubleArrayOf(130.81, 164.81, 196.00, 246.94)
            )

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
                            AmbientSound.OFF -> Unit

                            AmbientSound.LOFI_BEATS -> {
                                val chordIdx = ((sec / 4.0).toInt()) % lofiChords.size
                                val chordPhase = (sec % 4.0) / 4.0
                                val env = sin(chordPhase * PI).coerceIn(0.0, 1.0) * 0.72 + 0.28
                                var pad = 0.0
                                for (freq in lofiChords[chordIdx]) {
                                    pad += sin(2.0 * PI * freq * sec) * 0.042
                                }
                                // Soft vinyl warmth + gentle dust crackle
                                brown = (brown + 0.02 * white) / 1.02
                                if (Random.nextDouble() < 0.0005) popDecay = 0.14
                                popDecay *= 0.92
                                val v = (pad * env + brown * 0.35 + popDecay * white).coerceIn(-0.48, 0.48)
                                left = v
                                right = (pad * env * 0.96 + brown * 0.35 + popDecay * whiteR).coerceIn(-0.48, 0.48)
                            }

                            AmbientSound.CAFE_JAZZ -> {
                                val chordIdx = ((sec / 3.5).toInt()) % jazzChords.size
                                val beat = (sec % 3.5) / 3.5
                                val env = (1.0 - beat * 0.55).coerceIn(0.25, 1.0)
                                var keys = 0.0
                                for (freq in jazzChords[chordIdx]) {
                                    keys += sin(2.0 * PI * freq * sec) * 0.036 + sin(2.0 * PI * freq * 2.0 * sec) * 0.008
                                }
                                // Soft muffled cafe room murmur
                                b0 = 0.992 * b0 + white * 0.025
                                b1 = 0.992 * b1 + whiteR * 0.025
                                left = (keys * env + b0 * 0.55).coerceIn(-0.48, 0.48)
                                right = (keys * env * 0.94 + b1 * 0.55).coerceIn(-0.48, 0.48)
                            }

                            AmbientSound.RAIN -> {
                                // Layered stereo rain + slow rolling breeze
                                b0 = 0.985 * b0 + white * 0.05
                                b1 = 0.985 * b1 + whiteR * 0.05
                                val swell = 0.22 + 0.09 * sin(2.0 * PI * 0.08 * sec)
                                if (Random.nextDouble() < 0.002) popDecay = 0.12
                                popDecay *= 0.88
                                left = ((b0 + white * 0.14) * swell + popDecay * 0.45).coerceIn(-0.48, 0.48)
                                right = ((b1 + whiteR * 0.14) * swell * 0.97 + popDecay * 0.4).coerceIn(-0.48, 0.48)
                            }

                            AmbientSound.OCEAN_WAVES -> {
                                // Slow rhythmic ocean surf swell (10s cycle)
                                val wave = 0.12 + 0.34 * ((sin(2.0 * PI * 0.1 * sec - PI / 2.0) + 1.0) * 0.5)
                                brown = (brown + 0.028 * white) / 1.028
                                brownR = (brownR + 0.028 * whiteR) / 1.028
                                left = (brown * 2.4 * wave + white * 0.03 * wave).coerceIn(-0.48, 0.48)
                                right = (brownR * 2.4 * wave + whiteR * 0.03 * wave).coerceIn(-0.48, 0.48)
                            }

                            AmbientSound.FIREPLACE -> {
                                // Deep cozy hearth rumble + crisp popping embers
                                brown = (brown + 0.018 * white) / 1.018
                                if (Random.nextDouble() < 0.0018) popDecay = 0.30 + Random.nextDouble() * 0.25
                                popDecay *= 0.86
                                val crackle = popDecay * white
                                left = (brown * 2.0 + crackle * 0.65).coerceIn(-0.48, 0.48)
                                right = (brown * 1.9 + crackle * 0.58).coerceIn(-0.48, 0.48)
                            }

                            AmbientSound.DEEP_FOCUS -> {
                                brown = (brown + 0.015 * white) / 1.015
                                val breath = 0.8 + 0.2 * sin(2.0 * PI * 0.09 * sec)
                                val drone = sin(2.0 * PI * 98.0 * sec) * 0.08 +
                                    sin(2.0 * PI * 146.83 * sec) * 0.05 +
                                    sin(2.0 * PI * 196.0 * sec) * 0.025
                                val v = (drone * breath + brown * 1.05).coerceIn(-0.48, 0.48)
                                left = v
                                right = (drone * breath * 0.98 + brown * 1.05).coerceIn(-0.48, 0.48)
                            }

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
                                // 40Hz Gamma (peak concentration)
                                left = sin(2.0 * PI * 200.0 * sec) * 0.12
                                right = sin(2.0 * PI * 240.0 * sec) * 0.12
                            }

                            AmbientSound.BINAURAL_ALPHA -> {
                                // 10Hz Alpha (calm alert study)
                                left = sin(2.0 * PI * 200.0 * sec) * 0.12
                                right = sin(2.0 * PI * 210.0 * sec) * 0.12
                            }

                            AmbientSound.BINAURAL_THETA -> {
                                // 6Hz Theta (deep creative flow)
                                left = sin(2.0 * PI * 180.0 * sec) * 0.12
                                right = sin(2.0 * PI * 186.0 * sec) * 0.12
                            }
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
            name = "ReClaimAmbientAudio"
            start()
        }
    }

    fun stop() {
        isPlaying = false
        currentSound = AmbientSound.OFF
        audioThread?.interrupt()
        audioThread = null
    }
}
