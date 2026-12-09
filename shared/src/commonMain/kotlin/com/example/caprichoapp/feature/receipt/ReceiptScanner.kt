package com.example.caprichoapp.feature.receipt

import kotlinx.datetime.number
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.caprichoapp.core.designsystem.CaprichoTheme
import com.example.caprichoapp.core.designsystem.Spacing
import com.example.caprichoapp.core.designsystem.pixel.PixelButton
import com.example.caprichoapp.core.designsystem.pixel.PixelButtonVariant
import com.example.caprichoapp.core.designsystem.pixel.PixelCutShape
import com.example.caprichoapp.core.designsystem.pixel.PixelIcon
import com.example.caprichoapp.core.designsystem.pixel.PixelIconButton
import com.example.caprichoapp.core.designsystem.pixel.PixelIconImage
import com.example.caprichoapp.core.designsystem.pixel.PixelTextButton
import com.example.caprichoapp.core.platform.CameraPermission
import com.example.caprichoapp.core.platform.LocalClickFeedback
import com.example.caprichoapp.core.platform.QrCameraView
import com.example.caprichoapp.core.platform.ScannedCode
import com.example.caprichoapp.core.platform.rememberCameraPermission
import com.example.caprichoapp.domain.receipt.ArcaQrError
import com.example.caprichoapp.domain.receipt.ArcaQrParser
import com.example.caprichoapp.domain.receipt.ArcaQrResult
import com.example.caprichoapp.domain.receipt.ArcaReceipt
import kotlinx.coroutines.delay
import kotlin.time.TimeSource

/** Mensaje para cuando lo que leyó la cámara no sirve. */
private fun messageFor(code: ScannedCode, error: ArcaQrError?): String = when {
    !code.isQr -> "Eso es un código de barras. Buscá el QR de ARCA: el cuadradito con puntos."
    error == ArcaQrError.NOT_PESOS -> "Ese comprobante no está en pesos. Por ahora la app solo carga gastos en pesos."
    error == ArcaQrError.UNREADABLE -> "No pude leer los datos de ese QR. Probá de nuevo o cargalo a mano."
    else -> "Ese QR no es el de ARCA. Buscá el que está cerca del logo de ARCA o AFIP."
}

/**
 * Pantalla completa para escanear el QR de ARCA de un ticket o factura.
 * Explica qué QR buscar, pide el permiso de cámara y, si lee otra cosa, avisa sin cerrarse.
 * Cuando lee un QR de ARCA válido llama a [onScanned] una sola vez.
 */
@Composable
fun ReceiptScannerDialog(
    onScanned: (ArcaReceipt) -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        ReceiptScannerContent(onScanned = onScanned, onDismiss = onDismiss)
    }
}

@Composable
private fun ReceiptScannerContent(onScanned: (ArcaReceipt) -> Unit, onDismiss: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val permission = rememberCameraPermission()
    val feedback = LocalClickFeedback.current
    var error by remember { mutableStateOf<String?>(null) }
    var done by remember { mutableStateOf(false) }
    // La cámara lee el mismo código muchas veces por segundo: se ignoran los repetidos por un rato
    val lastCode = remember { mutableStateOf<Pair<String, TimeSource.Monotonic.ValueTimeMark>?>(null) }

    // Se pide el permiso apenas se abre (el usuario ya tocó "escanear", sabe para qué es)
    LaunchedEffect(Unit) {
        if (permission.status == CameraPermission.UNKNOWN) permission.request()
    }
    LaunchedEffect(error) {
        if (error != null) {
            delay(3500)
            error = null
        }
    }

    fun handle(code: ScannedCode) {
        if (done) return
        val previous = lastCode.value
        if (previous != null && previous.first == code.text && previous.second.elapsedNow().inWholeMilliseconds < 2500) return
        lastCode.value = code.text to TimeSource.Monotonic.markNow()

        val result = if (code.isQr) ArcaQrParser.parse(code.text) else null
        if (result is ArcaQrResult.Ok) {
            done = true
            feedback.tick()
            onScanned(result.receipt)
        } else {
            error = messageFor(code, (result as? ArcaQrResult.Error)?.reason)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = Spacing.ScreenHorizontal, vertical = Spacing.ScreenVertical),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            PixelIconButton(icon = PixelIcon.ArrowLeft, contentDescription = "Cerrar", onClick = onDismiss, buttonSize = 48.dp)
            Spacer(Modifier.width(14.dp))
            Text(
                text = "ESCANEAR TICKET",
                style = CaprichoTheme.pixelText.title.copy(fontSize = 20.sp),
                color = colors.primary,
            )
        }

        HintCard()

        // Cámara (o el pedido de permiso)
        val shape = remember { PixelCutShape(4.dp) }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(shape)
                .background(Color(0xFF0B0F0C), shape)
                .border(3.dp, colors.outline, shape),
            contentAlignment = Alignment.Center,
        ) {
            when (permission.status) {
                CameraPermission.GRANTED -> {
                    QrCameraView(onCode = ::handle, modifier = Modifier.fillMaxSize())
                    ScanFrame(Modifier.fillMaxWidth(0.62f))
                }
                CameraPermission.UNKNOWN -> PermissionMessage("Pidiendo permiso para usar la cámara...")
                CameraPermission.DENIED -> PermissionMessage(
                    text = "Sin la cámara no se puede leer el QR.",
                    action = "Usar la cámara",
                    onAction = permission.request,
                )
                CameraPermission.BLOCKED -> PermissionMessage(
                    text = "La cámara está bloqueada para Capricho. Activala en los ajustes del teléfono.",
                    action = "Abrir ajustes",
                    onAction = permission.openSettings,
                )
            }
        }

        // Aviso de "ese no es" con lugar fijo: la cámara no salta cuando aparece
        Box(Modifier.fillMaxWidth().heightIn(min = 56.dp), contentAlignment = Alignment.Center) {
            androidx.compose.animation.AnimatedVisibility(visible = error != null, enter = fadeIn(), exit = fadeOut()) {
                Text(
                    text = error.orEmpty(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onErrorContainer,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(colors.errorContainer, PixelCutShape(3.dp))
                        .padding(12.dp),
                )
            }
        }

        PixelTextButton(text = "Cargarlo a mano", onClick = onDismiss, modifier = Modifier.fillMaxWidth())
    }
}

