package com.example.caprichoapp.core.designsystem.pixel

import androidx.compose.ui.window.DialogProperties

/**
 * Propiedades de los diálogos pixel, con el ancho libre (lo limita el propio diálogo).
 * En Android además la ventana del diálogo deja pasar los insets (teclado, barras) a Compose,
 * para que el diálogo se acomode cuando aparece el teclado en vez de quedar tapado.
 */
internal expect fun pixelDialogProperties(): DialogProperties
