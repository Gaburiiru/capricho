package com.example.caprichoapp.core.navigation

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.navigation.NavBackStackEntry
import com.example.caprichoapp.core.designsystem.motion.SteppedEasing

/**
 * Transiciones con onda de consola de los 90: todo se mueve "a saltos" (pocos cuadros), no suave.
 *
 *  - Entre pestañas de la barra: un monitor viejo que baja y sube el brillo (ver [CrtTransition]).
 *  - Al entrar a una pantalla (un grupo, la predicción): la nueva entra desde la derecha en 6 saltos
 *    y la anterior se corre un poco, como pasar de pantalla en un juego.
 */
internal object RetroTransitions {
    const val DIM_OUT_MS = 120
    const val DIM_IN_DELAY_MS = 90
    const val DIM_IN_MS = 180

    /**
     * Si el cambio en curso es entre pestañas. Lo fijan los lambdas de NavHost al empezar cada
     * navegación y lo lee [CrtTransition] en cada cuadro (fase de dibujo), así que siempre está al día.
     */
    var tabSwitch: Boolean = false
        private set

    // Rápido para que la app no se sienta lenta, pero a saltos (cada paso dura unos 30 ms, como un
    // juego a pocos cuadros por segundo). Con 280 ms cada salto duraba ~47 ms y se sentía trabado.
    private const val SLIDE_MS = 180
    private val slide = tween<IntOffset>(SLIDE_MS, easing = SteppedEasing(6))
    private val slideFade = tween<Float>(SLIDE_MS, easing = SteppedEasing(3))

    /** La pantalla que sale no la saca NavHost: queda hasta que [CrtTransition] termina de apagarla. */
    private val holdUntilDimmed: ExitTransition =
        fadeOut(tween(DIM_OUT_MS, easing = { if (it < 1f) 0f else 1f }))

    private fun NavBackStackEntry.isMainTab() = MainTab.fromDestination(destination) != null

    private fun betweenTabs(from: NavBackStackEntry, to: NavBackStackEntry): Boolean =
        (from.isMainTab() && to.isMainTab()).also { tabSwitch = it }

    fun enter(from: NavBackStackEntry, to: NavBackStackEntry): EnterTransition =
        if (betweenTabs(from, to)) EnterTransition.None
        else slideInHorizontally(slide) { it } + fadeIn(slideFade)

    fun exit(from: NavBackStackEntry, to: NavBackStackEntry): ExitTransition =
        if (betweenTabs(from, to)) holdUntilDimmed
        else slideOutHorizontally(slide) { -it / 4 } + fadeOut(slideFade)

    fun popEnter(from: NavBackStackEntry, to: NavBackStackEntry): EnterTransition =
        if (betweenTabs(from, to)) EnterTransition.None
        else slideInHorizontally(slide) { -it / 4 } + fadeIn(slideFade)

    fun popExit(from: NavBackStackEntry, to: NavBackStackEntry): ExitTransition =
        if (betweenTabs(from, to)) holdUntilDimmed
        else slideOutHorizontally(slide) { it } + fadeOut(slideFade)
}

/** Cuánto se comprime la imagen al apagarse: apenas, para que se sienta y no maree. */
private const val DIM_SCALE = 0.96f

/**
 * Cambio de pestaña como un monitor viejo que baja y sube el brillo, sin flashes:
 * la pantalla que sale se oscurece en 3 pasos y se comprime un poquito hacia el centro;
 * la que entra aparece en 4 pasos con líneas de barrido tenues que se van al terminar.
 */
@Composable
internal fun AnimatedVisibilityScope.CrtTransition(content: @Composable () -> Unit) {
    // 0 = apagada, 1 = encendida
    val power by transition.animateFloat(
        transitionSpec = {
            if (targetState == EnterExitState.Visible) {
                tween(RetroTransitions.DIM_IN_MS, RetroTransitions.DIM_IN_DELAY_MS, SteppedEasing(4))
            } else {
                tween(RetroTransitions.DIM_OUT_MS, 0, SteppedEasing(3))
            }
        },
        label = "crtPower",
    ) { state -> if (state == EnterExitState.Visible) 1f else 0f }

    Box(
        Modifier
            .fillMaxSize()
            .graphicsLayer {
                if (RetroTransitions.tabSwitch) {
                    alpha = power
                    scaleY = DIM_SCALE + (1f - DIM_SCALE) * power
                }
            }
            .drawWithContent {
                drawContent()
                // Líneas de monitor que se desvanecen mientras la pantalla termina de prender
                if (RetroTransitions.tabSwitch && power < 1f) {
                    val line = 2.dp.toPx()
                    val gap = 4.dp.toPx()
                    val color = Color.Black.copy(alpha = 0.18f * (1f - power))
                    var y = 0f
                    while (y < size.height) {
                        drawRect(color, topLeft = Offset(0f, y), size = Size(size.width, line))
                        y += gap
                    }
                }
            },
    ) {
        content()
    }
}
