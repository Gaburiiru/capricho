package com.example.caprichoapp.feature.home

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.caprichoapp.core.designsystem.mascot.Mascot
import com.example.caprichoapp.core.designsystem.mascot.MascotMood
import com.example.caprichoapp.core.designsystem.pixel.PixelButton
import com.example.caprichoapp.core.designsystem.pixel.PixelIcon
import com.example.caprichoapp.core.designsystem.pixel.PixelIconButton
import com.example.caprichoapp.core.designsystem.pixel.PixelIconImage
import com.example.caprichoapp.core.designsystem.pixel.PixelTypewriterText
import com.example.caprichoapp.core.designsystem.pixel.TamagotchiCard
import com.example.caprichoapp.core.designsystem.pixel.TamagotchiColors
import com.example.caprichoapp.core.designsystem.CaprichoTheme
import com.example.caprichoapp.core.designsystem.Spacing
import com.example.caprichoapp.core.designsystem.mascot.MascotTv
import com.example.caprichoapp.core.designsystem.mascot.MascotTvChannel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val MASCOT_NAME = "Capi"

/** Lo que dice el bicho en su pantalla, uno tras otro. */
private val DEVICE_MESSAGES = listOf(
    "¡Hola! Soy $MASCOT_NAME. ¿Qué capricho se te antoja hoy?",
    "Contame cuánto cuesta y te digo cuánto pesa en tu bolsillo.",
    "Sin culpa: lo planeamos juntos y vos decidís.",
)

private val TV_CHANNELS = listOf(
    MascotTvChannel(
        mood = MascotMood.Idle,
        title = "Inicio",
        messages = DEVICE_MESSAGES,
    ),
    MascotTvChannel(
        mood = MascotMood.Thinking,
        title = "Pensando",
    ),
    MascotTvChannel(
        mood = MascotMood.Happy,
        title = "Feliz",
    ),
    MascotTvChannel(
        mood = MascotMood.Worried,
        title = "Preocupado",
    ),
    MascotTvChannel(
        mood = MascotMood.Sad,
        title = "Triste",
    ),
    MascotTvChannel(
        mood = MascotMood.Panicked,
        title = "Pánico",
    ),
    MascotTvChannel(
        mood = MascotMood.Crazy,
        title = "Fuego / Locura",
    ),
    MascotTvChannel(
        mood = MascotMood.Celebrating,
        title = "Festejo",
    ),
)

/**
 * Pantalla principal. [onStartCapricho] arranca el flujo del capricho;
 * mientras ese flujo no exista (null), el botón avisa con un mensaje en vez de quedar muerto.
 */
@Composable
fun HomeScreen(
    greetingName: String?,
    onStartCapricho: (() -> Unit)? = null,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    // Entrada suave de toda la pantalla
    val enter = remember { Animatable(0f) }
    LaunchedEffect(Unit) { enter.animateTo(1f, tween(500, easing = FastOutSlowInEasing)) }

    Box(Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Spacing.ScreenHorizontal, vertical = Spacing.ScreenVertical)
                .graphicsLayer {
                    alpha = enter.value
                    translationY = (1f - enter.value) * 24.dp.toPx()
                },
        ) {
            GreetingHeader(greetingName)
            Spacer(Modifier.height(Spacing.HeaderToContent))
            // La tele es la misma que en el resto de la app; acá con todos sus canales
            MascotTv(channels = TV_CHANNELS)
            Spacer(Modifier.height(Spacing.ContentToActions))
            PixelButton(
                text = "Predecir mi capricho",
                onClick = {
                    if (onStartCapricho != null) {
                        onStartCapricho()
                    } else {
                        scope.launch {
                            snackbarHostState.currentSnackbarData?.dismiss()
                            snackbarHostState.showSnackbar("¡Ya casi! Muy pronto vas a poder predecir tu capricho.")
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(Spacing.ButtonGap))
            Text(
                text = "Tocá a $MASCOT_NAME para saludarlo",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp),
        )
    }
}

@Composable
private fun GreetingHeader(name: String?) {
    Column(Modifier.fillMaxWidth()) {
        if (name.isNullOrBlank()) {
            Text(
                text = "¡HOLA!",
                style = CaprichoTheme.pixelText.title.copy(fontSize = 26.sp, lineHeight = 32.sp),
                color = MaterialTheme.colorScheme.primary,
            )
        } else {
            // "¡HOLA!" chico y el nombre abajo: un nombre largo pasa a la línea siguiente sin romper el saludo
            Text(
                text = "¡HOLA!",
                style = CaprichoTheme.pixelText.tag,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = name.uppercase(),
                style = CaprichoTheme.pixelText.title.copy(fontSize = 26.sp, lineHeight = 32.sp),
                color = MaterialTheme.colorScheme.primary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = "Tu bolsillo y vos, del mismo lado.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
