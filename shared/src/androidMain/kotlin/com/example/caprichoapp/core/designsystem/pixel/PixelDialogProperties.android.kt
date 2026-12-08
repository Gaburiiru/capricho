package com.example.caprichoapp.core.designsystem.pixel

import androidx.compose.ui.window.DialogProperties

// decorFitsSystemWindows = false: sin esto la ventana del diálogo no le pasa el inset del teclado
// a Compose y el imePadding() del diálogo no hace nada (el teclado tapa los botones)
internal actual fun pixelDialogProperties(): DialogProperties =
    DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
