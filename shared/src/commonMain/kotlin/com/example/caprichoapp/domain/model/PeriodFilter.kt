package com.example.caprichoapp.domain.model

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlinx.datetime.number
import kotlinx.datetime.plus

enum class PeriodKind { DAY, WEEK, MONTH, YEAR, RANGE }

/**
 * Período de calendario para filtrar gastos: un día, una semana (lunes a domingo), un mes,
 * un año o un rango elegido a mano. Siempre incluye [start] y [end].
 *
 * Son períodos de calendario y no "últimos N días": "diciembre" va del 1 al 31, así se compara
 * directo con el sueldo del mes.
 */
data class PeriodFilter(
    val kind: PeriodKind,
    val start: LocalDate,
    val end: LocalDate,
) {
    init {
        require(start <= end) { "El inicio no puede ser posterior al fin" }
    }

    operator fun contains(date: LocalDate): Boolean = date in start..end

    /** Solo los períodos fijos se recorren con las flechas; un rango elegido a mano, no. */
    val canShift: Boolean get() = kind != PeriodKind.RANGE

    /** El período anterior (-1) o siguiente (+1) del mismo tipo. */
    fun shift(steps: Int): PeriodFilter = when (kind) {
        PeriodKind.DAY -> of(kind, start.plus(steps, DateTimeUnit.DAY))
        PeriodKind.WEEK -> of(kind, start.plus(steps * 7, DateTimeUnit.DAY))
        PeriodKind.MONTH -> of(kind, start.plus(steps, DateTimeUnit.MONTH))
        PeriodKind.YEAR -> of(kind, start.plus(steps, DateTimeUnit.YEAR))
        PeriodKind.RANGE -> this
    }

    /** ¿Incluye [today]? Si es así no se puede avanzar más: no hay gastos en el futuro. */
    fun isCurrentOrFuture(today: LocalDate): Boolean = end >= today

    /** Texto corto para el encabezado: "Hoy", "7 – 13 dic", "Diciembre 2026", "2026", "1 ago – 27 sep". */
    fun label(today: LocalDate): String = when (kind) {
        PeriodKind.DAY -> when (start) {
            today -> "Hoy"
            today.minus(1, DateTimeUnit.DAY) -> "Ayer"
            else -> "${start.day} ${start.shortMonth()}" + yearSuffix(start, today)
        }
        PeriodKind.WEEK, PeriodKind.RANGE -> rangeLabel(today)
        PeriodKind.MONTH -> "${MonthNames[start.month.number - 1]} ${start.year}"
        PeriodKind.YEAR -> "${start.year}"
    }

    private fun rangeLabel(today: LocalDate): String {
        // Un rango de un solo día se lee como ese día ("9 nov"), no como "9 – 9 nov"
        if (start == end) return "${start.day} ${start.shortMonth()}" + yearSuffix(start, today)
        val sameYear = start.year == end.year
        val sameMonth = sameYear && start.month == end.month
        val from = if (sameMonth) "${start.day}" else "${start.day} ${start.shortMonth()}" + if (sameYear) "" else " ${start.year}"
        val to = "${end.day} ${end.shortMonth()}" + yearSuffix(end, today).ifEmpty { if (!sameYear) " ${end.year}" else "" }
        return "$from – $to"
    }

    companion object {
        val MonthNames = listOf(
            "Enero", "Febrero", "Marzo", "Abril", "Mayo", "Junio",
            "Julio", "Agosto", "Septiembre", "Octubre", "Noviembre", "Diciembre",
        )

        /** El período de tipo [kind] que contiene a [date]. Para RANGE devuelve solo ese día. */
        fun of(kind: PeriodKind, date: LocalDate): PeriodFilter = when (kind) {
            PeriodKind.DAY, PeriodKind.RANGE -> PeriodFilter(kind, date, date)
            PeriodKind.WEEK -> {
                val monday = date.minus(date.dayOfWeek.ordinal - DayOfWeek.MONDAY.ordinal, DateTimeUnit.DAY)
                PeriodFilter(kind, monday, monday.plus(6, DateTimeUnit.DAY))
            }
            PeriodKind.MONTH -> {
                val first = LocalDate(date.year, date.month.number, 1)
                PeriodFilter(kind, first, first.plus(1, DateTimeUnit.MONTH).minus(1, DateTimeUnit.DAY))
            }
            PeriodKind.YEAR -> PeriodFilter(kind, LocalDate(date.year, 1, 1), LocalDate(date.year, 12, 31))
        }

        /** Rango elegido a mano; acepta las fechas en cualquier orden. */
        fun range(a: LocalDate, b: LocalDate): PeriodFilter =
            if (a <= b) PeriodFilter(PeriodKind.RANGE, a, b) else PeriodFilter(PeriodKind.RANGE, b, a)

        private fun LocalDate.shortMonth(): String = MonthNames[month.number - 1].take(3).lowercase()

        private fun yearSuffix(date: LocalDate, today: LocalDate): String =
            if (date.year != today.year) " ${date.year}" else ""
    }
}
