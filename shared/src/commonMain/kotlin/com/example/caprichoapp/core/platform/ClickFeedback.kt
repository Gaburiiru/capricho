package com.example.caprichoapp.core.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

/** Sonidos de 8 bits de la app. */
enum class Sfx {
    /** Tocar un botón o navegar: un "blip" cortito. */
    Blip,

    /** Se guardó algo nuevo (gasto, meta, grupo, aporte...): arpegio que sube, de "lo lograste". */
    Success,

    /** Se borró algo: dos notas que bajan, suaves; distinto de "salió bien" pero sin sonar a error. */
    Delete,
}

/** Respuesta al tocar o al terminar una acción: una vibración corta y, si corresponde, un sonido. */
fun interface ClickFeedback {
    fun play(sfx: Sfx)

    fun tick() = play(Sfx.Blip)
}

/** Lo proveen [com.example.caprichoapp.App] y lo usan los botones pixel; en previews y tests no hace nada. */
val LocalClickFeedback = staticCompositionLocalOf { ClickFeedback { } }

/**
 * La vibración respeta la configuración de "respuesta táctil" del teléfono.
 * El sonido solo suena si [soundEnabled] y el teléfono no está en silencio ni en vibración.
 */
@Composable
expect fun rememberClickFeedback(soundEnabled: Boolean): ClickFeedback

/**
 * Para que los ViewModels avisen "salió bien" o "se borró" sin depender de Compose:
 * emiten acá y [com.example.caprichoapp.App] lo reproduce.
 */
object AppSounds {
    private val _events = MutableSharedFlow<Sfx>(extraBufferCapacity = 8)
    val events: SharedFlow<Sfx> = _events.asSharedFlow()

    fun success() {
        _events.tryEmit(Sfx.Success)
    }

    fun delete() {
        _events.tryEmit(Sfx.Delete)
    }
}
