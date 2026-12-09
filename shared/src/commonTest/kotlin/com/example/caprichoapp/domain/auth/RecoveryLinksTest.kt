package com.example.caprichoapp.domain.auth

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class RecoveryLinksTest {

    @Test
    fun `con tokens en el fragmento se abre la sesion con ese fragmento`() {
        val fragment = "access_token=abc&expires_in=3600&refresh_token=def&token_type=bearer&type=recovery"
        assertEquals(RecoveryLink.Tokens(fragment), RecoveryLinks.parse("capricho://reset-password#$fragment"))
    }

    @Test
    fun `con code se canjea el codigo`() {
        assertEquals(RecoveryLink.Code("xyz-123"), RecoveryLinks.parse("capricho://reset-password?code=xyz-123"))
    }

    @Test
    fun `un link vencido avisa que vencio`() {
        val link = "capricho://reset-password#error=access_denied&error_code=otp_expired&error_description=Email+link+is+invalid"
        assertEquals(RecoveryLink.Failed(expired = true), RecoveryLinks.parse(link))
    }

    @Test
    fun `un link sin sesion ni error no sirve`() {
        assertEquals(RecoveryLink.Failed(expired = false), RecoveryLinks.parse("capricho://reset-password"))
        assertEquals(RecoveryLink.Failed(expired = false), RecoveryLinks.parse("capricho://reset-password#access_token=abc"))
    }

    @Test
    fun `otros links no son de recuperacion`() {
        assertNull(RecoveryLinks.parse("capricho://join?c=ABC234"))
        assertNull(RecoveryLinks.parse("https://gaburiiru.github.io/capricho/join/?c=ABC234"))
        assertNull(RecoveryLinks.parse(null))
    }
}
