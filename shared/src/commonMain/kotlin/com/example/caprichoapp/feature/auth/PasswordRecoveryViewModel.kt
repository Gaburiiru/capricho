package com.example.caprichoapp.feature.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.caprichoapp.domain.auth.RecoveryLink
import com.example.caprichoapp.domain.repository.AuthRepository
import com.example.caprichoapp.domain.validation.AccountValidator
import com.example.caprichoapp.domain.validation.PasswordError
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** En qué paso está la recuperación de contraseña que abrió el link del correo. */
enum class RecoveryStep {
    /** No hay ninguna en curso. */
    IDLE,

    /** Abriendo la sesión del link. */
    OPENING,

    /** La sesión está abierta: falta elegir la contraseña nueva. */
    NEW_PASSWORD,

    /** Contraseña cambiada. */
    DONE,

    /** El link no sirvió (venció, ya se usó o no hubo conexión). */
    FAILED,
}

data class PasswordRecoveryUiState(
    val step: RecoveryStep = RecoveryStep.IDLE,
    val password: String = "",
    val repeatPassword: String = "",
    val passwordError: PasswordError? = null,
    val passwordsDiffer: Boolean = false,
    val isSaving: Boolean = false,
    /** Error al guardar (en NEW_PASSWORD) o por qué no sirvió el link (en FAILED). */
    val error: String? = null,
)

class PasswordRecoveryViewModel(
    private val authRepository: AuthRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(PasswordRecoveryUiState())
    val uiState: StateFlow<PasswordRecoveryUiState> = _uiState.asStateFlow()

    /** Llegó el link del correo: se abre su sesión y se pide la contraseña nueva. */
    fun open(link: RecoveryLink) {
        if (link is RecoveryLink.Failed) {
            _uiState.value = PasswordRecoveryUiState(step = RecoveryStep.FAILED, error = linkFailedMessage(link.expired))
            return
        }
        _uiState.value = PasswordRecoveryUiState(step = RecoveryStep.OPENING)
        viewModelScope.launch {
            authRepository.openRecoverySession(link)
                .onSuccess { _uiState.value = PasswordRecoveryUiState(step = RecoveryStep.NEW_PASSWORD) }
                .onFailure {
                    _uiState.value = PasswordRecoveryUiState(step = RecoveryStep.FAILED, error = linkFailedMessage(expired = false))
                }
        }
    }

    fun onPasswordChange(password: String, repeat: String) = _uiState.update {
        it.copy(password = password, repeatPassword = repeat, passwordError = null, passwordsDiffer = false, error = null)
    }

    fun onSave() {
        val current = _uiState.value
        if (current.step != RecoveryStep.NEW_PASSWORD || current.isSaving) return
        val passwordError = AccountValidator.validatePassword(current.password)
        val differ = current.password != current.repeatPassword
        if (passwordError != null || differ) {
            _uiState.update { it.copy(passwordError = passwordError, passwordsDiffer = passwordError == null && differ) }
            return
        }
        _uiState.update { it.copy(isSaving = true, error = null) }
        viewModelScope.launch {
            authRepository.updatePassword(current.password)
                .onSuccess { _uiState.value = PasswordRecoveryUiState(step = RecoveryStep.DONE) }
                .onFailure { error -> _uiState.update { it.copy(isSaving = false, error = error.toAuthMessage()) } }
        }
    }

    /** Cierra el diálogo. Si estaba eligiendo la contraseña, la sesión queda abierta con la anterior. */
    fun onDismiss() {
        if (_uiState.value.isSaving) return
        _uiState.value = PasswordRecoveryUiState()
    }

    private fun linkFailedMessage(expired: Boolean) =
        (if (expired) "El link venció o ya se usó. " else "No pudimos abrir el link: puede que haya vencido o ya se haya usado. ") +
            "Pedí otro desde Ingresar → ¿Olvidaste tu contraseña?"
}
