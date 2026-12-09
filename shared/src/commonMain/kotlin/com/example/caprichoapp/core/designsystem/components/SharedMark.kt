package com.example.caprichoapp.core.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.caprichoapp.core.designsystem.pixel.PixelCutShape
import com.example.caprichoapp.core.designsystem.pixel.PixelIcon
import com.example.caprichoapp.core.designsystem.pixel.PixelIconImage

/**
 * Marca de "esto es de un grupo": el mismo ícono de la barra inferior, en rosa.
 * Reemplaza a la etiqueta de texto "Compartido", que ocupaba mucho lugar.
 */
@Composable
fun SharedBadge(modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val shape = remember { PixelCutShape(2.dp) }
    Box(
        modifier = modifier
            .size(36.dp)
            .background(colors.secondary.copy(alpha = 0.14f), shape)
            .border(2.dp, colors.secondary, shape)
            .semantics { contentDescription = "Compartido" },
        contentAlignment = Alignment.Center,
    ) {
        PixelIconImage(icon = PixelIcon.Shared, tint = colors.secondary, modifier = Modifier.width(18.dp))
    }
}

/** Ícono de grupo + nombre del grupo, para usar dentro de una línea de texto. */
@Composable
fun SharedGroupLabel(groupName: String, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = modifier.semantics(mergeDescendants = true) { contentDescription = "Compartida en $groupName" },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        PixelIconImage(icon = PixelIcon.Shared, tint = colors.secondary, modifier = Modifier.width(14.dp))
        Text(
            text = groupName,
            style = MaterialTheme.typography.labelLarge,
            color = colors.secondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
