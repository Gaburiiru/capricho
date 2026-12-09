package com.example.caprichoapp.core.designsystem.motion

import androidx.compose.animation.core.Easing
import kotlin.math.floor

/**
 * Animación "a saltos": en vez de moverse suave, avanza en [steps] cuadros fijos,
 * como los juegos de 8 bits que dibujaban pocas imágenes por segundo.
 */
class SteppedEasing(private val steps: Int) : Easing {
    init {
        require(steps > 0) { "steps tiene que ser mayor a 0" }
    }

    override fun transform(fraction: Float): Float {
        if (fraction >= 1f) return 1f
        return floor(fraction * steps) / steps
    }
}
