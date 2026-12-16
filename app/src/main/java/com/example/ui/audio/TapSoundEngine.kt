package com.example.ui.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.os.Bundle
import android.speech.tts.TextToSpeech
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.Locale
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

val LocalTapSoundEngine = staticCompositionLocalOf<TapSoundEngine?> { null }

/**
 * Ultra-low-latency polyphonic audio synthesizer for GOAT:
 * - Tap-Tap Shield clinks, 200-tap coin chime + energetic TTS milestone voice
 * - Fortune Bet Wheel spin start, live slice-peg ticks, win fanfare, and bust/loss cues
 * - Task & Daily Check-In claim reward cascade chime
 */
class TapSoundEngine(context: Context) {

    private val appContext = context.applicationContext
    private var soundPool: SoundPool? = null
    private var textToSpeech: TextToSpeech? = null

    private var shieldTapSoundId: Int = 0
    private var coinMintSoundId: Int = 0
    private var wheelTickSoundId: Int = 0
    private var gameStartSoundId: Int = 0
    private var gameWinSoundId: Int = 0
    private var gameLossSoundId: Int = 0
    private var taskClaimSoundId: Int = 0

    private val voicePhraseCounter = AtomicInteger(0)

    @Volatile
    private var isTapLoaded: Boolean = false

    @Volatile
    private var isCoinLoaded: Boolean = false

    @Volatile
    private var isWheelTickLoaded: Boolean = false

    @Volatile
    private var isGameStartLoaded: Boolean = false

    @Volatile
    private var isGameWinLoaded: Boolean = false

    @Volatile
    private var isGameLossLoaded: Boolean = false

    @Volatile
    private var isTaskClaimLoaded: Boolean = false

    @Volatile
    private var isTtsReady: Boolean = false

    @Volatile
    private var isReleased: Boolean = false

    init {
        runCatching {
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()

            val pool = SoundPool.Builder()
                .setMaxStreams(10)
                .setAudioAttributes(attrs)
                .build()

            pool.setOnLoadCompleteListener { _, sampleId, status ->
                if (status == 0) {
                    when (sampleId) {
                        shieldTapSoundId -> isTapLoaded = true
                        coinMintSoundId -> isCoinLoaded = true
                        wheelTickSoundId -> isWheelTickLoaded = true
                        gameStartSoundId -> isGameStartLoaded = true
                        gameWinSoundId -> isGameWinLoaded = true
                        gameLossSoundId -> isGameLossLoaded = true
                        taskClaimSoundId -> isTaskClaimLoaded = true
                    }
                }
            }

            val tapFile = ensureWavFile(
                name = "goat_sfx_shield_tap_v1.wav",
                pcmBuilder = ::synthesizeShieldTapPcm,
            )
            val coinFile = ensureWavFile(
                name = "goat_sfx_coin_mint_v1.wav",
                pcmBuilder = ::synthesizeCoinMintPcm,
            )
            val wheelTickFile = ensureWavFile(
                name = "goat_sfx_wheel_tick_v1.wav",
                pcmBuilder = ::synthesizeWheelTickPcm,
            )
            val gameStartFile = ensureWavFile(
                name = "goat_sfx_game_start_v1.wav",
                pcmBuilder = ::synthesizeGameStartPcm,
            )
            val gameWinFile = ensureWavFile(
                name = "goat_sfx_game_win_v1.wav",
                pcmBuilder = ::synthesizeGameWinPcm,
            )
            val gameLossFile = ensureWavFile(
                name = "goat_sfx_game_loss_v1.wav",
                pcmBuilder = ::synthesizeGameLossPcm,
            )
            val taskClaimFile = ensureWavFile(
                name = "goat_sfx_task_claim_v1.wav",
                pcmBuilder = ::synthesizeTaskClaimPcm,
            )

            shieldTapSoundId = pool.load(tapFile.absolutePath, 1)
            coinMintSoundId = pool.load(coinFile.absolutePath, 1)
            wheelTickSoundId = pool.load(wheelTickFile.absolutePath, 1)
            gameStartSoundId = pool.load(gameStartFile.absolutePath, 1)
            gameWinSoundId = pool.load(gameWinFile.absolutePath, 1)
            gameLossSoundId = pool.load(gameLossFile.absolutePath, 1)
            taskClaimSoundId = pool.load(taskClaimFile.absolutePath, 1)
            soundPool = pool
        }

        runCatching {
            var ttsInstance: TextToSpeech? = null
            ttsInstance = TextToSpeech(appContext) { status ->
                if (status == TextToSpeech.SUCCESS && !isReleased) {
                    runCatching {
                        val tts = ttsInstance ?: return@runCatching
                        val langResult = tts.setLanguage(Locale.US)
                        if (
                            langResult != TextToSpeech.LANG_MISSING_DATA &&
                            langResult != TextToSpeech.LANG_NOT_SUPPORTED
                        ) {
                            tts.setAudioAttributes(
                                AudioAttributes.Builder()
                                    .setUsage(AudioAttributes.USAGE_GAME)
                                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                                    .build()
                            )
                            val preferredVoice = tts.voices
                                ?.firstOrNull { voice ->
                                    !voice.isNetworkConnectionRequired &&
                                        voice.locale?.language.equals("en", ignoreCase = true)
                                }
                            if (preferredVoice != null) {
                                tts.voice = preferredVoice
                            }
                            tts.setSpeechRate(1.14f)
                            tts.setPitch(1.06f)
                            isTtsReady = true
                        }
                    }
                }
            }
            textToSpeech = ttsInstance
        }
    }

