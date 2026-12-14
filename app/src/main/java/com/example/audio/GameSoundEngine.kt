package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Pure sound-effects engine (no background music) using procedurally synthesized
 * 16-bit PCM walnut-wood and glass-marble acoustic WAV effects played via SoundPool.
 */
class GameSoundEngine(context: Context) {

    private enum class Sfx(val fileName: String) {
        MENU_TAP("sfx_menu_tap_v1.wav"),
        SELECT_PIECE("sfx_select_piece_v1.wav"),
        MOVE_HOP("sfx_move_hop_v1.wav"),
        CONNECT_ROOM("sfx_connect_room_v1.wav"),
        MATCH_END("sfx_match_end_v1.wav"),
        VICTORY("sfx_victory_v1.wav"),
        CRYSTAL_POP("sfx_crystal_pop_v1.wav")
    }

    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val soundIds = ConcurrentHashMap<Sfx, Int>()
    private val loadedIds = ConcurrentHashMap.newKeySet<Int>()
    private val isReleased = AtomicBoolean(false)

    @Volatile
    private var enabled: Boolean = true

    @Volatile
    private var volume: Float = 0.80f

    private val soundPool: SoundPool? = runCatching {
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        SoundPool.Builder()
            .setMaxStreams(6)
            .setAudioAttributes(attrs)
            .build()
            .apply {
                setOnLoadCompleteListener { _, sampleId, status ->
                    if (status == 0) {
                        loadedIds.add(sampleId)
                    }
                }
            }
    }.getOrNull()

    init {
        if (soundPool != null) {
            scope.launch {
                prepareAndLoadAllSounds(soundPool)
            }
        }
    }

    fun updateSettings(soundEnabled: Boolean, soundVolume: Float) {
        enabled = soundEnabled
        volume = soundVolume.coerceIn(0f, 1f)
    }

    fun playMenuTap() {
        playInternal(Sfx.MENU_TAP, gain = 0.65f, rate = 1.0f)
    }

    fun playPieceSelect() {
        playInternal(Sfx.SELECT_PIECE, gain = 0.72f, rate = 1.0f)
    }

    /**
     * Plays a tactile glass-on-walnut marble landing sound.
     * For multi-hop chains, the pitch rises subtly on each consecutive hop.
     */
    fun playPieceHop(hopIndex: Int = 0) {
        val rate = (1.0f + hopIndex.coerceIn(0, 8) * 0.055f).coerceIn(0.95f, 1.50f)
        playInternal(Sfx.MOVE_HOP, gain = 0.90f, rate = rate)
    }

    fun playRoomConnected() {
        playInternal(Sfx.CONNECT_ROOM, gain = 0.88f, rate = 1.0f)
    }

    fun playMatchEnd() {
        playInternal(Sfx.MATCH_END, gain = 0.88f, rate = 1.0f)
    }

    fun playVictory() {
        playInternal(Sfx.VICTORY, gain = 0.95f, rate = 1.0f)
    }

    fun playVolumePreview() {
        playInternal(Sfx.MOVE_HOP, gain = 0.88f, rate = 1.08f, forcePlay = true)
    }

    /**
     * Plays a delicate crystalline chime pop for the secret Easter Egg minigame.
     * Gently climbs across a pleasant harmonic pitch sequence as pieces are popped.
     */
    fun playCrystalPop(comboIndex: Int = 0) {
        val pentatonicRates = floatArrayOf(1.00f, 1.12f, 1.25f, 1.40f, 1.50f, 1.66f)
        val rate = pentatonicRates[comboIndex.coerceAtLeast(0) % pentatonicRates.size]
        playInternal(Sfx.CRYSTAL_POP, gain = 0.78f, rate = rate)
    }

    fun release() {
        if (isReleased.compareAndSet(false, true)) {
            scope.cancel()
            runCatching { soundPool?.release() }
            soundIds.clear()
            loadedIds.clear()
        }
    }

    private fun playInternal(
        sfx: Sfx,
        gain: Float,
        rate: Float,
        forcePlay: Boolean = false
    ) {
        if (isReleased.get()) return
        if (!forcePlay && !enabled) return
        val effectiveVol = (volume * gain).coerceIn(0f, 1f)
        if (effectiveVol <= 0.005f) return

        val pool = soundPool ?: return
        val id = soundIds[sfx] ?: return
        if (id !in loadedIds) return
        runCatching {
            pool.play(id, effectiveVol, effectiveVol, 1, 0, rate)
        }
    }

