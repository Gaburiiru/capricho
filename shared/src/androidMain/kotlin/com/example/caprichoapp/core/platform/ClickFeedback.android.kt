package com.example.caprichoapp.core.platform

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.SoundPool
import android.os.Build
import android.view.HapticFeedbackConstants
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.sin

@Composable
actual fun rememberClickFeedback(soundEnabled: Boolean): ClickFeedback {
    val context = LocalContext.current
    val view = LocalView.current
    val sound = rememberUpdatedState(soundEnabled)
    val player = remember(context) { SfxPlayer(context.applicationContext) }
    DisposableEffect(player) { onDispose { player.release() } }

    return remember(context, view, player) {
        val audio = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        ClickFeedback { sfx ->
            val haptic = when {
                sfx == Sfx.Success && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R -> HapticFeedbackConstants.CONFIRM
                sfx == Sfx.Success -> HapticFeedbackConstants.VIRTUAL_KEY
                else -> HapticFeedbackConstants.KEYBOARD_TAP
            }
            view.performHapticFeedback(haptic)
            if (sound.value && audio?.ringerMode == AudioManager.RINGER_MODE_NORMAL) player.play(sfx)
        }
    }
}

/** Una nota de 8 bits: frecuencia de inicio y de fin (si cambian, la nota se desliza) y duración. */
private data class Note(val fromHz: Double, val toHz: Double, val ms: Int)

/**
 * Efectos de 8 bits (onda cuadrada) generados una vez como WAV en la caché y reproducidos con
 * SoundPool, que está hecho para efectos cortos: si se toca rápido varias veces, los sonidos se
 * superponen en vez de cortarse o trabarse.
 */
private class SfxPlayer(context: Context) {
    private val pool: SoundPool = SoundPool.Builder()
        .setMaxStreams(4)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build(),
        )
        .build()

    private val loaded = mutableSetOf<Int>()
    private val ids: Map<Sfx, Int>

    init {
        pool.setOnLoadCompleteListener { _, id, status -> if (status == 0) synchronized(loaded) { loaded += id } }
        ids = Sfx.entries.associateWith { sfx ->
            runCatching {
                val file = File(context.cacheDir, "capricho_${sfx.name.lowercase()}_v1.wav")
                if (!file.exists()) file.writeBytes(buildWav(notesFor(sfx), amplitudeFor(sfx)))
                pool.load(file.absolutePath, 1)
            }.getOrDefault(0)
        }
    }

    fun play(sfx: Sfx) {
        val id = ids[sfx] ?: return
        if (id != 0 && synchronized(loaded) { id in loaded }) pool.play(id, 0.5f, 0.5f, 1, 0, 1f)
    }

    fun release() = pool.release()

    private companion object {
        const val SAMPLE_RATE = 22_050

        fun notesFor(sfx: Sfx): List<Note> = when (sfx) {
            // Sube de tono como los menús de las consolas viejas
            Sfx.Blip -> listOf(Note(900.0, 1600.0, 40))
            // Do-Mi-Sol-Do: el clásico "¡bien!" de juntar una moneda o pasar de nivel
            Sfx.Success -> listOf(
                Note(1047.0, 1047.0, 55),
                Note(1319.0, 1319.0, 55),
                Note(1568.0, 1568.0, 55),
                Note(2093.0, 2093.0, 130),
            )
            // Dos notas que bajan, como algo que se va de la pantalla
            Sfx.Delete -> listOf(
                Note(784.0, 700.0, 70),
                Note(523.0, 392.0, 120),
            )
        }

        fun amplitudeFor(sfx: Sfx): Double = when (sfx) {
            Sfx.Blip -> 0.25
            Sfx.Success -> 0.2
            Sfx.Delete -> 0.22
        }

        /** WAV mono de 16 bits: cada nota es una onda cuadrada con una caída rápida al final. */
        fun buildWav(notes: List<Note>, amplitude: Double): ByteArray {
            val samples = ArrayList<Short>()
            var phase = 0.0
            notes.forEachIndexed { index, note ->
                val count = SAMPLE_RATE * note.ms / 1000
                val last = index == notes.lastIndex
                for (i in 0 until count) {
                    val progress = i.toDouble() / count
                    val freq = note.fromHz + (note.toHz - note.fromHz) * progress
                    phase += 2 * PI * freq / SAMPLE_RATE
                    val square = if (sin(phase) >= 0) 1.0 else -1.0
                    // La última nota se apaga del todo; las demás bajan un poco para que se distingan
                    val envelope = if (last) 1.0 - progress else 1.0 - 0.35 * progress
                    samples += (square * envelope * amplitude * Short.MAX_VALUE).toInt().toShort()
                }
            }
            val pcm = ByteBuffer.allocate(samples.size * 2).order(ByteOrder.LITTLE_ENDIAN)
            samples.forEach { pcm.putShort(it) }
            val data = pcm.array()
            val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
                put("RIFF".toByteArray()); putInt(36 + data.size); put("WAVE".toByteArray())
                put("fmt ".toByteArray()); putInt(16); putShort(1); putShort(1)
                putInt(SAMPLE_RATE); putInt(SAMPLE_RATE * 2); putShort(2); putShort(16)
                put("data".toByteArray()); putInt(data.size)
            }.array()
            return header + data
        }
    }
}