    /**
     * Plays a crisp golden-shield tap clink. Slightly climbs in musical pitch as the
     * 200-tap ring fills toward minting a GOAT Coin.
     */
    fun playShieldTap(progressFraction: Float = 0f) {
        if (isReleased) return
        val pool = soundPool ?: return
        if (!isTapLoaded || shieldTapSoundId == 0) return
        val clamped = progressFraction.coerceIn(0f, 1f)
        val rate = (0.95f + clamped * 0.22f).coerceIn(0.92f, 1.22f)
        runCatching {
            pool.play(shieldTapSoundId, 0.82f, 0.82f, 1, 0, rate)
        }
    }

    /**
     * Plays a bright 2-note golden chime and speaks an energetic voice line
     * ("Hit me hard!", "Harder!", etc.) when completing 200 taps and minting GOAT Coins.
     */
    fun playCoinMint() {
        if (isReleased) return
        val pool = soundPool
        if (pool != null && isCoinLoaded && coinMintSoundId != 0) {
            runCatching {
                pool.play(coinMintSoundId, 0.92f, 0.92f, 2, 0, 1.0f)
            }
        }
        speakMilestoneVoice()
    }

    /**
     * Plays a crisp fortune-wheel peg click whenever a wedge crosses the top pointer.
     * Pitch subtly rises when spinning fast and deepens during final slow suspense ticks.
     */
    fun playWheelTick(speedFraction: Float = 0.5f) {
        if (isReleased) return
        val pool = soundPool ?: return
        if (!isWheelTickLoaded || wheelTickSoundId == 0) return
        val clamped = speedFraction.coerceIn(0f, 1f)
        val rate = (0.88f + clamped * 0.30f).coerceIn(0.85f, 1.25f)
        val volume = (0.58f + (1f - clamped) * 0.26f).coerceIn(0.55f, 0.86f)
        runCatching {
            pool.play(wheelTickSoundId, volume, volume, 1, 0, rate)
        }
    }

    /**
     * Plays an energetic launch chime when starting a Fortune Bet Wheel spin.
     */
    fun playGameStart() {
        if (isReleased) return
        val pool = soundPool ?: return
        if (!isGameStartLoaded || gameStartSoundId == 0) return
        runCatching {
            pool.play(gameStartSoundId, 0.88f, 0.88f, 2, 0, 1.0f)
        }
    }

