package com.example.caprichoapp.feature.profile

import com.example.caprichoapp.feature.auth.toAuthMessage
import com.example.caprichoapp.domain.validation.PasswordError
import com.example.caprichoapp.domain.validation.EmailError
import com.example.caprichoapp.domain.validation.AccountValidator
import com.example.caprichoapp.domain.repository.SaveAccountOutcome
import com.example.caprichoapp.domain.repository.AuthRepository
import com.example.caprichoapp.domain.repository.AccountInfo
import com.example.caprichoapp.core.platform.AppSounds
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.caprichoapp.domain.model.Profile
import com.example.caprichoapp.domain.model.ProfileDraft
import com.example.caprichoapp.domain.repository.ProfileRepository
import com.example.caprichoapp.domain.validation.ProfileValidator
import com.example.caprichoapp.domain.validation.SalaryError
import com.example.caprichoapp.domain.validation.TextError
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ProfileUiState(
    val name: String = "",
    val nickname: String = "",
    val salary: String = "", // dígitos planos del sueldo
    val isEditing: Boolean = false,
    val nameError: TextError? = null,
    val nicknameError: TextError? = null,
    val salaryError: SalaryError? = null,
    val isSaving: Boolean = false,
    val saveError: String? = null,
    val isInitialized: Boolean = false,
    /** Si no es null, se muestra "¿seguro que tu sueldo es X?" con este monto. */
    val lowSalaryToConfirm: Double? = null,
    /** Tipo de cuenta (temporal o con correo); null mientras no se sabe. */
    val account: AccountInfo? = null,
    val saveAccount: SaveAccountForm? = null,
    /** Mensaje tras guardar la cuenta ("listo" o "revisá tu correo"). */
    val accountNotice: String? = null,
)

/** Formulario para guardar una cuenta temporal con correo y contraseña. */
data class SaveAccountForm(
    val email: String = "",
    val password: String = "",
    val repeatPassword: String = "",
    val emailError: EmailError? = null,
    val passwordError: PasswordError? = null,
    val passwordsDiffer: Boolean = false,
    val isSaving: Boolean = false,
    val error: String? = null,
)

