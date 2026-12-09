package com.example.caprichoapp.core.platform

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/** Un código que vio la cámara: su texto y si era un QR (o un código de barras de otro tipo). */
data class ScannedCode(val text: String, val isQr: Boolean)

/** Estado del permiso de cámara. */
enum class CameraPermission {
    /** Todavía no se sabe (se está preguntando por primera vez). */
    UNKNOWN,
    GRANTED,

    /** Lo rechazó; se puede volver a pedir. */
    DENIED,

    /** Lo rechazó para siempre: solo se cambia desde los ajustes del teléfono. */
    BLOCKED,
}

/** Permiso de cámara: el estado actual y las acciones para pedirlo o ir a los ajustes. */
class CameraPermissionState(
    val status: CameraPermission,
    val request: () -> Unit,
    val openSettings: () -> Unit,
)

/** Recuerda el permiso de cámara. No lo pide solo: la pantalla llama a [CameraPermissionState.request]. */
@Composable
expect fun rememberCameraPermission(): CameraPermissionState

/**
 * Vista previa de la cámara trasera que avisa cada código que lee (QR o de barras), sin internet.
 * Solo se muestra con el permiso concedido. Puede avisar el mismo código varias veces seguidas:
 * quien la usa decide qué hacer con los repetidos.
 */
@Composable
expect fun QrCameraView(onCode: (ScannedCode) -> Unit, modifier: Modifier = Modifier)
