package com.example.caprichoapp.domain.model

import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PeriodFilterTest {

    private val today = LocalDate(2026, 12, 8) // martes

    @Test
    fun `el mes va del 1 al último día, también en febrero bisiesto`() {
        val dec = PeriodFilter.of(PeriodKind.MONTH, today)
        assertEquals(LocalDate(2026, 12, 1), dec.start)
        assertEquals(LocalDate(2026, 12, 31), dec.end)
        val feb = PeriodFilter.of(PeriodKind.MONTH, LocalDate(2028, 2, 10))
        assertEquals(LocalDate(2028, 2, 29), feb.end)
    }

    @Test
    fun `la semana va de lunes a domingo`() {
        val week = PeriodFilter.of(PeriodKind.WEEK, today)
        assertEquals(LocalDate(2026, 12, 7), week.start)
        assertEquals(LocalDate(2026, 12, 13), week.end)
        // Un domingo pertenece a la semana que empezó el lunes anterior
        assertEquals(week, PeriodFilter.of(PeriodKind.WEEK, LocalDate(2026, 12, 13)))
    }

    @Test
    fun `el año va del 1 de enero al 31 de diciembre`() {
        val year = PeriodFilter.of(PeriodKind.YEAR, today)
        assertEquals(LocalDate(2026, 1, 1), year.start)
        assertEquals(LocalDate(2026, 12, 31), year.end)
    }

    @Test
    fun `las flechas recorren períodos del mismo tipo`() {
        val dec = PeriodFilter.of(PeriodKind.MONTH, today)
        assertEquals(PeriodFilter.of(PeriodKind.MONTH, LocalDate(2026, 11, 1)), dec.shift(-1))
        assertEquals(PeriodFilter.of(PeriodKind.MONTH, LocalDate(2027, 1, 1)), dec.shift(1))
        assertEquals(LocalDate(2026, 11, 30), PeriodFilter.of(PeriodKind.WEEK, today).shift(-1).start)
        assertEquals(LocalDate(2026, 12, 7), PeriodFilter.of(PeriodKind.DAY, today).shift(-1).start)
    }

    @Test
    fun `no se avanza más allá del período que incluye hoy`() {
        assertTrue(PeriodFilter.of(PeriodKind.MONTH, today).isCurrentOrFuture(today))
        assertFalse(PeriodFilter.of(PeriodKind.MONTH, today).shift(-1).isCurrentOrFuture(today))
    }

    @Test
    fun `un rango acepta las fechas en cualquier orden e incluye los extremos`() {
        val range = PeriodFilter.range(LocalDate(2026, 9, 27), LocalDate(2026, 8, 1))
        assertEquals(LocalDate(2026, 8, 1), range.start)
        assertTrue(LocalDate(2026, 8, 1) in range)
        assertTrue(LocalDate(2026, 9, 27) in range)
        assertFalse(LocalDate(2026, 9, 28) in range)
        assertFalse(range.canShift)
    }

    @Test
    fun `los textos del encabezado`() {
        assertEquals("Diciembre 2026", PeriodFilter.of(PeriodKind.MONTH, today).label(today))
        assertEquals("2026", PeriodFilter.of(PeriodKind.YEAR, today).label(today))
        assertEquals("Hoy", PeriodFilter.of(PeriodKind.DAY, today).label(today))
        assertEquals("Ayer", PeriodFilter.of(PeriodKind.DAY, LocalDate(2026, 12, 7)).label(today))
        assertEquals("7 – 13 dic", PeriodFilter.of(PeriodKind.WEEK, today).label(today))
        assertEquals("1 ago – 27 sep", PeriodFilter.range(LocalDate(2026, 8, 1), LocalDate(2026, 9, 27)).label(today))
        assertEquals("28 dic 2025 – 3 ene 2026", PeriodFilter.range(LocalDate(2025, 12, 28), LocalDate(2026, 1, 3)).label(today))
        // Rango de un solo día: se lee como ese día
        assertEquals("9 nov", PeriodFilter.range(LocalDate(2026, 11, 9), LocalDate(2026, 11, 9)).label(today))
    }
}
