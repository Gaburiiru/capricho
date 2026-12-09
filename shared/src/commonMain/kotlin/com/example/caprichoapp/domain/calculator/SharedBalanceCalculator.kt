package com.example.caprichoapp.domain.calculator

import com.example.caprichoapp.domain.model.SharedExpense
import com.example.caprichoapp.domain.model.Transfer
import kotlin.math.min

/**
 * Cuentas de un grupo compartido, en centavos.
 *
 * Saldo de cada miembro = lo que pagó − la parte que le toca de cada gasto.
 * Un pago para saldar (A le paga a B) es un "gasto" de A repartido solo en B,
 * así que entra en la misma suma sin casos especiales.
 */
object SharedBalanceCalculator {

    /** Positivo = le deben; negativo = debe. Siempre suman cero. */
    fun balances(expenses: List<SharedExpense>): Map<String, Long> {
        val result = mutableMapOf<String, Long>()
        expenses.forEach { expense ->
            if (expense.splitAmong.isEmpty() || expense.amountCents <= 0) return@forEach
            result[expense.paidBy] = (result[expense.paidBy] ?: 0L) + expense.amountCents
            shares(expense.amountCents, expense.splitAmong.size).forEachIndexed { index, share ->
                val userId = expense.splitAmong[index]
                result[userId] = (result[userId] ?: 0L) - share
            }
        }
        return result
    }

    /**
     * Reparte [amountCents] en [parts] partes iguales; los centavos que sobran van a los primeros.
     * Ej.: 100 entre 3 → [34, 33, 33].
     */
    fun shares(amountCents: Long, parts: Int): List<Long> {
        require(parts > 0)
        val base = amountCents / parts
        val remainder = (amountCents % parts).toInt()
        return List(parts) { index -> if (index < remainder) base + 1 else base }
    }

    /**
     * Pagos sugeridos para dejar a todos en cero: el que más debe le paga al que más le deben,
     * hasta cancelar todo. Con n personas son como mucho n − 1 pagos.
     */
    fun settleUp(balances: Map<String, Long>): List<Transfer> {
        val debtors = balances.filterValues { it < 0 }
            .map { it.key to -it.value }
            .sortedWith(compareByDescending<Pair<String, Long>> { it.second }.thenBy { it.first })
            .toMutableList()
        val creditors = balances.filterValues { it > 0 }
            .map { it.key to it.value }
            .sortedWith(compareByDescending<Pair<String, Long>> { it.second }.thenBy { it.first })
            .toMutableList()

        val transfers = mutableListOf<Transfer>()
        var d = 0
        var c = 0
        while (d < debtors.size && c < creditors.size) {
            val (debtor, owes) = debtors[d]
            val (creditor, isOwed) = creditors[c]
            val amount = min(owes, isOwed)
            transfers += Transfer(fromUserId = debtor, toUserId = creditor, amountCents = amount)
            debtors[d] = debtor to owes - amount
            creditors[c] = creditor to isOwed - amount
            if (debtors[d].second == 0L) d++
            if (creditors[c].second == 0L) c++
        }
        return transfers
    }
}