    /**
     * Plays a bright celebratory ascending fanfare when winning coins in a game.
     */
    fun playGameWin(isBigWin: Boolean = false) {
        if (isReleased) return
        val pool = soundPool ?: return
        if (!isGameWinLoaded || gameWinSoundId == 0) return
        val rate = if (isBigWin) 1.08f else 1.0f
        runCatching {
            pool.play(gameWinSoundId, 0.96f, 0.96f, 3, 0, rate)
        }
    }

    /**
     * Plays a descending bust sound when losing a bet (or a softer cue on 0.5x partial return).
     */
    fun playGameLoss(isPartial: Boolean = false) {
        if (isReleased) return
        val pool = soundPool ?: return
        if (!isGameLossLoaded || gameLossSoundId == 0) return
        val rate = if (isPartial) 1.18f else 0.96f
        val vol = if (isPartial) 0.72f else 0.90f
        runCatching {
            pool.play(gameLossSoundId, vol, vol, 2, 0, rate)
        }
    }

    /**
     * Plays a sparkling reward-cascade chime whenever a Daily Task or Daily Check-In is claimed.
     */
    fun playTaskClaimed() {
        if (isReleased) return
        val pool = soundPool ?: return
        if (!isTaskClaimLoaded || taskClaimSoundId == 0) return
        runCatching {
            pool.play(taskClaimSoundId, 0.94f, 0.94f, 3, 0, 1.0f)
        }
    }

