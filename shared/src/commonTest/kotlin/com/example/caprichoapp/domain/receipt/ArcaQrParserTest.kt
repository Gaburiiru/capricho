package com.example.caprichoapp.domain.receipt

import kotlinx.datetime.LocalDate
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalEncodingApi::class)
class ArcaQrParserTest {

    private fun link(json: String, host: String = "www.afip.gob.ar", urlSafe: Boolean = false): String {
        val base64 = if (urlSafe) Base64.UrlSafe.encode(json.encodeToByteArray()).trimEnd('=')
        else Base64.encode(json.encodeToByteArray())
        return "https://$host/fe/qr/?p=$base64"
    }

    private val sample = """{"ver":1,"fecha":"2026-12-05","cuit":30500000000,"ptoVta":10,"tipoCmp":6,""" +
        """"nroCmp":94,"importe":45320.5,"moneda":"PES","ctz":1,"tipoCodAut":"E","codAut":70417054367476}"""

    @Test
    fun `lee fecha e importe de un QR de ARCA`() {
        val result = ArcaQrParser.parse(link(sample))
        assertEquals(ArcaQrResult.Ok(ArcaReceipt(LocalDate(2026, 12, 5), 4_532_050)), result)
        assertEquals(45_321, (result as ArcaQrResult.Ok).receipt.amountPesos)
    }

    @Test
    fun `acepta el dominio nuevo de ARCA, base64 url safe y relleno escapado`() {
        assertEquals(ArcaQrResult.Ok(ArcaReceipt(LocalDate(2026, 12, 5), 4_532_050)), ArcaQrParser.parse(link(sample, host = "www.arca.gob.ar", urlSafe = true)))
        val escaped = link(sample).replace("=", "%3D").replaceFirst("p%3D", "p=")
        assertEquals(ArcaQrResult.Ok(ArcaReceipt(LocalDate(2026, 12, 5), 4_532_050)), ArcaQrParser.parse(escaped))
    }

    @Test
    fun `cualquier otro QR o codigo no es de ARCA`() {
        listOf(
            "https://mercadopago.com.ar/qr/123",
            "https://www.afip.gob.ar/otra-cosa/?p=abc",
            "7790001234567",
            "",
            "hola",
        ).forEach { raw ->
            assertEquals(ArcaQrResult.Error(ArcaQrError.NOT_ARCA), ArcaQrParser.parse(raw), raw)
        }
    }

    @Test
    fun `un link de ARCA roto o incompleto no se puede leer`() {
        assertEquals(ArcaQrResult.Error(ArcaQrError.UNREADABLE), ArcaQrParser.parse("https://www.afip.gob.ar/fe/qr/?p=%%%no-es-base64"))
        assertEquals(ArcaQrResult.Error(ArcaQrError.UNREADABLE), ArcaQrParser.parse(link("""{"fecha":"2026-12-05","moneda":"PES"}""")))
        assertEquals(ArcaQrResult.Error(ArcaQrError.UNREADABLE), ArcaQrParser.parse(link("""{"importe":100,"moneda":"PES"}""")))
        assertEquals(ArcaQrResult.Error(ArcaQrError.UNREADABLE), ArcaQrParser.parse(link("""{"fecha":"2026-12-05","importe":0}""")))
    }

    @Test
    fun `un comprobante en otra moneda se rechaza`() {
        val dollars = """{"fecha":"2026-12-05","importe":100,"moneda":"DOL","ctz":1000}"""
        assertEquals(ArcaQrResult.Error(ArcaQrError.NOT_PESOS), ArcaQrParser.parse(link(dollars)))
    }
}
