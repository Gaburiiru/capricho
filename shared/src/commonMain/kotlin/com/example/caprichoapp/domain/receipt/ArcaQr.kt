package com.example.caprichoapp.domain.receipt

import kotlinx.datetime.LocalDate
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi
import kotlin.math.roundToLong

/** Lo que sirve del QR de ARCA para cargar un gasto: la fecha y el total. El CUIT se descarta. */
data class ArcaReceipt(val date: LocalDate, val amountCents: Long) {
    /** Total redondeado a pesos (los montos de la app no usan centavos al cargarlos). */
    val amountPesos: Long get() = (amountCents + 50) / 100
}

/** Por qué no se pudo usar lo que leyó la cámara. */
enum class ArcaQrError {
    /** No es el QR de ARCA (otro QR, un link cualquiera, un código de barras). */
    NOT_ARCA,

    /** Es un link de ARCA pero los datos están rotos o incompletos. */
    UNREADABLE,

    /** El comprobante no está en pesos: la app todavía no maneja otras monedas. */
    NOT_PESOS,
}

sealed interface ArcaQrResult {
    data class Ok(val receipt: ArcaReceipt) : ArcaQrResult
    data class Error(val reason: ArcaQrError) : ArcaQrResult
}

/**
 * Lee el QR que ARCA (ex AFIP) obliga a imprimir en facturas y tickets.
 * El QR es un link como `https://www.afip.gob.ar/fe/qr/?p=<base64>`; el parámetro `p` es un JSON con
 * `fecha` ("2026-12-05"), `importe` (12345.67), `moneda` ("PES"), `cuit`, número de comprobante, etc.
 * Nunca tira excepciones: cualquier cosa rara devuelve un [ArcaQrResult.Error].
 */
object ArcaQrParser {
    private val hosts = setOf("afip.gob.ar", "www.afip.gob.ar", "arca.gob.ar", "www.arca.gob.ar", "serviciosweb.afip.gob.ar")
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    fun parse(raw: String): ArcaQrResult {
        val payload = payloadOf(raw.trim()) ?: return ArcaQrResult.Error(ArcaQrError.NOT_ARCA)
        val data = decode(payload) ?: return ArcaQrResult.Error(ArcaQrError.UNREADABLE)

        val currency = data["moneda"]?.jsonPrimitive?.contentOrNull?.uppercase()
        if (currency != null && currency != "PES") return ArcaQrResult.Error(ArcaQrError.NOT_PESOS)

        val amount = data["importe"]?.jsonPrimitive?.let { it.doubleOrNull ?: it.contentOrNull?.replace(',', '.')?.toDoubleOrNull() }
        val date = data["fecha"]?.jsonPrimitive?.contentOrNull?.let { parseDate(it) }
        if (amount == null || amount <= 0.0 || date == null) return ArcaQrResult.Error(ArcaQrError.UNREADABLE)

        return ArcaQrResult.Ok(ArcaReceipt(date = date, amountCents = (amount * 100).roundToLong()))
    }

    /** Devuelve el valor de `p` si el texto es un link de ARCA a `/fe/qr`; si no, null. */
    private fun payloadOf(raw: String): String? {
        val withoutScheme = raw.removePrefix("https://").removePrefix("http://")
        if (withoutScheme == raw) return null
        val host = withoutScheme.substringBefore('/').substringBefore('?').lowercase()
        if (host !in hosts) return null
        val path = withoutScheme.substringAfter('/', "").substringBefore('?')
        if (!path.trimEnd('/').endsWith("fe/qr")) return null
        val query = withoutScheme.substringAfter('?', "")
        return query.split('&')
            .firstOrNull { it.startsWith("p=") }
            ?.removePrefix("p=")
            ?.let { urlDecode(it) }
            ?.takeIf { it.isNotBlank() }
    }

    @OptIn(ExperimentalEncodingApi::class)
    private fun decode(payload: String): JsonObject? = runCatching {
        // Algunos emisores usan base64 "URL safe" o sacan el relleno '=': se normaliza antes
        val normalized = payload.replace('-', '+').replace('_', '/').replace(" ", "+")
        val padded = normalized + "=".repeat((4 - normalized.length % 4) % 4)
        val text = Base64.decode(padded).decodeToString()
        json.parseToJsonElement(text).jsonObject
    }.getOrNull()

    private fun parseDate(text: String): LocalDate? = runCatching {
        // "2026-12-05" o "20261205"
        val digits = text.filter { it.isDigit() }
        if (digits.length < 8) return@runCatching null
        LocalDate(digits.substring(0, 4).toInt(), digits.substring(4, 6).toInt(), digits.substring(6, 8).toInt())
    }.getOrNull()

    /** Decodifica %XX (el '=' del relleno suele venir como %3D). */
    private fun urlDecode(text: String): String = buildString {
        var i = 0
        while (i < text.length) {
            val c = text[i]
            if (c == '%' && i + 2 <= text.lastIndex) {
                val code = text.substring(i + 1, i + 3).toIntOrNull(16)
                if (code != null) {
                    append(code.toChar())
                    i += 3
                    continue
                }
            }
            append(c)
            i++
        }
    }
}
