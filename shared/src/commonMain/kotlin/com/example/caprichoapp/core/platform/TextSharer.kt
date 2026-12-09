package com.example.caprichoapp.core.platform

import androidx.compose.runtime.Composable

/**
 * Abre el menú "Compartir" del sistema con un texto (WhatsApp, Telegram, copiar, etc.).
 * Devuelve la función que lo abre.
 */
@Composable
expect fun rememberTextSharer(): (String) -> Unit
