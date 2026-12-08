package com.example.caprichoapp.core.designsystem.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import com.example.caprichoapp.core.designsystem.Spacing
import com.example.caprichoapp.core.designsystem.mascot.MascotMood
import com.example.caprichoapp.core.designsystem.mascot.MascotTv

/**
 * Estado "la mascota te avisa algo" (lista vacía, cargando, error), igual en todas las pantallas:
 * la tele arriba, pegada al encabezado (no centrada: así queda en el mismo lugar que en Inicio),
 * un detalle opcional debajo y la acción al final. Todo scrollea, así en pantallas chicas
 * la acción nunca queda fuera de alcance.
 *
 * Los [messages] van dentro de la tele y tienen que ser cortos (hasta 3 líneas cada uno);
 * un texto largo o variable (por ejemplo, el mensaje de un error) va en [detail].
 */
@Composable
fun MascotMessageState(
    mood: MascotMood,
    messages: List<String>,
    modifier: Modifier = Modifier,
    detail: String? = null,
    action: (@Composable () -> Unit)? = null,
) {
    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        MascotTv(mood = mood, messages = messages)
        if (detail != null) {
            Spacer(Modifier.height(Spacing.Section))
            Text(
                text = detail,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (action != null) {
            Spacer(Modifier.height(Spacing.ContentToActions))
            action()
        }
    }
}
