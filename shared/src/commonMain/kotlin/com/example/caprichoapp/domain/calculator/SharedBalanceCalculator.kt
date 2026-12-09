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

    /**
     * Positivo = le deben; negativo = debe. Siempre suman cero.
     * [percents]: porcentaje de cada integrante si el grupo los tiene (null = partes iguales).
     */
    fun balances(expenses: List<SharedExpense>, percents: Map<String, Int>? = null): Map<String, Long> {
        val result = mutableMapOf<String, Long>()
        expenses.forEach { expense ->
            if (expense.splitAmong.isEmpty() || expense.amountCents <= 0) return@forEach
            result[expense.paidBy] = (result[expense.paidBy] ?: 0L) + expense.amountCents
            expenseShares(expense, percents).forEachIndexed { index, share ->
                val userId = expense.splitAmong[index]
                result[userId] = (result[userId] ?: 0L) - share
            }
        }
        return result
    }

    /**
     * Cuánto le toca a cada uno de [SharedExpense.splitAmong] (en el mismo orden).
     * Con porcentajes se usan los de cada integrante; si a alguien del reparto le falta
     * (por ejemplo, alguien que ya salió del grupo) ese gasto va en partes iguales.
     * Los pagos para saldar siempre van completos a quien cobra.
     */
    fun expenseShares(expense: SharedExpense, percents: Map<String, Int>?): List<Long> {
        val people = expense.splitAmong.size
        if (people == 0) return emptyList()
        val weights = if (percents != null && !expense.isSettlement) expense.splitAmong.map { percents[it] } else null
        return if (weights != null && weights.all { it != null }) {
            weightedShares(expense.amountCents, weights.map { it!! })
        } else {
            shares(expense.amountCents, people)
        }
    }

    /**
     * Reparte [amountCents] según [weights] (por ejemplo 70 y 30) sin perder centavos: cada uno recibe
     * la parte entera que le toca y los centavos que sobran van a quienes tenían mayor resto.
     * Si todos los pesos son 0, va en partes iguales.
     */
    fun weightedShares(amountCents: Long, weights: List<Int>): List<Long> {
        require(weights.isNotEmpty())
        val totalWeight = weights.sumOf { it.coerceAtLeast(0).toLong() }
        if (totalWeight == 0L) return shares(amountCents, weights.size)
        val exact = weights.map { amountCents * it.coerceAtLeast(0) }
        val result = exact.map { it / totalWeight }.toMutableList()
        var leftover = amountCents - result.sum()
        // Mayor resto primero; ante empate, el que aparece antes
        val order = exact.indices.sortedWith(compareByDescending<Int> { exact[it] % totalWeight }.thenBy { it })
        var i = 0
        while (leftover > 0) {
            result[order[i % order.size]] += 1
            leftover--
            i++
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
