package com.example.caprichoapp.core.designsystem.components

import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.caprichoapp.core.designsystem.CaprichoTheme
import com.example.caprichoapp.core.designsystem.mascot.PixelSprite
import com.example.caprichoapp.core.designsystem.pixel.PixelButton
import com.example.caprichoapp.core.designsystem.pixel.PixelCutShape
import com.example.caprichoapp.core.designsystem.pixel.PixelIcon
import com.example.caprichoapp.core.designsystem.pixel.PixelIconImage
import com.example.caprichoapp.core.platform.LocalClickFeedback
import com.example.caprichoapp.domain.model.AvatarCharacter
import com.example.caprichoapp.domain.model.AvatarColor
import com.example.caprichoapp.domain.model.PixelAvatar

private val AvatarDetail = Color(0xFF0D1510)

/**
 * Líneas de barrido de monitor viejo, iguales a las de la tele de Capi (TamagotchiCard):
 * franjas oscuras de 2 dp cada 4 dp encima del dibujo.
 */
private fun Modifier.scanlines(): Modifier = graphicsLayer {
    // Capa aparte: así las líneas se pintan solo sobre los píxeles del personaje (SrcAtop), no en el fondo
    compositingStrategy = CompositingStrategy.Offscreen
}.drawWithContent {
    drawContent()
    val line = 2.dp.toPx()
    val gap = 4.dp.toPx()
    var y = 0f
    while (y < size.height) {
        drawRect(
            color = Color.Black.copy(alpha = 0.14f),
            topLeft = Offset(0f, y),
            size = Size(size.width, line),
            blendMode = BlendMode.SrcAtop,
        )
        y += gap
    }
}

/** Dibuja un personaje en el color elegido. */
@Composable
fun PixelAvatarImage(character: AvatarCharacter, color: AvatarColor, modifier: Modifier = Modifier) {
    val palette = remember(color) { mapOf('X' to Color(color.argb), 'o' to AvatarDetail) }
    PixelSprite(rows = character.rows, palette = palette, modifier = modifier)
}

/**
 * Avatar del perfil dentro de un marco pixel. Si [onEdit] no es null se puede tocar,
 * y un lápiz en la esquina avisa que se puede cambiar.
 */
@Composable
fun AvatarFrame(avatar: PixelAvatar, size: Dp, onEdit: (() -> Unit)? = null) {
    val colors = MaterialTheme.colorScheme
    val shape = remember { PixelCutShape(4.dp) }
    val feedback = LocalClickFeedback.current
    Box {
        Box(
            modifier = Modifier
                .size(size)
                .clip(shape)
                .background(colors.surfaceContainerHigh, shape)
                .border(3.dp, colors.outline, shape)
                .then(
                    if (onEdit != null) {
                        Modifier.clickable(role = Role.Button, onClickLabel = "Cambiar avatar") {
                            feedback.tick()
                            onEdit()
                        }
                    } else {
                        Modifier
                    },
                )
                .semantics { contentDescription = "Avatar: ${avatar.character.label} ${avatar.color.label}" },
            contentAlignment = Alignment.Center,
        ) {
            PixelAvatarImage(avatar.character, avatar.color, Modifier.width(size * 0.6f).scanlines())
        }
        if (onEdit != null) {
            val badgeShape = remember { PixelCutShape(2.dp) }
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = 6.dp, y = 6.dp)
                    .size(30.dp)
                    .background(colors.primary, badgeShape),
                contentAlignment = Alignment.Center,
            ) {
                PixelIconImage(icon = PixelIcon.Edit, tint = colors.onPrimary, modifier = Modifier.width(14.dp))
            }
        }
    }
}

/** Hoja para elegir personaje y color, con una vista previa que cambia en vivo. */
@Composable
fun AvatarPickerSheet(current: PixelAvatar, onSave: (PixelAvatar) -> Unit, onDismiss: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    var character by remember { mutableStateOf(current.character) }
    var color by remember { mutableStateOf(current.color) }
    val feedback = LocalClickFeedback.current

    PixelSheet(title = "Elegí tu avatar", onDismiss = onDismiss) {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            AvatarFrame(PixelAvatar(character, color), size = 96.dp)
        }

        Text("PERSONAJE", style = CaprichoTheme.pixelText.tag.copy(fontSize = 11.sp), color = colors.onSurfaceVariant)
        AvatarCharacter.entries.chunked(3).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                row.forEach { option ->
                    val selected = option == character
                    val shape = remember { PixelCutShape(3.dp) }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(shape)
                            .background(if (selected) colors.primaryContainer else colors.surfaceContainerHighest, shape)
                            .border(2.dp, if (selected) colors.primary else colors.outlineVariant, shape)
                            .clickable(role = Role.RadioButton) {
                                feedback.tick()
                                character = option
                            }
                            .semantics { this.selected = selected }
                            .padding(vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        PixelAvatarImage(option, color, Modifier.width(36.dp).scanlines())
                        Text(
                            text = option.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) colors.onPrimaryContainer else colors.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                        )
                    }
                }
            }
        }

        Text("COLOR", style = CaprichoTheme.pixelText.tag.copy(fontSize = 11.sp), color = colors.onSurfaceVariant)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            AvatarColor.entries.forEach { option ->
                val selected = option == color
                val shape = remember { PixelCutShape(2.dp) }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .aspectRatio(1f)
                        .clip(shape)
                        .border(3.dp, if (selected) colors.onSurface else Color.Transparent, shape)
                        .padding(5.dp)
                        .background(Color(option.argb), shape)
                        .clickable(role = Role.RadioButton) {
                            feedback.tick()
                            color = option
                        }
                        .semantics {
                            contentDescription = option.label
                            this.selected = selected
                        },
                )
            }
        }

        PixelButton(
            text = "Listo",
            onClick = { onSave(PixelAvatar(character, color)) },
            showArrow = false,
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
        )
    }
}
