package com.example.caprichoapp.domain.repository

import com.example.caprichoapp.domain.auth.RecoveryLink
import kotlinx.coroutines.flow.Flow

sealed interface AuthState {
    data object Loading : AuthState
    data class SignedIn(val userId: String) : AuthState
    data object SignedOut : AuthState
}

/** Qué pasó al crear una cuenta con correo. */
enum class SignUpOutcome {
    /** La cuenta quedó creada y con sesión iniciada. */
    SIGNED_IN,

    /** La cuenta se creó, pero Supabase pide confirmar el correo antes de dejar entrar. */
    EMAIL_CONFIRMATION_REQUIRED,
}

/** Qué tipo de cuenta tiene la sesión actual. */
data class AccountInfo(
    /** Correo confirmado de la cuenta; null si es temporal. */
    val email: String?,
) {
    /** Cuenta temporal (anónima): si se cierra sesión o se desinstala la app, se pierden los datos. */
    val isTemporary: Boolean get() = email.isNullOrBlank()
}

/** Qué pasó al guardar una cuenta temporal con correo y contraseña. */
enum class SaveAccountOutcome {
    /** Listo: la cuenta ya tiene correo y contraseña. */
    SAVED,

    /** Supabase mandó un correo para confirmar; la cuenta queda guardada al confirmarlo. */
    EMAIL_CONFIRMATION_REQUIRED,
}

interface AuthRepository {
    val authState: Flow<AuthState>

    /** Sesión temporal: sin correo ni contraseña, no se puede recuperar al cerrarla. */
    suspend fun signInAnonymously(): Result<Unit>
    suspend fun signUpWithEmail(email: String, password: String): Result<SignUpOutcome>
    suspend fun signInWithEmail(email: String, password: String): Result<Unit>
    suspend fun signOut(): Result<Unit>

    /** La cuenta de la sesión actual, o null si no hay sesión. */
    fun currentAccount(): AccountInfo? = null

    /**
     * Le pone correo y contraseña a la cuenta temporal actual, conservando sus datos
     * (el usuario de Supabase es el mismo, así que sus gastos, metas y grupos siguen ahí).
     */
    suspend fun saveTemporaryAccount(email: String, password: String): Result<SaveAccountOutcome> =
        Result.failure(UnsupportedOperationException())

    /**
     * Manda el correo para elegir otra contraseña. Supabase no dice si el correo tiene cuenta
     * (para no revelarlo): sale bien igual y el correo solo llega si la cuenta existe.
     */
    suspend fun sendPasswordReset(email: String): Result<Unit> = Result.failure(UnsupportedOperationException())

    /** Inicia la sesión que trae el link del correo de recuperación. */
    suspend fun openRecoverySession(link: RecoveryLink): Result<Unit> = Result.failure(UnsupportedOperationException())

    /** Cambia la contraseña de la sesión actual. */
    suspend fun updatePassword(password: String): Result<Unit> = Result.failure(UnsupportedOperationException())
}