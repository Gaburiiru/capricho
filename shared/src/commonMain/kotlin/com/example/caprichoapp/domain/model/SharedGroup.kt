package com.example.caprichoapp.domain.model

import com.example.caprichoapp.domain.calculator.SharedBalanceCalculator
import kotlinx.datetime.LocalDate

/*
 * Grupos compartidos: pareja, viaje, departamento. Cada grupo tiene gastos que se reparten
 * en partes iguales y metas de ahorro a las que aporta cada miembro.
 *
 * Los montos van en centavos (Long): al repartir $1.000 entre 3 no se pierden ni se inventan
 * centavos, y las cuentas siempre suman cero.
 */

data class GroupMember(
    val userId: String,
    val name: String,
    /** false si salió del grupo: sigue apareciendo en sus gastos viejos. */
    val isActive: Boolean,
    /** Porcentaje que pone de cada gasto, si quien creó el grupo los asignó; null = partes iguales. */
    val sharePercent: Int? = null,
)

data class SharedExpense(
    val id: String,
    val paidBy: String,
    val title: String?,
    val amountCents: Long,
    /** Entre quiénes se reparte, en partes iguales. */
    val splitAmong: List<String>,
    /** true = no es un gasto sino un pago entre miembros para saldar cuentas (splitAmong = [quien cobra]). */
    val isSettlement: Boolean,
    val spentAt: LocalDate,
)

data class GoalContribution(
    val id: String,
    val userId: String,
    val amountCents: Long,
)

data class SharedGoal(
    val id: String,
    val title: String,
    val targetCents: Long,
    val createdBy: String?,
    val contributions: List<GoalContribution>,
) {
    val savedCents: Long get() = contributions.sumOf { it.amountCents }
    val remainingCents: Long get() = (targetCents - savedCents).coerceAtLeast(0)
    val isAchieved: Boolean get() = savedCents >= targetCents
    val progress: Float get() = if (targetCents > 0) (savedCents.toFloat() / targetCents).coerceIn(0f, 1f) else 0f

    /** Cuánto aportó cada miembro, de mayor a menor. */
    val savedByMember: List<Pair<String, Long>>
        get() = contributions.groupBy { it.userId }
            .map { (userId, list) -> userId to list.sumOf { it.amountCents } }
            .sortedByDescending { it.second }
}

/** Un pago sugerido para saldar las cuentas: [fromUserId] le paga [amountCents] a [toUserId]. */
data class Transfer(
    val fromUserId: String,
    val toUserId: String,
    val amountCents: Long,
)

data class SharedGroup(
    val id: String,
    val name: String,
    val inviteCode: String,
    val members: List<GroupMember>,
    val expenses: List<SharedExpense>,
    val goals: List<SharedGoal>,
    /** Quien creó el grupo: es quien puede asignar los porcentajes y limpiar los gastos. */
    val createdBy: String? = null,
    /**
     * Gastos de antes de limpiar el grupo: ya no cuentan en el grupo ([expenses] son solo los que
     * cuentan), pero la parte de cada uno sigue en sus gastos personales ([sharesOf]).
     */
    val archivedExpenses: List<SharedExpense> = emptyList(),
) {
    val activeMembers: List<GroupMember> get() = members.filter { it.isActive }

    /**
     * Porcentajes de cada integrante activo, si están asignados y suman 100; null = partes iguales.
     */
    val customShares: Map<String, Int>? by lazy {
        val active = activeMembers
        if (active.isEmpty() || active.any { it.sharePercent == null }) return@lazy null
        val map = active.associate { it.userId to it.sharePercent!! }
        map.takeIf { it.values.sum() == 100 }
    }

    /** Porcentaje de cada integrante activo para mostrar (iguales si no hay porcentajes asignados). */
    val sharePercents: Map<String, Int>
        get() = customShares ?: activeMembers.map { it.userId }.let { ids ->
            if (ids.isEmpty()) emptyMap()
            else SharedBalanceCalculator.weightedShares(100, List(ids.size) { 1 }).let { parts ->
                ids.mapIndexed { index, id -> id to parts[index].toInt() }.toMap()
            }
        }

    fun isCreator(userId: String): Boolean = createdBy == userId

    /** Cuánto le toca a [userId] de [expense] (0 si no participa). */
    fun shareOf(expense: SharedExpense, userId: String): Long {
        val index = expense.splitAmong.indexOf(userId)
        if (index < 0) return 0
        return SharedBalanceCalculator.expenseShares(expense, customShares)[index]
    }

    /** Lo gastado por el grupo (sin contar los pagos para saldar cuentas). */
    val totalSpentCents: Long get() = expenses.filterNot { it.isSettlement }.sumOf { it.amountCents }

    /** Saldo de cada uno: positivo = le deben, negativo = debe. */
    val balances: Map<String, Long> by lazy { SharedBalanceCalculator.balances(expenses, customShares) }

    /** La menor cantidad de pagos que dejan a todos en cero. */
    val transfers: List<Transfer> by lazy { SharedBalanceCalculator.settleUp(balances) }

    fun balanceOf(userId: String): Long = balances[userId] ?: 0L

    fun memberName(userId: String): String =
        members.firstOrNull { it.userId == userId }?.name ?: "Ex miembro"

    /**
     * La parte que le toca a [userId] de cada gasto del grupo (no lo que pagó): es lo que suma a sus
     * gastos personales. Los pagos para saldar cuentas no cuentan: ya están en su parte.
     */
    fun sharesOf(userId: String): List<MyShare> = (expenses + archivedExpenses)
        .filter { !it.isSettlement && userId in it.splitAmong }
        .map { expense ->
            val share = shareOf(expense, userId)
            MyShare(
                groupId = id,
                groupName = name,
                expenseId = expense.id,
                title = expense.title ?: "Gasto",
                myShareCents = share,
                totalCents = expense.amountCents,
                peopleCount = expense.splitAmong.size,
                paidByName = memberName(expense.paidBy),
                paidByMe = expense.paidBy == userId,
                spentAt = expense.spentAt,
            )
        }
}

/** Mi parte de un gasto compartido, para mostrarla junto a los gastos personales. */
data class MyShare(
    val groupId: String,
    val groupName: String,
    val expenseId: String,
    val title: String,
    val myShareCents: Long,
    val totalCents: Long,
    val peopleCount: Int,
    val paidByName: String,
    val paidByMe: Boolean,
    val spentAt: LocalDate,
)

/** Una meta de un grupo, para mostrarla junto a las metas personales. */
data class GroupGoal(
    val groupId: String,
    val groupName: String,
    val goal: SharedGoal,
    /** Lo que aportó el usuario actual. */
    val myCents: Long,
)

fun List<SharedGroup>.goalsFor(userId: String): List<GroupGoal> = flatMap { group ->
    group.goals.map { goal ->
        GroupGoal(
            groupId = group.id,
            groupName = group.name,
            goal = goal,
            myCents = goal.contributions.filter { it.userId == userId }.sumOf { it.amountCents },
        )
    }
}

/** Lo que se muestra antes de aceptar una invitación. */
data class InvitePreview(
    val groupId: String,
    val name: String,
    val memberCount: Int,
    val alreadyMember: Boolean,
)