class ProfileViewModel(
    private val profileRepository: ProfileRepository,
    private val authRepository: AuthRepository? = null,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProfileUiState())
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()

    /** Lee si la cuenta es temporal o tiene correo (se llama al entrar al perfil). */
    fun refreshAccount() {
        _uiState.update { it.copy(account = authRepository?.currentAccount()) }
    }

    fun openSaveAccount() = _uiState.update { it.copy(saveAccount = SaveAccountForm(), accountNotice = null) }

    fun dismissSaveAccount() = _uiState.update { if (it.saveAccount?.isSaving == true) it else it.copy(saveAccount = null) }

    fun dismissAccountNotice() = _uiState.update { it.copy(accountNotice = null) }

    fun onSaveAccountChange(email: String, password: String, repeatPassword: String) = _uiState.update {
        it.copy(
            saveAccount = it.saveAccount?.copy(
                email = email,
                password = password,
                repeatPassword = repeatPassword,
                emailError = null,
                passwordError = null,
                passwordsDiffer = false,
                error = null,
            ),
        )
    }

    fun saveAccount() {
        val form = _uiState.value.saveAccount ?: return
        if (form.isSaving) return
        val emailError = AccountValidator.validateEmail(form.email)
        val passwordError = AccountValidator.validatePassword(form.password)
        val differ = passwordError == null && form.password != form.repeatPassword
        if (emailError != null || passwordError != null || differ) {
            _uiState.update {
                it.copy(saveAccount = form.copy(emailError = emailError, passwordError = passwordError, passwordsDiffer = differ))
            }
            return
        }
        val repo = authRepository ?: return
        val email = AccountValidator.normalizeEmail(form.email)
        _uiState.update { it.copy(saveAccount = form.copy(isSaving = true, error = null)) }
        viewModelScope.launch {
            repo.saveTemporaryAccount(email, form.password)
                .onSuccess { outcome ->
                    AppSounds.success()
                    _uiState.update {
                        it.copy(
                            saveAccount = null,
                            account = repo.currentAccount(),
                            accountNotice = when (outcome) {
                                SaveAccountOutcome.SAVED -> "Listo: tu cuenta quedó guardada con $email."
                                SaveAccountOutcome.EMAIL_CONFIRMATION_REQUIRED ->
                                    "Te mandamos un correo a $email. Confirmalo para terminar de guardar tu cuenta."
                            },
                        )
                    }
                }
                .onFailure { error ->
                    val text = error.message.orEmpty().lowercase()
                    val message = if ("already" in text || "exists" in text || "registered" in text) {
                        "Ese correo ya tiene otra cuenta en Capricho. Usá otro correo."
                    } else {
                        error.toAuthMessage()
                    }
                    _uiState.update { it.copy(saveAccount = it.saveAccount?.copy(isSaving = false, error = message)) }
                }
        }
    }

    fun initFromProfile(profile: Profile?) {
        if (profile == null || _uiState.value.isInitialized) return
        _uiState.update {
            it.copy(
                name = profile.displayName,
                nickname = profile.nickname ?: "",
                salary = profile.monthlySalary.toLong().toString(),
                isInitialized = true,
            )
        }
    }

    fun startEditing(profile: Profile?) {
        _uiState.update {
            it.copy(
                isEditing = true,
                name = profile?.displayName ?: it.name,
                nickname = profile?.nickname ?: it.nickname,
                salary = profile?.monthlySalary?.toLong()?.toString() ?: it.salary,
                saveError = null,
                nameError = null,
                nicknameError = null,
                salaryError = null,
            )
        }
    }

    fun cancelEditing(profile: Profile?) {
        _uiState.update {
            it.copy(
                isEditing = false,
                name = profile?.displayName ?: it.name,
                nickname = profile?.nickname ?: it.nickname,
                salary = profile?.monthlySalary?.toLong()?.toString() ?: it.salary,
                nameError = null,
                nicknameError = null,
                salaryError = null,
                saveError = null,
                lowSalaryToConfirm = null,
            )
        }
    }

    fun onNameChange(value: String) = _uiState.update {
        it.copy(name = value, nameError = null, saveError = null)
    }

    fun onNicknameChange(value: String) = _uiState.update {
        it.copy(nickname = value, nicknameError = null, saveError = null)
    }

    fun onSalaryChange(value: String) = _uiState.update {
        it.copy(
            salary = value.filter { c -> c in '0'..'9' }.take(MAX_SALARY_DIGITS),
            salaryError = null,
            saveError = null,
        )
    }

    /** Si el sueldo es sospechosamente bajo, pide confirmación antes de guardar. */
    fun onSave(onProfileUpdated: (Profile) -> Unit, skipLowSalaryCheck: Boolean = false) {
        val current = _uiState.value
        if (current.isSaving) return

        val nameError = ProfileValidator.validateName(current.name)
        val nicknameError = ProfileValidator.validateNickname(current.nickname)
        val salaryError = ProfileValidator.validateSalary(current.salary)

        if (nameError != null || nicknameError != null || salaryError != null) {
            _uiState.update {
                it.copy(
                    nameError = nameError,
                    nicknameError = nicknameError,
                    salaryError = salaryError,
                )
            }
            return
        }

        if (!skipLowSalaryCheck) {
            ProfileValidator.lowSalaryToConfirm(current.salary)?.let { low ->
                _uiState.update { it.copy(lowSalaryToConfirm = low) }
                return
            }
        }

        val draft = ProfileDraft(
            displayName = current.name.trim(),
            nickname = current.nickname.trim().ifBlank { null },
            monthlySalary = current.salary.toDouble(),
        )

        _uiState.update { it.copy(isSaving = true, saveError = null) }

        viewModelScope.launch {
            profileRepository.saveProfile(draft).fold(
                onSuccess = { updatedProfile ->
                    AppSounds.success()
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            isEditing = false,
                            name = updatedProfile.displayName,
                            nickname = updatedProfile.nickname ?: "",
                            salary = updatedProfile.monthlySalary.toLong().toString(),
                        )
                    }
                    onProfileUpdated(updatedProfile)
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            saveError = error.message ?: "No pudimos guardar los cambios en tu perfil.",
                        )
                    }
                },
            )
        }
    }

    /** El usuario confirmó que el sueldo bajo es correcto: se guarda. */
    fun onConfirmLowSalary(onProfileUpdated: (Profile) -> Unit) {
        _uiState.update { it.copy(lowSalaryToConfirm = null) }
        onSave(onProfileUpdated, skipLowSalaryCheck = true)
    }

    /** El usuario canceló: vuelve al formulario para corregir el sueldo. */
    fun onDismissLowSalary() {
        _uiState.update { it.copy(lowSalaryToConfirm = null) }
    }

    private companion object {
        const val MAX_SALARY_DIGITS = 10
    }
}
