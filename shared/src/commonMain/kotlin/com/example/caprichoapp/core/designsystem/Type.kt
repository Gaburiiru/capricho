package com.example.caprichoapp.core.designsystem

import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import caprichoapp.shared.generated.resources.Res
import caprichoapp.shared.generated.resources.Silkscreen_Bold
import caprichoapp.shared.generated.resources.Silkscreen_Regular
import caprichoapp.shared.generated.resources.DepartureMono_Regular
import org.jetbrains.compose.resources.Font

/**
 * Fuente de lectura (Departure Mono, SIL OFL): pixel monoespaciada pensada para leerse en tamaños chicos.
 * Tiene un solo grosor; las negritas las sintetiza Compose.
 */
@Composable
fun readingFontFamily() = FontFamily(
    Font(Res.font.DepartureMono_Regular, FontWeight.Normal),
)

/** Fuente pixel (Silkscreen, SIL OFL) para detalles estilo años 90: pantalla del bicho, botones, etiquetas. */
@Composable
fun pixelFontFamily() = FontFamily(
    Font(Res.font.Silkscreen_Regular, FontWeight.Normal),
    Font(Res.font.Silkscreen_Bold, FontWeight.Bold),
)

/**
 * Escala tipográfica "pixel". Regla de uso:
 *  - Silkscreen (pixel): títulos, botones, números grandes y etiquetas CORTAS.
 *  - Departure Mono: todo texto de lectura (descripciones, ayudas, datos). También es pixel,
 *    pero dibujada para leerse chica, así toda la app mantiene la onda retro.
 */
@Immutable
data class PixelTextStyles(
    val title: TextStyle,     // pregunta de cada paso
    val button: TextStyle,    // botones principales
    val pillTitle: TextStyle, // opciones en lista
    val tileNumber: TextStyle,// número grande de las fichas (cuotas)
    val tileLabel: TextStyle, // rótulo de las fichas
    val keypad: TextStyle,    // teclas del teclado numérico
    val tag: TextStyle,       // etiquetas cortas en mayúsculas
    val lcd: TextStyle,       // texto de la pantalla del bicho
    val display: TextStyle,   // monto grande (el tamaño se ajusta al largo)
)

fun pixelTextStyles(pixel: FontFamily) = PixelTextStyles(
    title = TextStyle(fontFamily = pixel, fontWeight = FontWeight.Bold, fontSize = 22.sp, lineHeight = 30.sp),
    button = TextStyle(fontFamily = pixel, fontWeight = FontWeight.Bold, fontSize = 16.sp, lineHeight = 20.sp),
    pillTitle = TextStyle(fontFamily = pixel, fontWeight = FontWeight.Bold, fontSize = 18.sp, lineHeight = 24.sp),
    tileNumber = TextStyle(fontFamily = pixel, fontWeight = FontWeight.Bold, fontSize = 36.sp, lineHeight = 40.sp),
    tileLabel = TextStyle(fontFamily = pixel, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 18.sp, letterSpacing = 1.sp),
    keypad = TextStyle(fontFamily = pixel, fontWeight = FontWeight.Bold, fontSize = 26.sp, lineHeight = 32.sp),
    tag = TextStyle(fontFamily = pixel, fontWeight = FontWeight.Bold, fontSize = 13.sp, lineHeight = 16.sp, letterSpacing = 1.5.sp),
    lcd = TextStyle(fontFamily = pixel, fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 22.sp),
    display = TextStyle(fontFamily = pixel, fontWeight = FontWeight.Normal, fontSize = 48.sp, lineHeight = 54.sp),
)

val LocalPixelTextStyles = staticCompositionLocalOf { pixelTextStyles(FontFamily.Monospace) }

@Composable
fun caprichoTypography(): Typography {
    val reading = readingFontFamily()
    // Departure Mono es ancha (monoespaciada): un punto menos que la fuente anterior para que entre lo mismo.
    // Se definen todos los estilos para que ninguno caiga en la fuente del sistema.
    fun style(weight: FontWeight, size: Int, line: Int) =
        TextStyle(fontFamily = reading, fontWeight = weight, fontSize = size.sp, lineHeight = line.sp)
    return Typography(
        displayLarge = style(FontWeight.Bold, 52, 60),
        displayMedium = style(FontWeight.Bold, 42, 50),
        displaySmall = style(FontWeight.Bold, 34, 42),
        headlineLarge = style(FontWeight.Bold, 30, 38),
        headlineMedium = style(FontWeight.Bold, 26, 34),
        headlineSmall = style(FontWeight.Bold, 22, 30),
        titleLarge = style(FontWeight.Bold, 20, 26),
        titleMedium = style(FontWeight.Bold, 15, 22),
        titleSmall = style(FontWeight.Bold, 13, 20),
        bodyLarge = style(FontWeight.Normal, 15, 22),
        bodyMedium = style(FontWeight.Normal, 13, 19),
        bodySmall = style(FontWeight.Normal, 12, 17),
        labelLarge = style(FontWeight.Normal, 13, 19),
        labelMedium = style(FontWeight.Normal, 12, 17),
        labelSmall = style(FontWeight.Normal, 11, 16),
    )
}