    private fun speakMilestoneVoice() {
        if (isReleased || !isTtsReady) return
        val tts = textToSpeech ?: return
        val index = voicePhraseCounter.getAndIncrement()
        val phrase = MILESTONE_VOICE_PHRASES[index % MILESTONE_VOICE_PHRASES.size]
        val params = Bundle().apply {
            putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, 1.0f)
        }
        runCatching {
            tts.speak(phrase, TextToSpeech.QUEUE_FLUSH, params, "goat_tap_voice_$index")
        }
    }

    fun release() {
        isReleased = true
        isTapLoaded = false
        isCoinLoaded = false
        isWheelTickLoaded = false
        isGameStartLoaded = false
        isGameWinLoaded = false
        isGameLossLoaded = false
        isTaskClaimLoaded = false
        isTtsReady = false
        runCatching { soundPool?.release() }
        soundPool = null
        runCatching {
            textToSpeech?.stop()
            textToSpeech?.shutdown()
        }
        textToSpeech = null
    }

    private fun ensureWavFile(name: String, pcmBuilder: () -> ShortArray): File {
        val file = File(appContext.cacheDir, name)
        if (!file.exists() || file.length() < 44L) {
            val wavBytes = encodePcm16MonoWav(pcmBuilder(), SAMPLE_RATE)
            file.writeBytes(wavBytes)
        }
        return file
    }

    companion object {
        private const val SAMPLE_RATE = 44_100
        internal val MILESTONE_VOICE_PHRASES = listOf(
            "Hit me hard!",
            "Harder! Hit me harder!",
            "Yes! Hit me hard!",
            "Harder! Keep going!",
            "Hit me harder!",
        )

        internal fun synthesizeShieldTapPcm(): ShortArray {
            val durationSec = 0.080
            val totalSamples = (SAMPLE_RATE * durationSec).toInt()
            val samples = DoubleArray(totalSamples)
            var peak = 0.0001

            for (i in 0 until totalSamples) {
                val t = i.toDouble() / SAMPLE_RATE
                val attack = min(1.0, t / 0.0022)
                val fadeOut = if (i > totalSamples - 120) {
                    (totalSamples - i).toDouble() / 120.0
                } else {
                    1.0
                }

                // Crisp percussive strike transient (downward chirp 1450 Hz -> 640 Hz)
                val strikeEnv = exp(-t * 165.0)
                val strikePhase = 2.0 * PI * (1450.0 * t - 40500.0 * t * t).coerceAtLeast(0.0)
                val strike = sin(strikePhase) * strikeEnv * 0.55

                // Resonant golden shield ring harmonics (B5 + F#6 + D#7 shimmer)
                val bodyEnv = exp(-t * 46.0)
                val body = (
                    1.00 * sin(2.0 * PI * 987.77 * t) +
                    0.52 * sin(2.0 * PI * 1479.98 * t) +
                    0.26 * sin(2.0 * PI * 2489.02 * t)
                ) * bodyEnv * 0.48

                val v = (strike + body) * attack * fadeOut
                samples[i] = v
                peak = max(peak, abs(v))
            }

            return normalizeToPcm16(samples, peak, 0.86)
        }

        internal fun synthesizeCoinMintPcm(): ShortArray {
            val durationSec = 0.340
            val totalSamples = (SAMPLE_RATE * durationSec).toInt()
            val samples = DoubleArray(totalSamples)
            var peak = 0.0001

            for (i in 0 until totalSamples) {
                val t = i.toDouble() / SAMPLE_RATE
                val fadeOut = if (i > totalSamples - 320) {
                    (totalSamples - i).toDouble() / 320.0
                } else {
                    1.0
                }

                // Note 1: Bright E6 bell (0ms -> 170ms)
                val attack1 = min(1.0, t / 0.003)
                val env1 = exp(-t * 18.0) * attack1
                val note1 = (
                    1.00 * sin(2.0 * PI * 1318.51 * t) +
                    0.38 * sin(2.0 * PI * 2637.02 * t)
                ) * env1

                // Note 2: Sparkling B6 + E7 coin chime (starts at 75ms)
                val t2 = t - 0.075
                val note2 = if (t2 > 0.0) {
                    val attack2 = min(1.0, t2 / 0.003)
                    val env2 = exp(-t2 * 11.5) * attack2
                    (
                        1.00 * sin(2.0 * PI * 1975.53 * t2) +
                        0.40 * sin(2.0 * PI * 2637.02 * t2) +
                        0.22 * sin(2.0 * PI * 3951.07 * t2)
                    ) * env2
                } else {
                    0.0
                }

                val v = (note1 * 0.65 + note2 * 0.85) * fadeOut
                samples[i] = v
                peak = max(peak, abs(v))
            }

            return normalizeToPcm16(samples, peak, 0.90)
        }

        internal fun synthesizeWheelTickPcm(): ShortArray {
            val durationSec = 0.038
            val totalSamples = (SAMPLE_RATE * durationSec).toInt()
            val samples = DoubleArray(totalSamples)
            var peak = 0.0001

            for (i in 0 until totalSamples) {
                val t = i.toDouble() / SAMPLE_RATE
                val attack = min(1.0, t / 0.0012)
                val fadeOut = if (i > totalSamples - 80) {
                    (totalSamples - i).toDouble() / 80.0
                } else {
                    1.0
                }

                // Tight woody-metallic wheel peg click
                val clickEnv = exp(-t * 195.0)
                val click = (
                    1.00 * sin(2.0 * PI * 1680.0 * t) +
                    0.55 * sin(2.0 * PI * 2920.0 * t) +
                    0.35 * sin(2.0 * PI * 760.0 * t)
                ) * clickEnv

                val v = click * attack * fadeOut
                samples[i] = v
                peak = max(peak, abs(v))
            }

            return normalizeToPcm16(samples, peak, 0.84)
        }

        internal fun synthesizeGameStartPcm(): ShortArray {
            val durationSec = 0.280
            val totalSamples = (SAMPLE_RATE * durationSec).toInt()
            val samples = DoubleArray(totalSamples)
            var peak = 0.0001

            for (i in 0 until totalSamples) {
                val t = i.toDouble() / SAMPLE_RATE
                val attack = min(1.0, t / 0.005)
                val fadeOut = if (i > totalSamples - 260) {
                    (totalSamples - i).toDouble() / 260.0
                } else {
                    1.0
                }

                // Rising casino spin launch sweep (440 Hz -> 1320 Hz) + bright bell ping
                val env = exp(-t * 8.5) * attack
                val sweepFreq = 440.0 + 3100.0 * t
                val sweep = sin(2.0 * PI * (440.0 * t + 1550.0 * t * t)) * env * 0.65
                val sparkle = sin(2.0 * PI * (sweepFreq * 1.5) * t) * exp(-t * 14.0) * 0.25

                val v = (sweep + sparkle) * fadeOut
                samples[i] = v
                peak = max(peak, abs(v))
            }

            return normalizeToPcm16(samples, peak, 0.86)
        }

        internal fun synthesizeGameWinPcm(): ShortArray {
            val durationSec = 0.680
            val totalSamples = (SAMPLE_RATE * durationSec).toInt()
            val samples = DoubleArray(totalSamples)
            var peak = 0.0001

            // Ascending triumphant major arpeggio: C6, E6, G6, C7
            val notes = listOf(
                Triple(0.000, 1046.50, 11.0),
                Triple(0.095, 1318.51, 11.0),
                Triple(0.190, 1567.98, 10.0),
                Triple(0.285, 2093.00, 6.5),
            )

            for (i in 0 until totalSamples) {
                val t = i.toDouble() / SAMPLE_RATE
                val fadeOut = if (i > totalSamples - 480) {
                    (totalSamples - i).toDouble() / 480.0
                } else {
                    1.0
                }

                var sum = 0.0
                for ((start, freq, decay) in notes) {
                    val dt = t - start
                    if (dt > 0.0) {
                        val att = min(1.0, dt / 0.004)
                        val env = exp(-dt * decay) * att
                        sum += (
                            1.00 * sin(2.0 * PI * freq * dt) +
                            0.42 * sin(2.0 * PI * freq * 2.0 * dt) +
                            0.18 * sin(2.0 * PI * freq * 3.0 * dt)
                        ) * env
                    }
                }

                val v = sum * fadeOut
                samples[i] = v
                peak = max(peak, abs(v))
            }

            return normalizeToPcm16(samples, peak, 0.92)
        }

        internal fun synthesizeGameLossPcm(): ShortArray {
            val durationSec = 0.480
            val totalSamples = (SAMPLE_RATE * durationSec).toInt()
            val samples = DoubleArray(totalSamples)
            var peak = 0.0001

            for (i in 0 until totalSamples) {
                val t = i.toDouble() / SAMPLE_RATE
                val fadeOut = if (i > totalSamples - 400) {
                    (totalSamples - i).toDouble() / 400.0
                } else {
                    1.0
                }

                // Step 1: F4 -> Eb4 descending buzz (0ms..190ms)
                val env1 = exp(-t * 11.0) * min(1.0, t / 0.006)
                val step1 = (
                    1.00 * sin(2.0 * PI * 349.23 * t) +
                    0.35 * sin(2.0 * PI * 698.46 * t)
                ) * env1 * 0.65

                // Step 2: Deeper Bb3 bust drop (170ms..480ms)
                val t2 = t - 0.170
                val step2 = if (t2 > 0.0) {
                    val env2 = exp(-t2 * 7.5) * min(1.0, t2 / 0.008)
                    val dropPhase = 2.0 * PI * (246.94 * t2 - 140.0 * t2 * t2).coerceAtLeast(0.0)
                    (
                        1.00 * sin(dropPhase) +
                        0.40 * sin(dropPhase * 2.0)
                    ) * env2 * 0.85
                } else {
                    0.0
                }

                val v = (step1 + step2) * fadeOut
                samples[i] = v
                peak = max(peak, abs(v))
            }

            return normalizeToPcm16(samples, peak, 0.88)
        }

        internal fun synthesizeTaskClaimPcm(): ShortArray {
            val durationSec = 0.520
            val totalSamples = (SAMPLE_RATE * durationSec).toInt()
            val samples = DoubleArray(totalSamples)
            var peak = 0.0001

            // Rewarding golden coin-claim cascade: A5 -> C#6 -> E6 -> A6
            val notes = listOf(
                Triple(0.000, 880.00, 14.0),
                Triple(0.070, 1108.73, 13.0),
                Triple(0.140, 1318.51, 11.5),
                Triple(0.215, 1760.00, 7.2),
            )

            for (i in 0 until totalSamples) {
                val t = i.toDouble() / SAMPLE_RATE
                val fadeOut = if (i > totalSamples - 420) {
                    (totalSamples - i).toDouble() / 420.0
                } else {
                    1.0
                }

                var sum = 0.0
                for ((start, freq, decay) in notes) {
                    val dt = t - start
                    if (dt > 0.0) {
                        val att = min(1.0, dt / 0.003)
                        val env = exp(-dt * decay) * att
                        sum += (
                            1.00 * sin(2.0 * PI * freq * dt) +
                            0.36 * sin(2.0 * PI * freq * 2.0 * dt) +
                            0.16 * sin(2.0 * PI * freq * 3.0 * dt)
                        ) * env
                    }
                }

                val v = sum * fadeOut
                samples[i] = v
                peak = max(peak, abs(v))
            }

            return normalizeToPcm16(samples, peak, 0.92)
        }

        private fun normalizeToPcm16(
            samples: DoubleArray,
            peak: Double,
            headroom: Double,
        ): ShortArray {
            val scale = (headroom * Short.MAX_VALUE) / peak
            return ShortArray(samples.size) { i ->
                (samples[i] * scale)
                    .toInt()
                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                    .toShort()
            }
        }

        internal fun encodePcm16MonoWav(samples: ShortArray, sampleRate: Int): ByteArray {
            val dataSize = samples.size * 2
            val totalFileSize = 36 + dataSize
            val out = ByteArrayOutputStream(44 + dataSize)

            fun writeAscii(text: String) {
                out.write(text.toByteArray(Charsets.US_ASCII))
            }

            fun writeIntLE(value: Int) {
                val buf = ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN).putInt(value).array()
                out.write(buf)
            }

            fun writeShortLE(value: Short) {
                val buf = ByteBuffer.allocate(2).order(ByteOrder.LITTLE_ENDIAN).putShort(value).array()
                out.write(buf)
            }

            writeAscii("RIFF")
            writeIntLE(totalFileSize)
            writeAscii("WAVE")
            writeAscii("fmt ")
            writeIntLE(16) // PCM fmt chunk size
            writeShortLE(1) // PCM format
            writeShortLE(1) // Mono
            writeIntLE(sampleRate)
            writeIntLE(sampleRate * 2) // Byte rate
            writeShortLE(2) // Block align
            writeShortLE(16) // Bits per sample
            writeAscii("data")
            writeIntLE(dataSize)

            val pcmBuf = ByteBuffer.allocate(dataSize).order(ByteOrder.LITTLE_ENDIAN)
            for (sample in samples) {
                pcmBuf.putShort(sample)
            }
            out.write(pcmBuf.array())
            return out.toByteArray()
        }
    }
}

@Composable
fun rememberTapSoundEngine(): TapSoundEngine {
    val context = LocalContext.current
    val engine = remember(context.applicationContext) {
        TapSoundEngine(context.applicationContext)
    }
    DisposableEffect(engine) {
        onDispose {
            engine.release()
        }
    }
    return engine
}

@Composable
fun rememberSharedTapSoundEngine(): TapSoundEngine {
    return LocalTapSoundEngine.current ?: rememberTapSoundEngine()
}
