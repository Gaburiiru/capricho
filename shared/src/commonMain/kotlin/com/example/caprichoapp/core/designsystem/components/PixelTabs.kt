package com.example.caprichoapp.core.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.caprichoapp.core.designsystem.CaprichoTheme
import com.example.caprichoapp.core.designsystem.pixel.PixelCutShape
import com.example.caprichoapp.core.designsystem.pixel.PixelIcon
import com.example.caprichoapp.core.designsystem.pixel.PixelIconImage
import com.example.caprichoapp.core.platform.LocalClickFeedback

/** Una pestaña: ícono, nombre y cuántos elementos tiene (el número solo aparece si hay alguno). */
data class PixelTab<T>(val value: T, val icon: PixelIcon, val label: String, val count: Int = 0)

/**
 * Pestañas de ancho completo, estilo selector de consola: la elegida queda "encendida".
 * Reemplaza a los chips con "(0)", que parecían filtros.
 */
@Composable
fun <T> PixelTabs(
    tabs: List<PixelTab<T>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val shape = remember { PixelCutShape(3.dp) }
    val feedback = LocalClickFeedback.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.surfaceContainer, shape)
            .border(2.dp, colors.outlineVariant, shape)
            .padding(4.dp)
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        tabs.forEach { tab ->
            val isSelected = tab.value == selected
            val tabShape = remember { PixelCutShape(2.dp) }
            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
                    .clip(tabShape)
                    .background(if (isSelected) colors.primaryContainer else colors.surfaceContainer, tabShape)
                    .selectable(selected = isSelected, role = Role.Tab) {
                        feedback.tick()
                        onSelect(tab.value)
                    }
                    .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                val tint = if (isSelected) colors.primary else colors.onSurfaceVariant
                PixelIconImage(icon = tab.icon, tint = tint, modifier = Modifier.width(14.dp))
                Box(Modifier.width(8.dp))
                Text(
                    text = tab.label.uppercase(),
                    style = CaprichoTheme.pixelText.tag.copy(fontSize = 12.sp),
                    color = if (isSelected) colors.onPrimaryContainer else colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (tab.count > 0) {
                    Box(Modifier.width(8.dp))
                    val badgeShape = remember { PixelCutShape(1.dp) }
                    Text(
                        text = if (tab.count > 99) "99+" else "${tab.count}",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isSelected) colors.onPrimary else colors.surface,
                        modifier = Modifier
                            .background(tint, badgeShape)
                            .padding(horizontal = 5.dp, vertical = 1.dp),
                    )
                }
            }
        }
    }
}
