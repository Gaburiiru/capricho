package com.example.caprichoapp.core.designsystem

import androidx.compose.ui.unit.dp

/**
 * Medidas comunes de la app, para que todas las pantallas respiren igual.
 *
 * - [ScreenHorizontal] / [ScreenVertical]: margen de cada pantalla.
 * - [HeaderToContent]: del título de la pantalla (o del encabezado) al contenido.
 * - [Section]: entre bloques del contenido (tarjetas, secciones, ítems de una lista).
 * - [ContentToActions]: del contenido a los botones de acción.
 * - [ButtonGap]: entre dos botones apilados.
 */
object Spacing {
    val ScreenHorizontal = 20.dp
    val ScreenVertical = 16.dp
    val HeaderToContent = 20.dp
    val Section = 14.dp
    val ContentToActions = 24.dp
    val ButtonGap = 12.dp
}
