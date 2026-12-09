package com.example.caprichoapp.data.repository

import com.example.caprichoapp.domain.repository.SaveAccountOutcome
import com.example.caprichoapp.domain.repository.AccountInfo
import com.example.caprichoapp.core.util.runCatchingCancellable
import com.example.caprichoapp.domain.repository.AuthRepository
import com.example.caprichoapp.domain.repository.AuthState
import com.example.caprichoapp.domain.repository.SignUpOutcome
import io.github.jan.supabase.SupabaseClient
import com.example.caprichoapp.domain.auth.RecoveryLink
import com.example.caprichoapp.domain.auth.RecoveryLinks
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.parseSessionFromFragment
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.auth.status.SessionStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class SupabaseAuthRepository(
    private val supabase: SupabaseClient,
) : AuthRepository {

    override val authState: Flow<AuthState> =
        supabase.auth.sessionStatus.map { status ->
            when (status) {
                is SessionStatus.Initializing -> AuthState.Loading
                is SessionStatus.Authenticated ->
                    AuthState.SignedIn(status.session.user?.id.orEmpty())
                is SessionStatus.NotAuthenticated -> AuthState.SignedOut
                // Sin red al refrescar: si todavía hay usuario, no lo echamos
                is SessionStatus.RefreshFailure ->
                    supabase.auth.currentUserOrNull()
                        ?.let { AuthState.SignedIn(it.id) }
                        ?: AuthState.SignedOut
            }
        }

    override suspend fun signInAnonymously(): Result<Unit> =
        runCatchingCancellable { supabase.auth.signInAnonymously(); Unit }

    override suspend fun signUpWithEmail(email: String, password: String): Result<SignUpOutcome> =
        runCatchingCancellable {
            supabase.auth.signUpWith(Email) {
                this.email = email
                this.password = password
            }
            // Con "Confirm email" activado en Supabase no se crea sesión hasta confirmar el correo
            if (supabase.auth.currentSessionOrNull() != null) {
                SignUpOutcome.SIGNED_IN
            } else {
                SignUpOutcome.EMAIL_CONFIRMATION_REQUIRED
            }
        }

    override suspend fun signInWithEmail(email: String, password: String): Result<Unit> =
        runCatchingCancellable {
            supabase.auth.signInWith(Email) {
                this.email = email
                this.password = password
            }
            Unit
        }

    override suspend fun signOut(): Result<Unit> =
        runCatchingCancellable { supabase.auth.signOut() }

    override fun currentAccount(): AccountInfo? =
        supabase.auth.currentUserOrNull()?.let { user -> AccountInfo(email = user.email?.takeIf { it.isNotBlank() }) }

    override suspend fun saveTemporaryAccount(email: String, password: String): Result<SaveAccountOutcome> =
        runCatchingCancellable {
            // Supabase convierte la cuenta anónima en una con correo sin cambiar el usuario
            val user = supabase.auth.updateUser {
                this.email = email
                this.password = password
            }
            // Con "Confirm email" activado, el correo queda pendiente hasta que se confirme
            if (user.email.equals(email, ignoreCase = true)) {
                SaveAccountOutcome.SAVED
            } else {
                SaveAccountOutcome.EMAIL_CONFIRMATION_REQUIRED
            }
        }

    override suspend fun sendPasswordReset(email: String): Result<Unit> =
        runCatchingCancellable { supabase.auth.resetPasswordForEmail(email, redirectUrl = RecoveryLinks.REDIRECT_URL) }

    override suspend fun openRecoverySession(link: RecoveryLink): Result<Unit> =
        runCatchingCancellable {
            // Si la app recién arranca, primero termina de cargar la sesión guardada; si no, esa
            // carga podría pisar la de recuperación
            supabase.auth.awaitInitialization()
            when (link) {
                is RecoveryLink.Code -> supabase.auth.exchangeCodeForSession(link.code)
                is RecoveryLink.Tokens -> {
                    val session = supabase.auth.parseSessionFromFragment(link.fragment)
                    val user = supabase.auth.retrieveUser(session.accessToken)
                    supabase.auth.importSession(session.copy(user = user))
                }
                is RecoveryLink.Failed -> error(if (link.expired) "otp_expired" else "recovery_link_invalid")
            }
            Unit
        }

    override suspend fun updatePassword(password: String): Result<Unit> =
        runCatchingCancellable {
            supabase.auth.updateUser { this.password = password }
            Unit
        }
}