package com.example.caprichoapp.feature.shared

import com.example.caprichoapp.core.util.formatThousands
import kotlinx.datetime.LocalDate
import kotlin.math.abs

/** Centavos → "$1.234" (redondeado al peso, como el resto de la app). */
internal fun Long.centsText(): String = "$" + ((abs(this) + 50) / 100).formatThousands()

/** Pesos escritos en el teclado de la app → centavos. */
internal fun Long.pesosToCents(): Long = this * 100

internal fun LocalDate.shortDate(): String {
    val iso = toString()
    return "${iso.substring(8, 10)}/${iso.substring(5, 7)}"
}

/** Errores de la base (RPC) traducidos a algo que se entienda. */
internal fun Throwable.sharedMessage(fallback: String): String {
    val raw = message.orEmpty()
    return when {
        "invite_not_found" in raw -> "Ese código no existe. Revisá que esté bien escrito."
        "group_full" in raw -> "Ese grupo ya está lleno (máximo 20 personas)."
        "not_a_member" in raw -> "Alguien de esta cuenta ya no está en el grupo."
        "group_not_found" in raw -> "Este grupo ya no existe o saliste de él."
        "invalid_name" in raw -> "El nombre tiene que tener entre 1 y 40 letras."
        "not_group_creator" in raw -> "Solo quien creó el grupo puede cambiar los porcentajes."
        "shares_must_sum_100" in raw -> "Los porcentajes tienen que sumar 100%."
        "shares_members_mismatch" in raw -> "Cambió la gente del grupo. Volvé a abrir los porcentajes."
        else -> fallback
    }
}
