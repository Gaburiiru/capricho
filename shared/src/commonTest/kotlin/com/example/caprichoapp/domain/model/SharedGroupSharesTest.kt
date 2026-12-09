package com.example.caprichoapp.domain.model

import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SharedGroupSharesTest {

    private val day = LocalDate(2026, 12, 1)

    private val group = SharedGroup(
        id = "g1",
        name = "Depto",
        inviteCode = "ABC234",
        members = listOf(
            GroupMember("ana", "Ana", true),
            GroupMember("beto", "Beto", true),
            GroupMember("caro", "Caro", true),
        ),
        expenses = listOf(
            SharedExpense("e1", "ana", "Super", 9_000_00, listOf("ana", "beto", "caro"), false, day),
            SharedExpense("e2", "beto", "Nafta", 100, listOf("ana", "beto", "caro"), false, day),
            SharedExpense("e3", "beto", null, 3_000_00, listOf("ana"), true, day), // saldo: no cuenta
            SharedExpense("e4", "caro", "Pizza", 2_000_00, listOf("beto", "caro"), false, day), // ana no participó
        ),
        goals = listOf(
            SharedGoal(
                "m1", "Viaje", 50_000_00, "ana",
                listOf(GoalContribution("c1", "ana", 10_000_00), GoalContribution("c2", "beto", 5_000_00), GoalContribution("c3", "ana", 1_000_00)),
            ),
        ),
    )

    @Test
    fun `mi parte es lo que me toca de cada gasto, no lo que pagué`() {
        val shares = group.sharesOf("ana")
        assertEquals(listOf("e1", "e2"), shares.map { it.expenseId })
        assertEquals(3_000_00L, shares[0].myShareCents)
        assertTrue(shares[0].paidByMe)
        // 1 peso entre 3: Ana es la primera y se lleva el centavo que sobra
        assertEquals(34L, shares[1].myShareCents)
        assertEquals("Beto", shares[1].paidByName)
    }

    @Test
    fun `los pagos para saldar y los gastos donde no participé no suman`() {
        assertTrue(group.sharesOf("ana").none { it.expenseId == "e3" || it.expenseId == "e4" })
        assertEquals(listOf("e1", "e2", "e4"), group.sharesOf("beto").map { it.expenseId })
    }

    @Test
    fun `de cada meta del grupo se sabe cuánto puse yo`() {
        val goals = listOf(group).goalsFor("ana")
        assertEquals(1, goals.size)
        assertEquals("Depto", goals[0].groupName)
        assertEquals(11_000_00L, goals[0].myCents)
        assertEquals(0L, listOf(group).goalsFor("caro")[0].myCents)
    }

    @Test
    fun `al limpiar el grupo los gastos dejan de contar en el grupo pero siguen en mis gastos`() {
        val cleaned = group.copy(expenses = emptyList(), archivedExpenses = group.expenses)
        // En el grupo: nadie debe nada y no hay gastado
        assertTrue(cleaned.balances.values.all { it == 0L })
        assertTrue(cleaned.transfers.isEmpty())
        assertEquals(0L, cleaned.totalSpentCents)
        // En mis gastos personales sigue mi parte
        assertEquals(listOf("e1", "e2"), cleaned.sharesOf("ana").map { it.expenseId })
    }
}
