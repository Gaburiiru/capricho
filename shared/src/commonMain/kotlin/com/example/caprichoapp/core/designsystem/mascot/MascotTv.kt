package com.example.caprichoapp.core.designsystem.mascot

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.caprichoapp.core.designsystem.CaprichoTheme
import com.example.caprichoapp.core.designsystem.pixel.PixelIcon
import com.example.caprichoapp.core.designsystem.pixel.PixelIconImage
import com.example.caprichoapp.core.designsystem.pixel.PixelTypewriterText
import com.example.caprichoapp.core.designsystem.pixel.TamagotchiColors
import com.example.caprichoapp.core.designsystem.pixel.TamagotchiCard
import kotlinx.coroutines.delay

/**
 * Un "canal" de la tele de la mascota: su cara y lo que dice.
 * Cada mensaje tiene que entrar en [MESSAGE_LINES] líneas; un texto largo se parte en varios
 * mensajes cortos, que la tele va mostrando de a uno (rotan solos y con las flechas).
 * Sin mensajes, la pantalla muestra el [title] del canal.
 */
data class MascotTvChannel(
    val mood: MascotMood,
    val title: String,
    val messages: List<String> = emptyList(),
)

/** Alto fijo de la pantalla LCD: la tele mide lo mismo en todas las pantallas, diga lo que diga. */
private val LcdHeight = 204.dp
private val MascotSize = 100.dp
private const val MESSAGE_LINES = 3
private val MessageAreaHeight = 64.dp
private const val HOLD_BETWEEN_MESSAGES_MS = 3_500L

/**
 * La tele de la mascota, igual en toda la app (Inicio, estados vacíos, cargas y errores):
 * mismo tamaño, misma mascota y la misma zona de texto de [MESSAGE_LINES] líneas.
 *
 * Controles: ⏻ la apaga y la prende. Con varios canales las flechas cambian de canal; con uno solo,
 * pasan al mensaje anterior o siguiente.
 */
@Composable
fun MascotTv(
    channels: List<MascotTvChannel>,
    modifier: Modifier = Modifier,
) {
    require(channels.isNotEmpty()) { "La tele necesita al menos un canal" }

    var isPoweredOn by rememberSaveable { mutableStateOf(true) }
    var channelIndex by rememberSaveable { mutableIntStateOf(0) }
    var messageIndex by rememberSaveable { mutableIntStateOf(0) }
    var typing by remember { mutableStateOf(true) }

    val channel = channels[channelIndex.coerceIn(channels.indices)]
    val messages = channel.messages
    val multiChannel = channels.size > 1

    // Al cambiar de canal o prender la tele, arranca desde el primer mensaje
    LaunchedEffect(channelIndex, isPoweredOn) {
        if (isPoweredOn) {
            messageIndex = 0
            typing = true
        }
    }

    // Rotación automática: terminado de escribir un mensaje, espera y pasa al siguiente
    LaunchedEffect(channelIndex, messageIndex, typing, isPoweredOn) {
        if (isPoweredOn && messages.size > 1 && !typing) {
            delay(HOLD_BETWEEN_MESSAGES_MS)
            messageIndex = (messageIndex + 1) % messages.size
        }
    }

    fun step(delta: Int) {
        if (multiChannel) {
            channelIndex = (channelIndex + delta + channels.size) % channels.size
        } else if (messages.size > 1) {
            messageIndex = (messageIndex + delta + messages.size) % messages.size
        }
    }
    val canStep = multiChannel || messages.size > 1

    val statusText = when {
        !isPoweredOn -> "OFF"
        multiChannel -> "${channelIndex + 1}/${channels.size}"
        messages.size > 1 -> "${messageIndex + 1}/${messages.size}"
        else -> ""
    }

    val mood = when {
        !isPoweredOn -> MascotMood.Sleeping
        channel.mood == MascotMood.Idle && typing && messages.isNotEmpty() -> MascotMood.Talking
        else -> channel.mood
    }

    TamagotchiCard(
        modifier = modifier.fillMaxWidth(),
        isPoweredOn = isPoweredOn,
        onPowerToggle = { isPoweredOn = !isPoweredOn },
        onPrevChannel = if (canStep) ({ step(-1) }) else null,
        onNextChannel = if (canStep) ({ step(1) }) else null,
    ) { lcd ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .height(LcdHeight)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            LcdStatusRow(lcd = lcd, text = statusText)

            Mascot(mood = mood, enabled = isPoweredOn, modifier = Modifier.size(MascotSize))

            Box(
                modifier = Modifier.fillMaxWidth().height(MessageAreaHeight),
                contentAlignment = Alignment.Center,
            ) {
                when {
                    !isPoweredOn -> Text(
                        text = "Capi durmiendo...",
                        style = CaprichoTheme.pixelText.tag,
                        color = lcd.lcdInk,
                        textAlign = TextAlign.Center,
                    )
                    messages.isNotEmpty() -> PixelTypewriterText(
                        text = messages[messageIndex % messages.size],
                        style = CaprichoTheme.pixelText.lcd,
                        color = lcd.lcdInk,
                        minLines = MESSAGE_LINES,
                        modifier = Modifier.fillMaxWidth(),
                        onTypingChanged = { typing = it },
                    )
                    else -> Text(
                        text = channel.title,
                        style = CaprichoTheme.pixelText.tag,
                        color = lcd.lcdInk,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

/** Atajo para las pantallas con un solo canal (estados vacíos, cargas, errores). */
@Composable
fun MascotTv(
    mood: MascotMood,
    messages: List<String>,
    modifier: Modifier = Modifier,
    title: String = "",
) {
    MascotTv(channels = listOf(MascotTvChannel(mood, title, messages)), modifier = modifier)
}

/** Fila superior de la pantalla: corazones y, a la derecha, el canal o el mensaje (ej. 1/3). */
@Composable
private fun LcdStatusRow(lcd: TamagotchiColors, text: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            repeat(3) { PixelIconImage(PixelIcon.Heart, lcd.lcdInk, Modifier.width(14.dp)) }
        }
        Text(text = text, color = lcd.lcdInk, style = CaprichoTheme.pixelText.tag)
    }
}