/** Explica qué QR hay que escanear antes de apuntar. */
@Composable
private fun HintCard() {
    val colors = MaterialTheme.colorScheme
    val shape = remember { PixelCutShape(3.dp) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.surfaceContainerHigh, shape)
            .border(2.dp, colors.outlineVariant, shape)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PixelIconImage(icon = PixelIcon.Qr, tint = colors.primary, modifier = Modifier.width(32.dp))
        Spacer(Modifier.width(14.dp))
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "BUSCÁ EL QR DE ARCA",
                style = CaprichoTheme.pixelText.tag,
                color = colors.primary,
            )
            Text(
                text = "Suele estar abajo del ticket o la factura, cerca del logo de ARCA o AFIP. " +
                    "Trae la fecha y el total; el nombre lo ponés vos.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
            )
        }
    }
}

/** Esquinas pixel que marcan dónde poner el QR. */
@Composable
private fun ScanFrame(modifier: Modifier) {
    val color = MaterialTheme.colorScheme.primary
    Box(
        modifier
            .aspectRatio(1f)
            .drawBehind {
                val side = size.width
                val corner = side * 0.18f
                val stroke = 4.dp.toPx()
                fun bar(x: Float, y: Float, w: Float, h: Float) = drawRect(color, Offset(x, y), Size(w, h))
                // Arriba izquierda, arriba derecha, abajo izquierda, abajo derecha
                bar(0f, 0f, corner, stroke); bar(0f, 0f, stroke, corner)
                bar(side - corner, 0f, corner, stroke); bar(side - stroke, 0f, stroke, corner)
                bar(0f, side - stroke, corner, stroke); bar(0f, side - corner, stroke, corner)
                bar(side - corner, side - stroke, corner, stroke); bar(side - stroke, side - corner, stroke, corner)
            },
    )
}

@Composable
private fun PermissionMessage(text: String, action: String? = null, onAction: () -> Unit = {}) {
    Column(
        modifier = Modifier.padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        PixelIconImage(icon = PixelIcon.Camera, tint = Color(0xFF9AA89C), modifier = Modifier.width(40.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = Color(0xFFE2E8DE),
            textAlign = TextAlign.Center,
        )
        if (action != null) {
            PixelButton(text = action, onClick = onAction, variant = PixelButtonVariant.Primary, showArrow = false)
        }
    }
}

/** Botón dentro de los formularios de gasto para cargar el monto y la fecha desde el ticket. */
@Composable
fun ScanTicketButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    PixelButton(
        text = "Escanear ticket",
        onClick = onClick,
        icon = PixelIcon.Camera,
        variant = PixelButtonVariant.Secondary,
        showArrow = false,
        modifier = modifier.fillMaxWidth(),
    )
}

/** Aviso de que el monto y la fecha vienen del QR, y recordatorio de ponerle nombre. */
@Composable
fun ScannedReceiptNote(receipt: ArcaReceipt, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val shape = remember { PixelCutShape(2.dp) }
    val date = receipt.date
    val dateText = "${date.day.toString().padStart(2, '0')}/${date.month.number.toString().padStart(2, '0')}/${date.year}"
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.primaryContainer, shape)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PixelIconImage(icon = PixelIcon.Qr, tint = colors.primary, modifier = Modifier.width(18.dp))
        Spacer(Modifier.width(10.dp))
        Text(
            text = "Ticket del $dateText. Ponele un nombre (el local o qué compraste).",
            style = MaterialTheme.typography.bodySmall,
            color = colors.onPrimaryContainer,
        )
    }
}
