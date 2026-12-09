package com.example.caprichoapp.domain.auth

/**
 * Link del correo "Olvidé mi contraseña". Supabase verifica el link y vuelve a la app con
 * capricho://reset-password, trayendo la sesión de recuperación de una de dos formas
 * (según el flujo de Auth) o un error si el link venció o ya se usó.
 */
sealed interface RecoveryLink {
    /** Flujo PKCE: ?code=... para canjear por la sesión. */
    data class Code(val code: String) : RecoveryLink

    /** Flujo implícito: #access_token=...&refresh_token=... (se pasa el fragmento entero). */
    data class Tokens(val fragment: String) : RecoveryLink

    /** Supabase no pudo verificar el link. */
    data class Failed(val expired: Boolean) : RecoveryLink
}

object RecoveryLinks {
    /** A dónde vuelve el link del correo. Tiene que estar en Supabase → Auth → URL Configuration → Redirect URLs. */
    const val REDIRECT_URL = "capricho://reset-password"

    /** El link de recuperación que llegó a la app, o null si [uri] es otra cosa (por ejemplo una invitación). */
    fun parse(uri: String?): RecoveryLink? {
        if (uri == null || !uri.startsWith(REDIRECT_URL, ignoreCase = true)) return null
        val query = uri.substringAfter('?', "").substringBefore('#')
        val fragment = uri.substringAfter('#', "")
        val params = (query.split('&') + fragment.split('&'))
            .mapNotNull { pair ->
                val (key, value) = pair.split('=', limit = 2).takeIf { it.size == 2 } ?: return@mapNotNull null
                key to value
            }
            .toMap()

        return when {
            params.containsKey("error") || params.containsKey("error_code") ->
                RecoveryLink.Failed(expired = params["error_code"] == "otp_expired")
            !params["code"].isNullOrBlank() -> RecoveryLink.Code(params.getValue("code"))
            !params["access_token"].isNullOrBlank() && !params["refresh_token"].isNullOrBlank() ->
                RecoveryLink.Tokens(fragment)
            else -> RecoveryLink.Failed(expired = false)
        }
    }
}
