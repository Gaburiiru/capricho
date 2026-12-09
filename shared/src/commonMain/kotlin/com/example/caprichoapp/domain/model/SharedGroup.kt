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
) {
    val activeMembers: List<GroupMember> get() = members.filter { it.isActive }

    /** Lo gastado por el grupo (sin contar los pagos para saldar cuentas). */
    val totalSpentCents: Long get() = expenses.filterNot { it.isSettlement }.sumOf { it.amountCents }

    /** Saldo de cada uno: positivo = le deben, negativo = debe. */
    val balances: Map<String, Long> by lazy { SharedBalanceCalculator.balances(expenses) }

    /** La menor cantidad de pagos que dejan a todos en cero. */
    val transfers: List<Transfer> by lazy { SharedBalanceCalculator.settleUp(balances) }

    fun balanceOf(userId: String): Long = balances[userId] ?: 0L

    fun memberName(userId: String): String =
        members.firstOrNull { it.userId == userId }?.name ?: "Ex miembro"

    /**
     * La parte que le toca a [userId] de cada gasto del grupo (no lo que pagó): es lo que suma a sus
     * gastos personales. Los pagos para saldar cuentas no cuentan: ya están en su parte.
     */
    fun sharesOf(userId: String): List<MyShare> = expenses
        .filter { !it.isSettlement && userId in it.splitAmong }
        .map { expense ->
            val index = expense.splitAmong.indexOf(userId)
            val share = SharedBalanceCalculator.shares(expense.amountCents, expense.splitAmong.size)[index]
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
