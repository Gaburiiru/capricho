package com.example.caprichoapp.core.designsystem.pixel

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.caprichoapp.core.designsystem.motion.SteppedEasing
import com.example.caprichoapp.core.platform.LocalClickFeedback

/** Interruptor pixel: la perilla cuadrada salta de un lado al otro en pocos pasos, como en una consola. */
@Composable
fun PixelSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val shape = remember { PixelCutShape(2.dp) }
    val feedback = LocalClickFeedback.current
    val knob by animateDpAsState(
        targetValue = if (checked) 22.dp else 0.dp,
        animationSpec = tween(durationMillis = 120, easing = SteppedEasing(3)),
        label = "switchKnob",
    )
    Box(
        modifier = modifier
            .size(width = 52.dp, height = 30.dp)
            .clip(shape)
            .background(if (checked) colors.primaryContainer else colors.surfaceContainerHighest, shape)
            .border(2.dp, if (checked) colors.primary else colors.outline, shape)
            .toggleable(value = checked, role = Role.Switch) {
                feedback.tick()
                onCheckedChange(it)
            }
            .padding(4.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            Modifier
                .offset(x = knob)
                .size(18.dp)
                .background(if (checked) colors.primary else colors.onSurfaceVariant),
        )
    }
}
