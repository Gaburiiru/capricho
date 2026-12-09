package com.example.caprichoapp.core.invite

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class InviteLinksTest {

    @Test
    fun `lee el código de un link web o de la app`() {
        assertEquals("ABC234", InviteLinks.parse("https://gaburiiru.github.io/capricho/join/?c=ABC234"))
        assertEquals("ABC234", InviteLinks.parse("capricho://join?c=abc234"))
        assertEquals("ABC234", InviteLinks.parse("capricho://join?x=1&c=ABC234"))
    }

    @Test
    fun `acepta el código solo, en minúsculas o con espacios`() {
        assertEquals("XYZ789", InviteLinks.parse("  xyz789 "))
    }

    @Test
    fun `rechaza códigos inválidos`() {
        assertNull(InviteLinks.parse(null))
        assertNull(InviteLinks.parse(""))
        assertNull(InviteLinks.parse("ABC12"))          // corto
        assertNull(InviteLinks.parse("ABCDEFG"))        // largo
        assertNull(InviteLinks.parse("ABCDE0"))         // 0 no está en el alfabeto
        assertNull(InviteLinks.parse("capricho://join?c=ABC2345"))
        assertNull(InviteLinks.parse("https://example.com/"))
    }

    @Test
    fun `el mensaje para compartir trae el link y el código`() {
        val message = InviteLinks.shareMessage("Depto", "ABC234")
        assertTrue(message.contains(InviteLinks.webLink("ABC234")))
        assertTrue(message.contains("ABC234"))
        assertEquals("ABC234", InviteLinks.parse(message))
    }

    @Test
    fun `la bandeja entrega la invitación una sola vez`() {
        InviteInbox.consume()
        InviteInbox.offer("https://example.com/") // no es invitación: se ignora
        assertNull(InviteInbox.pending.value)
        InviteInbox.offer("capricho://join?c=ABC234")
        assertEquals("ABC234", InviteInbox.consume())
        assertNull(InviteInbox.consume())
    }
}
