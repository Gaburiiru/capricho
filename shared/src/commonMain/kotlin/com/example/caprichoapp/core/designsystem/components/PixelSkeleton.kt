package com.example.caprichoapp.core.designsystem.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.caprichoapp.core.designsystem.Spacing
import com.example.caprichoapp.core.designsystem.motion.SteppedEasing
import com.example.caprichoapp.core.designsystem.pixel.PixelCutShape

/**
 * Brillo de los esqueletos: en vez de un barrido suave, parpadea en 3 pasos,
 * como el cursor de una computadora vieja esperando.
 */
@Composable
private fun skeletonAlpha(): Float {
    val transition = rememberInfiniteTransition(label = "skeleton")
    val alpha by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.8f,
        animationSpec = infiniteRepeatable(tween(600, easing = SteppedEasing(3)), RepeatMode.Reverse),
        label = "skeletonAlpha",
    )
    return alpha
}

/** Bloque gris que ocupa el lugar de un texto o una imagen mientras carga. */
@Composable
fun SkeletonBlock(modifier: Modifier = Modifier, alpha: Float = skeletonAlpha()) {
    val shape = remember { PixelCutShape(2.dp) }
    androidx.compose.foundation.layout.Box(
        modifier
            .alpha(alpha)
            .background(MaterialTheme.colorScheme.outlineVariant, shape),
    )
}

/** Tarjeta de carga con la forma de una fila de la lista: título, monto y detalle. */
@Composable
fun SkeletonCard(height: Dp = 96.dp, alpha: Float = skeletonAlpha(), withAction: Boolean = true) {
    val colors = MaterialTheme.colorScheme
    val shape = remember { PixelCutShape(3.dp) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
            .background(colors.surfaceContainerHigh, shape)
            .border(2.dp, colors.outlineVariant, shape)
            .padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SkeletonBlock(Modifier.fillMaxWidth(0.55f).height(14.dp), alpha)
            SkeletonBlock(Modifier.fillMaxWidth(0.35f).height(20.dp), alpha)
            SkeletonBlock(Modifier.fillMaxWidth(0.7f).height(10.dp), alpha)
        }
        if (withAction) SkeletonBlock(Modifier.size(40.dp), alpha)
    }
}

/** Pantalla de carga de una lista: un resumen arriba (opcional) y varias filas. */
@Composable
fun SkeletonList(rows: Int = 4, withSummary: Boolean = false) {
    val alpha = skeletonAlpha()
    Column(
        modifier = Modifier.fillMaxWidth().semantics { contentDescription = "Cargando" },
        verticalArrangement = Arrangement.spacedBy(Spacing.Section),
    ) {
        if (withSummary) SkeletonCard(height = 170.dp, alpha = alpha, withAction = false)
        repeat(rows) { SkeletonCard(alpha = alpha) }
        Spacer(Modifier.height(1.dp))
    }
}
