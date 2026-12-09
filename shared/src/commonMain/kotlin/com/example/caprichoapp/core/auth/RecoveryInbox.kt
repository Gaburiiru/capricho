package com.example.caprichoapp.core.auth

import com.example.caprichoapp.domain.auth.RecoveryLink
import com.example.caprichoapp.domain.auth.RecoveryLinks
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.getAndUpdate

/**
 * Link de "Olvidé mi contraseña" que abrió la app. La plataforma (MainActivity en Android) lo deja
 * acá y la pantalla de nueva contraseña lo consume.
 */
object RecoveryInbox {
    private val _pending = MutableStateFlow<RecoveryLink?>(null)
    val pending: StateFlow<RecoveryLink?> = _pending.asStateFlow()

    /** Guarda el link si [uri] es de recuperación; si no, lo ignora. */
    fun offer(uri: String?) {
        RecoveryLinks.parse(uri)?.let { _pending.value = it }
    }

    /** Devuelve el link pendiente (una sola vez) y lo borra. */
    fun consume(): RecoveryLink? = _pending.getAndUpdate { null }
}
