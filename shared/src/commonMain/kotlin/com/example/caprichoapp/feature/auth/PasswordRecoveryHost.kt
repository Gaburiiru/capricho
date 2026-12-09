package com.example.caprichoapp.feature.auth

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.caprichoapp.core.auth.RecoveryInbox
import com.example.caprichoapp.core.designsystem.pixel.PixelButton
import com.example.caprichoapp.core.designsystem.pixel.PixelDialog
import com.example.caprichoapp.core.designsystem.pixel.PixelTextButton
import com.example.caprichoapp.core.designsystem.pixel.PixelTextField
import com.example.caprichoapp.domain.validation.AccountValidator
import com.example.caprichoapp.domain.validation.PasswordError
import org.koin.compose.viewmodel.koinViewModel

/**
 * Recuperar la contraseña desde el link del correo. Va encima de cualquier pantalla: al abrirse la
 * sesión del link la app navega sola (Home), y acá se pide la contraseña nueva.
 */
@Composable
fun PasswordRecoveryHost(viewModel: PasswordRecoveryViewModel = koinViewModel()) {
    val pending by RecoveryInbox.pending.collectAsStateWithLifecycle()
    LaunchedEffect(pending) {
        if (pending != null) RecoveryInbox.consume()?.let(viewModel::open)
    }

    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = MaterialTheme.colorScheme
    when (state.step) {
        RecoveryStep.IDLE -> Unit

        RecoveryStep.OPENING -> PixelDialog(onDismiss = {}, title = "Nueva contraseña") {
            Text(
                text = "Abriendo el link...",
                style = MaterialTheme.typography.bodyLarge,
                color = colors.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
            )
        }

        RecoveryStep.NEW_PASSWORD -> PixelDialog(
            onDismiss = {}, // no se cierra tocando afuera: se perdería lo escrito
            title = "Nueva contraseña",
            actions = {
                PixelButton(
                    text = if (state.isSaving) "Guardando..." else "Guardar",
                    onClick = viewModel::onSave,
                    enabled = !state.isSaving,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(4.dp))
                PixelTextButton(text = "Ahora no", onClick = viewModel::onDismiss)
            },
        ) {
            Text(
                text = "Elegí la contraseña nueva para tu cuenta.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
            )
            Column {
                PixelTextField(
                    value = state.password,
                    onValueChange = { viewModel.onPasswordChange(it, state.repeatPassword) },
                    label = "Contraseña nueva",
                    placeholder = "Al menos ${AccountValidator.MIN_PASSWORD_LENGTH} caracteres",
                    maxLength = AccountValidator.MAX_PASSWORD_LENGTH,
                    isPassword = true,
                    isError = state.passwordError != null,
                )
                state.passwordError?.let {
                    Text(
                        text = when (it) {
                            PasswordError.EMPTY -> "Escribí una contraseña"
                            PasswordError.TOO_SHORT -> "Tiene que tener al menos ${AccountValidator.MIN_PASSWORD_LENGTH} caracteres"
                            PasswordError.TOO_LONG -> "Es demasiado larga"
                        },
                        color = colors.error,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                }
            }
            Column {
                PixelTextField(
                    value = state.repeatPassword,
                    onValueChange = { viewModel.onPasswordChange(state.password, it) },
                    label = "Repetí la contraseña",
                    placeholder = "",
                    maxLength = AccountValidator.MAX_PASSWORD_LENGTH,
                    isPassword = true,
                    isError = state.passwordsDiffer,
                )
                if (state.passwordsDiffer) {
                    Text(
                        text = "Las contraseñas no coinciden",
                        color = colors.error,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                }
            }
            state.error?.let { Text(it, color = colors.error, style = MaterialTheme.typography.bodyMedium) }
        }

        RecoveryStep.DONE -> ResultDialog(
            title = "Listo",
            message = "Cambiaste tu contraseña. La próxima vez que ingreses, usá la nueva.",
            onDismiss = viewModel::onDismiss,
        )

        RecoveryStep.FAILED -> ResultDialog(
            title = "Link vencido",
            message = state.error.orEmpty(),
            onDismiss = viewModel::onDismiss,
        )
    }
}

@Composable
private fun ResultDialog(title: String, message: String, onDismiss: () -> Unit) {
    PixelDialog(
        onDismiss = onDismiss,
        title = title,
        actions = {
            PixelButton(text = "Entendido", onClick = onDismiss, showArrow = false, modifier = Modifier.fillMaxWidth())
        },
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