    private fun prepareAndLoadAllSounds(pool: SoundPool) {
        val dir = File(appContext.cacheDir, "damas_sfx_v1")
        runCatching { dir.mkdirs() }

        for (sfx in Sfx.entries) {
            if (isReleased.get()) return
            runCatching {
                val file = File(dir, sfx.fileName)
                if (!file.exists() || file.length() < 44L) {
                    val samples = when (sfx) {
                        Sfx.MENU_TAP -> synthMenuTap()
                        Sfx.SELECT_PIECE -> synthSelectPiece()
                        Sfx.MOVE_HOP -> synthMarbleHop()
                        Sfx.CONNECT_ROOM -> synthConnectChime()
                        Sfx.MATCH_END -> synthMatchEndCadence()
                        Sfx.VICTORY -> synthVictoryFanfare()
                        Sfx.CRYSTAL_POP -> synthCrystalPop()
                    }
                    writeWavMono16(file, samples)
                }
                val id = pool.load(file.absolutePath, 1)
                if (id > 0) {
                    soundIds[sfx] = id
                }
            }
        }
    }

    companion object {
        private const val SAMPLE_RATE = 44100

        /** Warm walnut UI click (~55ms) */
        private fun synthMenuTap(): ShortArray {
            val count = (SAMPLE_RATE * 0.055).toInt()
            return ShortArray(count) { i ->
                val t = i.toDouble() / SAMPLE_RATE
                val env = exp(-t * 78.0) * attackRamp(t, 0.002)
                val body = sin(2.0 * PI * 460.0 * t) * 0.55 +
                    sin(2.0 * PI * 920.0 * t) * 0.28 +
                    sin(2.0 * PI * 1480.0 * t) * exp(-t * 160.0) * 0.25
                toPcm16(body * env * 0.70)
            }
        }

        /** Delicate glass marble lift tick (~68ms) */
        private fun synthSelectPiece(): ShortArray {
            val count = (SAMPLE_RATE * 0.068).toInt()
            return ShortArray(count) { i ->
                val t = i.toDouble() / SAMPLE_RATE
                val env = exp(-t * 58.0) * attackRamp(t, 0.0015)
                val glass = sin(2.0 * PI * 1240.0 * t) * 0.50 +
                    sin(2.0 * PI * 2480.0 * t) * exp(-t * 95.0) * 0.32 +
                    sin(2.0 * PI * 620.0 * t) * 0.22
                toPcm16(glass * env * 0.65)
            }
        }

        /** Authentic glass marble dropping into a carved wooden board socket (~115ms) */
        private fun synthMarbleHop(): ShortArray {
            val count = (SAMPLE_RATE * 0.115).toInt()
            return ShortArray(count) { i ->
                val t = i.toDouble() / SAMPLE_RATE
                val attack = attackRamp(t, 0.0012)
                // Hollow walnut knock
                val woodEnv = exp(-t * 42.0)
                val wood = (sin(2.0 * PI * 310.0 * t) * 0.58 +
                    sin(2.0 * PI * 545.0 * t) * 0.30) * woodEnv
                // Crisp glass marble impact transient
                val glassEnv = exp(-t * 115.0)
                val glass = (sin(2.0 * PI * 1760.0 * t) * 0.34 +
                    sin(2.0 * PI * 3120.0 * t) * 0.18) * glassEnv
                toPcm16((wood + glass) * attack * 0.82)
            }
        }

        /** Welcoming ascending two-note marimba/brass chime on room connection or match start (~340ms) */
        private fun synthConnectChime(): ShortArray {
            val notes = listOf(
                Note(startSec = 0.00, freq = 523.25, decay = 12.0, amp = 0.45), // C5
                Note(startSec = 0.09, freq = 659.25, decay = 10.0, amp = 0.48), // E5
                Note(startSec = 0.17, freq = 783.99, decay = 8.5, amp = 0.52)   // G5
            )
            return renderNotes(durationSec = 0.42, notes = notes, shimmer = 0.28)
        }

        /** Dignified warm descending cadence when a match ends without victory (~520ms) */
        private fun synthMatchEndCadence(): ShortArray {
            val notes = listOf(
                Note(startSec = 0.00, freq = 440.00, decay = 9.0, amp = 0.46), // A4
                Note(startSec = 0.14, freq = 349.23, decay = 8.5, amp = 0.46), // F4
                Note(startSec = 0.28, freq = 293.66, decay = 6.0, amp = 0.52)  // D4
            )
            return renderNotes(durationSec = 0.62, notes = notes, shimmer = 0.18)
        }

        /** Celebratory golden ascending arpeggio fanfare when winning (~780ms) */
        private fun synthVictoryFanfare(): ShortArray {
            val notes = listOf(
                Note(startSec = 0.00, freq = 523.25, decay = 11.0, amp = 0.42), // C5
                Note(startSec = 0.09, freq = 659.25, decay = 10.0, amp = 0.44), // E5
                Note(startSec = 0.18, freq = 783.99, decay = 9.0, amp = 0.46),  // G5
                Note(startSec = 0.28, freq = 1046.50, decay = 4.8, amp = 0.54), // C6
                Note(startSec = 0.28, freq = 659.25, decay = 5.2, amp = 0.24),  // E5 harmony
                Note(startSec = 0.28, freq = 783.99, decay = 5.2, amp = 0.24)   // G5 harmony
            )
            return renderNotes(durationSec = 0.85, notes = notes, shimmer = 0.34)
        }

        /** Delicate crystalline bell/glass pop for the secret minigame (~210ms) */
        private fun synthCrystalPop(): ShortArray {
            val notes = listOf(
                Note(startSec = 0.00, freq = 1174.66, decay = 20.0, amp = 0.44), // D6
                Note(startSec = 0.012, freq = 1760.00, decay = 18.0, amp = 0.38), // A6
                Note(startSec = 0.024, freq = 2349.32, decay = 24.0, amp = 0.24)  // D7 sparkle
            )
            return renderNotes(durationSec = 0.22, notes = notes, shimmer = 0.42)
        }

        private data class Note(
            val startSec: Double,
            val freq: Double,
            val decay: Double,
            val amp: Double
        )

        private fun renderNotes(durationSec: Double, notes: List<Note>, shimmer: Double): ShortArray {
            val count = (SAMPLE_RATE * durationSec).toInt()
            val out = ShortArray(count)
            for (i in 0 until count) {
                val t = i.toDouble() / SAMPLE_RATE
                var sum = 0.0
                for (n in notes) {
                    val dt = t - n.startSec
                    if (dt < 0.0) continue
                    val env = exp(-dt * n.decay) * attackRamp(dt, 0.004)
                    val fundamental = sin(2.0 * PI * n.freq * dt)
                    val overtone2 = sin(2.0 * PI * (n.freq * 2.0) * dt) * shimmer * exp(-dt * (n.decay * 1.6))
                    val overtone3 = sin(2.0 * PI * (n.freq * 3.0) * dt) * (shimmer * 0.45) * exp(-dt * (n.decay * 2.4))
                    sum += (fundamental + overtone2 + overtone3) * env * n.amp
                }
                // Gentle fade-out at tail to prevent click
                val tailFade = if (t > durationSec - 0.03) ((durationSec - t) / 0.03).coerceIn(0.0, 1.0) else 1.0
                out[i] = toPcm16(sum * tailFade * 0.78)
            }
            return out
        }

        private fun attackRamp(t: Double, attackSec: Double): Double =
            if (t >= attackSec) 1.0 else (t / attackSec).coerceIn(0.0, 1.0)

        private fun toPcm16(sample: Double): Short {
            val clamped = sample.coerceIn(-0.98, 0.98)
            return (clamped * Short.MAX_VALUE).toInt().toShort()
        }

        private fun writeWavMono16(file: File, samples: ShortArray) {
            val dataSize = samples.size * 2
            val byteRate = SAMPLE_RATE * 2
            BufferedOutputStream(FileOutputStream(file)).use { out ->
                fun writeAscii(s: String) = out.write(s.toByteArray(Charsets.US_ASCII))
                fun writeIntLE(v: Int) {
                    out.write(v and 0xFF)
                    out.write((v shr 8) and 0xFF)
                    out.write((v shr 16) and 0xFF)
                    out.write((v shr 24) and 0xFF)
                }
                fun writeShortLE(v: Int) {
                    out.write(v and 0xFF)
                    out.write((v shr 8) and 0xFF)
                }

                writeAscii("RIFF")
                writeIntLE(36 + dataSize)
                writeAscii("WAVE")
                writeAscii("fmt ")
                writeIntLE(16)          // PCM chunk size
                writeShortLE(1)         // AudioFormat = PCM
                writeShortLE(1)         // NumChannels = Mono
                writeIntLE(SAMPLE_RATE) // SampleRate
                writeIntLE(byteRate)    // ByteRate
                writeShortLE(2)         // BlockAlign
                writeShortLE(16)        // BitsPerSample
                writeAscii("data")
                writeIntLE(dataSize)
                for (s in samples) {
                    writeShortLE(s.toInt())
                }
                out.flush()
            }
        }
    }
}
