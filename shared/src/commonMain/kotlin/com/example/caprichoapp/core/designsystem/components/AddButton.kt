package com.example.caprichoapp.core.designsystem.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.caprichoapp.core.designsystem.pixel.PixelButtonVariant
import com.example.caprichoapp.core.designsystem.pixel.PixelIcon
import com.example.caprichoapp.core.designsystem.pixel.PixelIconButton

/**
 * Botón "+" del encabezado de Gastos, Metas y Compartidos: el mismo en las tres pantallas.
 * Si la pantalla está vacía se oculta (ahí ya hay un botón grande para crear el primero),
 * pero conserva su lugar para que el encabezado no cambie de alto.
 */
@Composable
fun AddButton(
    contentDescription: String,
    onClick: () -> Unit,
    visible: Boolean,
    modifier: Modifier = Modifier,
) {
    Box(modifier.size(48.dp)) {
        if (visible) {
            PixelIconButton(
                icon = PixelIcon.Plus,
                contentDescription = contentDescription,
                onClick = onClick,
                variant = PixelButtonVariant.Primary,
                buttonSize = 48.dp,
            )
        }
    }
}
