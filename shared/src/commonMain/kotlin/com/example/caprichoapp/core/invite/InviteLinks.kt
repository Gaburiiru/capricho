package com.example.caprichoapp.core.invite

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.getAndUpdate

/**
 * Links de invitación a un grupo compartido.
 *
 * Se comparte un link https a una página puente (docs/join/index.html, publicada con GitHub Pages)
 * porque WhatsApp y la mayoría de las apps no vuelven tocable un link "capricho://". La página
 * abre la app con capricho://join?c=CÓDIGO; si no puede, muestra el código para escribirlo a mano.
 */
object InviteLinks {
    const val WEB_BASE = "https://gaburiiru.github.io/capricho/join/"
    const val APP_SCHEME = "capricho"
    const val CODE_LENGTH = 6

    /** Mismo alfabeto que generate_invite_code() en la base: sin I, O, 0 ni 1. */
    private val CodeRegex = Regex("^[A-HJ-NP-Z2-9]{$CODE_LENGTH}$")
    private val CodeParamRegex = Regex("[?&]c=([A-Za-z0-9]{$CODE_LENGTH})(?![A-Za-z0-9])")

    fun webLink(code: String): String = "$WEB_BASE?c=$code"

    fun shareMessage(groupName: String, code: String): String =
        "¡Sumate a \"$groupName\" en Capricho para compartir gastos y metas!\n\n" +
            "${webLink(code)}\n\n" +
            "Si el link no abre la app, entrá a Compartidos → Unirme y escribí el código: $code"

    /** Código válido en mayúsculas, o null. Acepta minúsculas y espacios alrededor. */
    fun normalizeCode(raw: String): String? =
        raw.trim().uppercase().takeIf { CodeRegex.matches(it) }

    /**
     * Saca el código de lo que llegue: un link (https o capricho://) con "?c=CÓDIGO",
     * o el código solo. Null si no hay un código válido.
     */
    fun parse(input: String?): String? {
        if (input.isNullOrBlank()) return null
        CodeParamRegex.find(input)?.let { match -> return normalizeCode(match.groupValues[1]) }
        return normalizeCode(input)
    }
}

/**
 * Invitación que llegó por link y espera a que el usuario tenga sesión y entre a Compartidos.
 * La plataforma (MainActivity en Android) deja acá el link; la pantalla de grupos la consume.
 */
object InviteInbox {
    private val _pending = MutableStateFlow<String?>(null)
    val pending: StateFlow<String?> = _pending.asStateFlow()

    /** Guarda el código si [uri] es un link de invitación válido; si no, lo ignora. */
    fun offer(uri: String?) {
        InviteLinks.parse(uri)?.let { _pending.value = it }
    }

    /** Devuelve el código pendiente (una sola vez) y lo borra. */
    fun consume(): String? = _pending.getAndUpdate { null }
}
