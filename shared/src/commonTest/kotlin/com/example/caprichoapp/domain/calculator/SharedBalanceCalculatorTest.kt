package com.example.caprichoapp.domain.calculator

import com.example.caprichoapp.domain.model.SharedExpense
import com.example.caprichoapp.domain.model.Transfer
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SharedBalanceCalculatorTest {

    private var nextId = 0

    private fun expense(paidBy: String, cents: Long, among: List<String>, settlement: Boolean = false) =
        SharedExpense(
            id = "e${nextId++}",
            paidBy = paidBy,
            title = if (settlement) null else "gasto",
            amountCents = cents,
            splitAmong = among,
            isSettlement = settlement,
            spentAt = LocalDate(2026, 12, 1),
        )

    @Test
    fun `reparte en partes iguales y los centavos que sobran van a los primeros`() {
        assertEquals(listOf(34L, 33L, 33L), SharedBalanceCalculator.shares(100, 3))
        assertEquals(listOf(50L, 50L), SharedBalanceCalculator.shares(100, 2))
        assertEquals(listOf(1L, 0L, 0L), SharedBalanceCalculator.shares(1, 3))
    }

    @Test
    fun `quien paga queda a favor y el resto debe su parte`() {
        val balances = SharedBalanceCalculator.balances(
            listOf(expense("ana", 90_000, listOf("ana", "beto", "caro"))),
        )
        assertEquals(60_000L, balances["ana"])
        assertEquals(-30_000L, balances["beto"])
        assertEquals(-30_000L, balances["caro"])
    }

    @Test
    fun `los saldos siempre suman cero aunque el reparto no sea exacto`() {
        val balances = SharedBalanceCalculator.balances(
            listOf(
                expense("ana", 100_001, listOf("ana", "beto", "caro")),
                expense("beto", 3_333, listOf("ana", "beto", "caro")),
                expense("caro", 7, listOf("beto", "caro")),
            ),
        )
        assertEquals(0L, balances.values.sum())
    }

    @Test
    fun `un pago para saldar cancela la deuda`() {
        val expenses = listOf(
            expense("ana", 10_000, listOf("ana", "beto")),
            expense("beto", 5_000, listOf("ana"), settlement = true),
        )
        val balances = SharedBalanceCalculator.balances(expenses)
        assertEquals(0L, balances["ana"])
        assertEquals(0L, balances["beto"])
        assertTrue(SharedBalanceCalculator.settleUp(balances).isEmpty())
    }

    @Test
    fun `sugiere quién le paga a quién con el menor número de pagos`() {
        val balances = mapOf("ana" to 60_000L, "beto" to -30_000L, "caro" to -30_000L)
        val transfers = SharedBalanceCalculator.settleUp(balances)
        assertEquals(
            listOf(Transfer("beto", "ana", 30_000), Transfer("caro", "ana", 30_000)),
            transfers,
        )
    }

    @Test
    fun `los pagos sugeridos dejan a todos en cero`() {
        val balances = SharedBalanceCalculator.balances(
            listOf(
                expense("ana", 120_000, listOf("ana", "beto", "caro", "dani")),
                expense("beto", 20_000, listOf("ana", "beto", "caro", "dani")),
                expense("dani", 50_001, listOf("ana", "beto", "caro", "dani")),
            ),
        )
        val transfers = SharedBalanceCalculator.settleUp(balances)
        val after = balances.toMutableMap()
        transfers.forEach { t ->
            after[t.fromUserId] = after.getValue(t.fromUserId) + t.amountCents
            after[t.toUserId] = after.getValue(t.toUserId) - t.amountCents
        }
        assertTrue(after.values.all { it == 0L }, "quedó: $after")
        assertTrue(transfers.size <= balances.size - 1)
    }

    @Test
    fun `sin gastos no hay saldos ni pagos`() {
        assertTrue(SharedBalanceCalculator.balances(emptyList()).isEmpty())
        assertTrue(SharedBalanceCalculator.settleUp(emptyMap()).isEmpty())
    }
}
